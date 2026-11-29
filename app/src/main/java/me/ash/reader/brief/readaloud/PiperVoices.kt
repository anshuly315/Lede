package me.ash.reader.brief.readaloud

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * Lede: Piper neural voices for read aloud (roadmap item 15), run on the phone by sherpa-onnx.
 * Nothing is bundled but the small English pronunciation data (assets/piper/espeak-ng-data); each
 * voice (about 60 MB) is downloaded when you pick it, from the sherpa-onnx copies on Hugging Face.
 * The voices speak English only.
 */
object PiperVoices {

    data class Voice(
        val id: String,
        val name: String,
        val accent: String,
        val desc: String,
        /** The dataset's licence, shown under the voice. */
        val license: String,
        /** Approximate download size in MB. */
        val sizeMb: Int,
        /** Multi-speaker voices: the speaker to use. */
        val speaker: Int = 0,
    ) {
        val repo get() = "https://huggingface.co/csukuangfj/vits-piper-$id/resolve/main/"
    }

    val all = listOf(
        Voice("en_US-amy-medium", "Amy", "American", "Warm and clear", "Mimic 3 voices (see source)", 63),
        Voice("en_US-lessac-medium", "Lessac", "American", "A trained narrator, very even", "Blizzard 2013 Lessac licence", 63),
        Voice("en_US-ryan-medium", "Ryan", "American", "A calm male voice", "CC BY-NC-SA 4.0", 63),
        Voice("en_US-joe-medium", "Joe", "American", "Friendly and relaxed", "CC0", 63),
        Voice("en_US-kristin-medium", "Kristin", "American", "From audiobooks, soft and steady", "Public domain (LibriVox)", 64),
        Voice("en_GB-alan-medium", "Alan", "British", "A deep British voice", "Mimic 3 voices (see source)", 63),
        Voice("en_GB-jenny_dioco-medium", "Jenny", "British", "Bright and quick", "Jenny (Dioco) dataset licence", 63),
        Voice("en_GB-northern_english_male-medium", "Northern", "Northern English", "A northern English male voice", "CC BY-SA 4.0", 63),
        Voice("en_US-libritts_r-medium", "Libri", "American", "An audiobook reader, natural and steady", "CC BY 4.0", 79, speaker = 0),
    )

    /** Download progress per voice id, 0..1 (absent = not downloading). */
    val progress = mutableStateMapOf<String, Float>()

    /** The voice picked in Settings → Read aloud, or null for the phone's speech engine. */
    var selected by mutableStateOf<String?>(null)
        private set

    private var ready = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = HashMap<String, Job>()

    fun init(context: Context) {
        if (ready) return
        ready = true
        selected = prefs(context).getString("voice", null)?.takeIf { id -> all.any { it.id == id } }
    }

    fun select(context: Context, id: String?) {
        init(context)
        selected = id
        prefs(context).edit { putString("voice", id) }
        PiperEngine.unload()
    }

    private fun dir(context: Context, v: Voice) = File(context.filesDir, "piper/${v.id}")
    fun modelFile(context: Context, v: Voice) = File(dir(context, v), "${v.id}.onnx")
    fun tokensFile(context: Context, v: Voice) = File(dir(context, v), "tokens.txt")

    fun isDownloaded(context: Context, v: Voice): Boolean = modelFile(context, v).length() > 1_000_000 && tokensFile(context, v).exists()

    /** The voice to read with right now: picked and downloaded. */
    fun active(context: Context): Voice? {
        init(context)
        val v = all.firstOrNull { it.id == selected } ?: return null
        return v.takeIf { isDownloaded(context, it) }
    }

    fun download(context: Context, v: Voice, onDone: (Boolean) -> Unit = {}) {
        if (jobs[v.id]?.isActive == true) return
        val app = context.applicationContext
        progress[v.id] = 0f
        jobs[v.id] = scope.launch {
            val ok = runCatching {
                val d = dir(app, v).apply { mkdirs() }
                fetch(v.repo + "tokens.txt", File(d, "tokens.txt")) {}
                fetch(v.repo + "${v.id}.onnx", modelFile(app, v)) { progress[v.id] = it }
                true
            }.getOrElse {
                Timber.w(it, "Piper download failed")
                dir(app, v).deleteRecursively()
                false
            }
            progress.remove(v.id)
            withContext(Dispatchers.Main) { onDone(ok) }
        }
    }

    fun cancel(v: Voice) { jobs[v.id]?.cancel(); progress.remove(v.id) }

    fun delete(context: Context, v: Voice) {
        cancel(v)
        if (selected == v.id) PiperEngine.unload()
        dir(context, v).deleteRecursively()
    }

    private suspend fun fetch(url: String, to: File, onProgress: (Float) -> Unit) {
        val part = File(to.path + ".part")
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Lede/1.0 (RSS reader)")
        }
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        if (!kotlin.coroutines.coroutineContext.isActive) error("cancelled")
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0) onProgress(done.toFloat() / total)
                    }
                }
            }
            if (!part.renameTo(to)) error("rename failed")
        } finally {
            conn.disconnect()
            part.delete()
        }
    }

    /** The English pronunciation data, copied out of the app once (sherpa-onnx reads it from files). */
    fun espeakDir(context: Context): File {
        val out = File(context.filesDir, "piper/espeak-ng-data")
        val stamp = File(out, ".lede-1")
        if (stamp.exists()) return out
        out.deleteRecursively()
        fun copy(asset: String, to: File) {
            val children = context.assets.list(asset).orEmpty()
            if (children.isEmpty()) {
                to.parentFile?.mkdirs()
                context.assets.open(asset).use { i -> to.outputStream().use { o -> i.copyTo(o) } }
            } else {
                to.mkdirs()
                children.forEach { copy("$asset/$it", File(to, it)) }
            }
        }
        copy("piper/espeak-ng-data", out)
        stamp.createNewFile()
        return out
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("lede_piper", Context.MODE_PRIVATE)
}

private class Clip(val piece: Int, val offset: Int, val samples: FloatArray, val lastOfPiece: Boolean)

/**
 * Lede: speaks text with the picked Piper voice. Text is spoken sentence by sentence: the next
 * sentence is made while the current one plays, and [onSentence] reports where each starts.
 */
object PiperEngine {
    private var tts: com.k2fsa.sherpa.onnx.OfflineTts? = null
    private var loadedId: String? = null
    private var job: Job? = null
    private var track: AudioTrack? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    /**
     * Guards the native engine: it can't make two sentences at once, and must not be released
     * while it is making one (both crash the app). A new reading waits for the old one to end.
     */
    private val native = Any()

    @Synchronized
    private fun load(context: Context, v: PiperVoices.Voice): com.k2fsa.sherpa.onnx.OfflineTts {
        synchronized(native) { tts?.takeIf { loadedId == v.id }?.let { return it } }
        unload()
        val config = com.k2fsa.sherpa.onnx.OfflineTtsConfig(
            model = com.k2fsa.sherpa.onnx.OfflineTtsModelConfig(
                vits = com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig(
                    model = PiperVoices.modelFile(context, v).absolutePath,
                    tokens = PiperVoices.tokensFile(context, v).absolutePath,
                    dataDir = PiperVoices.espeakDir(context).absolutePath,
                ),
                numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
                debug = false,
                provider = "cpu",
            ),
        )
        return synchronized(native) { com.k2fsa.sherpa.onnx.OfflineTts(null, config).also { tts = it; loadedId = v.id } }
    }

    @Synchronized
    fun unload() {
        stop()
        synchronized(native) {
            runCatching { tts?.release() }
            tts = null
            loadedId = null
        }
    }

    /** Sentences of [text] with where each starts in it. */
    private fun sentences(text: String): List<Pair<Int, String>> {
        val out = mutableListOf<Pair<Int, String>>()
        val re = Regex("[^.!?…\n]+[.!?…]*[\"'”’)]*\\s*|\n+")
        for (m in re.findAll(text)) {
            val s = m.value
            if (s.isBlank()) continue
            // Very long sentences are cut at commas or spaces so the first sound comes quickly.
            var start = m.range.first
            var rest = s
            while (rest.length > 300) {
                val cut = listOf(", ", "; ", " ").map { rest.lastIndexOf(it, 280) }.firstOrNull { it > 120 }?.plus(1) ?: 280
                out += start to rest.substring(0, cut)
                start += cut
                rest = rest.substring(cut)
            }
            out += start to rest
        }
        return out
    }

    /**
     * Speaks [pieces] (each with its index). [onSentence] (piece index, offset in it) as each
     * sentence starts, [onPieceDone] after a piece, [onError] if the voice can't be used.
     */
    fun speak(
        context: Context,
        voice: PiperVoices.Voice,
        pieces: List<Pair<Int, String>>,
        speed: Float,
        onSentence: (Int, Int) -> Unit,
        onPieceDone: (Int) -> Unit,
        onError: () -> Unit,
    ) {
        val previous = job
        stop()
        val app = context.applicationContext
        job = scope.launch {
            previous?.join() // its sentence and its sound are finished before this one starts
            val engine = runCatching { load(app, voice) }.getOrElse {
                Timber.e(it, "Piper voice failed to load")
                onError(); return@launch
            }
            val rate = engine.sampleRate()
            val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
            val t = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
                )
                .setAudioFormat(
                    AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, rate * 4 / 2))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            track = t
            t.play()
            // Made one sentence ahead of what is playing.
            val clips = Channel<Clip>(capacity = 1)
            val maker = launch {
                for ((piece, text) in pieces) {
                    val ss = sentences(text)
                    ss.forEachIndexed { i, (off, s) ->
                        if (!isActive) return@launch
                        val audio = synchronized(native) {
                            // Released (another voice picked) while waiting: stop here.
                            if (tts !== engine || !isActive) null
                            else runCatching { engine.generate(s.trim(), voice.speaker, speed) }.getOrNull()
                        }
                        if (audio == null && (tts !== engine || !isActive)) return@launch
                        clips.send(Clip(piece, off, audio?.samples ?: FloatArray(0), i == ss.lastIndex))
                    }
                    if (ss.isEmpty()) clips.send(Clip(piece, 0, FloatArray(0), true))
                }
                clips.close()
            }
            try {
                for (c in clips) {
                    if (!isActive) break
                    onSentence(c.piece, c.offset)
                    var written = 0
                    while (written < c.samples.size && isActive) {
                        val n = t.write(c.samples, written, c.samples.size - written, AudioTrack.WRITE_BLOCKING)
                        if (n <= 0) break
                        written += n
                    }
                    if (c.lastOfPiece) onPieceDone(c.piece)
                }
                // Let the last of it play out.
                if (isActive) kotlinx.coroutines.delay(700)
            } finally {
                maker.cancel()
                runCatching { t.pause(); t.flush(); t.release() }
                if (track === t) track = null
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        track?.let { runCatching { it.pause(); it.flush() } }
    }
}
