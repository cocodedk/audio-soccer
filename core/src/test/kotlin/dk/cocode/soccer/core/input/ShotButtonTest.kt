package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.input.Arrow.LEFT
import dk.cocode.soccer.core.input.Arrow.SHOT
import dk.cocode.soccer.core.input.Arrow.UP
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The shot button beside the arrow buttons (#135), on a 400 x 800 dp screen.
class ShotButtonTest {
    private val w = 400f
    private val h = 800f

    @Test
    fun itIsThereOnlyWhenAskedForAndKept() {
        assertFalse(SHOT in Pad.DEFAULT.boxes(w, h))
        val pad = Pad.DEFAULT.copy(small = true).withShot(w, h)
        assertEquals(Pad.DEFAULT.spots, pad.spots)
        assertTrue(SHOT in pad.boxes(w, h) && pad.isClear(w, h) && Pad.DEFAULT.withShot(360f, 640f).isClear(360f, 640f))
        assertEquals(pad, Pad.decode(pad.encode()))
    }

    @Test
    fun itAppearsBesideAButtonThatStandsInItsPlace() {
        val moved = Pad.DEFAULT.moved(LEFT, 200f, 440f, w, h)
        val pad = moved.withShot(w, h)
        assertNull(pad.clash(SHOT, w, h))
        assertEquals(moved.spots - SHOT, pad.spots - SHOT)
        val tiny = Pad.DEFAULT.withShot(100f, 100f) // no room anywhere: it stays in its place, for the player to arrange
        assertEquals(Pad.DEFAULT.spots, tiny.spots)
    }

    @Test
    fun aFingerHoldsItAloneAlsoWhereItMeetsAnArrow() {
        val boxes = Pad.DEFAULT.moved(UP, 200f, 340f, w, h).withShot(w, h).boxes(w, h) // up ends 4 dp above the shot
        assertEquals(setOf(SHOT), boxes.near(200f, 400f))
        assertEquals(setOf(UP), boxes.near(200f, 380f))
    }

    @Test
    fun aPressThatMissesAnArrowIsTheArrowsAlsoWhenTheShotIsNearer() {
        val boxes = Pad.DEFAULT.withShot(w, h).boxes(w, h) // down ends at 336 dp, the shot begins at 392
        assertEquals(setOf(Arrow.DOWN), boxes.near(200f, 370f))
        assertEquals(setOf(SHOT), boxes.near(200f, 380f)) // too far from down
        assertEquals(emptySet<Arrow>(), boxes.near(20f, 440f))
    }
}
