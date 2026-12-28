package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.Strike
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.arrange
import dk.cocode.soccer.core.sim.kickRecord
import dk.cocode.soccer.core.sim.settleKick
import dk.cocode.soccer.core.sim.step
import dk.cocode.soccer.core.sim.tenths
import dk.cocode.soccer.core.speech.Line
import dk.cocode.soccer.core.speech.Priority
import dk.cocode.soccer.core.text.GameStrings
import dk.cocode.soccer.core.text.whereText
import kotlin.math.ceil
import kotlin.math.max
import kotlin.random.Random

private const val SUB_STEP = 1.0 / 120 // physics sub-step, seconds
private const val BETWEEN_ROUNDS = 3.0 // pause between rounds, seconds
private const val MAX_FRAME = 0.05 // a longer frame (a stall) is stepped as this long, so the physics never skips
private const val LONG_WAIT_MS = 20000L // the level summary may wait this long behind other lines

// One play session: level and round flow, the world step, and the world events turned into stats and spoken lines. Sound, cues and
// drawing are the shell's: update() hands back the events of the frame. The shell clears the speech queue before startLevel and on a pause.
class Game(
    private val rand: Random,
    private val strings: GameStrings,
    private val say: (Line) -> Unit,
    private val onLevelDone: (LevelResult) -> Unit,
    private val records: Records, // the player's, as the level starts
    private val sides: () -> Sides, // in the matches with an opponent, as the player has chosen now
    private val hush: () -> Unit, // stops the voice: what it says is for the one the player was until now (#182)
    private val onWon: () -> Unit, // a round was won: the shell plays the fanfare
) {
    var level = 0
        private set
    var round = 0
        private set
    var phase = Phase.IDLE
        private set
    var world: World? = null
        private set

    val running: Boolean get() = phase == Phase.PLAY || phase == Phase.BETWEEN // a round is on, or the pause after one or after a goal runs down
    val time: Double get() = stats.time
    val standsStill: Boolean get() = !clock && levelSpec(level).duel // a match with an opponent waits for the player's move

    // The round in play (its counters are live), and the rounds of this level closed so far.
    internal var stats = RoundStats(startDist = 0.0, startBehind = false) // a blank one until the first round
        private set
    private val closed = mutableListOf<RoundStats>()
    internal val rounds: List<RoundStats> get() = closed

    private var wait = 0.0
    private var resumeTo = Phase.PLAY
    private var kickQueued: Strike? = null
    private val opening = Opening(sides)
    private var clock = false // the round clock starts at the first arrow press (or kick)

    private fun whereLine() =
        if (afterGoal) standing(level, stats, strings) else whereLine(level, round, stats, whereText(checkNotNull(world), strings), strings)

    private val afterGoal: Boolean get() = phase == Phase.BETWEEN && closed.size < round // in the match, whose round goes on

    private fun nextRound() {
        round += 1
        val setup = setupRound(level, rand, ours = sides().team)
        stats = newStats(setup)
        kickOff(opening.start(setup.toWorld()) { setupRound(level, rand, ours = it).toWorld() }) { startLine(level, round, strings, sides().team.size) }
    }

    private fun kickOff(start: World, text: (World) -> String) {
        world = start
        phase = Phase.PLAY
        clock = false
        kickQueued = null
        say(Line(text(start), Priority.HIGH, key = GUIDE_KEY))
    }

    fun startLevel(n: Int) {
        level = n
        round = 0
        closed.clear()
        nextRound()
    }

    private fun endRound(ending: Ending, text: String, left: Double = 0.0) {
        closed += closeStats(level, stats, ending).copy(left = left)
        breather(text, won = ending == Ending.SUCCESS)
    }

    private fun breather(text: String, won: Boolean) {
        phase = Phase.BETWEEN
        wait = BETWEEN_ROUNDS
        if (won) onWon()
        say(Line(text, Priority.HIGH, cut = true))
    }

    // A goal wins the round, but the match goes on.
    private fun goal(mine: Boolean) {
        if (!levelSpec(level).match) return endRound(Ending.SUCCESS, strings.goal)
        if (mine) stats.goals += 1 else stats.conceded += 1
        breather(if (mine) strings.goal else strings.conceded, won = mine)
    }

    private fun finishLevel() {
        phase = Phase.IDLE
        val result = levelResult(level, closed.toList(), records, strings)
        say(Line(result.summary, Priority.HIGH, waitMs = LONG_WAIT_MS))
        onLevelDone(result)
    }

    // The ball at the player's own end ends a round of the drill. At the end wall beside the goal (levels 2 and 3) a shot counts as wide, and is called.
    private fun endWall(e: Event.EndWall) {
        if (levelSpec(level).drill && e.x == 0.0) return endRound(Ending.TIMEOUT, strings.ballPast)
        if (levelSpec(level).endsOn != End.GOAL || e.x != PITCH_L) return
        if (e.wide != null) stats.wide += 1
        say(wideLine(e, strings))
    }

    private fun onEvent(e: Event, dir: Vec) { // dir: the direction held this step (a kick records whether it angled left or right)
        settleKick(stats.shots, e)
        when (e) {
            is Event.Take ->
                if (levelSpec(level).endsOn == End.TAKE) endRound(Ending.SUCCESS, strings.gotIt(tenths(stats.time)), left = e.x)
                else say(gotLine(e, levelSpec(level).duel, strings))
            is Event.Kick -> stats.kicked(kickRecord(e, dir))
            is Event.Bump -> stats.bumps += 1
            is Event.Goal, is Event.Conceded -> goal(mine = e is Event.Goal)
            is Event.Save -> if (!e.own) stats.saves += 1
            is Event.EndWall -> endWall(e)
            is Event.Change -> hush()
            is Event.Out -> checkNotNull(world).let { w -> kickOff(opening.start { restart(w.arrange(it), e, rand) }) { outText(level, stats, e, it, strings) } }
            else -> Unit
        }
        eventLine(e, strings, levelSpec(level).full)?.let(say)
    }

    private fun play(dt: Double, dir: Vec, events: MutableList<Event>) {
        val w = checkNotNull(world)
        clock = clock || kickQueued != null || dir != Vec.ZERO && !w.setPiece // there the arrows only aim, and the kick starts play (#230)
        if (clock) stats.time += dt else if (levelSpec(level).waits) return
        val n = max(1, ceil(dt / SUB_STEP).toInt())
        val kick = kickQueued.also { kickQueued = null }
        steps@ for (i in 0 until n) {
            for (e in step(w, dt / n, dir, kick.takeIf { i == 0 })) {
                events += e
                onEvent(e, dir)
                if (phase != Phase.PLAY || world !== w) break@steps
            }
        }
        if (phase == Phase.PLAY && stats.time >= levelSpec(level).cap) endRound(Ending.TIMEOUT, strings.timeUp)
    }

    // Advances the game by one frame of dt seconds with the direction dir held; returns the world events of the frame.
    fun update(dt: Double, dir: Vec): List<Event> {
        val events = mutableListOf<Event>()
        val frame = dt.coerceIn(0.0, MAX_FRAME)
        if (phase == Phase.PLAY) play(frame, dir, events)
        else if (phase == Phase.BETWEEN) {
            wait -= frame
            if (wait <= 0) when {
                afterGoal && stats.time >= levelSpec(level).cap -> endRound(Ending.TIMEOUT, strings.timeUp) // scored as time ran out
                afterGoal -> checkNotNull(world).let { w -> kickOff(opening.start { setupRound(level, rand, w.ball.x > PITCH_L, it).toWorld() }) { standing(level, stats, strings) } }
                moreRounds(level, closed) -> nextRound()
                else -> finishLevel()
            }
        }
        return events
    }

    fun action(a: Action, strike: Strike = Strike()) {
        if (phase != Phase.PLAY && !(a == Action.GIVE_UP && afterGoal)) return
        when (a) {
            Action.KICK -> kickQueued = strike
            Action.WHERE -> {
                stats.where += 1
                say(Line(whereLine(), Priority.HIGH, key = "where"))
            }
            Action.DEFEND, Action.TACKLE -> checkNotNull(world).let { w -> a.longPass(w)?.let { kickQueued = it } ?: say(defend(w, a == Action.TACKLE, strings)) }
            Action.GIVE_UP -> endRound(Ending.GIVE_UP, strings.gaveUp)
        }
    }

    fun pause() {
        if (!running) return
        resumeTo = phase
        phase = Phase.PAUSED
    }

    fun resume() {
        if (phase != Phase.PAUSED) return
        phase = resumeTo
        world = world?.let { opening.goOn(it, standsStill) }
        say(Line(if (phase == Phase.BETWEEN && !afterGoal) strings.nextRound else whereLine(), Priority.HIGH, key = GUIDE_KEY))
    }
}
