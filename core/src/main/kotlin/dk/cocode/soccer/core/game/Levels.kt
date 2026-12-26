package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.DRIBBLE_DIST
import dk.cocode.soccer.core.sim.GOAL
import dk.cocode.soccer.core.sim.KEEPER_X
import dk.cocode.soccer.core.sim.Keeper
import dk.cocode.soccer.core.sim.KickRecord
import dk.cocode.soccer.core.sim.Mate
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.PLAYER_SPEED
import dk.cocode.soccer.core.sim.ROUND_CAP
import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.closeKicks
import dk.cocode.soccer.core.sim.createWorld
import dk.cocode.soccer.core.sim.dist
import dk.cocode.soccer.core.sim.tenths
import dk.cocode.soccer.core.text.GameStrings
import dk.cocode.soccer.core.text.metresText
import kotlin.random.Random

// Levels, round setup, per-round stats and the lines spoken at the start and end of a level, from
// prototype/js/levels.js. Not ported: the win word (it is for the trial's copied report). All but what the shell needs
// (ROUNDS and the result types) is internal to :core.

const val ROUNDS = 3

// The key of the round's start line and the resume line: the shell lets a tap or a run cut them off (#55).
const val GUIDE_KEY = "round-guide" // not "guide": the cues use that for the aiming call near the goal

// What ends a round of a level: the player getting the ball, or a goal.
internal enum class End { TAKE, GOAL }

// drill: a stage of the speed drill, one round. match: the match, one round that goals do not end. cap: the seconds of play
// after which a round ends. duel: a match with an opponent. team: one with a teammate on each side.
internal class LevelSpec(
    val keeper: Boolean,
    val endsOn: End,
    val drill: Boolean = false,
    val match: Boolean = false,
    val duel: Boolean = false,
    val team: Boolean = false,
) {
    val waits: Boolean get() = drill || duel // nothing moves before the player's first move
    val rounds: Int get() = if (drill || match) 1 else ROUNDS
    val cap: Double get() = if (match) MATCH_SECONDS else ROUND_CAP
}

private val TRIAL = listOf(
    LevelSpec(keeper = false, endsOn = End.TAKE),
    LevelSpec(keeper = false, endsOn = End.GOAL),
    LevelSpec(keeper = true, endsOn = End.GOAL),
)
private val LEVELS = TRIAL + List(DRILL_STAGES) { LevelSpec(keeper = false, endsOn = End.TAKE, drill = true) } +
    LevelSpec(keeper = true, endsOn = End.GOAL, match = true) +
    LevelSpec(keeper = true, endsOn = End.GOAL, match = true, duel = true) +
    LevelSpec(keeper = true, endsOn = End.GOAL, match = true, duel = true, team = true)

// The level a drill stage (from 1) is played as, and back.
fun drillLevel(stage: Int): Int = TRIAL.size + stage
internal fun stageOf(level: Int): Int = level - TRIAL.size

// Whether a level is a stage of the speed drill.
fun isDrill(level: Int): Boolean = levelSpec(level).drill

// How many levels there are, numbered from 1. The matches come last: the numbers of the others are in the kept records.
val LEVEL_COUNT: Int = LEVELS.size
val TEAM_LEVEL: Int = LEVEL_COUNT
val DUEL_LEVEL: Int = LEVEL_COUNT - 1
val MATCH_LEVEL: Int = LEVEL_COUNT - 2

internal fun levelSpec(level: Int): LevelSpec = LEVELS[level - 1]

internal class RoundSetup(
    val player: Vec,
    val ball: Vec,
    val hasBall: Boolean,
    val keeper: Boolean,
    val ballVel: Vec = Vec.ZERO,
    val speed: Double = PLAYER_SPEED,
    val rolls: Boolean = false,
    val reach: Double = DRIBBLE_DIST,
    val rivals: List<Rival> = emptyList(),
    val mates: List<Mate> = emptyList(),
)

internal fun RoundSetup.toWorld(): World = createWorld(player, ball, hasBall, keeper).also {
    it.ballVel = ballVel
    it.speed = speed
    it.rolls = rolls
    it.reach = reach
    it.rivals = rivals
    it.mates = mates
    rivals.firstOrNull()?.let { rival ->
        it.keeper = Keeper(Vec(KEEPER_X, GOAL.y), match = rival.rand)
        it.ownKeeper = Keeper(Vec(PITCH_L - KEEPER_X, GOAL.y), match = rival.rand)
    }
}

// Starting positions for one round, drawn in the trial's order. Level 1: player and a still ball at least 15 m apart.
// Levels 2 and 3, and the match: the player starts with the ball somewhere in their own half. The drill's stages: see drillSetup.
private const val PLAYER_EDGE = 3.0 // level 1: the player starts at least this far from every edge
private const val BALL_EDGE = 2.0 // and the ball this far
private const val MIN_GAP = 15.0 // with at least this much between them
internal const val START_LOW = 6.0 // levels 2 and 3: x and y between these, in the player's own half
internal const val START_HIGH = 24.0

// rivalStarts: in the one-against-one match, the opponent has the ball.
internal fun setupRound(level: Int, rand: Random, rivalStarts: Boolean = false): RoundSetup {
    if (levelSpec(level).duel) return duelSetup(rivalStarts, rand, levelSpec(level).team)
    if (levelSpec(level).drill) return drillSetup(stageOf(level), rand)
    if (level == 1) {
        val player = Vec(rand.nextDouble(PLAYER_EDGE, PITCH_L - PLAYER_EDGE), rand.nextDouble(PLAYER_EDGE, PITCH_W - PLAYER_EDGE))
        var ball: Vec
        do {
            ball = Vec(rand.nextDouble(BALL_EDGE, PITCH_L - BALL_EDGE), rand.nextDouble(BALL_EDGE, PITCH_W - BALL_EDGE))
        } while (dist(ball, player) < MIN_GAP)
        return RoundSetup(player, ball, hasBall = false, keeper = false)
    }
    val player = Vec(rand.nextDouble(START_LOW, START_HIGH), rand.nextDouble(START_LOW, START_HIGH))
    return RoundSetup(player, Vec(player.x + 0.5, player.y), hasBall = true, keeper = levelSpec(level).keeper)
}

// One round's record. startDist and startBehind describe where the ball was at the start (they matter in level 1;
// in levels 2 and 3 the player starts with the ball). shots: one record per kick. ending and efficiency are set when
// the round is closed (closeStats); anything but SUCCESS counts as not found / not scored. left: how far from the player's
// own goal line the ball was taken, in metres, where taking it ends the round (the drill's result says it, #74). goals and
// conceded: the match's, so far.
data class RoundStats(
    val startDist: Double,
    val startBehind: Boolean,
    var time: Double = 0.0,
    var where: Int = 0,
    var bumps: Int = 0,
    var kicks: Int = 0,
    var wide: Int = 0,
    var saves: Int = 0,
    var shots: List<KickRecord> = emptyList(),
    val ending: Ending? = null,
    val efficiency: Double? = null,
    val left: Double = 0.0,
    var goals: Int = 0,
    var conceded: Int = 0,
) {
    val success: Boolean get() = ending == Ending.SUCCESS

    internal fun kicked(kick: KickRecord) {
        kicks += 1
        shots += kick
    }
}

// How a round ended: won, given up (G), or the time cap (or, in the drill, the ball got past).
enum class Ending { SUCCESS, GIVE_UP, TIMEOUT }

// What a finished level hands the shell: its closed rounds, the summary line that was spoken and the records it leaves.
data class LevelResult(val level: Int, val rounds: List<RoundStats>, val summary: String, val records: Records)

// Another round follows while the level has rounds left.
internal fun moreRounds(level: Int, closed: List<RoundStats>): Boolean {
    return closed.size < levelSpec(level).rounds
}

internal fun newStats(setup: RoundSetup) = RoundStats(dist(setup.ball, setup.player), setup.ball.x < setup.player.x)

// The closed record of a round, a copy: anything but SUCCESS counts as not found / not scored and keeps the elapsed
// time. Level 1 efficiency = startDist / (PLAYER_SPEED x time): 1 means a straight run at full speed.
internal fun closeStats(level: Int, s: RoundStats, ending: Ending): RoundStats = s.copy(
    ending = ending,
    shots = closeKicks(s.shots),
    efficiency = if (level == 1 && ending == Ending.SUCCESS && s.time > 0) s.startDist / (PLAYER_SPEED * s.time) else null,
)

// The where line (G): the round, in the drill the stage or in the match the goals and the time left, then where things are.
internal fun whereLine(level: Int, round: Int, stats: RoundStats, place: String, s: GameStrings): String = when {
    levelSpec(level).drill -> s.stageIntro(stageOf(level), place)
    levelSpec(level).match -> "${countLine(level, stats, s)} ${timeLeft(stats.time, s)} $place"
    else -> s.whereRound(round, levelSpec(level).rounds, place)
}

// Spoken at the start of a round: the round and the task.
internal fun startLine(level: Int, round: Int, s: GameStrings): String = when {
    levelSpec(level).drill -> s.stageIntro(stageOf(level), s.drillTask)
    levelSpec(level).team -> s.teamIntro
    levelSpec(level).duel -> s.duelIntro
    levelSpec(level).match -> s.matchIntro
    else -> s.roundIntro(round, s.levelTask(level))
}

// "Level 1 done. Times: 12.4, not found, 10.2."
internal fun summarySpeech(level: Int, rounds: List<RoundStats>, s: GameStrings): String {
    if (levelSpec(level).drill) {
        val r = rounds.single()
        return if (r.success) s.stageStopped(stageOf(level), tenths(r.time), metresText(r.left, s)) else s.stageMissed(stageOf(level))
    }
    val list = rounds.joinToString(s.summarySep) { if (it.success) tenths(it.time) else s.levelMiss(level) }
    return s.summaryTimes(s.summaryDone(level), list)
}
