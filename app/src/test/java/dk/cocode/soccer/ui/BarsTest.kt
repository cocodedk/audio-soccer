package dk.cocode.soccer.ui

import android.view.View
import android.view.WindowInsetsAnimationController
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsAnimationControllerCompat
import androidx.core.view.WindowInsetsCompat.Type.navigationBars
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// HideNavigationBar hides the bar while asked, and brings it back after (#80); when, is PadChoices.hidesBar.
@RunWith(RobolectricTestRunner::class)
class BarsTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var view: View
    private var hide by mutableStateOf(true)

    private fun shown(): Boolean? {
        compose.waitForIdle()
        return ViewCompat.getRootWindowInsets(view)?.isVisible(navigationBars())
    }

    private fun open(buttons: Boolean) = compose.setContent {
        view = LocalView.current
        HideNavigationBar(hide) { buttons } // Robolectric's own bar holds none
    }

    @Test
    fun theNavigationBarIsHiddenWhileAskedAndBackAfter() {
        compose.setContent {
            view = LocalView.current
            HideNavigationBar(hide)
        }
        assertEquals(false, shown())
        hide = false
        assertEquals(true, shown())
    }

    // As a slide in from the edge does on a phone with navigation buttons (#249). One that takes gestures is left to Android.
    @Test
    fun aBarThatComesBackWhileHiddenIsHiddenAgain() {
        open(buttons = true)
        assertEquals(false, shown())
        compose.runOnUiThread { ViewCompat.getWindowInsetsController(view)?.show(navigationBars()) }
        assertEquals(false, shown())
    }

    @Test
    fun aGestureBarThatComesBackIsLeftAlone() {
        open(buttons = false)
        assertEquals(false, shown())
        compose.runOnUiThread { ViewCompat.getWindowInsetsController(view)?.show(navigationBars()) }
        assertEquals(true, shown())
    }

    // Robolectric gives no window the control of its bars, so what is done with it is asked for here.
    @Test
    fun givenTheBarTheGameHidesItWithNoAnimation() {
        val finished = mutableListOf<Boolean>()
        val type = WindowInsetsAnimationController::class.java
        val phones = Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, method, args ->
            if (method.name == "finish") finished += args[0] as Boolean
            null
        }
        val given = WindowInsetsAnimationControllerCompat::class.java.getDeclaredConstructor(type).apply { isAccessible = true }.newInstance(phones)
        var slides = 0
        val hidden = HiddenAtOnce { slides++ }
        hidden.onReady(given, navigationBars())
        hidden.onFinished(given)
        assertEquals(listOf(false), finished) // shown: no
        hidden.onCancelled(given)
        assertEquals("it had the bar", 0, slides)
        hidden.onCancelled(null)
        assertEquals("not given it, the game lets it slide away", 1, slides)
    }
}
