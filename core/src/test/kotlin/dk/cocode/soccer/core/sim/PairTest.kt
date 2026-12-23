package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.toWorld
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The two opponents of the two-against-two match (#129), and the teammate's call.
class PairTest {
    private fun world(share: Double) = duelSetup(rivalStarts = false, Always(share), team = true).toWorld()

    @Test
    fun theNearerOneGoesForTheBallAndTheOtherWaitsForAPass() {
        val w = world(0.9)
        val (near, far) = w.rivals
        w.player = Vec(5.0, 5.0)
        checkNotNull(w.mate).pos = Vec(5.0, 25.0)
        w.hasBall = false
        w.ball = Vec(40.0, 10.0)
        near.pos = Vec(43.0, 10.0)
        far.pos = Vec(50.0, 25.0)
        run(w, 1.2)
        assertTrue(near.hasBall && !far.hasBall)
        assertTrue(far.pos.x < 50 && dist(far.pos, w.ball) > 5, "${far.pos}")
        far.pos = waitingAt(w.ball, 6.0)
        far.move(w, DT, mutableListOf())
        assertFalse(far.moving, "he stands where he waits")
    }

    // The near one takes a free ball with the player close by, his teammate far ahead. Whether he shot or passed then.
    private fun pressed(share: Double): List<Event.RivalKick> {
        val w = world(share)
        val (near, far) = w.rivals
        w.hasBall = false
        w.ball = Vec(40.0, 10.0)
        near.pos = Vec(40.5, 10.0)
        far.pos = Vec(28.0, 14.0)
        w.player = Vec(38.0, 10.0)
        w.rest = 5.0
        return run(w, 0.3).ofType<Event.RivalKick>()
    }

    @Test
    fun pressedHePassesHalfTheTimeAndHisTeammateGetsIt() {
        assertTrue(pressed(0.1).single().pass)
        assertEquals(emptyList<Event.RivalKick>(), pressed(0.9))
    }

    @Test
    fun theOneWhoStartsWithTheBallPassesToo() {
        val w = duelSetup(rivalStarts = true, Always(0.1), team = true).toWorld()
        w.player = w.rivals.first().pos
        w.rest = 5.0
        assertTrue(run(w, 0.3).ofType<Event.RivalKick>().single().pass)
    }

    @Test
    fun whoWaitsForAPassStandsStillWhileItComes() {
        val w = world(0.5)
        w.player = Vec(20.0, 10.0)
        w.ball = Vec(20.5, 10.0)
        w.hasBall = false
        w.ballVel = Vec(KICK_SPEED, 0.0)
        val mate = checkNotNull(w.mate)
        mate.pos = Vec(40.0, 13.0)
        w.rivals.last().pos = Vec(55.0, 25.0)
        w.rivals.first().pos = Vec(30.0, 25.0)
        step(w, DT)
        assertFalse(mate.moving || w.rivals.last().moving)
    }

    @Test
    fun nearTheGoalTheTeammateWaitsOnTheLineOfTheKick() {
        val at = waitingAt(Vec(48.0, 10.0), 54.0)
        close(54.0, at.x)
        close(10.0 + 6 * kotlin.math.tan(KICK_ANGLE), at.y)
    }

    @Test
    fun closeToTheGoalTheTeammateKeepsOutOfTheWayOfAShot() {
        for (x in listOf(50.0, 52.0, 54.0, 57.0)) {
            val w = world(0.5)
            w.player = Vec(x - 0.5, 14.0)
            w.ball = Vec(x, 14.0)
            w.rivals.forEach { it.pos = Vec(1.0, 29.0) }
            checkNotNull(w.mate).pos = waitingAt(w.ball, 54.0)
            w.hasBall = false
            w.shot = true
            w.ballVel = Vec(KICK_SPEED, 0.0)
            assertFalse(run(w, 0.5).has<Event.MateTake>(), "from $x")
        }
    }

    @Test
    fun theTeammateCallsOnceFromTheSideWhereAKickReachesHim() {
        for ((y, side) in listOf(10.0 to Side.RIGHT, 20.0 to Side.LEFT)) {
            val w = world(0.5)
            w.player = Vec(20.0, y)
            w.ball = Vec(20.5, y)
            w.rivals.forEach { it.pos = Vec(1.0, 29.0) }
            checkNotNull(w.mate).pos = waitingAt(w.ball, 54.0)
            assertEquals(listOf(side), run(w, 3.0).ofType<Event.Here>().map { it.side })
        }
    }

    @Test
    fun aTeammateWithAnOpponentBesideHimDoesNotCall() {
        val w = world(0.5)
        w.player = Vec(20.0, 10.0)
        w.ball = Vec(20.5, 10.0)
        checkNotNull(w.mate).pos = waitingAt(w.ball, 54.0)
        w.rivals.forEach { it.pos = checkNotNull(w.mate).pos }
        assertFalse(step(w, DT).has<Event.Here>())
    }
}
