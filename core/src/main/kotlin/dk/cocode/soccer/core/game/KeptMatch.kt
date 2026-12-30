package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.TEAM_SIZES
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.text.GameStrings

private const val PARTS = " " // between the parts of a kept match

// A full match the player left in a pause, to go on with later (the tester, #280): how many are on each side, how long it is, the score, the
// time played, which part of it that is and when that part ends, and whether the player's side has the ball. Where everybody stood is not
// kept: it goes on with a kick-off for the side that had the ball.
data class KeptMatch(
    val size: Int,
    val minutes: Int,
    val goals: Int,
    val conceded: Int,
    val time: Double,
    val part: Part,
    val ends: Double,
    val ours: Boolean,
) {
    fun encode(): String = listOf(size, minutes, goals, conceded, time, part, ends, ours).joinToString(PARTS)

    // The score and the time left, for the item that goes on with it.
    fun standing(s: GameStrings): String =
        "${s.score(goals, conceded)} ${timeLeft(time, levelSpec(FULL_LEVEL).halves(minutes, this), s)}"

    companion object {
        // The match kept by encode, or null when there is none or it cannot be read.
        fun decode(line: String?): KeptMatch? = runCatching {
            val p = checkNotNull(line).split(PARTS)
            KeptMatch(p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toDouble(), Part.valueOf(p[5]), p[6].toDouble(), p[7].toBooleanStrict())
                .also { check(it.size in TEAM_SIZES && it.minutes in MATCH_LENGTHS && it.part != Part.WHOLE && minOf(it.goals, it.conceded) >= 0 && listOf(it.time, it.ends).all { t -> t.isFinite() && t >= 0 }) }
        }.getOrNull()
    }
}

// The match in play as it is now. who has the ball next: the one who kicks off, or the side that has it, or had it last.
internal fun Game.keep(kicksOff: Boolean?) =
    KeptMatch(sides().team.size, sides().minutes, stats.goals, stats.conceded, stats.time, halves.part, halves.ends, ours = kicksOff ?: checkNotNull(world).isOurs())

private fun World.isOurs(): Boolean = oursHaveBall || lastOurs && !rivalsHaveBall
