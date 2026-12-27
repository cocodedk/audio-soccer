package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.toWorld
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The player's teammate in the two-against-two match (#129).
class MateTest {
    private val right = Vec(0.0, 1.0)

    // The player has the ball at (20, 10), the opponent is far behind them, the teammate stands at his. share: see Always.
    private fun world(at: Vec, share: Double = 0.5) = duelSetup(rivalStarts = false, Always(share)).toWorld().also {
        it.player = Vec(20.0, 10.0)
        it.ball = Vec(20.5, 10.0)
        it.rivals.single().pos = Vec(1.0, 29.0)
        it.mates = listOf(Mate(at, Always(share)))
    }

    private fun mate(w: World) = w.mates.single()

    @Test
    fun heWaitsAheadWhereAKickToHisSideReachesHim() {
        val w = world(Vec(25.0, 20.0))
        run(w, 3.0)
        assertTrue(mate(w).pos.x > 30 && mate(w).pos.y > w.ball.y && !mate(w).moving)
        step(w, DT, right, kick = Strike())
        val events = run(w, 1.5)
        assertTrue(events.has<Event.MateTake>() && mate(w).hasBall)
    }

    @Test
    fun withTheBallHeRunsAtTheGoalAndShoots() {
        val w = world(Vec(45.0, 15.0))
        w.hasBall = false
        w.ball = Vec(45.5, 15.0)
        val events = run(w, 5.0)
        assertTrue(events.has<Event.MateTake>())
        val shot = events.ofType<Event.MateKick>().single()
        assertTrue(!shot.pass && shot.x > 53)
        assertFalse(w.hasBall)
    }

    @Test
    fun withAnOpponentCloseHePassesToThePlayerWhoCanTakeIt() {
        val w = world(Vec(35.0, 15.0))
        w.hasBall = false
        w.ball = Vec(35.5, 15.0)
        w.rivals.single().pos = Vec(37.5, 15.0)
        w.player = Vec(33.0, 6.0)
        val events = run(w, 4.0)
        assertTrue(events.ofType<Event.MateKick>().first().pass)
        assertTrue(events.has<Event.Take>(), "$events")
    }

    @Test
    fun heKeepsTheBallWhenThePlayerIsFarBehindOrMarked() {
        for ((player, marked) in listOf(Vec(20.0, 10.0) to false, Vec(33.0, 6.0) to true)) {
            val w = world(Vec(35.0, 15.0))
            w.hasBall = false
            mate(w).hasBall = true
            w.ball = Vec(35.5, 15.0)
            w.player = player
            w.rivals = listOf(Vec(37.5, 15.0), if (marked) Vec(34.0, 6.0) else Vec(1.0, 1.0)).map { Rival(it, Always(0.9)) }
            mate(w).move(w, DT, mutableListOf())
            assertTrue(mate(w).hasBall)
        }
    }

    @Test
    fun anOpponentTakesTheBallFromHimAndThePlayerCannot() {
        val w = world(Vec(35.0, 15.0), share = 0.1)
        w.hasBall = false
        mate(w).hasBall = true
        w.ball = Vec(35.5, 15.0)
        w.player = Vec(35.5, 15.5)
        step(w, DT)
        assertFalse(w.hasBall)
        w.rivals.single().pos = w.ball
        w.rivals.single().move(w, DT, mutableListOf())
        assertTrue(w.rivals.single().hasBall && !mate(w).hasBall)
        step(w, DT)
        assertFalse(mate(w).moving, "robbed a moment ago")
    }

    @Test
    fun heGoesForTheOpponentsBallOnlyWhenHeIsNearerThanThePlayer() {
        for ((at, goes) in listOf(Vec(40.0, 20.0) to true, Vec(5.0, 25.0) to false)) {
            val w = world(at)
            w.hasBall = false
            w.ball = Vec(35.0, 20.0)
            w.rivals.single().pos = Vec(35.5, 20.0)
            w.rivals.single().hasBall = true
            if (!goes) w.player = Vec(30.0, 20.0)
            mate(w).move(w, DT, mutableListOf())
            assertEquals(goes, mate(w).pos.x < at.x)
        }
    }
}
