package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.input.Arrow.DOWN
import dk.cocode.soccer.core.input.Arrow.LEFT
import dk.cocode.soccer.core.input.Arrow.RIGHT
import dk.cocode.soccer.core.input.Arrow.UP
import dk.cocode.soccer.core.sim.Vec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.math.sqrt

// One finger that holds two buttons where they meet (#106): small ones, up beside left, with right under up.
class TwoButtonsTest {
    private val boxes = mapOf(LEFT to Box(100f, 100f, 164f, 164f), UP to Box(170f, 100f, 234f, 164f), RIGHT to Box(170f, 170f, 234f, 234f))
    private val pad = ArrowPad({ 0 }) { boxes }

    private fun held(x: Float, y: Float): Set<Arrow> {
        pad.on(Phase.DOWN, Touch(1, x, y, 0))
        return pad.held.also { pad.on(Phase.UP, Touch(1, x, y, 0)) }
    }

    @Test
    fun aFingerWhereTwoMeetHoldsBothAndFurtherInOnlyOne() {
        assertEquals(setOf(LEFT), held(132f, 120f))
        assertEquals(setOf(LEFT, UP), held(167f, 120f)) // in the gap
        assertEquals(setOf(LEFT, UP), held(150f, 120f)) // 20 dp from up
        assertEquals(setOf(LEFT), held(149f, 120f))
        assertEquals(setOf(UP), held(202f, 120f))
    }

    @Test
    fun slidOntoTheSecondOneItRunsDiagonallyAndBackAgainStraight() {
        pad.on(Phase.DOWN, Touch(1, 202f, 110f, 0))
        assertEquals(Vec(1.0, 0.0), pad.dir)
        pad.on(Phase.MOVE, Touch(1, 172f, 110f, 10))
        assertEquals(Vec(sqrt(0.5), -sqrt(0.5)), pad.dir)
        pad.on(Phase.MOVE, Touch(1, 202f, 110f, 20))
        assertEquals(Vec(1.0, 0.0), pad.dir)
    }

    @Test
    fun oppositesAreNeverHeldByOneFingerWhichTakesTheNextNearestInstead() {
        assertEquals(setOf(LEFT, UP), held(164f, 164f)) // right, the opposite, is within reach too
        assertEquals(setOf(UP), held(202f, 90f))
        val stacked = ArrowPad({ 0 }) { mapOf(UP to Box(0f, 0f, 64f, 64f), DOWN to Box(0f, 70f, 64f, 134f)) }
        stacked.on(Phase.DOWN, Touch(1, 30f, 66f, 0))
        assertEquals(setOf(UP), stacked.held)
    }
}
