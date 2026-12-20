package dk.cocode.soccer.ui

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

// While the arrow buttons are on, App hides the navigation bar on the screens that show them, so they can be placed down to
// the bottom edge and a touch there is theirs (the tester, #80). Android lets no app switch the bar off: a swipe in from
// the edge brings it back for a moment.
@Composable
internal fun HideNavigationBar(hide: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, hide) {
        val bars = WindowCompat.getInsetsController((view.context as Activity).window, view)
        if (hide) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.navigationBars())
        }
        onDispose { bars.show(WindowInsetsCompat.Type.navigationBars()) }
    }
}
