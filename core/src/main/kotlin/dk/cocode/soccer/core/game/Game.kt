package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.Restart
import dk.cocode.soccer.core.sim.Strike
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.arrange
import dk.cocode.soccer.core.sim.tenths
import dk.cocode.soccer.core.speech.Line
import dk.cocode.soccer.core.speech.Priority
import dk.cocode.soccer.core.text.GameStrings
import kotlin.random.Random

private const val BETWEEN_ROUNDS = 3.0 // pause between rounds, seconds
private const val MAX_FRAME = 0.05 // a longer frame (a stall) is stepped as this long, so the physics never skips
private const val LONG_WAIT_MS = 20000L // the level summary may wait this long behind other lines

// One play session: level and round flow, the world step, and the world events turned into stats and spoken lines. Sound, cues and
// drawing are the shell's: update() hands back the events of the frame. The shell clears the speech queue before startLevel and on a pause.
class Game(
    private val rand: Random,
    internal val strings: GameStrings,
    private val say: (Line) -> Unit,
    private val onLevelDone: (LevelResult) -> Unit,
    private val records: Records, // the player's, as the level starts
    internal val sides: () -> Sides, // in the matches with an opponent, as the player has chosen now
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

    val running: Boolean get() = phase == Phase.PLAY || phase == Phase.BETWEEN // a round is on, or the pause after one, after a goal or at half-time runs down
    val time: Double get() = stats.time
    val standsStill: Boolean get() = !clock.runs && levelSpec(level).duel // a match with an opponent waits for the player's move
    val waitsForTap: Boolean get() = phase == Phase.PLAY && clock.waitsForTap // and after half-time, once its break is over, for a tap

    // The paused full match, to go on with later (#280); none once it is over.
    val kept: KeptMatch? get() = if (!levelSpec(level).full || closed.size == round) null else keep(kicksOff = if (resumeTo == Phase.BETWEEN) !rivalNext else null)

    // The round in play (its counters are live), and the rounds of this level closed so far.
    internal var stats = RoundStats(startDist = 0.0, startBehind = false) // a blank one until the first round
        private set
    private val closed = mutableListOf<RoundStats>()
    internal val rounds: List<RoundStats> get() = closed

    private var wait = 0.0
    private var resumeTo = Phase.PLAY
    private val opening = Opening(sides)
    private var clock = Clock()
    internal var halves = Halves(0.0, two = false) // of the round
        private set
    private var rivalNext = false // who kicks off after the pause in the match: whoever conceded, or the opponents at half-time

    internal val goesOn: Boolean get() = phase == Phase.BETWEEN && closed.size < round // after a goal in the match, or at half-time

    private fun nextRound(from: KeptMatch? = null) {
        round += 1
        val theirs = from?.ours == false
        val start = startWorld(level, round, rand, theirs, sides().team)
        stats = newStats(start, from)
        halves = levelSpec(level).halves(sides().minutes, from)
        clock = Clock(ready = if (start.guards) rand.nextDouble(READY_LEAST, READY_MOST) else null)
        kickOff(opening.start(start) { startWorld(level, round, rand, theirs, it) }) { openingLine(from) }
    }

    private fun kickOff(start: World, still: Double = 0.0, text: (World) -> String) {
        world = start
        phase = Phase.PLAY
        clock.stop(still)
        say(Line(text(start), Priority.HIGH, key = GUIDE_KEY))
    }

    // from: the full match to go on with (#280).
    fun startLevel(n: Int, from: KeptMatch? = null) {
        level = n
        round = 0
        closed.clear()
        nextRound(from)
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
        rivalNext = mine
        breather(if (mine) strings.goal else strings.conceded, won = mine)
    }

    // Whether play stops because a half or the round is over. (Added time that begins after a goal is said by the kick-off.)
    private fun timeIsUp(events: MutableList<Event>): Boolean {
        val mark = halves.reached(stats.time, rand) ?: return false
        if (mark == Mark.ADDED) return false.also { if (phase == Phase.PLAY) say(Line(timeLeft(stats.time, halves, strings), Priority.HIGH)) }
        if (halves.two) events += Event.Whistle
        rivalNext = true
        if (mark == Mark.OVER) endRound(Ending.TIMEOUT, if (isPractice(level)) "${strings.noGoal} ${standing()}" else strings.timeUp) else breather(strings.halfTime(countLine(level, stats, strings)), won = false).also { clock.waitForTap() }
        return true
    }

    private fun finishLevel() {
        phase = Phase.IDLE
        val result = levelResult(level, closed.toList(), records, strings)
        say(Line(result.summary, Priority.HIGH, waitMs = LONG_WAIT_MS))
        onLevelDone(result)
    }

    // A turn of the practice is over (#281). It is won with a goal, or with a ball the player stopped as the goalkeeper.
    private fun endTurn(e: Event, text: String) {
        if (e is Event.Goal) stats.goals = 1 else if (e is Event.Conceded) stats.conceded = 1
        endRound(if (e is Event.Goal || e is Event.Take) Ending.SUCCESS else Ending.TIMEOUT, "$text ${standing()}")
    }

    private fun onEvent(e: Event, dir: Vec) { // dir: the direction held this step
        stats.count(e, dir)
        if (isPractice(level)) turnEnd(e, isOurTurn(round), strings)?.let { return endTurn(e, it) }
        when (e) {
            is Event.Take -> if (levelSpec(level).endsOn == End.TAKE) endRound(Ending.SUCCESS, strings.gotIt(tenths(stats.time)), left = e.x)
                else say(gotLine(e, levelSpec(level).duel, strings))
            is Event.Goal, is Event.Conceded -> goal(mine = e is Event.Goal)
            // At the player's own end it ends a round of the drill. Beside the goal (levels 2 and 3) a shot counts as wide, and is called.
            is Event.EndWall -> if (levelSpec(level).drill && e.x == 0.0) endRound(Ending.TIMEOUT, strings.ballPast)
                else if (levelSpec(level).endsOn == End.GOAL && e.x == PITCH_L) say(wideLine(e, strings))
            is Event.Change -> hush()
            is Event.Out -> checkNotNull(world).let { w -> kickOff(opening.start { restart(w.arrange(it), e, rand) }, still = if (e.restart == Restart.FREE_KICK) FOUL_STOPS else 0.0) { outText(standing(), e, it, strings) } }
            else -> Unit
        }
        eventLine(e, strings, checkNotNull(world).crowded)?.let(say)
    }

    private fun play(dt: Double, dir: Vec, events: MutableList<Event>) {
        val w = checkNotNull(world)
        clock.update(dt, dir, aims = w.setPiece)
        if (clock.runs) stats.time += dt else if (levelSpec(level).waits) return
        w.frame(dt, dir, clock.takeKick()) { e ->
            events += e
            onEvent(e, dir)
            phase == Phase.PLAY && world === w
        }
        if (phase == Phase.PLAY) timeIsUp(events)
    }

    // Advances the game by one frame of dt seconds with the direction dir held; returns the world events of the frame.
    fun update(dt: Double, dir: Vec): List<Event> {
        val events = mutableListOf<Event>()
        val frame = dt.coerceIn(0.0, MAX_FRAME)
        if (phase == Phase.PLAY) play(frame, dir, events)
        else if (phase == Phase.BETWEEN) {
            wait -= frame
            if (wait <= 0) when {
                goesOn -> if (!timeIsUp(events)) kickOff(opening.start { setupRound(level, rand, rivalNext, it).toWorld() }) { standing() }
                moreRounds(level, closed) -> nextRound()
                else -> finishLevel()
            }
        }
        return events
    }

    fun action(a: Action, strike: Strike = Strike()) {
        if (phase != Phase.PLAY && !(a == Action.GIVE_UP && goesOn)) return
        when (a) {
            Action.KICK -> clock.kick(strike)
            Action.WHERE -> say(Line(whereLine(), Priority.HIGH, key = "where")).also { stats.where += 1 }
            Action.DEFEND, Action.TACKLE -> checkNotNull(world).let { w -> a.longPass(w)?.let(clock::kick) ?: say(defend(w, a == Action.TACKLE, strings)) }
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
        say(Line(if (phase == Phase.BETWEEN && !goesOn) strings.nextRound else whereLine(), Priority.HIGH, key = GUIDE_KEY))
    }
}
