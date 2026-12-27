package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.input.Arrow.DOWN
import dk.cocode.soccer.core.input.Arrow.LEFT
import dk.cocode.soccer.core.input.Arrow.RIGHT
import dk.cocode.soccer.core.input.Arrow.UP
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// A press just outside a button holds the nearest one (#96), on the tester's own layout as his rounds of 2026-12-22 show it.
class NearPressTest {
    private val boxes = mapOf(
        UP to Box(277f, 575f, 373f, 671f),
        DOWN to Box(277f, 677f, 373f, 773f),
        LEFT to Box(106f, 677f, 202f, 773f),
        RIGHT to Box(106f, 575f, 202f, 671f),
    )

    @Test
    fun thePressesTheGameIgnoredInHisRoundsNowHoldTheNearestButton() {
        val ignored = mapOf(
            RIGHT to listOf(
                192.5f to 672f, 206.5f to 662f, 220.5f to 620f, 206.5f to 639.5f, 210f to 638f, 207f to 606.5f, 204f to 581.5f,
                203f to 609.5f, 212f to 633f, 216.5f to 654.5f,
            ),
            LEFT to listOf(165.5f to 676f, 224.5f to 718f, 185f to 675.5f, 236f to 698.5f),
        )
        for ((arrow, presses) in ignored) for ((x, y) in presses) {
            assertNull(boxes.hit(x, y), "$x $y") // none was on a button
            val pad = ArrowPad({ 0 }) { boxes }
            assertTrue(pad.on(Phase.DOWN, Touch(1, x, y, 0)))
            assertEquals(setOf(arrow), pad.held, "$x $y")
        }
    }

    @Test
    fun aPressFurtherAwayIsStillForTheGestures() {
        val pad = ArrowPad({ 0 }) { boxes }
        assertTrue(pad.on(Phase.DOWN, Touch(1, 150f, 575f - NEAR_DP, 0)))
        assertFalse(pad.on(Phase.DOWN, Touch(2, 150f, 574f - NEAR_DP, 0)))
        assertFalse(pad.on(Phase.DOWN, Touch(3, 72f, 541f, 0))) // 34 dp both ways from a corner is 48 dp away
        assertEquals(setOf(RIGHT), pad.held)
    }

    @Test
    fun aFingerThatSlidesFromOneButtonToTheNextHoldsOneOfThemAllTheWay() {
        val pad = ArrowPad({ 0 }) { boxes }
        pad.on(Phase.DOWN, Touch(1, 150f, 620f, 0))
        for (y in 620..720) {
            pad.on(Phase.MOVE, Touch(1, 150f, y.toFloat(), 0))
            assertEquals(setOf(if (y < 674) RIGHT else LEFT), pad.held, "$y")
        }
    }
}
