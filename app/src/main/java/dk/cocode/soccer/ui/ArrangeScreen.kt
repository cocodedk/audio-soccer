package dk.cocode.soccer.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import dk.cocode.soccer.game.Session

// Where the arrow buttons go (#62): the buttons as they are now, a button mid-drag included, and the last thing said, which a
// screen reader announces. The layer of touches stays on with a screen reader too, for the drag its double-tap and hold hands
// over.
@Composable
fun ArrangeScreen(session: Session, insets: WindowInsets = WindowInsets.safeDrawing) {
    val pad by session.pad.pads.collectAsState()
    val said by session.lastLine.collectAsState()
    Box(Modifier.fillMaxSize()) {
        Text(said, Modifier.windowInsetsPadding(insets).padding(16.dp).then(Polite))
        ArrowButtons(pad, session.ui::arrowName) { a -> onClick(session.ui.duplicate(a)) { session.duplicate(a); true } }
        Box(Modifier.fillMaxSize().touchSurface(session))
    }
}
