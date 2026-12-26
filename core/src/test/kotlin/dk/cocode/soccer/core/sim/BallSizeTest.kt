package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.toWorld
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// A ball of a real football's size, in the matches with an opponent (#163).
class BallSizeTest {
    // The ball there, moving that way at 3 m/s, with nobody near.
    private fun rolled(from: Vec, way: Vec, secs: Double): List<Event> {
        val w = duelSetup(rivalStarts = false, Always(0.9)).toWorld().also {
            it.player = Vec(30.0, 25.0)
            it.rivals.single().pos = Vec(30.0, 26.0)
            it.keeper?.pos = Vec(KEEPER_X, KEEPER_MAX_Y)
            it.hasBall = false
            it.ball = from
            it.ballVel = Vec(way.x * 3, way.y * 3)
        }
        return mutableListOf<Event>().also { events -> repeat((secs / DT).toInt()) { moveBall(w, DT, events) } }
    }

    @Test
    fun theBallIsOutOnlyWhenAllOfItIsOverTheLine() {
        val left = Vec(0.0, -1.0)
        assertFalse(rolled(Vec(20.0, 0.05), left, DT * 4).has<Event.Out>(), "its middle is over, the ball is not")
        assertTrue(rolled(Vec(20.0, 0.05), left, DT * 8).has<Event.Out>())
        assertTrue(rolled(Vec(20.0, PITCH_W - 0.05), Vec(0.0, 1.0), DT * 8).has<Event.Out>())
    }

    @Test
    fun soIsAGoalAtEitherEnd() {
        val at = Vec(PITCH_L - 0.05, 13.5)
        assertFalse(rolled(at, Vec(1.0, 0.0), DT * 4).has<Event.Goal>())
        assertTrue(rolled(at, Vec(1.0, 0.0), DT * 8).has<Event.Goal>())
        assertFalse(rolled(Vec(0.05, 13.0), Vec(-1.0, 0.0), DT * 4).has<Event.Conceded>())
        assertTrue(rolled(Vec(0.05, 13.0), Vec(-1.0, 0.0), DT * 8).has<Event.Conceded>())
    }

    @Test
    fun itTouchesAPostWithinItsOwnSizeAndThePosts() {
        val outcomes = listOf(0.16, 0.18, -0.18).map { lineOutcome(POST_LEFT + it, POST_TOUCH) }
        assertEquals(listOf(LineOutcome.POST, LineOutcome.GOAL, LineOutcome.WALL), outcomes)
        assertTrue(rolled(Vec(PITCH_L - 0.05, POST_LEFT + 0.1), Vec(1.0, 0.0), DT * 8).has<Event.Post>())
    }

    @Test
    fun aShotAtABallThatLiesOnTheGoalLineGoesOverIt() {
        assertTrue(shotAt(Vec(PITCH_L + 0.1, 10.0), PITCH_L, seeded(1)).x > 0)
        assertTrue(shotAt(Vec(-0.1, 10.0), 0.0, seeded(1)).x < 0)
        val aslant = Vec(0.05, -1.0)
        assertTrue(rolled(Vec(PITCH_L + 0.1, 13.5), aslant, DT * 12).has<Event.Goal>(), "it is judged where it is, not where it came from")
        assertTrue(rolled(Vec(-0.1, 13.5), Vec(-aslant.x, aslant.y), DT * 12).has<Event.Conceded>())
    }
}
