package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.toWorld
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// A ball that rolls past, too fast to take, can be kicked while it is within reach (#185).
class PassingBallTest {
    // The opponents' ball, rolling past the player at 8 m/s, a metre in front.
    private fun world(change: World.() -> Unit = {}) = duelSetup(rivalStarts = false, Always(0.9)).toWorld().also {
        it.player = Vec(30.0, 15.0)
        it.rivals.single().pos = Vec(40.0, 28.0)
        it.hasBall = false
        it.lastOurs = false
        it.ball = Vec(31.0, 15.0)
        it.ballVel = Vec(0.0, 8.0)
        it.change()
    }

    private fun kicked(w: World) = step(w, DT, kick = Strike()).has<Event.Kick>()

    @Test
    fun aPlayerWhoStandsStillKicksItUpThePitch() {
        val w = world()
        assertTrue(kicked(w))
        assertTrue(w.ballVel.x > 13 && w.shot && w.lastOurs)
        assertTrue(kicked(world { lastOurs = true; shot = true }), "a shot of the opponents that came off a teammate")
    }

    @Test
    fun notOutOfReachNorTheirOwnKickNorWhenRobbedNorInTheLevels() {
        assertFalse(kicked(world { ball = Vec(31.3, 15.0) }))
        val w = world()
        assertTrue(kicked(w))
        assertFalse(kicked(w), "their own shot, just kicked")
        assertFalse(kicked(world { rest = 1.0 }))
        assertFalse(kicked(world { ownKeeper = null }))
    }
}
