package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.input.Arrow.DOWN
import dk.cocode.soccer.core.input.Arrow.UP
import dk.cocode.soccer.core.sim.Vec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// A press and its release that come at once (#197).
class ShortPressTest {
    private var now = 1000L
    private val pad = ArrowPad({ now }) { mapOf(UP to Box(0f, 0f, 64f, 64f), DOWN to Box(0f, 100f, 64f, 164f)) }

    private fun on(phase: Phase, id: Int, y: Float) = pad.on(phase, Touch(id, 32f, y, now))

    private fun press(id: Int, y: Float) {
        assertTrue(on(Phase.DOWN, id, y))
        assertTrue(on(Phase.UP, id, y))
    }

    @Test
    fun itHoldsItsButtonForAShortWhile() {
        press(1, 30f)
        now += SHORT_PRESS_MS - 1
        assertFalse(pad.tick())
        assertEquals(setOf(UP), pad.held)
        now += 1
        assertTrue(pad.tick())
        assertEquals(Vec.ZERO, pad.dir)
        assertFalse(pad.tick())
    }

    @Test
    fun theNextOneEndsItWithTheSameFingerOrAnother() {
        press(1, 30f)
        press(1, 130f)
        assertEquals(setOf(DOWN), pad.held)
        press(2, 30f)
        assertEquals(setOf(UP), pad.held)
    }

    @Test
    fun aLongerOneEndsAsTheFingerLiftsAndACancelledOneAtOnce() {
        on(Phase.DOWN, 1, 30f)
        now += SHORT_PRESS_MS
        assertFalse(pad.tick()) // still down
        on(Phase.UP, 1, 30f)
        assertTrue(pad.tick())
        assertEquals(emptySet<Arrow>(), pad.held)
        on(Phase.DOWN, 2, 30f)
        assertTrue(on(Phase.CANCEL, 2, 30f))
        assertEquals(emptySet<Arrow>(), pad.held)
        assertFalse(on(Phase.UP, 2, 30f))
        assertFalse(on(Phase.MOVE, 2, 30f))
    }

    // The tester's phone gives every finger the same number.
    @Test
    fun theSameFingerThenLandingOffTheButtonsIsTheGestures() {
        press(1, 30f)
        assertFalse(on(Phase.DOWN, 1, 400f))
        assertFalse(on(Phase.UP, 1, 400f))
        assertEquals(emptySet<Arrow>(), pad.held)
    }
}
