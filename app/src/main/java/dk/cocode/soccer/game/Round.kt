package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.Box
import dk.cocode.soccer.core.input.ArrowPad
import dk.cocode.soccer.core.input.ButtonHold
import dk.cocode.soccer.core.audio.BallSounds
import dk.cocode.soccer.core.audio.FANFARE_GAIN
import dk.cocode.soccer.core.audio.Sound
import dk.cocode.soccer.core.audio.SoundSink
import dk.cocode.soccer.core.audio.Soundscape
import dk.cocode.soccer.core.cues.Cues
import dk.cocode.soccer.core.cues.LineUp
import dk.cocode.soccer.core.game.Action
import dk.cocode.soccer.core.game.Game
import dk.cocode.soccer.core.game.GUIDE_KEY
import dk.cocode.soccer.core.game.KeptMatch
import dk.cocode.soccer.core.game.LevelResult
import dk.cocode.soccer.core.game.Phase
import dk.cocode.soccer.core.game.Records
import dk.cocode.soccer.core.game.Sides
import dk.cocode.soccer.core.game.defendAction
import dk.cocode.soccer.core.game.RoundLog
import dk.cocode.soccer.core.input.PlayGestures
import dk.cocode.soccer.core.input.PlayInput
import dk.cocode.soccer.core.input.near
import dk.cocode.soccer.core.input.Touch
import dk.cocode.soccer.core.input.Phase as TouchPhase
import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.Mate
import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.name
import dk.cocode.soccer.core.sim.strikeOf
import dk.cocode.soccer.platform.Haptics
import java.util.Locale
import kotlin.random.Random

private const val POSITION_EVERY = 1.0 // seconds between the player's position in the log

// One level in play: the game, and what the shell adds around it each frame. A won round plays the fanfare. The game's events go to the soundscape,
// the line-up and the log, the cues speak what they see, and the line-up buzzes the phone. Each of them is told at the start of a round what
// the round starts with. The caller clears the speech queue before start(), which speaks the first round's intro.
internal class Round(
    val level: Int,
    records: Records, // the player's, as the level starts
    sides: () -> Sides, // in the matches with an opponent
    private val rand: Random,
    private val talk: Talk,
    private val nowMs: () -> Long,
    private val sink: SoundSink,
    private val haptics: Haptics,
    private val log: (String) -> Unit,
    private val onPause: () -> Unit,
    onDone: (LevelResult) -> Unit,
    private val arrows: () -> Map<Arrow, Box>, // where the arrow buttons are, none while they are off (#62)
    ballSounds: () -> BallSounds, // the player's choices for the rolling ball (#87)
    headphones: () -> Boolean, // the Sound setting
    private val phone: () -> String, // the first line of a round's log
) {
    private val game = Game(rand, talk.strings, talk::say, onDone, records, sides, talk::clear) { sink.play(Sound.FANFARE, FANFARE_GAIN) }
    private val cues = Cues(talk.strings, talk::say, talk.queue::isSaying, headphones, nowMs)
    private val soundscape = Soundscape(sink, ballSounds)
    private val lineUp = LineUp()
    private val gestures = PlayGestures() // of the fingers that are on no button
    private val every = PlayGestures() // of every finger, for the pause: one of the three may land on a button (#220)
    private val pad = ArrowPad(nowMs, arrows)
    private val shot = ButtonHold()
    private val defend = ButtonHold()
    private var sounding = emptySet<Arrow>() // the buttons whose sounds are on (#80)
    private var dir = Vec.ZERO
    private var world: World? = null
    private var sinceLog = 0.0

    val logs = mutableListOf<RoundLog>() // one for each round begun, for the player to send us if they like (#79)

    val pitch: Pitch? get() = game.world?.let { Pitch(it.player, it.ball, it.keeper?.pos, it.hasBall, it.rivals.map(Rival::pos), it.ownKeeper?.pos, it.mates.map(Mate::pos)) }

    fun start(from: KeptMatch?) {
        game.startLevel(level, from)
        newRound()
    }

    // A finger's event, in dp, on the clock of nowMs. A finger on an arrow button steers with it, any other is the gestures',
    // which tap, and steer only while the buttons are off (the tester, #80). A finger that landed on the shot button kicks
    // as it lifts (#214); one that slides onto it does not (#135), nor onto the defend button (#201). A run begun cuts off
    // the guidance (#55). Three fingers together pause and do nothing else, wherever they land (#220).
    fun touch(phase: TouchPhase, t: Touch) {
        if (game.phase == Phase.PLAY) logs.last().touch(game.time, phase, t, nowMs())
        if (every.on(phase, t) == PlayInput.PAUSE) return onPause()
        if (!pad.on(phase, t)) gestures.on(phase, t)?.let(::tapped)
        val kick = shot.on(phase, t)
        if (kick != null && !every.pausing) game.action(Action.KICK, strikeOf(kick, rand))
        defend.on(phase, t)?.takeIf { !every.pausing }?.let { game.action(defendAction(it)) }
        if (phase == TouchPhase.DOWN) pressed(arrows().near(t.x, t.y), t)
        followFingers()
        if (dir != Vec.ZERO && !game.waitsForTap) cutGuide()
    }

    private fun pressed(on: Set<Arrow>, t: Touch) {
        if (Arrow.SHOT in on) shot.land(t, hushed = cutGuide())
        if (Arrow.DEFEND in on) defend.land(t)
    }

    // The run and the buttons' sounds are those of the fingers now: after a finger's event, and when a short press is over (#197).
    private fun followFingers() {
        pad.tick()
        dir = if (arrows().isNotEmpty()) pad.dir else gestures.dir
        if (pad.held != sounding) sink.hold(pad.held)
        sounding = pad.held
    }

    // Cuts off the round's start line or the resume line if it is being said; true if that is all a tap does. The tap that starts the second half does both (#277).
    private fun cutGuide(): Boolean = talk.queue.isSaying(GUIDE_KEY).also { if (it) talk.clear() } && !game.waitsForTap

    // While there is a shot button a tap does not kick (#135); it still cuts off the guidance, and starts the second half (#277).
    private fun tapped(input: PlayInput) {
        if (every.pausing) return
        if (input == PlayInput.KICK && Arrow.SHOT in arrows() && !game.waitsForTap) cutGuide() else play(input)
    }

    fun play(input: PlayInput) {
        when (input) {
            PlayInput.KICK -> if (!cutGuide()) game.action(Action.KICK)
            PlayInput.WHERE -> game.action(Action.WHERE)
            PlayInput.PAUSE -> onPause()
        }
    }

    fun steer(dir: Vec) {
        this.dir = dir
    }

    // The screen changed, or the player was taken away: a finger still down must not act on what comes next.
    fun reset() {
        listOf(gestures, every).forEach(PlayGestures::reset)
        pad.reset()
        shot.reset()
        defend.reset()
        sink.hold(emptySet())
        sounding = emptySet()
        dir = Vec.ZERO
    }

    val kept: KeptMatch? get() = game.kept // the paused full match, to go on with later (#280)
    fun pause(by: PausedBy) = game.pause().also { logs.last().paused(game.time, "$by") }

    // Goes on from a pause; says where the player is. The mixer was silenced, so the soundscape starts over.
    fun resume() {
        soundscape.reset(level)
        game.resume()
    }

    // Gives up the round in play, even from the pause menu.
    fun giveUp() {
        game.resume()
        game.action(Action.GIVE_UP)
    }

    fun frame(dt: Double) {
        if (every.tick(nowMs()) == PlayInput.PAUSE) onPause()
        gestures.tick(nowMs())?.let(::tapped)
        val playing = game.phase == Phase.PLAY
        val w = game.world // the ball going out starts a new one, but its events are of this one (#138)
        val events = game.update(dt, dir)
        if (sounding.isNotEmpty()) followFingers() // after the step, so that the game gets every press, however late the frame
        for (e in events) log("event ${e.name}")
        if (playing && w != null) {
            logs.last().frame(game.time, w, dir, events)
            if (!game.standsStill || game.world !== w) soundscape.update(w, dt, events)
            else soundscape.waiting(w, dt)
            lineUp.update(w, events)?.let(haptics::buzz)
            if (events.any { it is Event.Change }) cues.reset(w) // the calls start over from where the player is now (#152)
            if (game.phase == Phase.PLAY && !game.standsStill) cues.update(w)
            logPosition(w, dt)
        }
        if (game.phase != Phase.PLAY) soundscape.hush()
        if (game.world !== world) newRound()
    }

    private fun newRound() {
        val w = checkNotNull(game.world)
        world = w
        if (logs.size < game.round) logs += RoundLog(phone()) // a goal in the match starts a new world in the same round
        sinceLog = 0.0
        soundscape.reset(level)
        cues.reset(w)
        lineUp.reset(w)
        reset() // a finger held through the gap between rounds is dropped, and the new round starts standing still
        log("round ${game.round} level=$level")
    }

    private fun logPosition(w: World, dt: Double) {
        sinceLog += dt
        if (sinceLog < POSITION_EVERY) return
        sinceLog -= POSITION_EVERY
        log(String.format(Locale.ROOT, "player x=%.1f y=%.1f", w.player.x, w.player.y))
    }
}
