package dk.cocode.soccer.ui

import android.app.Activity
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsAnimationControlListenerCompat
import androidx.core.view.WindowInsetsAnimationControllerCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type.navigationBars
import androidx.core.view.WindowInsetsCompat.Type.tappableElement
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
import androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

// While the arrow buttons are on, App hides the navigation bar on the screens that show them, so they can be placed down to
// the bottom edge and a touch there is theirs (the tester, #80). Android lets no app switch the bar off: a slide in from the
// edge brings it back. Where it holds buttons the next press would be Back or Home, so there the bar comes back in the way
// that tells the app, which hides it again at once (#249). Where it takes gestures, that way would let any slide up from the
// edge leave the game, so there it comes back for a moment only, as it does before Android 11, which cannot hide it at once.
@Composable
internal fun HideNavigationBar(hide: Boolean, holdsButtons: (WindowInsetsCompat?) -> Boolean = ::buttonsCanGo) {
    val view = LocalView.current
    DisposableEffect(view, hide) {
        val window = (view.context as Activity).window
        val bars = WindowCompat.getInsetsController(window, view)
        var on = hide // a hide still waiting its turn when this ends must not take the bar from the next screen
        if (hide) {
            val buttons = holdsButtons(ViewCompat.getRootWindowInsets(view))
            bars.systemBarsBehavior = if (buttons) BEHAVIOR_DEFAULT else BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            val slideAway = { if (on) bars.hide(navigationBars()) }
            if (!buttons) {
                slideAway()
            } else {
                // Not after a hide() of the other kind: on Android 13 the game's area then stays above the place of the bar (#267).
                bars.hideAtOnce(slideAway)
                ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { decor, insets ->
                    if (insets.isVisible(navigationBars())) decor.post { if (on) bars.hideAtOnce(slideAway) } // after Android has begun to show it
                    ViewCompat.onApplyWindowInsets(decor, insets)
                }
            }
        }
        onDispose {
            on = false
            ViewCompat.setOnApplyWindowInsetsListener(window.decorView, null)
            bars.show(navigationBars())
        }
    }
}

// The bar's buttons take taps; a gesture bar lets them through.
private fun buttonsCanGo(insets: WindowInsetsCompat?) =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && insets != null && insets.getInsetsIgnoringVisibility(tappableElement()).bottom > 0

// With no animation: while the bar slides out of sight, for a second or more, its buttons still take the presses (#259). otherwise: what to do
// when Android does not hand the bar over for that.
private fun WindowInsetsControllerCompat.hideAtOnce(otherwise: () -> Unit) =
    controlWindowInsetsAnimation(navigationBars(), 0, null, null, HiddenAtOnce(otherwise))

internal class HiddenAtOnce(private val otherwise: () -> Unit) : WindowInsetsAnimationControlListenerCompat {
    override fun onReady(controller: WindowInsetsAnimationControllerCompat, types: Int) = controller.finish(false)
    override fun onFinished(controller: WindowInsetsAnimationControllerCompat) = Unit
    override fun onCancelled(controller: WindowInsetsAnimationControllerCompat?) {
        if (controller == null) otherwise() // null: it was never handed over
    }
}
