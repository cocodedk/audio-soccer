package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The arrow buttons (#62), through the session.
class SessionArrowsTest {
    @Test
    fun turningTheArrowButtonsOnIsSaidAndKept() {
        val r = Rig()
        r.choose(r.en.settings)
        r.choose(r.en.arrows(false))
        assertEquals(r.en.arrows(true), r.spoken.last())
        assertEquals(true, r.prefs.arrowsNow())
    }

    // On a 400 x 800 dp screen the up button is around (200, 120).
    @Test
    fun aFingerOnAButtonRunsThatWayAndLiftingItStops() {
        val r = Rig(arrows = true)
        r.session.resize(400f, 800f)
        assertEquals(4, r.session.pad.boxes().size)
        r.start(1)
        val start = r.player
        r.touch(Phase.DOWN, 1, 200f, 120f)
        r.frames(0.5)
        assertTrue(r.player.x > start.x + 1)
        assertEquals(start.y, r.player.y, 1e-9)
        r.touch(Phase.UP, 1, 200f, 120f)
        val stopped = r.player
        r.frames(0.5)
        assertEquals(stopped, r.player)
    }

    @Test
    fun withTheButtonsOffTheSameFingerIsTheSwipesAndStandsStill() {
        val r = Rig()
        r.session.resize(400f, 800f)
        assertTrue(r.session.pad.boxes().isEmpty())
        r.start(1)
        val start = r.player
        r.touch(Phase.DOWN, 1, 200f, 120f)
        r.frames(0.5)
        assertEquals(start, r.player)
    }
}
