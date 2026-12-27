package dk.cocode.soccer.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import dk.cocode.soccer.game.Screen
import dk.cocode.soccer.game.Session

private const val NANOS = 1_000_000_000.0

// The screen stays lit while on is true, so that a screen that goes dark does not take the app to the background.
@Composable
private fun KeepScreenOn(on: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, on) {
        view.keepScreenOn = on
        onDispose { view.keepScreenOn = false }
    }
}

// The whole app: the screen the session is on, and the session's frames, one for each frame the display draws.
@Composable
fun App(session: Session) {
    val screen by session.screen.collectAsState()
    val awake by session.awake.collectAsState()
    KeepScreenOn(awake)
    HideNavigationBar(session.pad.hidesBar(screen))
    LaunchedEffect(session) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                session.frame(if (last == 0L) 0.0 else (now - last) / NANOS)
                last = now
            }
        }
    }
    SoccerTheme {
        // The surface gives the text its colour (white on black), which a bare background does not.
        // Its size reaches the session from layout too, for a screen reader's player, whose menus have no layer of touches.
        val density = LocalDensity.current.density
        val sized = Modifier.fillMaxSize().onSizeChanged { session.resize(it.width / density, it.height / density) }
        Surface(sized, color = MaterialTheme.colorScheme.background) {
            when (screen) {
                is Screen.Play -> PlayScreen(session)
                Screen.Arrange -> ArrangeScreen(session)
                is Screen.Place -> PlaceScreen(session)
                else -> MenuScreen(session)
            }
        }
    }
}
