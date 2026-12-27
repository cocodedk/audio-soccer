package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.input.Arrow.DOWN
import dk.cocode.soccer.core.input.Arrow.LEFT
import dk.cocode.soccer.core.input.Arrow.RIGHT
import dk.cocode.soccer.core.input.Arrow.UP
import dk.cocode.soccer.core.sim.Vec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.round
import kotlin.math.sqrt

// The arrow buttons (#62): their boxes on a 400 x 800 dp screen, moving them, and the fingers that hold them.
class ArrowsTest {
    private val w = 400f
    private val h = 800f

    @Test
    fun eachButtonIsItsSizeAroundItsSpotKeptWholeOnTheScreenAndTheDefaultsDoNotOverlap() {
        val pad = Pad.DEFAULT
        assertEquals(Box(52f, 552f, 148f, 648f), pad.box(LEFT, w, h).rounded())
        assertEquals(Box(304f, 72f, 400f, 168f), pad.moved(UP, 390f, 120f, w, h).box(UP, w, h).rounded()) // kept inside the edge
        assertEquals(Box(0f, 0f, 50f, 50f), pad.box(UP, 50f, 50f)) // never bigger than the screen
        for ((sw, sh) in listOf(w to h, 360f to 640f)) assertTrue(pad.spots.keys.all { pad.clash(it, sw, sh) == null })
        assertEquals(setOf(UP, DOWN, LEFT, RIGHT), pad.boxes(w, h).keys)
    }

    private fun Box.rounded() = Box(round(left), round(top), round(right), round(bottom)) // fractions of a dp are float noise

    @Test
    fun aMovedButtonThatCoversAnotherClashesWithIt() {
        val moved = Pad.DEFAULT.moved(RIGHT, 150f, 600f, w, h)
        assertEquals(Spot(0.375f, 0.75f), moved.spots[RIGHT])
        assertEquals(LEFT, moved.clash(RIGHT, w, h))
        assertEquals(Spot(1f, 0f), Pad.DEFAULT.moved(UP, 500f, -9f, w, h).spots[UP]) // a spot stays on the screen
        assertFalse(Box(0f, 0f, 10f, 10f).overlaps(Box(10f, 0f, 20f, 10f))) // touching edges is no overlap
    }

    @Test
    fun aPadIsKeptAsOneLineAndAnUnreadableOneIsTheDefault() {
        val pad = Pad.DEFAULT.moved(UP, 100f, 200f, w, h)
        assertEquals("0.25 0.25 0.5 0.36 0.25 0.75 0.75 0.75 0.5 0.55 0.5 0.93", pad.encode())
        assertEquals(pad, Pad.decode(pad.encode()))
        assertEquals(pad, Pad.decode("LONG " + pad.encode())) // kept by 0.1.7, with a size
        val small = pad.copy(small = true)
        assertEquals("SMALL " + pad.encode(), small.encode())
        assertEquals(small, Pad.decode(small.encode()))
        assertEquals(pad, Pad.decode("0.25 0.25 0.5 0.36 0.25 0.75 0.75 0.75")) // kept before the shot button
        for (bad in listOf(null, "", "0.1 x 0 0 0 0 0 0", "0.1", "A B 0 0 0 0 0 0 0 0", "HUGE 0 0 0 0 0 0 0 0", "NaN 0 0 0 0 0 0 0", "2 0 0 0 0 0 0 0")) assertEquals(Pad.DEFAULT, Pad.decode(bad))
    }

    @Test
    fun aFingerOnAButtonRunsThatWayTwoMakeADiagonalOfTwoOppositesTheNewestCountsAndOtherFingersAreNotThePads() {
        var now = 0L
        val pad = ArrowPad({ now.also { now += SHORT_PRESS_MS } }) { Pad.DEFAULT.boxes(w, h) } // no press is a short one
        assertFalse(pad.on(Phase.DOWN, Touch(1, 20f, 400f, 0))) // on no button: for the gestures
        assertFalse(pad.on(Phase.MOVE, Touch(1, 100f, 600f, 10)))
        assertFalse(pad.on(Phase.UP, Touch(1, 100f, 600f, 20)))
        assertTrue(pad.on(Phase.DOWN, Touch(2, 200f, 120f, 30)))
        assertEquals(Vec(1.0, 0.0), pad.dir)
        assertTrue(pad.on(Phase.DOWN, Touch(3, 300f, 600f, 40)))
        val half = sqrt(0.5)
        assertEquals(Vec(half, half), pad.dir)
        assertTrue(pad.on(Phase.MOVE, Touch(2, 200f, 288f, 50))) // slid onto down: right and down
        assertEquals(Vec(-half, half), pad.dir)
        assertTrue(pad.on(Phase.MOVE, Touch(2, 20f, 400f, 60))) // off every button: only right
        assertEquals(Vec(0.0, 1.0), pad.dir)
        assertTrue(pad.on(Phase.DOWN, Touch(4, 100f, 600f, 70))) // left while right is held (#192)
        assertEquals(Vec(0.0, -1.0), pad.dir)
        assertEquals(setOf(Arrow.LEFT), pad.held)
        assertTrue(pad.on(Phase.CANCEL, Touch(4, 100f, 600f, 80)))
        assertEquals(Vec(0.0, 1.0), pad.dir) // right is still held
        assertTrue(pad.on(Phase.UP, Touch(3, 300f, 600f, 90)))
        assertTrue(pad.tick())
        assertFalse(pad.on(Phase.UP, Touch(3, 300f, 600f, 99)))
        pad.reset()
        assertEquals(Vec.ZERO, pad.dir)
        assertNull(ArrowPad({ 0 }) { emptyMap() }.on(Phase.DOWN, Touch(1, 100f, 600f, 0)).takeIf { it })
    }

    @Test
    fun smallButtonsAreSmallerAroundTheSameSpotsAndMayStandWhereNormalOnesWouldCoverEachOther() {
        val pad = Pad.DEFAULT.copy(small = true)
        assertEquals(Box(68f, 568f, 132f, 632f), pad.box(LEFT, w, h).rounded())
        val close = pad.moved(RIGHT, 164f, 600f, w, h)
        assertTrue(close.isClear(w, h))
        assertFalse(close.copy(small = false).isClear(w, h))
    }
}
