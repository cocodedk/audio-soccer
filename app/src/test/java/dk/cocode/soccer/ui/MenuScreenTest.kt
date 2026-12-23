package dk.cocode.soccer.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.cancel
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import dk.cocode.soccer.game.Rig
import dk.cocode.soccer.game.Screen
import dk.cocode.soccer.platform.TtsState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MenuScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun show(r: Rig, insets: WindowInsets = WindowInsets(0)) =
        compose.setContent { SoccerTheme { MenuScreen(r.session, insets) } }

    // The screen with a screen reader on: the options are the buttons to choose from.
    private fun showWithReader() = Rig(readerOn = true).also(::show)

    private fun click(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    private fun assertAllButtons(r: Rig) {
        for (text in r.items) compose.onNode(hasText(text).and(button)).assertExists()
    }

    @Test
    fun everyOptionIsAButtonWithItsText() {
        val r = showWithReader()
        assertEquals(10, r.items.size)
        assertAllButtons(r)
    }

    @Test
    fun clickingAButtonChoosesItAndTheScreenFollows() {
        val r = showWithReader()
        click(r.en.settings)
        assertEquals(Screen.Settings, r.screen)
        assertAllButtons(r)
        assertTrue(r.spoken.isEmpty())
    }

    @Test
    fun theHandOverLineIsAPoliteLiveRegion() {
        val r = showWithReader()
        compose.onNodeWithText(r.en.levelNames[0]).performClick()
        compose.onNodeWithText(r.en.handOver)
            .assert(polite)
        compose.onNode(hasText(r.en.backToMenu).and(button)).assertExists()
    }

    @Test
    fun theHowToPlayLinesAreShown() {
        val r = showWithReader()
        compose.onNodeWithText(r.en.howToPlay).performClick()
        for (line in r.en.howToPlayLines) compose.onNodeWithText(line).assertExists()
    }

    @Test
    fun noEngineShowsItsMessageAndNoOption() {
        val r = Rig(readerOn = true, state = TtsState.NO_ENGINE)
        show(r)
        compose.onNodeWithText(r.en.noEngine).assertExists()
    }

    @Test
    fun theNoEngineTextIsAPoliteLiveRegion() {
        val r = Rig(readerOn = true, state = TtsState.NO_ENGINE)
        show(r)
        compose.onNodeWithText(r.en.noEngine).assert(polite)
    }

    // With the system bars drawn over the app (Android 15 and later) the first line would sit under the status bar.
    @Test
    fun theFirstOptionKeepsClearOfTheSystemBars() {
        val r = Rig(readerOn = true)
        show(r, WindowInsets(top = 100.dp))
        val top = compose.onNode(hasText(r.items[0]).and(button)).getUnclippedBoundsInRoot().top
        assertTrue("the first option starts at $top, under the bar", top >= 100.dp)
    }

    @Test
    fun theLayerOfTouchesStillCoversTheWholeScreenBelowTheSystemBars() {
        val r = Rig()
        show(r, WindowInsets(top = 100.dp))
        compose.onRoot().performTouchInput { swipeDown() } // from the very top, inside the inset
        compose.waitForIdle()
        assertEquals(1, r.session.focus.value)
    }

    @Test
    fun theSoundTourShowsWhatItSaid() {
        val r = showWithReader()
        compose.onNodeWithText(r.en.learnSounds).performClick()
        compose.onNodeWithText(r.game.learnCalls)
            .assert(polite)
    }

    @Test
    fun withNoScreenReaderASwipeOnTheScreenMovesTheCursorAndSpeaksTheOption() {
        val r = Rig()
        show(r)
        compose.onRoot().performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertEquals(1, r.session.focus.value)
        assertEquals(r.en.levelNames[1], r.spoken.last())
    }

    // A slow scroll with two fingers, as a player asked for: with one finger this slow, the menu would explore instead.
    @Test
    fun withNoScreenReaderASlowTwoFingerSwipeMovesTheCursor() {
        val r = Rig()
        show(r)
        compose.onRoot().performTouchInput {
            down(0, center)
            down(1, center + Offset(80f, 0f))
            repeat(5) {
                updatePointerBy(0, Offset(0f, height / 15f))
                updatePointerBy(1, Offset(0f, height / 15f))
                move(delayMillis = 200)
            }
            up(0)
            up(1)
        }
        compose.waitForIdle()
        assertEquals(1, r.session.focus.value)
        assertEquals(r.en.levelNames[1], r.spoken.last())
    }

    // The cancelled finger would otherwise stay the one the menu follows, and a new finger (a new id) would be ignored.
    @Test
    fun aCancelledTouchLeavesTheMenuReadyForTheNextSwipe() {
        val r = Rig()
        show(r)
        compose.onRoot().performTouchInput {
            down(center)
            cancel()
        }
        compose.waitForIdle()
        compose.onRoot().performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertEquals(1, r.session.focus.value)
        assertEquals(r.en.levelNames[1], r.spoken.last())
    }

    @Test
    fun theSelfVoicingLayerGoesWhenAScreenReaderComesOn() {
        val r = Rig()
        show(r)
        click(r.en.settings) // the layer takes this touch, and it chooses nothing
        assertEquals(Screen.Home, r.screen)
        r.reader.on.value = true
        compose.waitForIdle()
        click(r.en.settings) // now it reaches the button
        assertEquals(Screen.Settings, r.screen)
    }
}
