package me.ash.reader.brief.readaloud

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.mutableStateMapOf
import androidx.core.content.edit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Lede (owner, 6 Dec): people's names for the phone engine's voices, which have only codes. Each region
 * gets names from there (Indian voices get Indian names, British ones British names…), and a voice is named
 * as a woman or a man once Lede has listened to it ([VoiceGender]); until then names alternate.
 */
object VoiceNames {
    private class Names(val women: List<String>, val men: List<String>)

    private val india = Names(
        listOf("Meera", "Ananya", "Priya", "Kavya", "Diya", "Isha", "Aditi", "Sneha", "Riya", "Nisha", "Pooja", "Tara"),
        listOf("Arjun", "Rohan", "Kabir", "Vikram", "Aditya", "Nikhil", "Aarav", "Rahul", "Siddharth", "Varun", "Karan", "Dev"),
    )
    private val britain = Names(
        listOf("Olivia", "Amelia", "Isla", "Ruby", "Grace", "Freya", "Poppy", "Lily", "Ella", "Rosie"),
        listOf("Oliver", "Harry", "George", "Alfie", "Arthur", "Theo", "Henry", "Jack", "Oscar", "Charlie"),
    )
    private val america = Names(
        listOf("Ava", "Emma", "Mia", "Harper", "Zoe", "Chloe", "Abigail", "Lily", "Madison", "Nora"),
        listOf("Ethan", "Noah", "Liam", "Mason", "Lucas", "Logan", "Owen", "Caleb", "Wyatt", "Jacob"),
    )
    private val australia = Names(
        listOf("Matilda", "Chloe", "Sienna", "Ruby", "Willow", "Isla"),
        listOf("Jack", "Cooper", "Lachlan", "Hudson", "Riley", "Archie"),
    )
    private val spanish = Names(listOf("Lucía", "Sofía", "Carmen", "Valeria", "Elena"), listOf("Mateo", "Pablo", "Diego", "Javier", "Hugo"))
    private val french = Names(listOf("Camille", "Léa", "Chloé", "Manon", "Inès"), listOf("Lucas", "Hugo", "Louis", "Jules", "Gabriel"))
    private val german = Names(listOf("Mia", "Hannah", "Lena", "Emilia", "Clara"), listOf("Ben", "Paul", "Finn", "Leon", "Jonas"))
    private val portuguese = Names(listOf("Ana", "Beatriz", "Júlia", "Mariana", "Laura"), listOf("João", "Pedro", "Rafael", "Gabriel", "Tiago"))
    private val italian = Names(listOf("Giulia", "Sofia", "Aurora", "Chiara"), listOf("Leonardo", "Marco", "Luca", "Matteo"))
    private val other = Names(
        listOf("Ava", "Cleo", "Esme", "Gwen", "Isla", "Kira", "Maya", "Opal", "Rosa", "Uma", "Wren", "Yara"),
        listOf("Ben", "Dev", "Finn", "Hugo", "Jai", "Luca", "Nico", "Quinn", "Sami", "Vik", "Xavi", "Zane"),
    )

    private fun namesFor(v: Voice): Names = when {
        v.locale.country.equals("IN", true) || v.locale.language in setOf("hi", "bn", "ta", "te", "mr", "gu", "kn", "ml", "pa") -> india
        v.locale.language == "en" && v.locale.country.equals("GB", true) -> britain
        v.locale.language == "en" && v.locale.country.equals("AU", true) -> australia
        v.locale.language == "en" -> america
        v.locale.language == "es" -> spanish
        v.locale.language == "fr" -> french
        v.locale.language == "de" -> german
        v.locale.language == "pt" -> portuguese
        v.locale.language == "it" -> italian
        else -> other
    }

    /** A name for each voice of [list] (in order), from its region and, once known, whether it's a woman or a man. */
    fun namesOf(list: List<Voice>): List<String> {
        var w = 0
        var m = 0
        var u = 0
        return list.map { v ->
            val names = namesFor(v)
            when (VoiceGender.of(v.name)) {
                VoiceGender.WOMAN -> pick(names.women, w++)
                VoiceGender.MAN -> pick(names.men, m++)
                else -> {
                    val i = u++
                    if (i % 2 == 0) pick(names.women, i / 2) else pick(names.men, i / 2)
                }
            }
        }
    }

    private fun pick(names: List<String>, i: Int) = names[i % names.size] + if (i >= names.size) " ${i / names.size + 1}" else ""

    /** "Woman · works offline · high quality". */
    fun describe(v: Voice): String {
        val who = when (VoiceGender.of(v.name)) { VoiceGender.WOMAN -> "Woman"; VoiceGender.MAN -> "Man"; else -> null }
        val where = if (v.isNetworkConnectionRequired) "needs internet" else "works offline"
        val quality = when {
            v.quality >= Voice.QUALITY_VERY_HIGH -> "very high quality"
            v.quality >= Voice.QUALITY_HIGH -> "high quality"
            v.quality >= Voice.QUALITY_NORMAL -> "normal quality"
            else -> "basic quality"
        }
        return listOfNotNull(who, if (who == null) where.replaceFirstChar { it.uppercase() } else where, quality).joinToString(" · ")
    }
}

/**
 * Lede: whether an engine voice sounds like a woman or a man, worked out once by listening: the voice says a
 * short sentence into a file, and its pitch (the median of the voiced parts) above about 165 Hz counts as a
 * woman. Kept by voice name (prefs `lede_voice_gender`).
 */
object VoiceGender {
    const val WOMAN = "w"
    const val MAN = "m"
    private const val FILE = "lede_voice_gender"
    private val known = mutableStateMapOf<String, String>()
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).all.forEach { (k, v) -> if (v is String) known[k] = v }
    }

    fun of(name: String): String? = known[name]

    /** Listens to each voice of [voices] not known yet (offline ones first, at most [max]). */
    suspend fun detect(context: Context, engine: String?, voices: List<Voice>, max: Int = 16) = withContext(Dispatchers.IO) {
        load(context)
        val todo = voices.filter { known[it.name] == null }.sortedBy { it.isNetworkConnectionRequired }.take(max)
        if (todo.isEmpty()) return@withContext
        val ready = CompletableDeferred<Boolean>()
        val tts = TextToSpeech(context.applicationContext, { ready.complete(it == TextToSpeech.SUCCESS) }, engine)
        try {
            if (withTimeoutOrNull(8_000) { ready.await() } != true) return@withContext
            val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            for (v in todo) {
                val file = File(context.cacheDir, "voice_probe.wav")
                val done = CompletableDeferred<Boolean>()
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { done.complete(true) }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { done.complete(false) }
                    override fun onError(utteranceId: String?, errorCode: Int) { done.complete(false) }
                })
                tts.voice = v
                val ok = tts.synthesizeToFile("Hello. This is how I sound when I read the news to you.", null, file, "probe") == TextToSpeech.SUCCESS &&
                    withTimeoutOrNull(10_000) { done.await() } == true
                if (!ok) continue
                val hz = runCatching { medianPitch(file) }.getOrNull() ?: continue
                val g = if (hz > 165f) WOMAN else MAN
                known[v.name] = g
                prefs.edit { putString(v.name, g) }
                file.delete()
            }
        } finally {
            runCatching { tts.shutdown() }
        }
    }

    /** The median pitch (Hz) of the voiced 40 ms frames of a 16-bit PCM WAV file. */
    private fun medianPitch(file: File): Float? {
        RandomAccessFile(file, "r").use { raf ->
            val head = ByteArray(12); raf.readFully(head)
            if (String(head, 0, 4) != "RIFF" || String(head, 8, 4) != "WAVE") return null
            var rate = 0
            var bits = 16
            var channels = 1
            var data: ByteArray? = null
            while (raf.filePointer + 8 <= raf.length()) {
                val idb = ByteArray(4); raf.readFully(idb)
                val sizeB = ByteArray(4); raf.readFully(sizeB)
                val size = ByteBuffer.wrap(sizeB).order(ByteOrder.LITTLE_ENDIAN).int
                val id = String(idb)
                if (id == "fmt ") {
                    val f = ByteArray(size); raf.readFully(f)
                    val bb = ByteBuffer.wrap(f).order(ByteOrder.LITTLE_ENDIAN)
                    channels = bb.getShort(2).toInt(); rate = bb.getInt(4); bits = bb.getShort(14).toInt()
                } else if (id == "data") {
                    val n = minOf(size.toLong(), raf.length() - raf.filePointer).toInt()
                    data = ByteArray(n); raf.readFully(data)
                    break
                } else raf.seek(raf.filePointer + size)
            }
            val pcm = data ?: return null
            if (rate <= 0 || bits != 16) return null
            val bb = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
            val samples = FloatArray(pcm.size / (2 * channels)) { bb.getShort(it * 2 * channels) / 32768f }
            val frame = rate * 40 / 1000
            val minLag = rate / 400
            val maxLag = rate / 70
            val pitches = mutableListOf<Float>()
            var i = 0
            while (i + frame + maxLag < samples.size) {
                var energy = 0f
                for (k in i until i + frame) energy += samples[k] * samples[k]
                if (energy / frame > 0.0008f) {
                    var best = 0f
                    var bestLag = 0
                    var zero = 0f
                    for (k in i until i + frame) zero += samples[k] * samples[k]
                    for (lag in minLag..maxLag) {
                        var s = 0f
                        for (k in i until i + frame) s += samples[k] * samples[k + lag]
                        if (s > best) { best = s; bestLag = lag }
                    }
                    // The shortest lag nearly as strong as the best one: avoids reading a voice an octave low.
                    if (bestLag > 0) {
                        for (lag in minLag until bestLag) {
                            var s = 0f
                            for (k in i until i + frame) s += samples[k] * samples[k + lag]
                            if (s >= 0.85f * best) { bestLag = lag; break }
                        }
                    }
                    if (bestLag > 0 && best > 0.3f * zero && abs(best) > 0f) pitches += rate.toFloat() / bestLag
                }
                i += frame
            }
            if (pitches.size < 5) return null
            pitches.sort()
            return pitches[pitches.size / 2]
        }
    }
}
