package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Arrow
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
        r.touch(Phase.MOVE, 1, 201f, 121f)
        r.frames(0.5)
        assertTrue(r.player.x > start.x + 1)
        assertEquals(start.y, r.player.y, 1e-9)
        assertEquals(setOf(Arrow.UP), r.sink.holds.last()) // its sound (#80)
        r.touch(Phase.UP, 1, 200f, 120f)
        assertEquals(emptySet<Arrow>(), r.sink.holds.last())
        val stopped = r.player
        r.frames(0.5)
        assertEquals(stopped, r.player)
    }

    @Test
    fun withTheButtonsOffTheSameFingerIsTheSwipes() {
        val r = Rig()
        r.session.resize(400f, 800f)
        assertTrue(r.session.pad.boxes().isEmpty())
        r.start(1)
        val start = r.player
        r.touch(Phase.DOWN, 1, 200f, 120f)
        r.frames(0.5)
        assertEquals(start, r.player) // a finger held still is no run
        r.touch(Phase.MOVE, 1, 200f, 20f) // dragged up the screen: a swipe toward the goal
        r.frames(0.5)
        assertTrue(r.player.x > start.x + 1)
    }

    // While the buttons are on, only they run the player (the tester, #80): a swipe elsewhere does nothing.
    @Test
    fun whileTheButtonsAreOnASwipeDoesNotRunThePlayer() {
        val r = Rig(arrows = true)
        r.session.resize(400f, 800f)
        r.start(1)
        val start = r.player
        r.touch(Phase.DOWN, 3, 200f, 500f)
        r.touch(Phase.MOVE, 3, 200f, 400f)
        r.frames(0.5)
        assertEquals(start, r.player)
    }

    // The size (#106): small and back, but not back while the buttons stand so close that normal ones would cover each other.
    @Test
    fun theSizeIsSaidAndKeptAndGrowsBackOnlyWhereThereIsRoom() {
        val r = Rig(arrows = true)
        r.session.resize(400f, 800f)
        r.choose(r.en.settings)
        r.choose(r.en.arrowSize(small = false, fits = true))
        assertEquals("Arrow button size: small", r.spoken.last())
        assertEquals(true, r.prefs.padNow().small)
        r.choose("Arrow button size: small")
        assertEquals("Arrow button size: normal", r.spoken.last())
        r.choose("Arrow button size: normal")
        r.session.pad.place(r.session.pad.pad.moved(Arrow.RIGHT, 170f, 600f, 400f, 800f)) // beside left
        r.session.choose(r.session.focus.value)
        assertEquals("Arrow button size: small. To make them normal, first move them apart.", r.spoken.last())
        assertEquals(true, r.prefs.padNow().small)
    }
}
