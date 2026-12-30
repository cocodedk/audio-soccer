package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.Strike
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.text.Lang
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs
import kotlin.math.sign

private const val STRONG = 24.0 // m/s

// Practising free kicks, corners and penalties, the player's and an opponent's in turn (#281).
class PracticeTest {
    private fun started(kind: Practice, seed: Int = 1) = GameHarness(seed).also { it.game.startLevel(practiceLevel(kind)) }

    // Ends the turn in play: with a shot when it is the player's, else with a tap and a run to the ball's line.
    private fun GameHarness.playTurn() {
        val turn = game.round
        game.action(Action.KICK, Strike(STRONG))
        var frames = 0
        while (game.phase == Phase.PLAY && frames++ < 1000) {
            val off = world.ball.y - world.player.y
            tick(0.05, if (world.guards && abs(off) > 0.2) Vec(0.0, sign(off)) else Vec.ZERO)
        }
        assertEquals(turn to Phase.BETWEEN, game.round to game.phase)
        nextRound()
    }

    @Test
    fun theTurnsAreThePlayersAndAnOpponentsAndTheScoreIsSaidAtTheEnd() {
        for (kind in Practice.entries) {
            val h = started(kind)
            repeat(PRACTICE_TURNS) {
                assertEquals(isOurTurn(it + 1), h.world.hasBall)
                assertEquals(!isOurTurn(it + 1), h.world.rivalsHaveBall && h.world.guards && h.game.waitsForTap)
                h.playTurn()
            }
            val rounds = h.done.single().rounds
            assertEquals(PRACTICE_TURNS, rounds.size)
            assertEquals("The practice is over. You ${rounds.sumOf { it.goals }}, opponent ${rounds.sumOf { it.conceded }}.", h.done.single().summary)
            assertEquals(Records(), h.done.single().records)
        }
    }

    @Test
    fun aFreeKickIsWithinReachOfTheGoalAndAPenaltyInFrontOfIt() {
        repeat(20) { seed ->
            val free = started(Practice.FREE_KICKS, seed).world.ball
            assertTrue(PITCH_L - free.x in 15.9..28.1 && free.y in 5.9..PITCH_W - 5.9)
            val w = started(Practice.PENALTIES, seed).world
            assertEquals(Vec(PITCH_L - 11, PITCH_W / 2), w.ball)
            assertTrue((w.mates.map { it.pos } + w.rivals.map { it.pos }).all { it.x == PITCH_L / 2 })
        }
    }

    @Test
    fun theOpponentKicksAMomentAfterTheTapAndNotBefore() {
        val h = started(Practice.PENALTIES)
        h.playTurn()
        h.tick(3.0, LEFT)
        assertTrue(h.game.standsStill && h.world.rivalsHaveBall)
        h.game.action(Action.KICK)
        h.tick(READY_LEAST - 0.1)
        assertTrue(h.world.rivalsHaveBall && !h.game.waitsForTap)
        h.tick(READY_MOST)
        assertFalse(h.world.rivalsHaveBall)
    }

    @Test
    fun aBallThePlayerStopsAsTheGoalkeeperWinsTheTurn() {
        val h = started(Practice.PENALTIES)
        h.playTurn()
        h.game.action(Action.KICK)
        while (h.world.rivalsHaveBall) h.tick(0.05)
        h.place(Vec(1.5, PITCH_W / 2), Vec(2.6, PITCH_W / 2), Vec(-STRONG, 0.0))
        h.tick(0.1)
        assertEquals(Ending.SUCCESS, h.game.rounds.last().ending)
        assertTrue(h.texts().last().startsWith("You stopped the ball! You "))
    }

    @Test
    fun whoseKickItIsAndWhatToDoAreSaidAndHowToAimOnlyAtTheFirst() {
        val h = started(Practice.PENALTIES)
        val first = "Kick 1 of 10. Your penalty. Goal, 11 metres, straight ahead. Hold left or right to aim. Hold the shot button longer for a stronger shot."
        assertEquals(first, h.texts().single())
        h.playTurn()
        assertTrue(h.texts().last().startsWith("Kick 2 of 10. Your opponent's penalty. Ball 12 o'clock, "))
        assertTrue(h.texts().last().endsWith(h.strings.guardHint))
        h.game.action(Action.WHERE)
        assertTrue(h.texts().last().startsWith("Kick 2 of 10. "))
        h.playTurn()
        assertEquals("Kick 3 of 10. Your penalty. Goal, 11 metres, straight ahead.", h.texts().last())
        assertTrue(started(Practice.CORNERS).texts().single().startsWith("Kick 1 of 10. Your corner. ${h.strings.crossHint}"))
        assertTrue(started(Practice.FREE_KICKS).texts().single().contains("A short press of the shot button passes"))
    }

    @Test
    fun itIsSaidInPersianToo() {
        for (kind in Practice.entries) {
            val h = GameHarness(lang = Lang.FA).also { it.game.startLevel(practiceLevel(kind)) }
            assertTrue(h.texts().single().endsWith(h.strings.aimHint(kind)))
            assertTrue(h.strings.turn(1, PRACTICE_TURNS, kind, ours = true).startsWith("ضربهٔ ۱ از ۱۰. "))
        }
    }

    @Test
    fun aTurnThatComesToNothingIsOverByItself() {
        val h = started(Practice.FREE_KICKS)
        h.tick(TURN_SECONDS + 5, UP) // the arrows only aim, so nothing has begun
        assertEquals(1 to Phase.PLAY, h.game.round to h.game.phase)
        h.game.action(Action.KICK)
        h.tick(0.05)
        h.world.rivals = emptyList()
        h.place(Vec(5.0, 5.0), Vec(20.0, 5.0)) // no opponent is left to get the ball
        h.tick(TURN_SECONDS)
        assertEquals("No goal. You 0, opponent 0.", h.texts().last())
        h.nextRound()
        assertEquals(2, h.game.round)
    }

    @Test
    fun aKickOfTheOpponentsGivenUpBeforeTheTapLeavesThePlayersNextOneAlone() {
        val h = started(Practice.PENALTIES)
        h.playTurn()
        h.game.action(Action.GIVE_UP)
        h.nextRound()
        assertFalse(h.game.waitsForTap)
        h.kick()
        assertTrue(h.world.shot && !h.world.hasBall)
    }

    @Test
    fun aKeeperWhoKicksTheBallAwayEndsAKick() {
        val s = GameHarness().strings
        assertEquals(listOf(s.noGoal, s.noGoal), listOf(true, false).map { turnEnd(Event.Clear(0.0, 0.0, own = !it), ours = it, s) })
    }

    @Test
    fun aKickIsNamedInAnEmailToUs() {
        assertEquals(listOf("free kicks, kick 3", "corners, kick 1", "penalties, kick 10"), listOf(18 to 3, 19 to 1, 20 to 10).map { (l, r) -> roundTitle(l, r) })
    }
}
