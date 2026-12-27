package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.input.PlayInput.KICK
import dk.cocode.soccer.core.input.PlayInput.PAUSE
import dk.cocode.soccer.core.input.PlayInput.WHERE
import dk.cocode.soccer.core.sim.Vec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.sqrt

// The play rules of prototype/phone/js/gestures.js, case for case (prototype/test/phone-gestures.test.mjs). Its snap8 case
// is in VecTest; the screen-to-pitch part is checked through dir here. Vec equality tells -0.0 from 0.0, so each
// direction is also an exact zero where it should be.
class PlayGesturesTest {
    private val r = PlayRig()
    private val forward = Vec(1.0, 0.0)
    private val right = Vec(0.0, 1.0)

    @Test
    fun aDragInsideTheDeadZoneIsNoSteerBeyondItSteersFromWhereTheFingerLandedLiftingStops() {
        r.down(1, 200, 400, 0)
        r.move(1, 200, 400 - (DEAD_DP.toInt() - 4), 30)
        assertEquals(Vec.ZERO, r.dir)
        r.move(1, 210, 340, 60)
        assertEquals(forward, r.dir)
        r.move(1, 260, 400, 400) // a sharp turn: the run starts again from where the finger turned, so down and right
        assertEquals(Vec(-sqrt(0.5), sqrt(0.5)), r.dir)
        r.move(1, 205, 402, 450) // turned back to the left: runs left at once, and is still the steering finger
        assertEquals(Vec(0.0, -1.0), r.dir)
        r.move(1, 200, 300, 500)
        assertEquals(forward, r.dir)
        r.up(1, 200, 300, 600)
        assertEquals(Vec.ZERO, r.dir)
        assertEquals(emptyList<PlayInput>(), r.got, "a drag is never a kick")
    }

    @Test
    fun afterALongDragAShortMoveBackTurnsTheRun() {
        r.down(1, 200, 400, 0)
        r.move(1, 400, 400, 100) // far to the right: where it landed is dragged along to 48 dp behind
        assertEquals(right, r.dir)
        r.move(1, 380, 400, 200) // 20 dp back: not yet a turn, still running right
        assertEquals(right, r.dir)
        r.move(1, 375, 400, 300) // 25 dp back from where it turned: running left, with no stop on the way
        assertEquals(Vec(0.0, -1.0), r.dir)
    }

    // #76: after a run up, any way 60 degrees or more off it runs once the finger has gone DEAD_DP that way, in steps of any
    // size; a wobble to the side turns nothing.
    @Test
    fun aSharpTurnRunsTheNewWayAfterTheDeadZoneAndAWobbleDoesNot() {
        val cases = listOf(Triple(4, -1, right), Triple(2, 0, right), Triple(0, 2, Vec(-1.0, 0.0)), Triple(-2, 0, Vec(0.0, -1.0)))
        for ((sx, sy, want) in cases) { // the first: about 66 degrees off the run, which the wobble tilts a little
            r.reset()
            r.down(1, 200, 600, 0)
            for (i in 1..50) r.move(1, 200, 600 - 2 * i, i.toLong()) // 100 dp up
            r.move(1, 210, 500, 51) // a 10 dp wobble straight to the side
            assertEquals(forward, r.dir)
            r.move(1, 210, 490, 52)
            val steps = ceil(DEAD_DP / hypot(sx.toFloat(), sy.toFloat())).toInt()
            val seen = (1..steps).map { r.move(1, 210 + sx * it, 490 + sy * it, 52L + it); r.dir }
            assertEquals(want, seen.last(), "after ${DEAD_DP.toInt()} dp")
            assertTrue(want != seen[steps - 2], "not before")
            assertTrue(Vec.ZERO !in seen, "no stop on the way")
        }
    }

    @Test
    fun screenUpIsTowardTheGoalAndScreenRightIsTheRight() {
        val d = sqrt(0.5)
        for ((x, y, want) in listOf(Triple(150, 400, Vec(0.0, -1.0)), Triple(200, 450, Vec(-1.0, 0.0)), Triple(250, 350, Vec(d, d)))) {
            r.reset()
            r.down(1, 200, 400, 0)
            r.move(1, x, y, 20)
            assertEquals(want, r.dir)
        }
    }

    @Test
    fun aTapWhileAnotherFingerSteersIsAKickAndTheSteeringGoesOn() {
        r.down(1, 200, 500, 0)
        r.move(1, 200, 420, 50)
        r.tap(2, 500, 100, 200)
        assertEquals(listOf(KICK), r.got)
        assertEquals(forward, r.dir)
        r.tap(3, 900, 300, 200) // and again
        assertEquals(listOf(KICK, KICK), r.got)
        assertEquals(forward, r.dir)
    }

    @Test
    fun twoFingersTappingTogetherAreOneWhereNotTwoKicks() {
        r.down(1, 100, 400, 0)
        r.down(2, 200, 400, 40)
        r.up(1, 100, 400, 110)
        assertEquals(emptyList<PlayInput>(), r.got, "nothing until both fingers are up")
        r.up(2, 200, 400, 130)
        assertEquals(listOf(WHERE), r.got)
    }

    @Test
    fun threeOrMoreFingersTappingTogetherArePause() {
        r.down(3, 100, 400, 1000)
        r.down(4, 200, 400, 1020)
        r.down(5, 300, 400, 1050)
        r.up(4, 200, 400, 1120)
        r.up(3, 100, 400, 1130)
        r.up(5, 300, 400, 1140)
        assertEquals(listOf(PAUSE), r.got)
        for (id in 1..4) r.down(id, 50 * id, 400, 2000L + id)
        for (id in 1..4) r.up(id, 50 * id, 400, 2100L + id)
        assertEquals(listOf(PAUSE, PAUSE), r.got)
    }

    // From the tester's round (#223): two thumbs, three quick presses, never more than two of them down.
    @Test
    fun threeQuickPressesThatAreNeverDownAtOnceAreNoPause() {
        r.down(651, 173, 664, 0)
        r.down(652, 198, 574, 17)
        r.up(652, 198, 574, 50)
        r.down(653, 205, 570, 150)
        r.up(651, 173, 664, 183)
        r.up(653, 205, 570, 299)
        assertEquals(listOf(WHERE), r.got)
    }

    @Test
    fun aTwoFingerTapWhileAThirdFingerSteersIsWhereAndTheSteeringGoesOn() {
        r.down(1, 200, 500, 0)
        r.move(1, 260, 500, 40)
        r.down(2, 100, 200, 300)
        r.down(3, 150, 200, 330)
        r.up(2, 100, 200, 400)
        r.up(3, 150, 200, 410)
        assertEquals(listOf(WHERE), r.got)
        assertEquals(right, r.dir)
    }

    @Test
    fun quickTapsOneAfterTheOtherAreSeparateKicksNotATwoFingerTap() {
        r.tap(1, 0)
        r.tap(2, 200)
        r.tap(1, 400)
        assertEquals(listOf(KICK, KICK, KICK), r.got)
    }

    @Test
    fun aFingerHeldStillOrLiftedAfterMovingIsNotATapAndACancelledFingerStopsSteering() {
        r.down(1, 200, 400, 0)
        r.tick(TAP_MS + 50)
        r.up(1, 200, 400, TAP_MS + 100)
        r.down(2, 200, 400, 1000)
        r.move(2, 200, 360, 1050)
        r.up(2, 200, 360, 1100)
        assertEquals(emptyList<PlayInput>(), r.got)
        r.down(3, 200, 400, 2000)
        r.move(3, 200, 300, 2050)
        assertEquals(forward, r.dir)
        r.cancel(3, 2060)
        assertEquals(Vec.ZERO, r.dir)
        assertEquals(emptyList<PlayInput>(), r.got)
    }

    @Test
    fun aFingerThatRestsFirstCanStillBecomeTheSteeringFinger() {
        r.down(1, 200, 400, 0)
        r.tick(TAP_MS * 2)
        r.move(1, 200, 340, TAP_MS * 2 + 20)
        assertEquals(forward, r.dir)
    }
}
