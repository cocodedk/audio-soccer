package dk.cocode.soccer.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.Pad

private const val BORDER_DP = 3

// The arrow buttons (#62) of pad, on a screen the size of this one: a yellow frame and arrow each, for
// players who see some of the screen, and its name for a screen reader. The touches go to the layer above them. more: what else a
// screen reader is to know of a button.
@Composable
fun ArrowButtons(pad: Pad, name: (Arrow) -> String, more: SemanticsPropertyReceiver.(Arrow) -> Unit = {}) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        for ((arrow, b) in pad.boxes(maxWidth.value, maxHeight.value)) {
            Box(
                Modifier.offset(b.left.dp, b.top.dp).size((b.right - b.left).dp, (b.bottom - b.top).dp).border(BORDER_DP.dp, Palette.accent)
                    .semantics {
                        contentDescription = name(arrow)
                        more(arrow)
                    },
                contentAlignment = Alignment.Center,
            ) { Text(arrow.glyph, color = Palette.accent, fontSize = ((b.bottom - b.top) / 2).sp) }
        }
    }
}
