package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The long pass, on the defend button while the player has the ball (the tester, #54).
class LongPassTest {
    private val left = Vec(45.0, 5.0)
    private val right = Vec(40.0, 25.0)

    private fun world(vararg mates: Vec = arrayOf(left, right, Vec(25.0, 15.0))): World = fullSetup(Team.of(5), false, seeded(1)).toWorld().also { w ->
        w.ball = Vec(20.0, 15.0)
        w.player = Vec(19.5, 15.0)
        w.mates.forEachIndexed { i, mate -> mate.pos = mates.getOrElse(i) { Vec(2.0, 15.0) } }
        w.rivals.forEach { it.pos = Vec(48.0, 9.0) }
    }

    @Test
    fun itGoesFarAheadToWhoHasTheMostRoomOrToTheSideOfTheArrow() {
        val w = world()
        assertEquals(right, w.longTo(Vec.ZERO))
        assertEquals(right, w.longTo(UP))
        assertEquals(left, w.longTo(Vec(0.0, -1.0)))
        assertEquals(left, world(left).longTo(Vec(0.0, 1.0)), "nobody on that side")
        assertNull(world(Vec(31.0, 15.0)).longTo(Vec.ZERO), "11 m is not far")
    }

    @Test
    fun itReachesTheTeammateWhoIsThenThePlayer() {
        val w = world()
        assertTrue(step(w, DT, kick = LONG_PASS).has<Event.Kick>() && !w.shot)
        w.rivals.forEach { it.pos = Vec(5.0, 28.0) }
        assertTrue(run(w, 5.0).has<Event.Change>() && w.hasBall && w.player.x > 30)
    }

    @Test
    fun withNobodyFarAheadItIsAnOrdinaryKickAndAtACornerItGoesInFrontOfTheGoal() {
        val w = world(Vec(25.0, 15.0))
        step(w, DT, kick = LONG_PASS)
        assertTrue(w.shot && dist(Vec.ZERO, w.ballVel) < KICK_SPEED)
        val corner = restart(world(), Event.Out(Restart.CORNER, true, PITCH_L, 0.0), seeded(2))
        val to = checkNotNull(corner.cross)
        step(corner, DT, kick = LONG_PASS)
        assertTrue(corner.ballVel.y / corner.ballVel.x > 0 && dist(corner.ball, to) > 1)
    }

    @Test
    fun aShortPressWithTheBallPlaysItAndSaysNothing() {
        val h = GameHarness(team = Team.of(5)).apply { game.startLevel(FULL_LEVEL) }
        val lines = h.said.size
        h.game.action(Action.DEFEND)
        assertTrue(h.game.update(0.05, Vec.ZERO).has<Event.Kick>())
        assertFalse(h.world.hasBall)
        assertEquals(lines, h.said.size)
        h.game.action(Action.DEFEND)
        assertEquals(h.strings.allBack, h.texts().last(), "without the ball it calls the team back")
    }
}
