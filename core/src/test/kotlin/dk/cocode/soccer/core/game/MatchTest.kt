package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.GOAL
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.gameStrings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The match (#40): five minutes against the keeper, and goals that do not end it.
class MatchTest {
    private val h = GameHarness()

    // A ball rolling over the line beside the keeper.
    private fun score() {
        h.place(Vec(50.0, GOAL.y), Vec(59.5, GOAL.y + 1.8), Vec(12.0, 0.0))
        h.world.hasBall = false
        h.world.keeper!!.pos = Vec(h.world.keeper!!.pos.x, GOAL.y - 1.5)
        h.tick(0.3)
    }

    @Test
    fun aGoalCountsAndPlayGoesOnFromTheOwnHalfWithTheClockWaitingForTheFirstMove() {
        h.game.startLevel(MATCH_LEVEL)
        assertEquals("Match. You have five minutes. Score as many goals as you can.", h.texts().last())
        h.tick(30.0, DOWN)
        val before = h.world
        assertNotNull(before.keeper)
        score()
        assertEquals("Goal!", h.texts().last())
        assertEquals(Phase.BETWEEN, h.game.phase)
        assertEquals(1, h.wins)
        h.nextRound()
        assertEquals(Phase.PLAY, h.game.phase)
        assertNotSame(before, h.world)
        assertTrue(h.world.hasBall && h.world.player.x < 30)
        assertEquals("So far 1 goal. 4 minutes 30 seconds left.", h.texts().last())
        val time = h.game.time
        h.tick(5.0)
        assertEquals(time, h.game.time)
        score()
        assertEquals("Goal!", h.texts().last())
        assertTrue(h.game.rounds.isEmpty() && h.done.isEmpty())
    }

    @Test
    fun itEndsAfterFiveMinutesWithTheGoalsAndANewRecord() {
        h.game.startLevel(MATCH_LEVEL)
        score()
        h.nextRound()
        h.tick(299.0, DOWN)
        assertEquals(Phase.PLAY, h.game.phase)
        h.tick(1.5, DOWN)
        assertEquals("Time is up.", h.texts().last())
        h.nextRound()
        val result = h.done.single()
        assertEquals("Match over: 1 goal. New record: 1 goal.", result.summary)
        assertEquals(Records(mostGoals = 1), result.records)
        assertEquals(1, result.rounds.single().goals)
    }

    @Test
    fun aGoalAsTimeRunsOutCountsAndNoKickOffFollows() {
        h.game.startLevel(MATCH_LEVEL)
        h.tick(1.0, DOWN)
        h.game.stats.time = MATCH_SECONDS - 0.01
        score()
        h.game.stats.time = MATCH_SECONDS
        h.nextRound()
        assertEquals(listOf("Goal!", "Time is up."), h.texts().takeLast(2))
        h.nextRound()
        assertEquals(1, h.done.single().rounds.single().goals)
    }

    @Test
    fun theWhereLineSaysTheGoalsAndTheTimeAlsoAfterAPauseThatFollowsAGoal() {
        h.game.startLevel(MATCH_LEVEL)
        h.game.action(Action.WHERE)
        assertTrue(h.texts().last().startsWith("So far no goals. 5 minutes left. "), h.texts().last())
        score()
        h.game.pause()
        h.game.resume()
        assertEquals("So far 1 goal. 5 minutes left.", h.texts().last())
        h.game.action(Action.KICK) // nothing to kick in the pause after a goal
        assertEquals(Phase.BETWEEN, h.game.phase)
        h.game.action(Action.GIVE_UP) // but the match can be given up in it
        h.nextRound()
        assertEquals("Match over: 1 goal. New record: 1 goal.", h.done.single().summary)
        h.game.action(Action.GIVE_UP) // and is over once
        assertEquals(Phase.IDLE, h.game.phase)
    }

    @Test
    fun onlyMoreGoalsThanEverAreARecordAndTheOptionSaysTheMost() {
        val en = gameStrings(Lang.EN)
        val fa = gameStrings(Lang.FA)
        val before = Records(mapOf(2 to 74), setOf(2), mostGoals = 3)
        fun played(goals: Int) = listOf(RoundStats(0.0, false, goals = goals))
        val same = levelResult(MATCH_LEVEL, played(3), before, en)
        assertEquals("Match over: 3 goals.", same.summary)
        assertEquals(before, same.records)
        assertEquals("مسابقه تمام شد: ۴ گل. رکورد جدید: ۴ گل.", levelResult(MATCH_LEVEL, played(4), before, fa).summary)
        assertEquals("مسابقه تمام شد: بدون گل.", levelResult(MATCH_LEVEL, played(0), Records(), fa).summary)
        assertEquals("Match. Best 3 goals.", levelOption(MATCH_LEVEL, "Match", before, en))
        assertEquals("Match", levelOption(MATCH_LEVEL, "Match", Records(), en))
        assertEquals("مسابقه. بهترین نتیجه ۳ گل.", levelOption(MATCH_LEVEL, "مسابقه", before, fa))
        val level = levelResult(2, listOf(RoundStats(0.0, false, time = 5.0, ending = Ending.SUCCESS)), before, en)
        assertEquals(3, level.records.mostGoals) // a level leaves the match's record alone
    }

    @Test
    fun theTimeLeftIsSaidInMinutesAndSeconds() {
        fun left(s: Double, lang: Lang = Lang.EN) = timeLeft(MATCH_SECONDS - s, Halves(MATCH_SECONDS, two = false), gameStrings(lang))
        assertEquals(listOf("2 minutes left.", "1 minute 1 second left.", "9 seconds left.", "0 seconds left."), listOf(120.0, 61.0, 9.0, -1.0).map { left(it) })
        assertEquals("۱ دقیقه و ۲۰ ثانیه مانده.", left(80.0, Lang.FA))
        assertEquals("۰ ثانیه مانده.", left(0.0, Lang.FA))
    }
}
