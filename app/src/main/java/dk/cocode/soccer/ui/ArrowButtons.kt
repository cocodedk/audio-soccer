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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.Box as ArrowBox

private const val GLYPH_SP = 48
private const val BORDER_DP = 3

// The arrow buttons (#62), drawn where boxes puts them on a screen the size of this one, in dp: a yellow frame and arrow each,
// for players who see some of the screen. The touches go to the layer above them, which hands them to the session.
@Composable
fun ArrowButtons(boxes: (Float, Float) -> Map<Arrow, ArrowBox>) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        for ((arrow, b) in boxes(maxWidth.value, maxHeight.value)) {
            Box(
                Modifier.offset(b.left.dp, b.top.dp).size((b.right - b.left).dp, (b.bottom - b.top).dp).border(BORDER_DP.dp, Palette.accent),
                contentAlignment = Alignment.Center,
            ) { Text(arrow.glyph, color = Palette.accent, fontSize = GLYPH_SP.sp) }
        }
    }
}
