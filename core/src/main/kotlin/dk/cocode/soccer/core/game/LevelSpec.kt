package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.ROUND_CAP

// What ends a round of a level: the player getting the ball, or a goal.
internal enum class End { TAKE, GOAL }

// drill: a stage of the speed drill, one round. match: the match, one round that goals do not end. duel: a match with an
// opponent. team: one with a teammate on each side. full: one with as many on each side as the player chose (#152), in two halves (#272).
// practice: turns of that kick, with an opponent's in between (#281).
internal class LevelSpec(
    val keeper: Boolean,
    val endsOn: End,
    val drill: Boolean = false,
    val match: Boolean = false,
    val duel: Boolean = false,
    val team: Boolean = false,
    val full: Boolean = false,
    val practice: Practice? = null,
) {
    val waits: Boolean get() = drill || duel // nothing moves before the player's first move
    val rounds: Int get() = if (drill || match) 1 else if (practice != null) PRACTICE_TURNS else ROUNDS

    // How long a round lasts. minutes: what the player chose for the full match (#273). from: the one that goes on (#280).
    fun halves(minutes: Int, from: KeptMatch? = null) = when {
        full -> Halves(minutes * MINUTE.toDouble(), two = true, from)
        match -> Halves(MATCH_SECONDS, two = false)
        practice != null -> Halves(TURN_SECONDS, two = false)
        else -> Halves(ROUND_CAP, two = false)
    }
}

private val TRIAL = listOf(
    LevelSpec(keeper = false, endsOn = End.TAKE),
    LevelSpec(keeper = false, endsOn = End.GOAL),
    LevelSpec(keeper = true, endsOn = End.GOAL),
)
private val LEVELS = TRIAL + List(DRILL_STAGES) { LevelSpec(keeper = false, endsOn = End.TAKE, drill = true) } +
    LevelSpec(keeper = true, endsOn = End.GOAL, match = true) +
    LevelSpec(keeper = true, endsOn = End.GOAL, match = true, duel = true) +
    LevelSpec(keeper = true, endsOn = End.GOAL, match = true, duel = true, team = true) +
    LevelSpec(keeper = true, endsOn = End.GOAL, match = true, duel = true, full = true) +
    Practice.entries.map { LevelSpec(keeper = true, endsOn = End.GOAL, duel = true, practice = it) }

// The level a drill stage (from 1) is played as, and back.
fun drillLevel(stage: Int): Int = TRIAL.size + stage
internal fun stageOf(level: Int): Int = level - TRIAL.size

// Whether a level is a stage of the speed drill.
fun isDrill(level: Int): Boolean = levelSpec(level).drill

// How many levels there are, numbered from 1. The matches and the practice come last: the numbers of the others are in the kept records.
val LEVEL_COUNT: Int = LEVELS.size
val FULL_LEVEL: Int = LEVEL_COUNT - Practice.entries.size
val TEAM_LEVEL: Int = FULL_LEVEL - 1
val DUEL_LEVEL: Int = FULL_LEVEL - 2
val MATCH_LEVEL: Int = FULL_LEVEL - 3

// The level a kind of practice is played as, and whether a level is one.
fun practiceLevel(kind: Practice): Int = FULL_LEVEL + 1 + kind.ordinal
fun isPractice(level: Int): Boolean = levelSpec(level).practice != null

internal fun levelSpec(level: Int): LevelSpec = LEVELS[level - 1]
