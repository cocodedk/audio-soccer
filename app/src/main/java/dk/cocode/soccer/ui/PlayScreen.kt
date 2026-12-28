package dk.cocode.soccer.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dk.cocode.soccer.game.Pitch
import dk.cocode.soccer.game.Session
import kotlinx.coroutines.delay

private const val DRAW_EVERY_MS = 50L

// A round: the pitch, the last thing said and the arrow buttons when they are on, under a layer that takes every touch (the whole screen is the control). What is
// drawn keeps clear of the system bars (insets); the layer of touches does not need to. App keeps the screen on.
@Composable
fun PlayScreen(session: Session, insets: WindowInsets = WindowInsets.safeDrawing) {
    // Not on every frame: that was most of the game's work, and a slow phone needs it for the sounds (#240).
    val pitch = produceState<Pitch?>(null, session) {
        while (true) {
            value = session.pitch.value
            delay(DRAW_EVERY_MS)
        }
    }
    val said by session.lastLine.collectAsState()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(insets).padding(8.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth()) { PitchView { pitch.value } }
            Text(said)
        }
        if (session.pad.on) ArrowButtons(session.pad.pad, session.ui::arrowName)
        Box(Modifier.fillMaxSize().touchSurface(session))
    }
}
