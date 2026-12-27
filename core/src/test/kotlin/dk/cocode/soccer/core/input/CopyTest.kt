package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.input.Arrow.LEFT
import dk.cocode.soccer.core.input.Arrow.LEFT_COPY
import dk.cocode.soccer.core.input.Arrow.SHOT
import dk.cocode.soccer.core.input.Arrow.SHOT_COPY
import dk.cocode.soccer.core.input.Arrow.UP
import dk.cocode.soccer.core.sim.Vec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.sqrt

// A second button that does what the first does (#151), on a 400 x 800 dp screen.
class CopyTest {
    private val w = 400f
    private val h = 800f

    @Test
    fun aCopyComesInAClearPlaceAndIsKept() {
        val pad = Pad.DEFAULT.copy(small = true).withCopy(LEFT, w, h)
        assertTrue(LEFT_COPY in pad.boxes(w, h) && pad.isClear(w, h))
        assertEquals(pad, pad.withCopy(LEFT, w, h))
        assertEquals(pad, Pad.decode(pad.encode()))
        for (bad in listOf("LEFT 0.1 0.1", "LEFT_COPY 2 0.1", "LEFT_COPY 0.1", "X 0.1 0.1")) assertEquals(Pad.DEFAULT, Pad.decode(Pad.DEFAULT.encode() + " " + bad))
        assertEquals(LEFT_COPY, LEFT_COPY.copy)
    }

    @Test
    fun oneFingerRunsUpAndLeftBetweenUpAndTheCopy() {
        val pad = Pad.DEFAULT.withCopy(LEFT, w, h).moved(LEFT_COPY, 100f, 120f, w, h) // beside up, which begins at 152 dp
        val fingers = ArrowPad({ 0 }) { pad.boxes(w, h) }
        fingers.on(Phase.DOWN, Touch(1, 150f, 120f, 0))
        assertEquals(setOf(UP, LEFT), fingers.held)
        assertEquals(Vec(sqrt(0.5), -sqrt(0.5)), fingers.dir)
        fingers.on(Phase.DOWN, Touch(2, 100f, 600f, 0)) // both left buttons count once
        assertEquals(Vec(sqrt(0.5), -sqrt(0.5)), fingers.dir)
    }

    @Test
    fun aButtonAndItsCopySideBySideAreOne() {
        val pad = Pad.DEFAULT.withCopy(LEFT, w, h).moved(LEFT_COPY, 100f, 500f, w, h)
        assertEquals(setOf(LEFT), pad.boxes(w, h).near(100f, 550f))
    }

    @Test
    fun aSecondShotButtonShootsAndIsThereOnlyWithTheFirst() {
        val pad = Pad.DEFAULT.with(SHOT, w, h).withCopy(SHOT, w, h).moved(SHOT_COPY, 60f, 60f, w, h)
        assertEquals(setOf(SHOT), pad.boxes(w, h).near(60f, 60f))
        assertFalse(SHOT_COPY in pad.copy(extras = emptySet()).boxes(w, h))
    }

    @Test
    fun theSecondShotButtonFindsAClearPlaceAgainWhenAnotherTookItsOwn() {
        val pad = Pad.DEFAULT.with(SHOT, w, h).withCopy(SHOT, w, h).moved(SHOT_COPY, 60f, 60f, w, h).copy(extras = emptySet())
        val taken = pad.moved(LEFT, 70f, 70f, w, h)
        assertTrue(taken.with(SHOT, w, h).isClear(w, h))
        assertEquals(taken.spots[LEFT], taken.with(SHOT, w, h).spots[LEFT])
    }
}
