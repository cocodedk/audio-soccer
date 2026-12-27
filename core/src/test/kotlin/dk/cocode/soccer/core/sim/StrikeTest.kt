package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.game.fiveASide
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot

// The longer the shot button is held the stronger the shot, and too long, off its line (the tester, #214).
class StrikeTest {
    private fun held(ms: Long, seed: Int = 1) = strikeOf(ms, seeded(seed))

    @Test
    fun aLongerHoldIsAStrongerShotUntilTheStrongest() {
        val speeds = listOf(0L, 100L, 300L, 600L, 2000L).map { held(it).speed }
        assertEquals(listOf(10.0, 12.0, 16.0, 22.0, 22.0), speeds)
        assertEquals(10.0, held(-5).speed, "a phone whose clock slips")
    }

    @Test
    fun heldTooLongItGoesOffItsLineToEitherSide() {
        assertEquals(0.0, abs(held(600).aside))
        assertEquals(PI / 24, abs(held(900).aside), 1e-9)
        assertEquals(PI / 12, abs(held(5000).aside), 1e-9)
        assertEquals(2, (1..20).map { held(900, it).aside > 0 }.toSet().size)
        val w = ballWorld(Vec(30.0, 15.0), hasBall = true, player = Vec(29.5, 15.0))
        val out = step(w, DT, kick = held(5000)) + run(w, 4.0)
        assertTrue(out.has<Event.EndWall>() && !out.has<Event.Goal>())
    }

    // At a corner (the tester, #224): a short press to the teammate, a long one at the goal, with an arrow at that side of it.
    @Test
    fun aLongPressAtACornerIsAShotAtTheGoalAndAShortOneAPass() {
        val inside = GOAL_WIDTH / 2 - AIM_INSIDE_POST
        val teammate = Vec(53.0, 15.0)
        fun reaches(ms: Long, side: Double, dir: Vec, x: Double): Double {
            val w = ballWorld(Vec(51.0, side), hasBall = true, player = Vec(50.5, side)).also { it.cross = teammate }
            step(w, DT, dir, held(ms))
            assertTrue(w.shot)
            return w.ball.y + w.ballVel.y / w.ballVel.x * (x - w.ball.x)
        }
        for (side in listOf(2.0, PITCH_W - 2.0)) {
            for (aside in listOf(-1.0, 0.0, 1.0)) {
                assertEquals(GOAL.y + aside * inside, reaches(600, side, Vec(0.0, aside), PITCH_L), 0.05, "$side $aside")
                assertEquals(teammate.y, reaches(200, side, Vec(0.0, aside), teammate.x), 0.05, "$side $aside")
            }
        }
    }

    @Test
    fun aWeakShotFromTheMiddleStopsInFrontOfTheGoalAndAStrongOneReachesIt() {
        fun end(ms: Long): World = ballWorld(Vec(30.0, 15.0), hasBall = true, player = Vec(29.5, 15.0)).also { w ->
            step(w, DT, kick = held(ms))
            w.player = Vec(1.0, 1.0)
            run(w, 8.0)
        }
        assertTrue(end(0).let { it.ball.x in 38.0..50.0 && !it.scored })
        assertTrue(end(600).scored)
    }

    // With an arrow a short press is a pass, as before, and a longer one a shot.
    @Test
    fun aLongerPressIsNotAPass() {
        assertTrue(held(250).passes && !held(251).passes && Strike().passes)
        fun kicked(strike: Strike): World = fiveASide(player = Vec(20.0, 15.0), back = Vec(8.0, 12.0), l = Vec(28.0, 6.0), r = Vec(28.0, 24.0), ball = Vec(20.5, 15.0), hasBall = true)
            .also { step(it, DT, arrows("Right"), strike) }
        assertFalse(kicked(held(100)).shot)
        fun nearTheGoal(strike: Strike): World = fiveASide(player = Vec(41.5, 11.0), back = Vec(8.0, 12.0), l = Vec(30.0, 6.0), r = Vec(50.0, 22.0), ball = Vec(42.0, 11.0), hasBall = true)
            .also { step(it, DT, arrows("Right"), strike) }
        assertTrue(nearTheGoal(Strike()).shot, "18 m out, on its way in")
        assertFalse(nearTheGoal(held(50)).shot, "too weak to get there: a pass")
        val shot = kicked(held(400))
        assertTrue(shot.shot && hypot(shot.ballVel.x, shot.ballVel.y) > 17)
    }
}
