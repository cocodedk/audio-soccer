package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Mate
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.text.GameStrings
import kotlin.math.roundToInt
import kotlin.random.Random

// The match (#40, the first part of #103): one player against an automatic keeper, scoring as many goals as they can in five
// minutes. It is one round of a level of its own, open from the start. A goal does not end it: after a short pause the player
// has the ball in their own half again, and the clock goes on with their first move.

// The one-against-one match (#111) is the same five minutes with an opponent, who starts with the ball after the player's goals.

internal const val MATCH_SECONDS = 300.0 // of play: the clock stands still from a goal to the first move after it
internal const val MINUTE = 60
internal const val DUEL_REACH = 1.2 // m: how near the player must come to take the ball, as in the speed drill (#66)
private const val RIVAL_X = 45.0 // where the opponent waits while the player starts with the ball
private const val RIVAL_BALL_X = 42.0 // and where he starts with it himself
private const val MATE_AHEAD = 8.0 // a teammate starts this far in front
internal const val FEET = 0.5 // m from the one who has the ball to the ball
private const val EDGE = 6.0 // both start at least this far from the side boards

// A kick-off of the one-against-one match, or, with team, of the two-against-two (#129): the teammates start ahead of the ball.
internal fun duelSetup(rivalStarts: Boolean, rand: Random, team: Boolean = false): RoundSetup {
    fun y() = rand.nextDouble(EDGE, PITCH_W - EDGE)
    val player = Vec(rand.nextDouble(START_LOW, START_HIGH), y())
    val rival = Rival(Vec(if (rivalStarts) RIVAL_BALL_X else RIVAL_X, y()), rand, hasBall = rivalStarts)
    val ball = if (rivalStarts) Vec(rival.pos.x - FEET, rival.pos.y) else Vec(player.x + FEET, player.y)
    val rivals = if (team) listOf(rival, Rival(Vec(RIVAL_X - MATE_AHEAD, y()), rand)) else listOf(rival)
    val mates = if (team) listOf(Mate(Vec(player.x + MATE_AHEAD, y()), rand)) else emptyList()
    return RoundSetup(player, ball, hasBall = !rivalStarts, keeper = false, reach = DUEL_REACH, rivals = rivals, mates = mates)
}

// How the match stands, said as play goes on after a goal or a ball that went out: the count and the time left (#184).
internal fun standing(level: Int, stats: RoundStats, halves: Halves, s: GameStrings) = "${countLine(level, stats, s)} ${timeLeft(stats.time, halves, s)}"

internal fun countLine(level: Int, stats: RoundStats, s: GameStrings) =
    if (levelSpec(level).duel) s.score(stats.goals, stats.conceded) else s.soFar(s.goals(stats.goals))

internal fun timeLeft(time: Double, halves: Halves, s: GameStrings): String {
    val left = halves.left(time).roundToInt().coerceAtLeast(0)
    return s.timeLeft(left / MINUTE, left % MINUTE, halves.part)
}

// A finished match: its goals, with "New record: 3 goals." when there were never as many, and the records it leaves.
internal fun matchResult(level: Int, rounds: List<RoundStats>, before: Records, s: GameStrings): LevelResult {
    val goals = rounds.single().goals
    if (levelSpec(level).duel) return LevelResult(level, rounds, s.duelOver(goals, rounds.single().conceded), before)
    val over = s.matchOver(s.goals(goals))
    if (goals <= before.mostGoals) return LevelResult(level, rounds, over, before)
    return LevelResult(level, rounds, "$over ${s.newGoalRecord(s.goals(goals))}", before.copy(mostGoals = goals))
}
