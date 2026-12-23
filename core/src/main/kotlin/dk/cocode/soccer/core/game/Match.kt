package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.text.GameStrings
import kotlin.math.roundToInt

// The match (#40, the first part of #103): one player against an automatic keeper, scoring as many goals as they can in five
// minutes. It is one round of a level of its own, open from the start. A goal does not end it: after a short pause the player
// has the ball in their own half again, and the clock goes on with their first move.

internal const val MATCH_SECONDS = 300.0 // of play: the clock stands still from a goal to the first move after it
private const val MINUTE = 60

internal fun timeLeft(time: Double, s: GameStrings): String {
    val left = (MATCH_SECONDS - time).roundToInt().coerceAtLeast(0)
    return s.timeLeft(left / MINUTE, left % MINUTE)
}

// A finished match: its goals, with "New record: 3 goals." when there were never as many, and the records it leaves.
internal fun matchResult(level: Int, rounds: List<RoundStats>, before: Records, s: GameStrings): LevelResult {
    val goals = rounds.single().goals
    val over = s.matchOver(s.goals(goals))
    if (goals <= before.mostGoals) return LevelResult(level, rounds, over, before)
    return LevelResult(level, rounds, "$over ${s.newGoalRecord(s.goals(goals))}", before.copy(mostGoals = goals))
}
