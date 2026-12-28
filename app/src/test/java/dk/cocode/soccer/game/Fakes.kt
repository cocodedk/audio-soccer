package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.ArrowSounds
import dk.cocode.soccer.core.audio.Floor
import dk.cocode.soccer.core.audio.Sound
import dk.cocode.soccer.core.audio.SoundSink
import dk.cocode.soccer.core.cues.Buzz
import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.platform.Audio
import dk.cocode.soccer.platform.Engine
import dk.cocode.soccer.platform.Haptics
import dk.cocode.soccer.platform.Mail
import dk.cocode.soccer.platform.Reader
import dk.cocode.soccer.platform.Speech
import dk.cocode.soccer.platform.TtsState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

// A speech engine that records what it is told. Each line it is given counts as spoken at once.
class FakeSpeech(
    val pkg: String?,
    initial: TtsState = TtsState.READY,
    private val voices: Set<Lang> = setOf(Lang.EN, Lang.FA),
    private val installed: List<Engine> = emptyList(),
    private val defaultPkg: String? = installed.firstOrNull()?.pkg, // what asking for no engine in particular gets
) : Speech {
    override val state = MutableStateFlow(initial)
    val said = mutableListOf<String>()
    var hold = false // a line is not finished until release() says so
    private val held = ArrayDeque<() -> Unit>()
    var shutdowns = 0
    var language: Lang? = null
    val calls = mutableListOf<String>() // "stop" and "language", in the order the engine was told
    val stops get() = calls.count { it == "stop" }

    override fun engines() = installed

    override fun currentEngine() = pkg ?: defaultPkg

    override fun useLanguage(lang: Lang): Lang = (if (lang in voices) lang else Lang.EN).also {
        language = it
        calls += "language"
    }

    override fun speak(text: String, pitch: Float, onDone: () -> Unit) {
        said += text
        if (hold) held += onDone else onDone()
    }

    // The engine finishes the oldest line it was holding.
    fun release() {
        held.removeFirstOrNull()?.invoke()
    }

    override fun stop() {
        calls += "stop"
    }

    // As the real engine: one shut down is no engine, and whoever waited for it to settle is let go.
    override fun shutdown() {
        shutdowns += 1
        state.value = TtsState.NO_ENGINE
    }
}

class FakeReader(on: Boolean = false) : Reader {
    override val on = MutableStateFlow(on)
    override fun phone() = "the phone"
}

class FakeHaptics : Haptics {
    val buzzes = mutableListOf<Buzz>()

    override fun buzz(b: Buzz) {
        buzzes += b
    }
}

class FakeMail(private val installed: Boolean) : Mail {
    val sent = mutableListOf<Pair<String, String>>() // the title and the text of each email opened
    val refused = mutableListOf<String>() // what the player was shown each time there was no app

    override fun compose(title: String, text: String, noApp: String): Boolean {
        if (installed) sent += title to text else refused += noApp
        return installed
    }

    val copied = mutableListOf<Pair<String, String>>()

    override fun copy(title: String, text: String, done: String) {
        copied += title to text
    }
}

class FakeAudio : Audio {
    val calls = mutableListOf<String>()

    override fun start() {
        calls += "start"
    }

    override fun stop() {
        calls += "stop"
    }
}

class FakeSink(private val onPlay: (Sound) -> Unit = {}) : SoundSink {
    val plays = mutableListOf<Sound>()
    val behinds = mutableListOf<Boolean>()
    val stretches = mutableListOf<Double>()
    val pans = mutableListOf<Double>()
    var silences = 0
    var headphones: Boolean? = null // the last Sound setting it was given
    val holds = mutableListOf<Set<Arrow>>()

    override fun hold(held: Set<Arrow>) {
        holds += held
    }

    var arrowSounds = ArrowSounds()

    override fun arrowSounds(sounds: ArrowSounds) {
        arrowSounds = sounds
    }

    val rolls = mutableListOf<Floor>()
    var rolling = false

    override fun roll(floor: Floor, gain: Double, behind: Boolean, pan: Double, deep: Boolean) {
        rolls += floor
        rolling = true
    }

    override fun endRoll() {
        rolling = false
    }

    val pressings = mutableListOf<Pair<Double, Boolean>>()

    override fun pressing(level: Double, behind: Boolean) {
        pressings += level to behind
    }

    override fun headphones(on: Boolean) {
        headphones = on
    }

    override fun play(sound: Sound, gain: Double, behind: Boolean, stretch: Double, pan: Double, deep: Boolean) {
        plays += sound
        behinds += behind
        stretches += stretch
        pans += pan
        onPlay(sound)
    }

    var crowd = 0.0
    override fun crowd(level: Double) {
        crowd = level
    }

    override fun silence() {
        silences += 1
    }
}

val ESPEAK = Engine("org.espeak", "eSpeak NG")
val GOOGLE = Engine("com.google.tts", "Google")
