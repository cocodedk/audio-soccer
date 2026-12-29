package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.GOAL
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.seeded
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.gameStrings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The rules of the one-against-one match (#111): goals for both, who starts, and how it ends.
class DuelTest {
    private val h = GameHarness().apply { game.startLevel(DUEL_LEVEL) }

    // A ball rolling over a goal line beside its keeper, with the opponent far away.
    private fun score(mine: Boolean) {
        val w = h.world
        h.place(Vec(30.0, 2.0), Vec(if (mine) 59.5 else 0.5, GOAL.y + 1.8), Vec(if (mine) 12.0 else -12.0, 0.0))
        w.hasBall = false
        w.rivals.single().hasBall = false
        w.rivals.single().pos = Vec(30.0, 28.0)
        for (k in listOf(w.keeper!!, w.ownKeeper!!)) k.pos = Vec(k.pos.x, GOAL.y - 1.5)
        h.tick(0.3, LEFT)
    }

    @Test
    fun nothingMovesBeforeThePlayerDoes() {
        assertEquals("One against one. You have five minutes. Score more goals than your opponent.", h.texts().last())
        val at = h.world.rivals.single().pos
        h.tick(2.0)
        assertEquals(at, h.world.rivals.single().pos)
        h.tick(0.5, UP)
        assertTrue(at != h.world.rivals.single().pos)
    }

    @Test
    fun bothSidesGoalsCountAndTheOneWhoConcededStarts() {
        score(mine = true)
        assertEquals("Goal!", h.texts().last())
        assertEquals(1, h.wins)
        h.nextRound()
        assertEquals("You 1, opponent 0. 5 minutes left.", h.texts().last())
        assertTrue(!h.world.hasBall && h.world.rivals.single().hasBall)
        score(mine = false)
        assertEquals("Goal for your opponent!", h.texts().last())
        assertEquals(1, h.wins) // no fanfare for his
        h.nextRound()
        assertTrue(h.world.hasBall && !h.world.rivals.single().hasBall)
        h.game.action(Action.WHERE)
        val where = h.texts().last()
        assertTrue(where.startsWith("You 1, opponent 1. ") && " Opponent " in where, where)
        h.game.action(Action.GIVE_UP)
        h.nextRound()
        val result = h.done.single()
        assertEquals("Match over. A draw, 1 to 1.", result.summary)
        assertEquals(Records(), result.records) // the most goals are the other match's
    }

    @Test
    fun itSaysWhoWon() {
        fun over(lang: Lang) = listOf(2 to 1, 1 to 1, 0 to 1).map { (mine, his) ->
            levelResult(DUEL_LEVEL, listOf(RoundStats(0.0, false, goals = mine, conceded = his)), Records(), gameStrings(lang)).summary
        }
        assertEquals(listOf("Match over. You won 2 to 1.", "Match over. A draw, 1 to 1.", "Match over. You lost 0 to 1."), over(Lang.EN))
        assertEquals(listOf("شما ۲ بر ۱ بردید.", "۱ بر ۱ مساوی شد.", "شما ۰ بر ۱ باختید.").map { "مسابقه تمام شد. $it" }, over(Lang.FA))
        val fa = gameStrings(Lang.FA)
        assertEquals("شما ۰، حریف ۱. ۵ دقیقه مانده.", standing(DUEL_LEVEL, RoundStats(0.0, false, conceded = 1), levelSpec(DUEL_LEVEL).halves(MATCH_LENGTH), fa))
        assertEquals("حریف ساعت ۳.", fa.whereRival("ساعت 3"))
    }

    @Test
    fun aSaveIsSaidForTheKeeperWhoMadeItAndOnlyTheOthersCount() {
        val w = h.world
        h.place(Vec(30.0, 2.0), Vec(0.5, GOAL.y), Vec(-12.0, 0.0))
        w.hasBall = false
        w.rivals.single().pos = Vec(30.0, 28.0)
        h.tick(0.2, LEFT)
        assertTrue("Your keeper saved it!" in h.texts(), h.texts().toString())
        assertEquals(0, h.game.stats.saves)
    }

    @Test
    fun bothStartInTheirOwnHalvesInsideTheBoards() {
        for (seed in 1..50) for (starts in listOf(true, false)) {
            val s = duelSetup(starts, seeded(seed))
            assertTrue(s.player.x < 30 && s.rivals.single().pos.x > 30 && listOf(s.player, s.rivals.single().pos).all { it.y in 6.0..24.0 })
            assertEquals(starts, s.rivals.single().hasBall)
            assertEquals(!starts, s.hasBall)
        }
    }
}
