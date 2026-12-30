package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.Box
import dk.cocode.soccer.core.audio.BallSounds
import dk.cocode.soccer.core.audio.SoundSink
import dk.cocode.soccer.core.game.FULL_LEVEL
import dk.cocode.soccer.core.game.KeptMatch
import dk.cocode.soccer.core.game.Sides
import dk.cocode.soccer.core.game.LevelResult
import dk.cocode.soccer.core.game.roundReport
import dk.cocode.soccer.core.game.roundTitle
import dk.cocode.soccer.core.input.Phase
import dk.cocode.soccer.core.input.PlayInput
import dk.cocode.soccer.core.input.Touch
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.platform.Haptics
import dk.cocode.soccer.platform.Mail
import dk.cocode.soccer.platform.Reader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

private const val INTRO_KEY = "intro"
private const val INTRO_WAIT_MS = 60000L // how long an intro line may wait behind the one before it

// What paused a round, for its log: three fingers, Back, the game gone from the front, or a screen reader that came on (#259).
internal enum class PausedBy { FINGERS, BACK, AWAY, READER }

// The level being played, from its start to its summary, and the screens that go with it: Play, Paused, HandOver (a level
// or a pause that waits for the screen reader to go off) and Summary. The records a level leaves go to the book. The first
// level a run starts is led in by the drag intro, spoken on the Play screen before the round exists: the level begins once
// its lines have ended, or at once when a finger lands (#55): that finger does nothing else, for there was no round to take it.
internal class Run(
    private val stage: Stage,
    private val talk: Talk,
    private val reader: Reader,
    private val rand: Random,
    private val nowMs: () -> Long,
    private val sink: SoundSink,
    private val haptics: Haptics,
    private val log: (String) -> Unit,
    private val book: RecordBook,
    private val mail: Mail,
    private val arrows: () -> Map<Arrow, Box>, // the arrow buttons, as Round takes them
    private val ballSounds: () -> BallSounds, // as Round takes it
    private val headphones: () -> Boolean, // as Round takes it
    private val sides: () -> Sides, // in the matches with an opponent
    private val keepMatch: (KeptMatch?) -> Unit, // the full match the player left, on the phone (#280)
) {
    private var round: Round? = null
    private var kept: KeptMatch? = null // the level in play as it is kept on the phone, null while it is not
    private var introLevel: Int? = null // the level waiting for the intro to end
    private var introHeard = false
    private val mutablePitch = MutableStateFlow<Pitch?>(null)
    val pitch: StateFlow<Pitch?> = mutablePitch.asStateFlow() // while a round is on

    // from: the full match to go on with.
    fun start(n: Int, from: KeptMatch?) {
        kept = from
        if (reader.on.value) return stage.show(Screen.HandOver(n))
        talk.clear()
        stage.show(Screen.Play(n))
        if (introHeard) return begin(n)
        introLevel = n
        talk.ui.dragIntro.forEach { talk.say(menuLine(it).copy(key = INTRO_KEY, many = true, waitMs = INTRO_WAIT_MS)) }
    }

    private fun begin(n: Int) {
        val r = Round(n, book.records, sides, rand, talk, nowMs, sink, haptics, log, { pause(PausedBy.FINGERS) }, ::done, arrows, ballSounds, headphones) { "${reader.phone()}, buttons ${arrows().values}" }
        round = r
        r.start(kept)
        mutablePitch.value = r.pitch
    }

    private fun done(result: LevelResult) {
        val logs = checkNotNull(round).logs.map { it.text }
        round = null
        book.keep(result.records)
        if (kept != null) keepMatch(null)
        stage.show(Screen.Summary(result, logs))
    }

    fun hearAgain() {
        (stage.current as? Screen.Summary)?.let { talk.say(optionLine(it.result.summary)) }
    }

    // Writes an email to us with a round of the level just finished.
    // Nothing is sent before they send it themselves in their email app (#79).
    fun send(n: Int) {
        val (title, text) = report(n) ?: return
        if (!mail.compose(title, text, talk.ui.noMail)) talk.say(optionLine(talk.ui.noMail))
    }

    // Puts it on the clipboard instead, for an email they write themselves (#237).
    fun copy(n: Int) {
        val (title, text) = report(n) ?: return
        mail.copy(title, text, talk.ui.copied)
        talk.say(optionLine(talk.ui.copied))
    }

    private fun report(n: Int): Pair<String, String>? = (stage.current as? Screen.Summary)?.let {
        roundTitle(it.result.level, n) to roundReport(it.result.rounds[n - 1], it.logs[n - 1])
    }

    fun pause(by: PausedBy) {
        if (introLevel != null) return leaveIntro()
        val r = round ?: return
        if (stage.current !is Screen.Play) return
        r.pause(by)
        if (r.level == FULL_LEVEL) keepMatch(r.kept.also { kept = it })
        talk.clear()
        stage.show(Screen.Paused(r.level))
        stage.announce()
    }

    // Back or the background during the intro: the level never started, so there is nothing to pause. Back to the menu, and the
    // intro, not heard to the end, is said at the next start.
    private fun leaveIntro() {
        introLevel = null
        talk.clear()
        stage.show(Screen.Home)
        stage.announce()
    }

    // Goes on with the paused round, or the one just given up, once the player's screen reader is off.
    fun resume() {
        val r = round ?: return
        if (reader.on.value) return stage.show(Screen.HandOver(r.level))
        stage.show(Screen.Play(r.level))
        r.resume()
    }

    // The screen reader went off on the hand-over: go on with the paused round of that level, or start it.
    fun handOver(level: Int) {
        if (round?.level == level) resume() else start(level, kept)
    }

    fun giveUp() {
        round?.giveUp()
        resume()
    }

    // The level is left behind, unfinished.
    fun end() {
        round = null
        introLevel = null
    }

    fun touch(phase: Phase, t: Touch) {
        if (introLevel != null) {
            if (phase == Phase.DOWN && talk.queue.isSaying(INTRO_KEY)) talk.clear()
            return
        }
        round?.touch(phase, t)
    }

    fun play(input: PlayInput) {
        round?.play(input)
    }

    fun steer(dir: Vec) {
        round?.steer(dir)
    }

    fun reset() {
        round?.reset()
    }

    // The intro is over once its lines are: the level begins.
    private fun waitForIntro(n: Int) {
        if (talk.queue.isSaying(INTRO_KEY)) return
        introLevel = null
        introHeard = true
        begin(n)
    }

    fun frame(dt: Double) {
        introLevel?.let { return waitForIntro(it) }
        val r = round ?: return
        r.frame(dt)
        mutablePitch.value = r.pitch
    }
}
