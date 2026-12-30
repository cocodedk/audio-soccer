package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.tenthsOf
import dk.cocode.soccer.core.sim.tenthsText
import dk.cocode.soccer.core.text.GameStrings

// What the player has done best, kept on the phone: for each level and drill stage its fastest won round in whole tenths of a second, the
// precision a time is spoken in, and the levels whose rounds were all won in one go (not a stage: it has one round); and the most goals in a match. The trial has no records.
data class Records(val best: Map<Int, Int> = emptyMap(), val allWon: Set<Int> = emptySet(), val mostGoals: Int = 0)

// A finished level: its summary line, with "New record: 7.4 seconds." when its best time fell (a level's first win counts)
// and "Every round won." when they were, and the records it leaves. Only won rounds count, and a time that sounds the
// same as the best does not beat it.
internal fun levelResult(level: Int, rounds: List<RoundStats>, before: Records, s: GameStrings): LevelResult {
    if (levelSpec(level).match) return matchResult(level, rounds, before, s)
    if (levelSpec(level).practice != null) return practiceResult(level, rounds, before, s)
    val fastest = rounds.filter { it.success }.minOfOrNull { tenthsOf(it.time) }
    val newBest = fastest?.takeIf { it < (before.best[level] ?: Int.MAX_VALUE) }
    val allWon = rounds.size > 1 && rounds.all { it.success }
    val records = before.copy(
        best = if (newBest == null) before.best else before.best + (level to newBest),
        allWon = if (allWon) before.allWon + level else before.allWon,
    )
    val news = listOfNotNull(newBest?.let { s.newRecord(tenthsText(it)) }, s.allWon.takeIf { allWon })
    return LevelResult(level, rounds, (listOf(summarySpeech(level, rounds, s)) + news).joinToString(" "), records)
}

// A level's option on the menu: its name, then its records, "Score a goal. Best 7.4 seconds. Every round won." Just the
// name while it has none.
fun levelOption(level: Int, name: String, records: Records, s: GameStrings): String {
    val best = records.best[level]?.let { s.bestTime(tenthsText(it)) }
    val most = s.mostGoals(s.goals(records.mostGoals)).takeIf { levelSpec(level).match && records.mostGoals > 0 }
    val extras = listOfNotNull(best, most, s.allWon.takeIf { level in records.allWon })
    return if (extras.isEmpty()) name else (listOf("$name.") + extras).joinToString(" ")
}
