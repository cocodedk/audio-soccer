package dk.cocode.soccer.game

import android.util.Log
import dk.cocode.soccer.core.audio.SoundSink
import dk.cocode.soccer.core.game.KeptMatch
import dk.cocode.soccer.core.game.isDrill
import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.MenuInput
import dk.cocode.soccer.core.input.Phase
import dk.cocode.soccer.core.input.PlayInput
import dk.cocode.soccer.core.input.Touch
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.platform.Audio
import dk.cocode.soccer.platform.Haptics
import dk.cocode.soccer.platform.Mail
import dk.cocode.soccer.platform.Prefs
import dk.cocode.soccer.platform.Reader
import dk.cocode.soccer.platform.Speech
import dk.cocode.soccer.platform.VoiceDial
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val MAX_FRAME = 0.1 // seconds: a longer frame (a stall) counts as this long

// The game as the screens see it. It joins the phone's side (platform/Ports.kt) to the game of :core and holds no Compose, so
// tests drive it with fakes. Stage.kt has the screen and its options, Run.kt the level being played, Round.kt what runs each
// frame of it, ScreenSound.kt the sounds outside a round, Talk.kt the speaking. All on the main thread.
// Screen reader on: the player touches Compose buttons (choose) and the game says nothing. Off: touches go through the
// recognizers (touch) and the game speaks the menus. Screen changes and game events go to the SoccerEvent log.
class Session(
    speech: (enginePkg: String?, dial: VoiceDial) -> Speech,
    private val reader: Reader,
    haptics: Haptics,
    audio: Audio,
    private val sink: SoundSink,
    mail: Mail,
    prefs: Prefs,
    scope: CoroutineScope,
    private val nowMs: () -> Long,
    rand: Random,
    log: (String) -> Unit = { Log.d("SoccerEvent", it) },
) {
    private var visible = true // false while the app is in the background
    private val voice: VoiceChoices = VoiceChoices(prefs, scope, { talk.save(it) }, sink, { sounds.previewBall() }, { sounds.previewLoose() }) { stage.saySetting() }
    internal val pad: PadChoices = PadChoices(prefs, scope, { talk.save(it) }, sink, { sounds.previewArrow(it) }) { a -> stage.saySetting(a?.let { ui.buttonSound(it, pad.soundOf(it)) }) }
    private val rival = RivalChoice(prefs, scope, { talk.save(it) }) { stage.saySetting(it) }
    private val talk: Talk = Talk({ speech(it, voice.dial) }, prefs, scope, nowMs, log) { !visible || reader.on.value }
    private val sounds = ScreenSound(audio, sink, talk, reader.on::value, voice::ball) { items.value[focus.value] }

    private val choices: Choices = object : Choices {
        override fun startLevel(n: Int, from: KeptMatch?) = run.start(n, from)
        override fun open(screen: Screen) {
            stage.show(screen)
            stage.announce()
        }
        override fun home() = this@Session.home()
        override fun resume() = run.resume()
        override fun giveUp() = run.giveUp()
        override fun hearAgain() = run.hearAgain()
        override fun send(round: Int) = run.send(round)
        override fun copy(round: Int) = run.copy(round)
        override fun nextLanguage() {
            talk.nextLanguage()
            stage.saySetting()
        }

        override val voice = this@Session.voice
        override val pad = this@Session.pad
        override val rival = this@Session.rival

        override fun nextEngine() = talk.nextEngine { up -> if (!up) stage.noEngine() else if (stage.current == Screen.Settings) stage.saySetting() }
    }

    private val book = RecordBook(prefs, scope, talk::save)
    private val stage: Stage = Stage(talk, choices, book::records, log, ::screenChanged)
    private val run: Run = Run(stage, talk, reader, rand, nowMs, sink, haptics, log, book, mail, pad::boxes, voice::ball, voice::headphones, rival::sides, rival::keepMatch)
    private val arranger = Arranger(pad, { talk.ui }) { talk.say(optionLine(it)) }
    internal val placer = Placer(rival, { talk.ui }) { talk.say(optionLine(it)) }
    private val fingers = Fingers(stage, run, reader, nowMs, ::home, arranger, placer)
    private val mutableAwake = MutableStateFlow(false)

    val screen: StateFlow<Screen> get() = stage.screen

    // The options of the screen, the one the cursor is on, and the text shown above them.
    val items: StateFlow<List<String>> get() = stage.items
    val focus: StateFlow<Int> get() = stage.focus
    val body: StateFlow<List<String>> get() = stage.body
    val lastLine: StateFlow<String> get() = talk.lastLine
    internal val ui get() = talk.ui
    val pitch: StateFlow<Pitch?> get() = run.pitch
    val screenReaderOn: StateFlow<Boolean> get() = reader.on

    // Whether the screen is to stay on: a round is on, or a screen that talks by itself is being listened to (the sound tour, the
    // how-to-play lines being read), where a screen gone dark would take the app to the background.
    val awake: StateFlow<Boolean> = mutableAwake.asStateFlow()

    init {
        stage.refresh()
        book.load(stage::refresh)
        voice.load()
        pad.load()
        rival.load(stage::refresh)
        stage.connect()
        scope.launch { reader.on.drop(1).collect(::readerChanged) }
    }

    // The screen the touches come from, in dp: the menu's bands are equal parts of its height; the arrow buttons sit on it.
    fun resize(widthDp: Float, heightDp: Float) {
        fingers.resize(widthDp, heightDp)
        pad.resize(widthDp, heightDp)
    }

    fun close() = talk.close() // the app is going away: the speech engine is let go

    fun touch(phase: Phase, t: Touch) = fingers.touch(phase, t) // in dp, stamped with the event's own time (the clock of nowMs)

    fun menu(input: MenuInput) = stage.menu(input)
    fun choose(index: Int) = stage.choose(index)
    fun duplicate(button: Arrow) = arranger.duplicate(button) // on the arrange screen, by a screen reader's double tap (#151)
    fun play(input: PlayInput) = run.play(input)
    fun steer(dir: Vec) = run.steer(dir)

    // The system's back: true if the session took it, false on a screen with nowhere to go back to. On Home it leaves the app only
    // for a screen reader's player: a self-voicing one drags in from the edge, the back gesture, and must not lose the app unheard.
    fun back(): Boolean = when (val screen = stage.current) {
        Screen.Home -> !reader.on.value
        Screen.NoEngine -> false
        is Screen.Play -> true.also { run.pause(PausedBy.BACK) }
        is Screen.Paused, Screen.PausedSettings, Screen.Tactics(paused = true) -> true.also { run.resume() }
        Screen.Arrange, Screen.ButtonSounds, Screen.Tactics(paused = false) -> true.also { choices.open(Screen.Settings) }
        is Screen.Place -> true.also { choices.open(Screen.Tactics(screen.paused)) }
        is Screen.Summary -> true.also { if (isDrill(screen.result.level)) choices.open(Screen.Drill) else home() }
        else -> true.also { home() }
    }

    // The app came to the front or went to the background (a call, the home button): a round pauses and nothing sounds. Coming
    // back says where the player is, or, with no engine speaking, tries the engines again.
    fun foreground(on: Boolean) {
        visible = on
        when {
            !on -> interrupt(PausedBy.AWAY)
            stage.current == Screen.NoEngine -> stage.connect()
            else -> stage.welcomeBack()
        }
    }

    // Something takes the player away from the game (the background, a screen reader coming on): it is silenced, a round
    // pauses and the sound tour ends. A finger down now may never be reported lifting, so the recognizers drop theirs.
    private fun interrupt(by: PausedBy) {
        talk.clear()
        fingers.reset()
        run.pause(by)
        sounds.stopPreview()
        if (stage.current.isTour) stage.show(Screen.Home)
    }

    // One frame of dtSec seconds: the speech queue, then what the screen has running.
    fun frame(dtSec: Double) {
        talk.tick()
        val dt = dtSec.coerceIn(0.0, MAX_FRAME)
        when (stage.current) {
            is Screen.Play -> run.frame(dt)
            Screen.Learn -> if (sounds.tourOver(dt)) stage.show(Screen.Home) // the tour is over
            Screen.HeadphoneCheck -> if (sounds.tourOver(dt)) stage.show(Screen.Settings)
            else -> {
                fingers.tick()
                sounds.updatePreview(dt)
            }
        }
        val s = stage.current
        mutableAwake.value = s.makesSound || (s == Screen.Help && talk.queue.isSaying(HELP_KEY))
    }

    private fun home() {
        run.end()
        talk.clear()
        stage.show(Screen.Home)
        talk.say(menuLine(talk.ui.backToMenu))
    }

    private fun readerChanged(on: Boolean) {
        val s = stage.current
        when {
            on -> interrupt(PausedBy.READER)
            s is Screen.HandOver -> run.handOver(s.level)
            else -> stage.announce()
        }
    }

    private fun screenChanged(before: Screen, now: Screen) {
        fingers.reset()
        sounds.screenChanged(before, now)
    }
}
