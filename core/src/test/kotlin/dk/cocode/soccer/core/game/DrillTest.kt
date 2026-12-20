package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.PLAYER_SPEED
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.seeded
import dk.cocode.soccer.core.sim.step
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The speed drill (#61), level 4.
class DrillTest {
    @Test
    fun eachStageRollsTheBallFasterAtTheGoalAndThePlayerRunsTwoFasterThanIt() {
        val rand = seeded(1)
        val speeds = (1..DRILL_STAGES).map { setupRound(4, rand, it).toWorld() }.map { -it.ballVel.x to it.speed }
        assertEquals(listOf(2.0 to 4.0, 3.0 to 5.0, 4.0 to 6.0, 5.0 to 7.0, 6.0 to 8.0), speeds)
        assertEquals(PLAYER_SPEED, setupRound(2, rand).toWorld().speed) // the levels keep their speed
    }

    @Test
    fun theDrillsBallRollsWithoutSlowingAndIsTakenAtAnySpeed() {
        val w = setupRound(4, seeded(1), DRILL_STAGES).toWorld()
        step(w, 1.0)
        assertEquals(-6.0, w.ballVel.x)
        w.player = Vec(w.ball.x - 0.5, w.ball.y)
        assertTrue(step(w, 0.01).any { it is Event.Take })
    }

    @Test
    fun aBallThatGetsPastEndsTheDrillAndAWonStageGoesOn() {
        val h = GameHarness()
        h.game.startLevel(4)
        val start = h.world.ball
        h.tick(5.0)
        assertEquals(start, h.world.ball) // the ball waits for the player's first move
        h.tick(0.05, UP)
        h.tick(30.0)
        assertEquals("The ball got past you.", h.texts().last())
        h.nextRound()
        assertEquals(Phase.IDLE, h.game.phase)
        assertEquals("Level 4 done. Times: missed.", h.done.single().summary)
        assertTrue(moreRounds(4, listOf(h.game.rounds[0].copy(ending = Ending.SUCCESS))))
        assertFalse(moreRounds(4, h.game.rounds))
    }
}
