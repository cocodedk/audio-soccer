package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.text.GameStrings
import dk.cocode.soccer.core.text.clockTo
import dk.cocode.soccer.core.text.guideText
import dk.cocode.soccer.core.text.whereText

// What a game says of how it stands.

// The score, and in a match the time left.
internal fun Game.standing(): String {
    if (levelSpec(level).practice != null) return practiceScore(if (rounds.size < round) rounds + stats else rounds, strings)
    return standing(level, stats, halves, strings) + if (waitsForTap) " ${strings.startHalf}" else ""
}

private fun practiceScore(turns: List<RoundStats>, s: GameStrings) = s.score(turns.sumOf { it.goals }, turns.sumOf { it.conceded })

internal fun practiceResult(level: Int, turns: List<RoundStats>, before: Records, s: GameStrings) =
    LevelResult(level, turns, s.practiceOver(practiceScore(turns, s)), before)

internal fun Game.whereLine(): String = when {
    goesOn -> standing()
    levelSpec(level).practice != null && standsStill -> turnLine(checkNotNull(levelSpec(level).practice))
    else -> whereLine(level, round, standing(), whereText(checkNotNull(world), strings), strings)
}

// Said as a round begins. from: the kept match that goes on (#280).
internal fun Game.openingLine(from: KeptMatch?): String {
    levelSpec(level).practice?.let { return turnLine(it) }
    return if (from == null) startLine(level, round, strings, sides().team.size, sides().minutes) else "${strings.goesOn(from.ours)} ${standing()}"
}

// Whose kick it is and where from. How to aim is said at the first.
private fun Game.turnLine(kind: Practice): String {
    val w = checkNotNull(world)
    val ours = isOurTurn(round)
    val where = when {
        !ours -> strings.whereBall(clockTo(w.player, w.ball, strings))
        kind == Practice.CORNERS -> strings.crossHint
        else -> strings.whereGuide(guideText(w.ball, strings))
    }
    val hint = strings.aimHint(kind).takeIf { round == 1 }
    return listOfNotNull(strings.turn(round, PRACTICE_TURNS, kind, ours), where, hint, strings.guardHint.takeIf { !ours }).joinToString(" ")
}
