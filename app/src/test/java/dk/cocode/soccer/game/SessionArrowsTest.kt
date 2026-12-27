package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.Sound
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

    // The tester's phone hands over the press and the release at once (#197).
    @Test
    fun aPressReleasedBeforeTheNextFrameStillRunsAndSounds() {
        val r = Rig(arrows = true)
        r.session.resize(400f, 800f)
        r.start(1)
        val start = r.player
        r.touch(Phase.DOWN, 1, 200f, 120f)
        r.touch(Phase.UP, 1, 200f, 120f)
        assertEquals(setOf(Arrow.UP), r.sink.holds.last())
        r.frames(0.5)
        assertEquals(0.4, r.player.x - start.x, 0.1)
        assertEquals(emptySet<Arrow>(), r.sink.holds.last())
    }

    @Test
    fun aShortPressRunsAlsoWhenTheNextFrameIsLate() {
        val r = Rig(arrows = true)
        r.session.resize(400f, 800f)
        r.start(1)
        val start = r.player
        r.touch(Phase.DOWN, 1, 200f, 120f)
        r.touch(Phase.UP, 1, 200f, 120f)
        r.now += 200
        r.session.frame(0.2)
        assertTrue(r.player.x > start.x)
        assertEquals(emptySet<Arrow>(), r.sink.holds.last())
    }

    // Two fingers: the short press is over as the other one, on no button, lifts.
    @Test
    fun aShortPressGoesQuietAlsoWhenAnotherFingerEndsIt() {
        val r = Rig(arrows = true)
        r.session.resize(400f, 800f)
        r.start(1)
        r.touch(Phase.DOWN, 2, 200f, 500f)
        r.touch(Phase.DOWN, 1, 200f, 120f)
        r.touch(Phase.UP, 1, 200f, 120f)
        r.now += 200
        r.touch(Phase.UP, 2, 200f, 500f)
        assertEquals(emptySet<Arrow>(), r.sink.holds.last())
        r.touch(Phase.DOWN, 1, 200f, 120f)
        r.touch(Phase.UP, 1, 200f, 120f)
        r.touch(Phase.DOWN, 1, 200f, 500f) // the same number, now on no button
        assertEquals(emptySet<Arrow>(), r.sink.holds.last())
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

    private fun withShot() = Rig(arrows = true).apply {
        session.resize(400f, 800f)
        choose(en.settings)
        choose(en.shotButton(false))
    }

    // The ball is at the player's feet in level 2; the shot button is around (200, 440).
    @Test
    fun theShotButtonKicksAlsoWithAnArrowHeldAndATapDoesNot() {
        val r = withShot()
        assertEquals(r.en.shotButton(true), r.spoken.last())
        assertEquals(setOf(Arrow.SHOT), r.prefs.padNow().extras)
        r.session.back()
        r.start(2)
        r.frames(0.1)
        fun kicks() = r.sink.plays.count { it == Sound.KICK }
        repeat(2) { // the first only cuts off the round's start line
            r.touch(Phase.DOWN, 1, 30f, 300f)
            r.touch(Phase.UP, 1, 30f, 300f)
            r.frames(0.1)
        }
        assertEquals(0, kicks())
        r.touch(Phase.DOWN, 2, 200f, 120f) // up, held
        r.frames(0.2)
        r.touch(Phase.MOVE, 2, 200f, 440f) // slid onto the shot button
        r.frames(0.1)
        assertEquals(0, kicks())
        r.touch(Phase.MOVE, 2, 200f, 120f)
        r.touch(Phase.DOWN, 3, 200f, 440f)
        r.frames(0.1)
        assertEquals(0, kicks()) // it gets stronger until the finger lifts (#214)
        assertEquals(setOf(Arrow.UP, Arrow.SHOT), r.sink.holds.last())
        r.touch(Phase.UP, 3, 200f, 440f)
        r.frames(0.1)
        assertEquals(1, kicks())
    }

    // The defend button is around (200, 744): a tap on it speaks, and one that slides onto it does nothing (#201).
    @Test
    fun theDefendButtonCallsTheTeamBack() {
        val r = Rig(arrows = true)
        r.session.resize(400f, 800f)
        r.choose(r.en.settings)
        r.choose(r.en.defendButton(false))
        assertEquals(r.en.defendButton(true), r.spoken.last())
        r.session.back()
        r.choose(r.en.full(5))
        r.beginRound()
        val said = r.spoken.size
        r.touch(Phase.DOWN, 1, 200f, 440f)
        r.touch(Phase.MOVE, 1, 200f, 744f)
        assertEquals(said, r.spoken.size)
        r.touch(Phase.DOWN, 2, 200f, 744f)
        assertEquals(setOf(Arrow.DEFEND), r.sink.holds.last())
        r.touch(Phase.UP, 2, 200f, 744f)
        assertEquals("Your team has the ball", r.spoken.last())
    }

    @Test
    fun theShotButtonGoesAgain() {
        val r = withShot()
        r.choose(r.en.shotButton(true))
        assertEquals("Shot button: off", r.spoken.last())
        assertEquals(4, r.session.pad.boxes().size)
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
