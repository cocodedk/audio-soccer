package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.game.KeptMatch
import dk.cocode.soccer.core.game.Records
import dk.cocode.soccer.core.input.Phase
import dk.cocode.soccer.core.input.PlayInput
import dk.cocode.soccer.core.input.Touch
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.dist
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.text.GameStrings
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.UiStrings
import dk.cocode.soccer.core.text.gameStrings
import dk.cocode.soccer.core.text.uiStrings
import dk.cocode.soccer.platform.Engine
import dk.cocode.soccer.platform.TtsState
import dk.cocode.soccer.platform.VoiceDial
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.random.Random

// A session on fakes, with the clock in the test's hands. The scope is Unconfined, so what a session launches runs at once.
class Rig(
    lang: Lang = Lang.EN,
    savedEngine: String? = null,
    readerOn: Boolean = false,
    var state: TtsState = TtsState.READY, // what the engines not in states report
    private val voices: Set<Lang> = setOf(Lang.EN, Lang.FA),
    private val engines: List<Engine> = listOf(ESPEAK, GOOGLE),
    private val defaultEngine: String? = engines.firstOrNull()?.pkg, // what the system's default stands for; null: it has none
    var states: Map<String?, TtsState> = emptyMap(), // what a given engine reports; null is the system's default
    failWrites: Boolean = false, // the choices cannot be written
    records: Records = Records(), // the records kept on the phone
    speechRate: Float? = null, // the speech rate kept on the phone
    speechVolume: Float = 1f, // the speech volume kept on the phone
    headphones: Boolean = false, // the Sound setting kept on the phone
    arrows: Boolean = false, // the arrow buttons kept on the phone
    emailApp: Boolean = true, // the phone has one
    ballSound: BallSound = BallSound.RATTLE, // the rolling ball's sound kept on the phone
    strength: Strength = Strength.MEDIUM, // the opponent's, kept on the phone
    kept: KeptMatch? = null, // the full match the player left
) {
    val speeches = mutableListOf<FakeSpeech>()
    val reader = FakeReader(readerOn)
    val haptics = FakeHaptics()
    val audio = FakeAudio()
    val sink = FakeSink()
    val mail = FakeMail(emailApp)
    val prefs = FakePrefs(lang, savedEngine, failWrites, records, speechRate, speechVolume, headphones, arrows, ballSound, strength, match = kept)
    val log = mutableListOf<String>()
    var dial: VoiceDial? = null // the one the session hands its engines
    var now = 0L
    val session = Session(
        speech = { pkg, d ->
            dial = d
            FakeSpeech(pkg, states[pkg] ?: state, voices, engines, defaultEngine).also { speeches += it }
        },
        reader = reader,
        haptics = haptics,
        audio = audio,
        sink = sink,
        mail = mail,
        prefs = prefs,
        scope = CoroutineScope(Dispatchers.Unconfined),
        nowMs = { now },
        rand = Random(7),
        log = { log += it },
    )

    val speech get() = speeches.last()
    val spoken get() = speeches.flatMap { it.said }
    val screen get() = session.screen.value
    val items get() = session.items.value
    val player get() = session.pitch.value!!.player
    val en: UiStrings = uiStrings(Lang.EN)
    val fa: UiStrings = uiStrings(Lang.FA)
    val game: GameStrings = gameStrings(Lang.EN)

    fun frames(seconds: Double, dt: Double = 1.0 / 60) {
        var left = seconds
        while (left > 1e-9) {
            now += (dt * 1000).toLong()
            session.frame(dt)
            left -= dt
        }
    }

    fun choose(text: String) = session.choose(items.indexOf(text).also { check(it >= 0) { "no option $text in $items" } })

    // Starts level n from Home with the screen reader off, whether or not its option shows a record. The first level of a run waits for the drag intro (see beginRound).
    fun start(n: Int) {
        check(screen == Screen.Home) { "not on Home: $screen" }
        session.choose(n - 1) // Home lists the levels first, in order
        if (screen is Screen.Play && session.pitch.value == null) beginRound()
    }

    // The first level of a run begins with the frame after the drag intro has been said, which this engine does at once.
    fun beginRound() = session.frame(0.0)

    // The engine keeps each line until its release().
    fun holding() = apply { speech.hold = true }

    fun leaveAndReturn() {
        session.foreground(false)
        session.foreground(true)
    }

    fun touch(phase: Phase, id: Int, x: Float, y: Float) = session.touch(phase, Touch(id, x, y, now))

    fun tap(id: Int, x: Float, y: Float) {
        touch(Phase.DOWN, id, x, y)
        now += 50
        touch(Phase.UP, id, x, y)
        now += 50
    }

    // The fingers land together and lift one by one, in this order.
    fun together(places: List<Pair<Float, Float>>) {
        places.forEachIndexed { i, (x, y) -> touch(Phase.DOWN, i, x, y) }
        now += 50
        places.forEachIndexed { i, (x, y) -> touch(Phase.UP, i, x, y) }
    }

    // Two taps in a row: the touch-to-hear menu's double-tap.
    fun doubleTap(x: Float, y: Float) {
        tap(1, x, y)
        tap(2, x, y)
    }

    fun logged(prefix: String) = log.filter { it.startsWith(prefix) }

    fun pause() = session.play(PlayInput.PAUSE)

    // Steers straight at a point.
    fun steerToward(target: Vec) {
        val from = player
        val d = dist(from, target)
        session.steer(Vec((target.x - from.x) / d, (target.y - from.y) / d))
    }

    // Plays level 1 to its summary, finding the ball in every round, and gives the summary. before: what each round starts with.
    fun findThreeBalls(before: () -> Unit = {}): Screen.Summary {
        start(1)
        repeat(3) {
            before()
            runToBall()
            frames(3.1)
        }
        return screen as Screen.Summary
    }

    // Runs toward the ball until it is taken or twenty seconds pass: corner to corner takes seventeen.
    fun runToBall() {
        repeat(1200) {
            val p = session.pitch.value ?: return
            if (screen !is Screen.Play || p.hasBall || dist(p.player, p.ball) < 0.5) return
            steerToward(p.ball)
            frames(1.0 / 60)
        }
    }
}
