package me.ash.reader.brief.readaloud

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.Equalizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import timber.log.Timber
import kotlin.math.abs
import kotlin.math.ln
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede: an equalizer for read aloud (like AstraRead's): presets (Normal, Bass boost, Treble boost,
 * Vocal clarity, Warm) or your own five bands. It works on read aloud's own sound only, for the Lede
 * voices and the phone's engine alike: both play into one audio session that the equalizer is
 * attached to. Off, voices play unchanged.
 */
object VoiceEq {
    enum class Preset(val label: String, val gains: FloatArray) {
        Normal("Normal", floatArrayOf(0f, 0f, 0f, 0f, 0f)),
        Bass("Bass boost", floatArrayOf(6f, 4f, 0f, 0f, 0f)),
        Treble("Treble boost", floatArrayOf(0f, 0f, 0f, 4f, 6f)),
        Vocal("Vocal clarity", floatArrayOf(-3f, -1f, 3f, 4f, 1f)),
        Warm("Warm", floatArrayOf(3f, 2f, 0f, -1f, -3f)),
        Custom("Custom", floatArrayOf(0f, 0f, 0f, 0f, 0f)),
    }

    /** The five bands' centres (Hz) and labels. */
    val bandHz = intArrayOf(100, 250, 800, 2000, 8000)
    val bandLabels = listOf("100", "250", "800", "2k", "8k")
    const val MAX_DB = 12f

    var enabled by mutableStateOf(false)
        private set
    var preset by mutableStateOf(Preset.Normal)
        private set
    /** Your own bands (dB), used by Custom. */
    val custom = mutableStateListOf(0f, 0f, 0f, 0f, 0f)

    private var ready = false
    private var session = 0
    private var eq: Equalizer? = null

    fun init(context: Context) {
        if (ready) return
        ready = true
        val p = prefs(context)
        enabled = p.getBoolean("enabled", false)
        preset = runCatching { Preset.valueOf(p.getString("preset", null)!!) }.getOrDefault(Preset.Normal)
        p.getString("custom", null)?.split(',')?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.size == 5 }?.forEachIndexed { i, v -> custom[i] = v }
    }

    /** The gains in use now (dB per band). */
    fun gains(): FloatArray = if (preset == Preset.Custom) custom.toFloatArray() else preset.gains

    /** Read aloud's audio session (made once per run of the app). */
    fun sessionId(context: Context): Int {
        if (session == 0) {
            session = runCatching {
                (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).generateAudioSessionId()
            }.getOrDefault(0).coerceAtLeast(0)
        }
        return session
    }

    /** Makes sure the equalizer is on the session (or off) with the current settings. */
    fun attach(context: Context) {
        init(context)
        val id = sessionId(context)
        if (id == 0) return
        if (!enabled) {
            runCatching { eq?.enabled = false }
            return
        }
        runCatching {
            val e = eq ?: Equalizer(0, id).also { eq = it }
            apply(e)
            e.enabled = true
        }.onFailure { Timber.w(it, "Voice equalizer unavailable") }
    }

    private fun apply(e: Equalizer) {
        val range = e.bandLevelRange // millibels, e.g. -1500..1500
        val g = gains()
        for (band in 0 until e.numberOfBands) {
            val hz = e.getCenterFreq(band.toShort()) / 1000f
            val db = gainAt(hz, g)
            val mb = (db * 100).toInt().coerceIn(range[0].toInt(), range[1].toInt())
            e.setBandLevel(band.toShort(), mb.toShort())
        }
    }

    /** The gain at [hz], between the two nearest of our bands (on a log scale). */
    private fun gainAt(hz: Float, g: FloatArray): Float {
        if (hz <= bandHz.first()) return g.first()
        if (hz >= bandHz.last()) return g.last()
        val i = bandHz.indexOfLast { it <= hz }.coerceIn(0, bandHz.size - 2)
        val a = ln(bandHz[i].toFloat())
        val b = ln(bandHz[i + 1].toFloat())
        val t = ((ln(hz) - a) / (b - a)).coerceIn(0f, 1f)
        return g[i] + (g[i + 1] - g[i]) * t
    }

    fun setEnabled(context: Context, on: Boolean) {
        init(context); enabled = on
        prefs(context).edit { putBoolean("enabled", on) }
        attach(context)
    }

    fun setPreset(context: Context, p: Preset) {
        init(context); preset = p
        if (!enabled) enabled = true
        prefs(context).edit { putString("preset", p.name); putBoolean("enabled", enabled) }
        attach(context)
    }

    /** Moving a band switches to Custom, starting from the preset that was on. */
    fun setBand(context: Context, band: Int, db: Float) {
        init(context)
        if (preset != Preset.Custom) {
            val from = gains()
            from.forEachIndexed { i, v -> custom[i] = v }
            preset = Preset.Custom
        }
        custom[band] = (Math.round(db * 2) / 2f).coerceIn(-MAX_DB, MAX_DB)
        if (!enabled) enabled = true
        prefs(context).edit {
            putString("preset", preset.name)
            putBoolean("enabled", enabled)
            putString("custom", custom.joinToString(","))
        }
        attach(context)
    }

    fun reset(context: Context) {
        init(context)
        custom.indices.forEach { custom[it] = 0f }
        preset = Preset.Normal
        prefs(context).edit { putString("preset", preset.name); putString("custom", custom.joinToString(",")) }
        attach(context)
    }

    /** Whether any band is moved (for the switch's line). */
    fun isFlat(): Boolean = gains().all { abs(it) < 0.01f }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs("lede_voice_eq")
}
