package dk.cocode.soccer.platform

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings.Secure
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import dk.cocode.soccer.core.text.Lang
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

private const val SPEECH_LOG = "SoccerSpeech"
private const val PROBE_ID = "soccer-probe"
private const val PROBE_TEXT = "ready"
private const val PERCENT = 100 // the phone keeps its speech rate in percent of normal
private val PERSIAN = listOf(Locale.forLanguageTag("fa-IR"), Locale.forLanguageTag("fa"))

// The phone's TextToSpeech as the game's Voice. enginePkg is the engine to use, null for the system's default. A line
// flushes whatever the engine was still saying, at the pitch of the line, and the volume and rate in dial: the phone's own (its
// text-to-speech settings, read at each line) when the player chose none. Every line is logged to SoccerSpeech once the engine has taken it.
// An engine that reports it is up may still be silent (eSpeak NG has no voice data until its own app has been opened once),
// so the state stays LOADING until the engine has been heard to work: it must take English (a refused setLanguage is
// NO_ENGINE) and then report onStart for a first line, which is one it is given here, spoken at volume 0, right after it
// comes up. That line is cut off at once, before the state is READY, so that the engine is idle when its language is set
// (set mid-line, eSpeak keeps speaking in its English voice); until then a stop() leaves it alone. The caller's limit on
// LOADING, not this class, ends the wait for an engine that never starts it. Shutting the engine down makes it NO_ENGINE.
// onDone is called at most once per speak(), on the main thread, never inside speak() or stop() themselves: when the line
// ends, is stopped or flushed by the next one, or fails, and when it never started (the engine is not ready, or refused
// it). A line whose engine service dies reports nothing; SpeechQueue releases it, and its stop() settles the entry kept
// here. The engine reports from a binder thread, so each report is posted to the main thread.
class TtsVoice(context: Context, private val enginePkg: String?, private val dial: VoiceDial) : Speech {
    private val resolver = context.applicationContext.contentResolver
    private val main = Handler(Looper.getMainLooper())
    private val mutableState = MutableStateFlow(TtsState.LOADING)
    override val state: StateFlow<TtsState> = mutableState.asStateFlow()

    // The onDone of each line handed over and not yet reported, by utterance id. Whoever removes an entry fires it, so a
    // line the engine reports twice, or that stop() ended before the engine did, still fires once.
    private val pending = ConcurrentHashMap<String, () -> Unit>()
    private val lastId = AtomicInteger()

    private val progress = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            if (utteranceId == PROBE_ID) main.post(::probed)
        }

        override fun onDone(utteranceId: String?) = finish(utteranceId)

        // The engine calls onError(id, code) from API 21, whose default is this one.
        @Suppress("OVERRIDE_DEPRECATION")
        override fun onError(utteranceId: String?) {
            if (utteranceId == PROBE_ID) mutableState.compareAndSet(TtsState.LOADING, TtsState.NO_ENGINE)
            finish(utteranceId)
        }

        override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId)
    }

    // A failed start may call back from inside this constructor, before tts exists: onInit leaves tts alone then.
    private val tts = TextToSpeech(context.applicationContext, { status -> onInit(status) }, enginePkg)

    init {
        tts.setOnUtteranceProgressListener(progress)
    }

    private fun onInit(status: Int) {
        val up = status == TextToSpeech.SUCCESS && tts.engines.isNotEmpty() && tts.setLanguage(Locale.ENGLISH) >= TextToSpeech.LANG_AVAILABLE
        if (up) probe() else noEngine()
    }

    private fun probe() {
        if (tts.speak(PROBE_TEXT, TextToSpeech.QUEUE_FLUSH, atVolume(0f), PROBE_ID) != TextToSpeech.SUCCESS) noEngine()
    }

    // The first line has started: the engine works, and is cut off before it is READY.
    private fun probed() {
        if (mutableState.value != TtsState.LOADING) return
        tts.stop()
        mutableState.compareAndSet(TtsState.LOADING, TtsState.READY)
    }

    private fun noEngine() {
        mutableState.value = TtsState.NO_ENGINE
    }

    override fun engines(): List<Engine> = tts.engines.map { Engine(it.name, it.label) }

    // The platform quietly uses the default when the engine asked for was uninstalled: the one asked for counts if it is there.
    override fun currentEngine(): String? = enginePkg?.takeIf { pkg -> engines().any { it.pkg == pkg } } ?: tts.defaultEngine

    // English was accepted when the engine came up, so it cannot be refused here.
    override fun useLanguage(lang: Lang): Lang {
        if (lang == Lang.FA && PERSIAN.any { tts.setLanguage(it) >= TextToSpeech.LANG_AVAILABLE }) return Lang.FA
        tts.setLanguage(Locale.ENGLISH)
        return Lang.EN
    }

    override fun speak(text: String, pitch: Float, onDone: () -> Unit) {
        // QUEUE_FLUSH drops what the engine was still saying, and that line's end may never be reported.
        finishAll()
        val id = "soccer-${lastId.incrementAndGet()}"
        pending[id] = onDone
        if (state.value != TtsState.READY) return finish(id)
        tts.setPitch(pitch)
        tts.setSpeechRate(dial.rate ?: phoneRate())
        val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, atVolume(dial.volume), id)
        if (result == TextToSpeech.SUCCESS) Log.d(SPEECH_LOG, text) else finish(id)
    }

    private fun atVolume(volume: Float) = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume) }

    private fun phoneRate() = Secure.getInt(resolver, Secure.TTS_DEFAULT_RATE, PERCENT) / PERCENT.toFloat()

    override fun stop() {
        if (mutableState.value != TtsState.LOADING) tts.stop()
        finishAll()
    }

    // A shut-down engine is no engine: whoever waits for it to settle is let go.
    override fun shutdown() {
        tts.shutdown()
        noEngine()
        finishAll()
    }

    private fun finish(id: String?) {
        if (id != null) main.post { pending.remove(id)?.invoke() }
    }

    private fun finishAll() = pending.keys.forEach(::finish)
}
