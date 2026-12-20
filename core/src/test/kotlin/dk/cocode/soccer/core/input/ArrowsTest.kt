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
        assertEquals(Box(12f, 552f, 108f, 648f), pad.box(LEFT, w, h).rounded())
        val long = pad.copy(size = ArrowSize.LONGER)
        assertEquals(Box(144f, 424f, 400f, 536f), long.box(UP, w, h).rounded()) // wide, and pushed back inside the right edge
        assertEquals(112f to 256f, long.box(LEFT, w, h).let { it.right - it.left to it.bottom - it.top }) // tall
        assertEquals(Box(0f, 0f, 50f, 50f), pad.box(UP, 50f, 50f)) // never bigger than the screen
        assertTrue(Arrow.entries.all { pad.clash(it, w, h) == null })
        assertEquals(setOf(UP, DOWN, LEFT, RIGHT), pad.boxes(w, h).keys)
    }

    private fun Box.rounded() = Box(round(left), round(top), round(right), round(bottom)) // fractions of a dp are float noise

    @Test
    fun aMovedButtonThatCoversAnotherClashesWithIt() {
        val moved = Pad.DEFAULT.moved(RIGHT, 70f, 610f, w, h)
        assertEquals(Spot(0.175f, 0.7625f), moved.spots[RIGHT])
        assertEquals(LEFT, moved.clash(RIGHT, w, h))
        assertEquals(Spot(1f, 0f), Pad.DEFAULT.moved(UP, 500f, -9f, w, h).spots[UP]) // a spot stays on the screen
        assertFalse(Box(0f, 0f, 10f, 10f).overlaps(Box(10f, 0f, 20f, 10f))) // touching edges is no overlap
    }

    @Test
    fun aPadIsKeptAsOneLineAndAnUnreadableOneIsTheDefault() {
        val pad = Pad.DEFAULT.copy(size = ArrowSize.LONG).moved(UP, 100f, 200f, w, h)
        assertEquals("LONG 0.25 0.25 0.8 0.85 0.15 0.75 0.45 0.75", pad.encode())
        assertEquals(pad, Pad.decode(pad.encode()))
        for (bad in listOf(null, "", "HUGE 0 0 0 0 0 0 0 0", "LONG 0.1 x 0 0 0 0 0 0", "LONG 0.1")) assertEquals(Pad.DEFAULT, Pad.decode(bad))
    }

    @Test
    fun aFingerOnAButtonRunsThatWayTwoMakeADiagonalOppositesCancelAndOtherFingersAreNotThePads() {
        val pad = ArrowPad { Pad.DEFAULT.boxes(w, h) }
        assertFalse(pad.on(Phase.DOWN, Touch(1, 200f, 100f, 0))) // on no button: for the gestures
        assertFalse(pad.on(Phase.MOVE, Touch(1, 60f, 600f, 10)))
        assertFalse(pad.on(Phase.UP, Touch(1, 60f, 600f, 20)))
        assertTrue(pad.on(Phase.DOWN, Touch(2, 320f, 480f, 30)))
        assertEquals(Vec(1.0, 0.0), pad.dir)
        assertTrue(pad.on(Phase.DOWN, Touch(3, 180f, 600f, 40)))
        val half = sqrt(0.5)
        assertEquals(Vec(half, half), pad.dir)
        assertTrue(pad.on(Phase.MOVE, Touch(2, 320f, 680f, 50))) // slid onto down: right and down
        assertEquals(Vec(-half, half), pad.dir)
        assertTrue(pad.on(Phase.MOVE, Touch(2, 320f, 300f, 60))) // off every button: only right
        assertEquals(Vec(0.0, 1.0), pad.dir)
        assertTrue(pad.on(Phase.DOWN, Touch(4, 60f, 600f, 70))) // left and right together
        assertEquals(Vec.ZERO, pad.dir)
        assertTrue(pad.on(Phase.CANCEL, Touch(4, 60f, 600f, 80)))
        assertTrue(pad.on(Phase.UP, Touch(3, 180f, 600f, 90)))
        assertFalse(pad.on(Phase.UP, Touch(3, 180f, 600f, 99)))
        pad.reset()
        assertEquals(Vec.ZERO, pad.dir)
        assertNull(ArrowPad { emptyMap() }.on(Phase.DOWN, Touch(1, 60f, 600f, 0)).takeIf { it })
    }
}
