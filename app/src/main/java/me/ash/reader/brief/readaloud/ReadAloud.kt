package me.ash.reader.brief.readaloud

import me.ash.reader.brief.readaloud.ReadAloudService

import kotlinx.coroutines.delay
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.Html
import android.view.textclassifier.TextClassificationManager
import android.view.textclassifier.TextLanguage
import androidx.annotation.RequiresApi
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.ash.reader.infrastructure.di.ApplicationScope
import timber.log.Timber
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import me.ash.reader.brief.backup.ledePrefs
import android.os.Bundle
import android.speech.tts.Voice
import kotlinx.coroutines.Job
import me.ash.reader.brief.player.BriefPlayer

/**
 * Read aloud.
 *
 * What is read is a list of parts: an article's sentences, taken from the page as it is shown (so
 * the page can follow along exactly), or the paragraphs of plain text. Each part is spoken as its
 * own utterance (long ones split further), so the part being read is known on any speech engine:
 * from "started" reports when the engine sends them, and from "finished" reports otherwise.
 * Within a part, progress follows the words when the engine reports them, and is estimated from
 * the measured reading speed when it doesn't.
 *
 * The engine can't pause, so pausing stops it and remembers the place; playing again starts from
 * there (the start of its word). Seeking works the same way. [ReadAloudService] shows the system
 * media notification and controls while reading or paused.
 */
@Singleton
class TextToSpeechManager @Inject constructor(
    @param:ApplicationContext
    private val context: Context,
    @param:ApplicationScope
    private val coroutineScope: CoroutineScope
) {

    private val _stateFlow = MutableStateFlow<State>(State.Idle)
    val stateFlow = _stateFlow.asStateFlow()

    var state
        get() = stateFlow.value
        private set(value) {
            _stateFlow.value = value
        }

    // Brief You: the engine connects the first time it is needed, not when the app starts.
    // Lede: held in a variable (not lazy) so a different speech engine can be picked in settings.
    private var ttsHolder: TextToSpeech? = null
    private val tts: TextToSpeech get() = ttsHolder ?: initTts().also { ttsHolder = it }
    private val ttsOrNull: TextToSpeech? get() = ttsHolder

    /** The engine has answered that it is ready; a reading asked for before that waits here. */
    @Volatile private var ttsReady = false
    private var whenReady: (() -> Unit)? = null

    /** The reading that is running; callbacks from an older one are ignored. */
    @Volatile private var currentRun: Any? = null
    private var runCounter = 0

    /** The title of what is being read (shown in the media notification). */
    @Volatile var title: String? = null
        private set

    /** What is being read (the article's id), so its page can follow along. */
    @Volatile var sourceKey: String? = null
        private set

    /**
     * The colour of what is being read (the article page's accent, from its picture when it has
     * one), which fills the media notification. Null: the app's accent colour.
     */
    @Volatile var color: Int? = null

    private val prefs = context.ledePrefs("read_aloud")

    /** Reading speed, 0.8× to 2× in steps of 0.2; the last one used is kept. */
    private val _speed = MutableStateFlow(snap(prefs.getFloat(KEY_SPEED, 1f)))
    val speed = _speed.asStateFlow()

    /** What is being read: the pieces sent to the engine, and where each starts. */
    private var pieces: List<String> = emptyList()
    private var starts: IntArray = IntArray(0)
    private var totalChars = 0

    /** How long a character takes to say, measured while reading (for the time shown). */
    @Volatile private var msPerChar = DEFAULT_MS_PER_CHAR
    private var segmentStartChars = 0
    private var segmentStartTime = 0L

    private fun initTts(): TextToSpeech {
        val engine = prefs.getString(KEY_ENGINE, null)?.takeIf { it.isNotBlank() }
        return TextToSpeech(context, TextToSpeech.OnInitListener {
            when (it) {
                TextToSpeech.SUCCESS -> {
                    tts.setSpeechRate(_speed.value)
                    tts.setPitch(pitch.value)
                    ttsReady = true
                    whenReady?.let {
                        whenReady = null
                        it()
                    }
                }
                else -> {
                    whenReady = null
                    state = State.Error
                    Timber.e("TextToSpeech initialization failed $it")
                }
            }
        }, engine)
    }

    // ---- Lede: read-aloud settings (engine, language, voice, pitch, sleep timer) ----

    private val _pitch = MutableStateFlow(prefs.getFloat(KEY_PITCH, 1f))
    val pitch = _pitch.asStateFlow()
    /** The chosen engine's package, or null for the phone's default. */
    val engine: String? get() = prefs.getString(KEY_ENGINE, null)?.takeIf { it.isNotBlank() }
    /** The chosen language (a tag like "en-GB"), or null to work it out from each article. */
    val language: String? get() = prefs.getString(KEY_LANGUAGE, null)?.takeIf { it.isNotBlank() }
    /** The chosen voice's name, or null for the language's default voice. */
    val voiceName: String? get() = prefs.getString(KEY_VOICE, null)?.takeIf { it.isNotBlank() }
    /** Lede: a second language: articles found to be in it are read with [secondVoiceName]. */
    val secondLanguage: String? get() = prefs.getString(KEY_SECOND_LANGUAGE, null)?.takeIf { it.isNotBlank() }
    val secondVoiceName: String? get() = prefs.getString(KEY_SECOND_VOICE, null)?.takeIf { it.isNotBlank() }
    private val _sleepAt = MutableStateFlow<Long?>(null)
    /** When reading stops by itself (a sleep timer), or null. */
    val sleepAt = _sleepAt.asStateFlow()
    private var sleepJob: Job? = null

    /** Connects the engine if needed, then runs [block] (on the engine's thread or now). */
    fun whenConnected(block: () -> Unit) {
        if (ttsReady) { block(); return }
        val before = whenReady
        whenReady = { before?.invoke(); block() }
        tts
    }

    /** The speech engines on the phone: package to name. */
    fun engines(): List<Pair<String, String>> = runCatching { tts.engines.map { it.name to it.label } }.getOrDefault(emptyList())

    /** The languages the engine can speak, by name. */
    fun languages(): List<Locale> = runCatching { tts.availableLanguages?.sortedBy { it.displayName }.orEmpty() }.getOrDefault(emptyList())

    /** The voices for [tag] (or every voice), offline ones first. */
    fun voices(tag: String?): List<Voice> = runCatching {
        val all = tts.voices.orEmpty()
        val want = tag?.let { Locale.forLanguageTag(it) }
        all.filter { want == null || it.locale.language == want.language && (want.country.isBlank() || it.locale.country == want.country) }
            .sortedWith(compareBy({ it.isNetworkConnectionRequired }, { it.name }))
    }.getOrDefault(emptyList())

    fun setEngine(pkg: String?) {
        stop()
        prefs.edit().putString(KEY_ENGINE, pkg ?: "").putString(KEY_VOICE, "").apply()
        ttsHolder?.shutdown()
        ttsHolder = null
        ttsReady = false
    }

    fun setLanguage(tag: String?) { prefs.edit().putString(KEY_LANGUAGE, tag ?: "").putString(KEY_VOICE, "").apply() }

    fun setVoice(name: String?) { prefs.edit().putString(KEY_VOICE, name ?: "").apply() }

    fun setSecondLanguage(tag: String?) { prefs.edit().putString(KEY_SECOND_LANGUAGE, tag ?: "").putString(KEY_SECOND_VOICE, "").apply() }

    fun setSecondVoice(name: String?) { prefs.edit().putString(KEY_SECOND_VOICE, name ?: "").apply() }

    fun setPitch(value: Float) {
        val v = value.coerceIn(0.5f, 2f)
        _pitch.value = v
        prefs.edit().putFloat(KEY_PITCH, v).apply()
        ttsOrNull?.setPitch(v)
    }

    /** Stops reading after [minutes] (0 turns the timer off). */
    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) { _sleepAt.value = null; return }
        val at = System.currentTimeMillis() + minutes * 60_000L
        _sleepAt.value = at
        sleepJob = coroutineScope.launch {
            kotlinx.coroutines.delay(minutes * 60_000L)
            if (state is State.Reading || state is State.Paused) stop()
            _sleepAt.value = null
        }
    }

    /** Applies the chosen language and voice (or the language found in [sample]). */
    private fun applyLanguage(sample: String, auto: Boolean = false) {
        var fixed = if (auto) null else language
        var name = if (auto) null else voiceName
        // Lede: an article in the second language is read in it, with its own voice.
        val second = secondLanguage
        val found = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sample.isNotBlank() && (second != null || fixed == null)) context.detectLocaleFromText(sample).firstOrNull()?.locale else null
        if (second != null && found != null && found.language == Locale.forLanguageTag(second).language) {
            fixed = second
            name = secondVoiceName
        }
        if (fixed != null) tts.language = Locale.forLanguageTag(fixed)
        else if (found != null) tts.language = found
        if (name == null) return
        tts.voices?.firstOrNull { it.name == name }?.let { v ->
            if (fixed != null || v.locale.language == tts.voice?.locale?.language) tts.voice = v
        }
    }

    sealed interface State {
        object Idle : State
        object Preparing : State

        /** Reading: [spoken] of [total] characters said so far. */
        class Reading(val spoken: Int, val total: Int) : State {
            val progress: Float
                get() = if (total > 0) (spoken.toFloat() / total).coerceIn(0f, 1f) else 0f
        }

        /** Paused at character [spoken] of [total]. */
        class Paused(val spoken: Int, val total: Int) : State {
            val progress: Float
                get() = if (total > 0) (spoken.toFloat() / total).coerceIn(0f, 1f) else 0f
        }

        object Error : State
    }

    /** About how long the whole text takes to read, and how far in it is (milliseconds). */
    val durationMs: Long
        get() = (totalChars * msPerChar).toLong()

    val positionMs: Long
        get() =
            when (val s = state) {
                is State.Reading -> (s.spoken * msPerChar).toLong()
                is State.Paused -> (s.spoken * msPerChar).toLong()
                else -> 0L
            }

    /** Reads an article aloud from its HTML. [key] names it (the article's id). */
    fun readHtml(
        htmlContent: String,
        title: String? = null,
        key: String? = null,
        color: Int? = null,
    ) {
        this.color = color
        coroutineScope.launch {
            val plainText = Html.fromHtml(htmlContent, Html.FROM_HTML_MODE_LEGACY).toString()
            read(plainText.split("\n"), title, key)
        }
    }

    /** Reads plain text aloud; each line is a part. */
    fun readPlainText(text: String, title: String? = null, color: Int? = null, key: String? = null) {
        this.color = color
        coroutineScope.launch { read(text.split("\n"), title, key) }
    }

    /** Sets the reading speed; while reading it carries on from the same word at the new speed. */
    fun setSpeed(value: Float) {
        val old = _speed.value
        val new = snap(value)
        if (new == old) return
        _speed.value = new
        prefs.edit().putFloat(KEY_SPEED, new).apply()
        ttsOrNull?.setSpeechRate(new)
        msPerChar = msPerChar * old / new
        (state as? State.Reading)?.let { speakFrom(it.spoken) }
    }

    /** The next speed (back to 0.8× after 2×). */
    fun cycleSpeed() {
        val next = SPEEDS.firstOrNull { it > _speed.value + 0.01f } ?: SPEEDS.first()
        setSpeed(next)
    }

    /** Lede: this reading uses the phone's engine (no Lede voice, or the article isn't English). */
    private var phoneForThis = false

    private fun read(parts: List<String>, title: String?, key: String?) {
        stop()
        BriefPlayer.pauseForReadAloud() // one thing plays at a time
        if (state != State.Idle) return
        var piper = PiperVoices.active(context) // Lede: a downloaded Piper voice reads instead of the phone's engine
        // Lede: a Lede voice speaks one language (most English), so an article in another language is
        // read by the phone's engine (with the language settings, including the second language).
        if (piper != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val lang = languageSample(parts).takeIf { it.isNotBlank() }
                ?.let { context.detectLocaleFromText(it).firstOrNull()?.locale?.language }
            if (lang != null && lang != piper.lang) piper = null // Lede: each voice reads its own language
        }
        phoneForThis = piper == null
        if (piper == null && !ttsReady) {
            // The engine connects the first time it is needed: the reading starts once it has.
            whenReady = { read(parts, title, key) }
            tts // connects the engine
            return
        }

        state = State.Preparing
        this.title = title
        this.sourceKey = key
        if (piper == null) {
            tts.setSpeechRate(_speed.value)
            val sample = languageSample(parts)
            // Lede: your language and voice, or the article's language (always worked out when a
            // Lede voice reads English and this article isn't English).
            applyLanguage(sample, auto = PiperVoices.active(context) != null)
        }

        // Each part, with very long ones cut into pieces the speech engine accepts. Empty parts
        // aren't spoken.
        val maxLength = if (piper != null) 3000 else TextToSpeech.getMaxSpeechInputLength().coerceAtLeast(500) - 100
        val pieceList = ArrayList<String>()
        for (part in parts) {
            if (part.isBlank()) continue
            pieceList += splitForSpeech(part.trim(), maxLength)
        }
        if (pieceList.isEmpty()) {
            state = State.Idle
            return
        }
        pieces = pieceList
        starts = IntArray(pieces.size)
        var at = 0
        pieces.forEachIndexed { index, piece ->
            starts[index] = at
            at += piece.length + 1
        }
        totalChars = at
        msPerChar = DEFAULT_MS_PER_CHAR / _speed.value
        speakFrom(0)
    }

    /** Pauses (stops the engine and remembers the place). */
    fun pause() {
        val s = state as? State.Reading ?: return
        currentRun = null
        ttsOrNull?.stop()
        PiperEngine.stop() // Lede
        state = State.Paused(s.spoken, s.total)
    }

    /** Plays again from where it was paused. */
    fun resume() {
        val s = state as? State.Paused ?: return
        BriefPlayer.pauseForReadAloud() // one thing plays at a time
        speakFrom(s.spoken)
    }

    /** Jumps to [positionMs] (from the media controls' progress bar). */
    fun seekTo(positionMs: Long) {
        if (totalChars == 0 || (state !is State.Reading && state !is State.Paused)) return
        val chars = (positionMs / msPerChar).toInt().coerceIn(0, totalChars - 1)
        if (state is State.Paused) {
            state = State.Paused(chars, totalChars)
        } else {
            speakFrom(chars)
        }
    }

    private fun pieceAt(offset: Int): Int = (starts.indexOfLast { it <= offset }).coerceAtLeast(0)

    /** Starts speaking at character [offset] (from the start of its word). */
    private fun speakFrom(offset: Int) {
        if (pieces.isEmpty()) return
        currentRun = null // the reading before this one reports nothing more
        ttsOrNull?.stop()
        PiperEngine.stop() // Lede
        val piper = if (phoneForThis) null else PiperVoices.active(context) // Lede
        val run = Any().also { currentRun = it }
        val runId = ++runCounter
        val first = pieceAt(offset)
        val firstPiece = pieces[first]
        val local =
            (offset - starts[first]).coerceIn(0, firstPiece.length).let { pos ->
                if (pos == 0) 0 else firstPiece.lastIndexOf(' ', pos).let { if (it < 0) 0 else it + 1 }
            }
        val total = totalChars
        val lastIndex = pieces.lastIndex

        segmentStartChars = starts[first] + local
        segmentStartTime = SystemClock.elapsedRealtime()

        // Which piece is being spoken, where it started (in the whole text) and when, and where
        // it ends. Updated from the engine's reports (see the listener).
        var current = first
        var known = segmentStartChars
        var knownAt = SystemClock.elapsedRealtime()
        // Whether the engine reports each word; if not, the place in a piece is estimated.
        var wordReports = false

        fun base(index: Int) = if (index == first) starts[index] + local else starts[index]
        fun pieceEnd(index: Int) = (starts.getOrNull(index + 1) ?: total) - 1

        fun startPiece(index: Int) {
            current = index
            known = base(index)
            knownAt = SystemClock.elapsedRealtime()
            update(known, total)
        }

        startPiece(first)

        if (piper != null) {
            // Lede: the Piper voice reports each sentence as it starts.
            wordReports = true
            PiperEngine.speak(
                context = context,
                voice = piper,
                pieces = (first..lastIndex).map { i -> i to (if (i == first) firstPiece.substring(local) else pieces[i]) },
                speed = _speed.value,
                onSentence = { index, offset ->
                    if (currentRun === run) {
                        if (index > current) startPiece(index)
                        if (index == current) update(base(index) + offset, total)
                    }
                },
                onPieceDone = { index ->
                    if (currentRun === run) {
                        if (index >= lastIndex) {
                            currentRun = null
                            state = State.Idle
                        } else if (index >= current) {
                            startPiece(index + 1)
                        }
                    }
                },
                onError = {
                    if (currentRun === run) {
                        currentRun = null
                        state = State.Error
                    }
                },
                // Another voice was picked, or this one deleted, in the middle: paused at its place, not "playing" in silence.
                onCut = {
                    if (currentRun === run) {
                        currentRun = null
                        state = (state as? State.Reading)?.let { State.Paused(it.spoken, it.total) } ?: State.Idle
                    }
                },
            )
        } else {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (currentRun !== run) return
                val index = utteranceId?.substringAfter(':')?.toIntOrNull() ?: return
                if (index >= current) startPiece(index)
            }

            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                if (currentRun !== run) return
                val index = utteranceId?.substringAfter(':')?.toIntOrNull() ?: return
                wordReports = true
                if (index > current) startPiece(index)
                if (index == current) update(base(index) + start, total)
            }

            override fun onDone(utteranceId: String?) {
                if (currentRun !== run) return
                val index = utteranceId?.substringAfter(':')?.toIntOrNull() ?: return
                if (index >= lastIndex) {
                    currentRun = null
                    state = State.Idle
                } else if (index >= current) {
                    // Engines that don't report starts: the next piece starts now.
                    startPiece(index + 1)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (currentRun !== run) return
                currentRun = null
                state = State.Error
            }
        })

        for (index in first..lastIndex) {
            val text = if (index == first) firstPiece.substring(local) else pieces[index]
            // Lede: pronunciation rules, and the voice equalizer's audio session.
            val params = Bundle().apply {
                val session = VoiceEq.sessionId(context)
                if (session != 0) putInt(TextToSpeech.Engine.KEY_PARAM_SESSION_ID, session)
            }
            VoiceEq.attach(context)
            tts.speak(Pronunciation.apply(context, text), TextToSpeech.QUEUE_ADD, params, "$runId:$index")
        }
        } // Lede: phone engine
        // Without word reports, the place moves on through the piece at the measured reading
        // speed (never past its end), so the progress keeps moving.
        coroutineScope.launch {
            while (currentRun === run) {
                delay(ESTIMATE_EVERY_MS)
                if (currentRun !== run || wordReports) continue
                val s = state as? State.Reading ?: continue
                val estimate =
                    (known + ((SystemClock.elapsedRealtime() - knownAt) / msPerChar).toInt())
                        .coerceAtMost(pieceEnd(current))
                if (estimate > s.spoken) state = State.Reading(estimate, total)
            }
        }
        // The media notification and controls, which also keep reading going outside the article.
        ReadAloudService.start(context)
    }

    private fun update(spoken: Int, total: Int) {
        // Learn the reading speed as it goes, from real reports only.
        val said = spoken - segmentStartChars
        if (said > 120) {
            val measured = (SystemClock.elapsedRealtime() - segmentStartTime).toFloat() / said
            if (measured in 20f..400f) msPerChar = measured
        }
        state = State.Reading(spoken, total)
    }

    /** Cuts [text] into pieces of at most [max] characters, at sentence ends or spaces. */
    private fun splitForSpeech(text: String, max: Int): List<String> {
        if (text.length <= max) return listOf(text)
        val result = mutableListOf<String>()
        var rest = text
        while (rest.length > max) {
            val window = rest.substring(0, max)
            val cut =
                listOf(". ", "! ", "? ", "; ", ", ", " ")
                    .map { window.lastIndexOf(it) }
                    .firstOrNull { it > max / 2 }
                    ?.plus(1) ?: max
            result += rest.substring(0, cut)
            rest = rest.substring(cut)
        }
        if (rest.isNotBlank()) result += rest
        return result
    }

    fun stop() {
        currentRun = null
        whenReady = null
        ttsOrNull?.stop()
        PiperEngine.stop() // Lede
        state = State.Idle
    }

    companion object {
        /** About 14 characters a second at 1×, until the real speed is measured. */
        private const val DEFAULT_MS_PER_CHAR = 70f
        private const val ESTIMATE_EVERY_MS = 250L
        private const val KEY_SPEED = "speed"
        private const val KEY_PITCH = "pitch"
        private const val KEY_ENGINE = "engine"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_VOICE = "voice"
        private const val KEY_SECOND_LANGUAGE = "second_language"
        private const val KEY_SECOND_VOICE = "second_voice"

        /** The speeds to choose from: 0.8× to 2× in steps of 0.2. */
        val SPEEDS = listOf(0.8f, 1f, 1.2f, 1.4f, 1.6f, 1.8f, 2f)

        /** The nearest speed step. */
        fun snap(value: Float): Float = SPEEDS.minBy { kotlin.math.abs(it - value) }

        /** "1.2×". */
        fun speedLabel(speed: Float): String = me.ash.reader.brief.ui.speedLabel(speed)
    }
}

/**
 * Lede (25 Dec): 500 letters to tell an article's language by, from the script most of it is in. Its first 500 did:
 * an English notice under a letterhead in Hindi and English would have gone to the Hindi voice.
 */
internal fun languageSample(parts: List<String>): String {
    val words = parts.joinToString(" ").take(6000).split(' ', '\n').filter { it.any(Char::isLetter) }
    val (latin, other) = words.partition { w -> Character.UnicodeScript.of(w.first(Char::isLetter).code) == Character.UnicodeScript.LATIN }
    return (if (latin.sumOf(String::length) >= other.sumOf(String::length)) latin else other).joinToString(" ").take(500)
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun Context.detectLocaleFromText(
    text: CharSequence,
    minConfidence: Float = 80.0f,
): Sequence<LocaleWithConfidence> {
    val textClassificationManager =
        getSystemService<TextClassificationManager>() ?: return emptySequence()
    val textClassifier = textClassificationManager.textClassifier

    val textRequest = TextLanguage.Request.Builder(text).build()
    val detectedLanguage = textClassifier.detectLanguage(textRequest)

    return sequence {
        for (i in 0 until detectedLanguage.localeHypothesisCount) {
            val localeDetected = detectedLanguage.getLocale(i)
            val confidence = detectedLanguage.getConfidenceScore(localeDetected) * 100.0f
            if (confidence >= minConfidence) {
                yield(
                    LocaleWithConfidence(
                        locale = localeDetected.toLocale(),
                        confidence = confidence,
                    ),
                )
            }
        }
    }
}

data class LocaleWithConfidence(
    val locale: Locale,
    val confidence: Float,
)

