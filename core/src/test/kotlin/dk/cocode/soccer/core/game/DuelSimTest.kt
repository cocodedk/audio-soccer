package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.cues.dirOf
import dk.cocode.soccer.core.cues.SideWord
import dk.cocode.soccer.core.cues.lineUpWord
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.dist
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val FRAME = 1.0 / 60

// Whole one-against-one matches (#111), played by a simulated player who follows the spoken words to the ball, hearing each a
// moment late, runs with it to the goal and shoots.
class DuelSimTest {
    private class Score(val mine: Int, val theirs: Int)

    private fun play(seed: Int, delay: Int, strength: Strength = Strength.MEDIUM, level: Int = DUEL_LEVEL, passes: Boolean = false): Score {
        val h = GameHarness(seed, strength = strength)
        h.game.startLevel(level)
        val heard = ArrayDeque<SideWord>()
        var word: SideWord? = null
        var frames = 0
        while (h.done.isEmpty() && frames++ < 60_000) {
            val w = h.world
            word = lineUpWord(w.player, w.ball, word).also(heard::addLast)
            val late = if (heard.size > delay) heard.removeFirst() else SideWord.AHEAD
            val dir = when {
                !w.hasBall -> dirOf.getValue(late)
                passes && w.rivals.any { dist(it.pos, w.player) < 4 } && w.mates.single().pos.x > w.ball.x + 3 -> {
                    h.game.action(Action.KICK)
                    dirOf.getValue(if (w.mates.single().pos.y < w.ball.y) SideWord.LEFT else SideWord.RIGHT)
                }
                w.setPiece -> dirOf.getValue(SideWord.AHEAD).also { h.game.action(Action.KICK) }
                w.ball.x > 50 -> { h.game.action(Action.KICK); dirOf.getValue(SideWord.RIGHT) } // across the keeper
                w.ball.y < 12.2 -> dirOf.getValue(SideWord.RIGHT)
                w.ball.y > 13.8 -> dirOf.getValue(SideWord.LEFT)
                else -> dirOf.getValue(SideWord.AHEAD)
            }
            h.game.update(FRAME, dir)
        }
        val s = h.done.single().rounds.single()
        return Score(s.goals, s.conceded)
    }

    // delay is in frames: 0.6 and 0.8 seconds.
    @Test
    fun bothSidesScoreAndNeitherAlwaysWins() {
        val scores = listOf(36, 48).flatMap { delay -> (1..40).map { play(it, delay) } }
        val won = scores.count { it.mine > it.theirs }
        val lost = scores.count { it.mine < it.theirs }
        assertTrue(won in 16..64 && lost in 16..64, "won $won and lost $lost of ${scores.size}")
        assertTrue(scores.sumOf { it.mine } > 30 && scores.sumOf { it.theirs } > 30)
    }

    @Test
    fun theStrongerHeIsTheMoreOfTheGoalsAreHis() {
        val margins = Strength.entries.map { strength -> (1..40).map { play(it, 36, strength) }.sumOf { it.mine - it.theirs } }
        assertTrue(margins[0] > margins[1] + 10 && margins[1] > margins[2] + 20, "$margins")
    }

    // This player passes whenever an opponent is near, open teammate or not. Over 400 matches a setting that cost him about a goal a
    // match, since a saved shot no longer comes back to the teammate in front of the goal (#143). These 60 only guard against two.
    @Test
    fun inTwoAgainstTwoBothSidesScoreAndPassingBlindlyCostsLittle() {
        fun margin(passes: Boolean) = listOf(18, 36).flatMap { delay -> (1..30).map { play(it, delay, level = TEAM_LEVEL, passes = passes) } }
            .also { scores -> assertTrue(scores.sumOf { it.mine } > 60 && scores.sumOf { it.theirs } > 60) }
            .sumOf { it.mine - it.theirs }
        val (alone, passing) = margin(passes = false) to margin(passes = true)
        assertTrue(passing > alone - 120, "$passing with passes, $alone without")
    }
}
