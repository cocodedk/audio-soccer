package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.input.Arrow.DEFEND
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
        val pad = Pad.DEFAULT.copy(small = true).with(SHOT, w, h)
        assertEquals(Pad.DEFAULT.spots, pad.spots)
        assertTrue(SHOT in pad.boxes(w, h) && pad.isClear(w, h) && Pad.DEFAULT.with(SHOT, 360f, 640f).isClear(360f, 640f))
        assertEquals(pad, Pad.decode(pad.encode()))
    }

    // The defend button (#201) comes beside the shot button or alone, and a pad kept before there was one is still read.
    @Test
    fun theDefendButtonIsAnotherOneOfItsKind() {
        val both = Pad.DEFAULT.with(SHOT, 360f, 640f).with(DEFEND, 360f, 640f)
        assertTrue(both.isClear(360f, 640f) && both.boxes(360f, 640f).keys.containsAll(listOf(SHOT, DEFEND)))
        val alone = both.withCopy(DEFEND, w, h).copy(extras = setOf(DEFEND))
        assertEquals(alone, Pad.decode(alone.encode()))
        assertEquals(setOf(DEFEND), alone.boxes(w, h).near(200f, 744f))
        val before = "SHOT 0.5 0.15 0.5 0.36 0.25 0.75 0.75 0.75 0.4 0.55"
        assertEquals(Pad(Pad.DEFAULT.spots + (SHOT to Spot(0.4f, 0.55f)), extras = setOf(SHOT)), Pad.decode(before))
        assertEquals(Pad.DEFAULT, Pad.decode("UP $before"))
    }

    @Test
    fun twoFingersHoldThemBoth() {
        val pad = ArrowPad({ 0 }) { mapOf(SHOT to Box(0f, 0f, 64f, 64f), DEFEND to Box(0f, 200f, 64f, 264f)) }
        pad.on(Phase.DOWN, Touch(1, 32f, 32f, 0))
        pad.on(Phase.DOWN, Touch(2, 32f, 232f, 0))
        assertEquals(setOf(SHOT, DEFEND), pad.held)
    }

    @Test
    fun itAppearsBesideAButtonThatStandsInItsPlace() {
        val moved = Pad.DEFAULT.moved(LEFT, 200f, 440f, w, h)
        val pad = moved.with(SHOT, w, h)
        assertNull(pad.clash(SHOT, w, h))
        assertEquals(moved.spots - SHOT, pad.spots - SHOT)
        val tiny = Pad.DEFAULT.with(SHOT, 100f, 100f) // no room anywhere: it stays in its place, for the player to arrange
        assertEquals(Pad.DEFAULT.spots, tiny.spots)
    }

    @Test
    fun aFingerHoldsItAloneAlsoWhereItMeetsAnArrow() {
        val boxes = Pad.DEFAULT.moved(UP, 200f, 340f, w, h).with(SHOT, w, h).boxes(w, h) // up ends 4 dp above the shot
        assertEquals(setOf(SHOT), boxes.near(200f, 400f))
        assertEquals(setOf(UP), boxes.near(200f, 380f))
    }

    @Test
    fun aPressThatMissesAnArrowIsTheArrowsAlsoWhenTheShotIsNearer() {
        val boxes = Pad.DEFAULT.with(SHOT, w, h).boxes(w, h) // down ends at 336 dp, the shot begins at 392
        assertEquals(setOf(Arrow.DOWN), boxes.near(200f, 370f))
        assertEquals(setOf(SHOT), boxes.near(200f, 380f)) // too far from down
        assertEquals(emptySet<Arrow>(), boxes.near(20f, 440f))
    }
}
