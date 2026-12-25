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
import me.ash.reader.brief.backup.ledePrefs
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKittenModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import java.io.RandomAccessFile
import me.ash.reader.brief.net.LedeHttp

/**
 * Lede: the voices that run on the phone (roadmap items 15 and 16–19), all made by sherpa-onnx:
 *  - Lede voices: Piper, one download per voice (about 60 MB), English.
 *  - Quick narrators: Kitten nano, eight American voices in one 24 MB download, fast on any phone.
 *  - Studio voices: Kokoro, the most natural, 41 voices in English, Hindi, Spanish, French, Italian
 *    and Portuguese. One shared part (about 120 MB), then each voice on its own (about 0.5 MB; owner,
 *    5 Dec), or all of them at once (about 155 MB).
 * Each voice has a person's name, its accent and voice, a line about how it sounds, and a short
 * sample in the app (assets/voices/samples) to hear before downloading anything.
 */
object PiperVoices {

    enum class Engine { Piper, Kitten, Kokoro }

    /** A download that holds one or more voices. Sizes in bytes, to show one progress for all files. */
    class Pack(
        val id: String,
        val engine: Engine,
        val title: String,
        val desc: String,
        val sizeMb: Int,
        val repo: String,
        val files: List<Pair<String, Long>>,
        /** The file whose size says the pack is all there. */
        val main: String,
        val license: String,
    )

    data class Voice(
        val id: String,
        val name: String,
        val accent: String,
        val desc: String,
        /** The dataset's licence, shown under the voice. */
        val license: String,
        /** Approximate download size in MB (its whole pack). */
        val sizeMb: Int,
        /** Multi-speaker voices: the speaker to use. */
        val speaker: Int = 0,
        val gender: String = "",
        val engine: Engine = Engine.Piper,
        /** The language it speaks (two letters). */
        val lang: String = "en",
        /** Kokoro: the pronunciation list for English ("us" or "gb"), or the language for the others. */
        val variant: String = "",
    ) {
        val repo get() = "https://huggingface.co/csukuangfj/vits-piper-$id/resolve/main/"
        /** The pack it comes in. */
        val packId: String get() = when (engine) { Engine.Piper -> "piper:$id"; Engine.Kitten -> KITTEN; Engine.Kokoro -> KOKORO }
        /** A short line: accent, voice and how it sounds. */
        val line: String get() = listOf(accent, gender, desc.replaceFirstChar { it.lowercase() }).filter { it.isNotBlank() }.joinToString(" · ")
    }

    const val KITTEN = "kitten-nano-en-v0_2-fp16"
    const val KOKORO = "kokoro-int8-multi-lang-v1_0"

    private val kokoroEspeak = listOf(
        "intonations" to 2_040L, "phondata" to 550_424L, "phonindex" to 39_074L, "phontab" to 55_796L,
        "en_dict" to 166_944L, "es_dict" to 49_252L, "fr_dict" to 63_727L, "hi_dict" to 92_143L, "it_dict" to 152_889L, "pt_dict" to 60_000L,
        "lang/gmw/en" to 1_000L, "lang/gmw/en-US" to 1_000L, "lang/gmw/en-GB-x-rp" to 1_000L, "lang/inc/hi" to 1_000L,
        "lang/roa/es" to 1_000L, "lang/roa/fr" to 1_000L, "lang/roa/it" to 1_000L, "lang/roa/pt" to 1_000L, "lang/roa/pt-BR" to 1_000L,
    ).map { (f, n) -> "espeak-ng-data/$f" to n }

    val packs = listOf(
        Pack(
            KITTEN, Engine.Kitten, "Light voices",
            "Eight American English narrators in one small, fast download that keeps up on older phones.",
            24, "https://huggingface.co/csukuangfj/$KITTEN/resolve/main/",
            listOf("tokens.txt" to 1_064L, "voices.bin" to 8_192L, "model.fp16.onnx" to 23_804_897L),
            "model.fp16.onnx", "Kitten TTS, Apache-2.0",
        ),
        Pack(
            KOKORO, Engine.Kokoro, "Natural voices",
            "The most natural voices: 41 narrators in English, Hindi, Spanish, French, Italian and Portuguese. A big download; best on newer phones.",
            155, "https://huggingface.co/csukuangfj/$KOKORO/resolve/main/",
            listOf(
                "tokens.txt" to 687L, "voices.bin" to 28_200_960L, "lexicon-us-en.txt" to 5_956_885L, "lexicon-gb-en.txt" to 6_366_635L,
            ) + kokoroEspeak + listOf("model.int8.onnx" to 114_202_993L),
            "model.int8.onnx", "Kokoro-82M, Apache-2.0",
        ),
    )

    private fun piper(id: String, name: String, accent: String, gender: String, desc: String, license: String, mb: Int, speaker: Int = 0) =
        Voice(id, name, accent, desc, license, mb, speaker, gender)

    private fun kitten(sid: Int, name: String, gender: String, desc: String) =
        Voice("kitten-$sid", name, "American", desc, "Kitten TTS, Apache-2.0", 24, sid, gender, Engine.Kitten)

    private fun kokoro(sid: Int, name: String, accent: String, gender: String, desc: String, lang: String, variant: String) =
        Voice("kokoro-$sid", name, accent, desc, "Kokoro-82M, Apache-2.0", 1, sid, gender, Engine.Kokoro, lang, variant)

    val piperVoices = listOf(
        piper("en_US-amy-medium", "Amy", "American", "Female", "Warm and clear", "Mimic 3 voices (see source)", 63),
        piper("en_US-lessac-medium", "Lessac", "American", "Female", "A trained narrator, very even", "Blizzard 2013 Lessac licence", 63),
        piper("en_US-ryan-medium", "Ryan", "American", "Male", "Calm and low", "CC BY-NC-SA 4.0", 63),
        piper("en_US-joe-medium", "Joe", "American", "Male", "Friendly and relaxed", "CC0", 63),
        piper("en_US-kristin-medium", "Kristin", "American", "Female", "From audiobooks, soft and steady", "Public domain (LibriVox)", 64),
        piper("en_GB-alan-medium", "Alan", "British", "Male", "Deep and unhurried", "Mimic 3 voices (see source)", 63),
        piper("en_GB-jenny_dioco-medium", "Jenny", "British", "Female", "Bright and quick", "Jenny (Dioco) dataset licence", 63),
        piper("en_GB-northern_english_male-medium", "Harry", "Northern English", "Male", "Plain-spoken and warm", "CC BY-SA 4.0", 63),
        piper("en_US-libritts_r-medium", "Libby", "American", "", "An audiobook reader, natural and steady", "CC BY 4.0", 79, speaker = 0),
    )

    val kittenVoices = listOf(
        kitten(1, "Ivy", "Female", "Light and lively"),
        kitten(0, "Theo", "Male", "Easy and even"),
        kitten(3, "Rose", "Female", "Soft and clear"),
        kitten(2, "Miles", "Male", "Bright and quick"),
        kitten(5, "Nora", "Female", "Calm and steady"),
        kitten(4, "Felix", "Male", "Deep and slow"),
        kitten(7, "June", "Female", "Warm and friendly"),
        kitten(6, "Leo", "Male", "Crisp and upbeat"),
    )

    val kokoroVoices = listOf(
        kokoro(3, "Heart", "American", "Female", "Warm and expressive; the best of them", "en", "us"),
        kokoro(2, "Bella", "American", "Female", "Rich and lively", "en", "us"),
        kokoro(6, "Nicole", "American", "Female", "Soft, close and calm", "en", "us"),
        kokoro(1, "Aoede", "American", "Female", "Bright and clear", "en", "us"),
        kokoro(5, "Kore", "American", "Female", "Steady and confident", "en", "us"),
        kokoro(9, "Sarah", "American", "Female", "Friendly and natural", "en", "us"),
        kokoro(7, "Nova", "American", "Female", "Crisp and modern", "en", "us"),
        kokoro(10, "Sky", "American", "Female", "Light and airy", "en", "us"),
        kokoro(0, "Alloy", "American", "Female", "Even and neutral", "en", "us"),
        kokoro(4, "Jessica", "American", "Female", "Upbeat", "en", "us"),
        kokoro(8, "River", "American", "Female", "Relaxed", "en", "us"),
        kokoro(16, "Michael", "American", "Male", "Warm and assured", "en", "us"),
        kokoro(14, "Fenrir", "American", "Male", "Deep and strong", "en", "us"),
        kokoro(18, "Puck", "American", "Male", "Playful and quick", "en", "us"),
        kokoro(11, "Adam", "American", "Male", "Low and calm", "en", "us"),
        kokoro(12, "Echo", "American", "Male", "Clear and even", "en", "us"),
        kokoro(13, "Eric", "American", "Male", "Straightforward", "en", "us"),
        kokoro(15, "Liam", "American", "Male", "Young and friendly", "en", "us"),
        kokoro(17, "Onyx", "American", "Male", "Deep and smooth", "en", "us"),
        kokoro(19, "Nick", "American", "Male", "Jolly and round", "en", "us"),
        kokoro(21, "Emma", "British", "Female", "Warm and polished", "en", "gb"),
        kokoro(22, "Isabella", "British", "Female", "Clear and bright", "en", "gb"),
        kokoro(20, "Alice", "British", "Female", "Gentle and precise", "en", "gb"),
        kokoro(23, "Lily", "British", "Female", "Soft and young", "en", "gb"),
        kokoro(26, "George", "British", "Male", "A classic newsreader", "en", "gb"),
        kokoro(25, "Fable", "British", "Male", "A storyteller", "en", "gb"),
        kokoro(27, "Lewis", "British", "Male", "Deep and measured", "en", "gb"),
        kokoro(24, "Daniel", "British", "Male", "Calm and even", "en", "gb"),
        kokoro(31, "Ananya", "Hindi", "Female", "Clear and warm", "hi", "hi"),
        kokoro(32, "Meera", "Hindi", "Female", "Soft and steady", "hi", "hi"),
        kokoro(33, "Kabir", "Hindi", "Male", "Deep and calm", "hi", "hi"),
        kokoro(34, "Arjun", "Hindi", "Male", "Bright and even", "hi", "hi"),
        kokoro(28, "Dora", "Spanish", "Female", "Warm and clear", "es", "es"),
        kokoro(29, "Alex", "Spanish", "Male", "Easy and even", "es", "es"),
        kokoro(53, "Santa", "Spanish", "Male", "Jolly and round", "es", "es"),
        kokoro(30, "Siwis", "French", "Female", "Bright and natural", "fr", "fr"),
        kokoro(35, "Sara", "Italian", "Female", "Warm and lively", "it", "it"),
        kokoro(36, "Nicola", "Italian", "Male", "Calm and clear", "it", "it"),
        kokoro(42, "Dora", "Brazilian Portuguese", "Female", "Warm and clear", "pt", "pt-br"),
        kokoro(43, "Alex", "Brazilian Portuguese", "Male", "Easy and even", "pt", "pt-br"),
        kokoro(44, "Santa", "Brazilian Portuguese", "Male", "Jolly and round", "pt", "pt-br"),
    )

    val all = piperVoices + kittenVoices + kokoroVoices

    fun pack(id: String): Pack? = packs.firstOrNull { it.id == id }

    /** Download progress per pack id, 0..1 (absent = not downloading). */
    val progress = mutableStateMapOf<String, Float>()

    /** Progress of the download [v] comes in, or null. */
    fun progressOf(v: Voice): Float? = progress[v.id] ?: progress[v.packId]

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

    private fun dir(context: Context, v: Voice) = when (v.engine) {
        Engine.Piper -> File(context.filesDir, "piper/${v.id}")
        else -> packDir(context, v.packId)
    }
    fun packDir(context: Context, packId: String) = File(context.filesDir, "voices/$packId")
    fun modelFile(context: Context, v: Voice) = when (v.engine) {
        Engine.Piper -> File(dir(context, v), "${v.id}.onnx")
        else -> File(dir(context, v), pack(v.packId)!!.main)
    }
    fun tokensFile(context: Context, v: Voice) = File(dir(context, v), "tokens.txt")
    fun voicesFile(context: Context, v: Voice) = File(dir(context, v), "voices.bin")
    fun lexiconFile(context: Context, v: Voice) = File(dir(context, v), "lexicon-${v.variant}-en.txt")
    fun packEspeakDir(context: Context, v: Voice) = File(dir(context, v), "espeak-ng-data")

    fun isDownloaded(context: Context, v: Voice): Boolean = when (v.engine) {
        Engine.Piper -> modelFile(context, v).length() > 1_000_000 && tokensFile(context, v).exists()
        Engine.Kitten -> isPackDownloaded(context, v.packId)
        Engine.Kokoro -> isPackDownloaded(context, v.packId) ||
            (isStudioCoreReady(context) && v.speaker in studioVoices(context) && (v.lang != "en" || lexiconFile(context, v).length() > 0))
    }

    // Lede (owner, 5 Dec): Studio voices one at a time. The shared part is the model, its tokens and the
    // pronunciation data; each voice is its own 510 x 256 slice of voices.bin, fetched alone and written
    // into a full-size file (sparse on disk) so the engine reads it as before.
    private const val STUDIO_SLICE = 510L * 256 * 4
    private const val STUDIO_VOICES_SIZE = 28_200_960L

    /** The shared part of the Studio voices, without voices.bin and the word lists. */
    private fun studioCore(): List<Pair<String, Long>> =
        pack(KOKORO)!!.files.filter { it.first != "voices.bin" && !it.first.startsWith("lexicon-") }

    /** About how big the shared part is, in MB. */
    val studioCoreMb: Int get() = (studioCore().sumOf { it.second } / 1_000_000).toInt()

    fun isStudioCoreReady(context: Context) = File(packDir(context, KOKORO), ".core").exists()

    /** The speakers downloaded one by one. */
    fun studioVoices(context: Context): Set<Int> =
        runCatching { File(packDir(context, KOKORO), "voices.txt").readLines().mapNotNull { it.trim().toIntOrNull() }.toSet() }.getOrDefault(emptySet())

    private fun saveStudioVoices(context: Context, set: Set<Int>) {
        File(packDir(context, KOKORO), "voices.txt").writeText(set.sorted().joinToString("\n"))
    }

    /** How many MB getting [v] takes now: the shared part the first time, then about half a megabyte. */
    fun downloadMb(context: Context, v: Voice): String = when (v.engine) {
        Engine.Kokoro -> if (isStudioCoreReady(context)) "0.5 MB" else "${studioCoreMb + 1} MB"
        else -> "${v.sizeMb} MB"
    }

    /** Lede: what is downloaded, with its size on disk, for Settings → Read aloud → Downloaded voices. */
    class Downloaded(val title: String, val line: String, val bytes: Long, val remove: (Context) -> Unit)

    fun downloaded(context: Context): List<Downloaded> {
        init(context)
        val out = mutableListOf<Downloaded>()
        fun size(f: File): Long = if (!f.exists()) 0L else f.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
        val studio = packDir(context, KOKORO)
        if (studio.exists()) {
            val whole = isPackDownloaded(context, KOKORO)
            val mine = if (whole) kokoroVoices else kokoroVoices.filter { it.speaker in studioVoices(context) }
            // voices.bin is sparse when voices come one by one: count only the slices really there.
            val bytes = size(studio) - (if (!whole) File(studio, "voices.bin").length() - mine.size * STUDIO_SLICE else 0L).coerceAtLeast(0L)
            out += Downloaded("Natural voices", if (whole) "All ${kokoroVoices.size} voices" else mine.joinToString(", ") { it.name }.ifBlank { "Shared part only" }, bytes) { deletePack(it, KOKORO) }
        }
        val quick = packDir(context, KITTEN)
        if (quick.exists()) out += Downloaded("Light voices", "All ${kittenVoices.size} narrators", size(quick)) { deletePack(it, KITTEN) }
        piperVoices.filter { isDownloaded(context, it) }.forEach { v ->
            out += Downloaded(v.name, "Lede voice · ${v.accent}", size(dir(context, v))) { delete(it, v); if (selected == v.id) select(it, null) }
        }
        return out
    }

    /** One Studio voice: the shared part if missing, its word list if English, then its slice. */
    private fun downloadStudioVoice(context: Context, v: Voice, onDone: (Boolean) -> Unit) {
        if (jobs[KOKORO]?.isActive == true) return
        val app = context.applicationContext
        val p = pack(KOKORO) ?: return
        progress[v.id] = 0f
        jobs[KOKORO] = scope.launch {
            val ok = runCatching {
                val d = packDir(app, KOKORO).apply { mkdirs() }
                val needs = buildList {
                    if (!isStudioCoreReady(app)) addAll(studioCore())
                    if (v.lang == "en") p.files.firstOrNull { it.first == "lexicon-${v.variant}-en.txt" }?.let { add(it) }
                }
                val total = (needs.sumOf { it.second } + STUDIO_SLICE).toFloat()
                var before = 0L
                for ((name, size) in needs) {
                    val out = File(d, name)
                    if (out.exists() && out.length() > 0) { before += size; continue }
                    out.parentFile?.mkdirs()
                    val base = before
                    fetch(p.repo + name, out) { f -> progress[v.id] = ((base + size * f) / total).coerceIn(0f, 1f) }
                    before += size
                }
                File(d, ".core").createNewFile()
                val bin = File(d, "voices.bin")
                if (!isPackDownloaded(app, KOKORO)) {
                    val offset = v.speaker * STUDIO_SLICE
                    val bytes = fetchRange(p.repo + "voices.bin", offset, STUDIO_SLICE)
                    RandomAccessFile(bin, "rw").use { f ->
                        if (f.length() < STUDIO_VOICES_SIZE) f.setLength(STUDIO_VOICES_SIZE)
                        f.seek(offset); f.write(bytes)
                    }
                    saveStudioVoices(app, studioVoices(app) + v.speaker)
                }
                true
            }.getOrElse {
                Timber.w(it, "Studio voice download failed")
                false
            }
            progress.remove(v.id)
            withContext(Dispatchers.Main) { onDone(ok) }
        }
    }

    /** [length] bytes of [url] from [offset] (the server must honour Range). */
    private fun fetchRange(url: String, offset: Long, length: Long): ByteArray {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", LedeHttp.APP)
            setRequestProperty("Range", "bytes=$offset-${offset + length - 1}")
        }
        try {
            if (conn.responseCode != 206) error("No partial download (HTTP ${conn.responseCode})")
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.size.toLong() != length) error("Short voice slice")
            return bytes
        } finally {
            conn.disconnect()
        }
    }

    fun isPackDownloaded(context: Context, packId: String): Boolean =
        File(packDir(context, packId), ".complete").exists()

    /** The voice to read with right now: picked and downloaded. */
    fun active(context: Context): Voice? {
        init(context)
        val v = all.firstOrNull { it.id == selected } ?: return null
        return v.takeIf { isDownloaded(context, it) }
    }

    /** Downloads [v] (Piper) or the pack it is in (the narrators and studio voices). */
    fun download(context: Context, v: Voice, onDone: (Boolean) -> Unit = {}) {
        if (v.engine == Engine.Kokoro) return downloadStudioVoice(context, v, onDone)
        if (v.engine != Engine.Piper) return downloadPack(context, v.packId, onDone)
        if (jobs[v.packId]?.isActive == true) return
        val app = context.applicationContext
        progress[v.packId] = 0f
        jobs[v.packId] = scope.launch {
            val ok = runCatching {
                val d = dir(app, v).apply { mkdirs() }
                fetch(v.repo + "tokens.txt", File(d, "tokens.txt")) {}
                fetch(v.repo + "${v.id}.onnx", modelFile(app, v)) { progress[v.packId] = it }
                true
            }.getOrElse {
                Timber.w(it, "Piper download failed")
                dir(app, v).deleteRecursively()
                false
            }
            progress.remove(v.packId)
            withContext(Dispatchers.Main) { onDone(ok) }
        }
    }

    fun downloadPack(context: Context, packId: String, onDone: (Boolean) -> Unit = {}) {
        val p = pack(packId) ?: return
        if (jobs[packId]?.isActive == true) return
        val app = context.applicationContext
        progress[packId] = 0f
        jobs[packId] = scope.launch {
            val total = p.files.sumOf { it.second }.toFloat()
            var before = 0L
            val ok = runCatching {
                val d = packDir(app, packId).apply { mkdirs() }
                // Voices fetched one by one leave a voices.bin with gaps: get the whole one.
                if (packId == KOKORO && File(d, "voices.txt").exists()) { File(d, "voices.bin").delete(); File(d, "voices.txt").delete() }
                for ((name, size) in p.files) {
                    val out = File(d, name)
                    if (out.exists() && out.length() > 0) { before += size; continue } // carries on after a stop
                    out.parentFile?.mkdirs()
                    val base = before
                    fetch(p.repo + name, out) { f -> progress[packId] = ((base + size * f) / total).coerceIn(0f, 1f) }
                    before += size
                    progress[packId] = (before / total).coerceIn(0f, 1f)
                }
                File(d, ".complete").createNewFile()
                if (packId == KOKORO) File(d, ".core").createNewFile()
                true
            }.getOrElse {
                Timber.w(it, "Voice pack download failed")
                false
            }
            progress.remove(packId)
            withContext(Dispatchers.Main) { onDone(ok) }
        }
    }

    fun cancel(v: Voice) { jobs[v.packId]?.cancel(); progress.remove(v.packId); progress.remove(v.id) }
    fun cancelPack(packId: String) { jobs[packId]?.cancel(); progress.remove(packId) }

    fun delete(context: Context, v: Voice) {
        if (v.engine == Engine.Kokoro) {
            // One Studio voice: forget its slice; with none left, the shared part goes too.
            val left = (if (isPackDownloaded(context, KOKORO)) kokoroVoices.map { it.speaker }.toSet() else studioVoices(context)) - v.speaker
            if (left.isEmpty()) return deletePack(context, KOKORO)
            if (selected == v.id) { PiperEngine.unload(); select(context, null) }
            File(packDir(context, KOKORO), ".complete").delete()
            saveStudioVoices(context, left)
            return
        }
        cancel(v)
        if (selected == v.id) PiperEngine.unload()
        dir(context, v).deleteRecursively()
    }

    fun deletePack(context: Context, packId: String) {
        cancelPack(packId)
        if (all.any { it.id == selected && it.packId == packId }) { PiperEngine.unload(); select(context, null) }
        packDir(context, packId).deleteRecursively()
    }

    /** Lede: the voice's sample in the app (assets/voices/samples), or null. */
    fun sampleAsset(context: Context, v: Voice): String? {
        val have = samples ?: (runCatching { context.assets.list("voices/samples")?.toSet() }.getOrNull() ?: emptySet()).also { samples = it }
        return "voices/samples/${v.id}.ogg".takeIf { "${v.id}.ogg" in have }
    }
    private var samples: Set<String>? = null

    private suspend fun fetch(url: String, to: File, onProgress: (Float) -> Unit) {
        val part = File(to.path + ".part")
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", LedeHttp.APP)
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

    private fun prefs(context: Context) = context.applicationContext.ledePrefs("lede_piper")
}

private class Clip(val piece: Int, val offset: Int, val samples: FloatArray, val lastOfPiece: Boolean)

/**
 * Lede: speaks text with the picked Piper voice. Text is spoken sentence by sentence: the next
 * sentence is made while the current one plays, and [onSentence] reports where each starts.
 */
object PiperEngine {
    private var tts: OfflineTts? = null
    private var loadedId: String? = null
    private var job: Job? = null
    private var track: AudioTrack? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    /**
     * Guards the native engine: it can't make two sentences at once, and must not be released
     * while it is making one (both crash the app). A new reading waits for the old one to end.
     */
    private val native = Any()

    /** Opens the voice's files in the native engine (a test puts its own here: the engine needs a phone). */
    internal var open: (OfflineTtsConfig) -> OfflineTts = { OfflineTts(null, it) }

    /** Whether a reading is under way (or waiting for its voice to load). */
    internal val speaking: Boolean get() = job?.isActive == true

    @Synchronized
    private fun load(context: Context, v: PiperVoices.Voice): OfflineTts {
        // One loaded engine per model (and, for the studio voices, per language: each has its own
        // pronunciation rules); voices in the same model switch by speaker without reloading.
        val key = "${v.packId}|${v.variant}"
        synchronized(native) { tts?.takeIf { loadedId == key }?.let { return it } }
        // Only the old voice goes. This used to be unload(), which also stops the reading: the very one that asked for
        // this voice, so the first story after a start stayed silent while the player said "playing" (found 25 Dec).
        release()
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        val model = when (v.engine) {
            PiperVoices.Engine.Piper -> OfflineTtsModelConfig(
                vits = OfflineTtsVitsModelConfig(
                    model = PiperVoices.modelFile(context, v).absolutePath,
                    tokens = PiperVoices.tokensFile(context, v).absolutePath,
                    dataDir = PiperVoices.espeakDir(context).absolutePath,
                ),
                numThreads = threads, debug = false, provider = "cpu",
            )
            PiperVoices.Engine.Kitten -> OfflineTtsModelConfig(
                kitten = OfflineTtsKittenModelConfig(
                    model = PiperVoices.modelFile(context, v).absolutePath,
                    voices = PiperVoices.voicesFile(context, v).absolutePath,
                    tokens = PiperVoices.tokensFile(context, v).absolutePath,
                    dataDir = PiperVoices.espeakDir(context).absolutePath,
                ),
                numThreads = threads, debug = false, provider = "cpu",
            )
            PiperVoices.Engine.Kokoro -> OfflineTtsModelConfig(
                kokoro = OfflineTtsKokoroModelConfig(
                    model = PiperVoices.modelFile(context, v).absolutePath,
                    voices = PiperVoices.voicesFile(context, v).absolutePath,
                    tokens = PiperVoices.tokensFile(context, v).absolutePath,
                    dataDir = PiperVoices.packEspeakDir(context, v).absolutePath,
                    // English reads with its own word list (American or British); the others by espeak's rules.
                    lexicon = if (v.lang == "en") PiperVoices.lexiconFile(context, v).absolutePath else "",
                    lang = if (v.lang == "en") "" else v.variant,
                ),
                numThreads = threads, debug = false, provider = "cpu",
            )
        }
        val config = OfflineTtsConfig(model = model)
        return synchronized(native) { open(config).also { tts = it; loadedId = key } }
    }

    @Synchronized
    fun unload() {
        stop()
        release()
    }

    /** Lets go of the loaded voice, without touching the reading. */
    private fun release() {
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
     * sentence starts, [onPieceDone] after a piece, [onError] if the voice can't be used, [onCut] if it was stopped
     * before its end (another voice was picked, say).
     */
    fun speak(
        context: Context,
        voice: PiperVoices.Voice,
        pieces: List<Pair<Int, String>>,
        speed: Float,
        onSentence: (Int, Int) -> Unit,
        onPieceDone: (Int) -> Unit,
        onError: () -> Unit,
        onCut: () -> Unit = {},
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
                .setSessionId(VoiceEq.sessionId(app)) // Lede: the voice equalizer works on this sound
                .build()
            VoiceEq.attach(app)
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
                            else runCatching { engine.generate(Pronunciation.apply(app, s.trim()), voice.speaker, speed) }.getOrNull()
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
        }.also { it.invokeOnCompletion { why -> if (why is kotlinx.coroutines.CancellationException) onCut() } }
    }

    fun stop() {
        job?.cancel()
        job = null
        track?.let { runCatching { it.pause(); it.flush() } }
    }
}
