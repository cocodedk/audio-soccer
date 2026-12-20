package dk.cocode.soccer.ui

import android.view.View
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.cancel
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.game.Rig
import dk.cocode.soccer.game.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun play(r: Rig, insets: WindowInsets = WindowInsets(0)) {
        r.start(2)
        compose.setContent { SoccerTheme { PlayScreen(r.session, insets) } }
    }

    // A finger put down low on the screen and dragged up it, and held there.
    private fun TouchInjectionScope.dragUp(endY: Float = bottom - 600f) {
        down(Offset(centerX, bottom - 100f))
        moveTo(Offset(centerX, endY))
    }

    @Test
    fun aTapOnTheScreenIsAKick() {
        val r = Rig()
        play(r)
        compose.onRoot().performTouchInput { click() }
        r.frames(0.1)
        assertTrue(r.log.contains("event Kick"))
    }

    @Test
    fun aFingerDraggedUpTheScreenRunsTowardTheGoal() {
        val r = Rig()
        play(r)
        val x = r.player.x
        compose.onRoot().performTouchInput { dragUp() }
        r.frames(1.0)
        assertTrue(r.player.x > x + 3)
        compose.onRoot().performTouchInput { up() }
        assertEquals(Screen.Play(2), r.screen)
    }

    // The layer of touches is the whole screen, below the system bars as well: a drag may begin or end in their space.
    @Test
    fun aDragIntoTheSpaceOfTheSystemBarsStillSteers() {
        val r = Rig()
        play(r, WindowInsets(top = 100.dp))
        val x = r.player.x
        compose.onRoot().performTouchInput { dragUp(endY = 5f) }
        r.frames(1.0)
        assertTrue(r.player.x > x + 3)
    }

    // The arrow buttons (#62): drawn when they are on, and a finger held on one runs that way.
    @Test
    fun aFingerHeldOnTheDrawnUpButtonRunsTowardTheGoal() {
        val r = Rig(arrows = true)
        play(r)
        compose.onNodeWithText(Arrow.DOWN.glyph).assertExists()
        val up = compose.onNodeWithText(Arrow.UP.glyph).fetchSemanticsNode().boundsInRoot.center
        val x = r.player.x
        compose.onRoot().performTouchInput { down(up) }
        r.frames(1.0)
        assertTrue(r.player.x > x + 3)
    }

    // HideNavigationBar hides the bar while asked, and brings it back after (#80); when, is PadChoices.hidesBar.
    @Test
    fun theNavigationBarIsHiddenWhileAskedAndBackAfter() {
        lateinit var view: View
        var hide by mutableStateOf(true)
        compose.setContent {
            view = LocalView.current
            HideNavigationBar(hide)
        }
        compose.waitForIdle()
        fun shown() = ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.navigationBars())
        assertEquals(false, shown())
        hide = false
        compose.waitForIdle()
        assertEquals(true, shown())
    }

    // Compose hands a cancelled finger over as a lift that is already consumed: the session has to be told it was cancelled.
    @Test
    fun aCancelledFingerStopsTheRunAndTheNextDragSteersAgain() {
        val r = Rig()
        play(r)
        val x = r.player.x
        compose.onRoot().performTouchInput { dragUp() }
        r.frames(1.0)
        assertTrue(r.player.x > x + 3)
        compose.onRoot().performTouchInput { cancel() }
        val stopped = r.player
        r.frames(1.0)
        assertEquals(stopped, r.player)
        compose.onRoot().performTouchInput { dragUp() }
        r.frames(1.0)
        assertTrue(r.player.x > stopped.x + 3)
    }
}
