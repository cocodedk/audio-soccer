package dk.cocode.soccer.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.game.Session

private const val PLAYER_DP = 40

// Where the players of the full match stand (#199): the pitch fills the screen, each a ring with their number, one mid-drag included, and
// the last thing said, which a screen reader announces. As on the arrange screen the layer of touches stays on with a screen reader.
@Composable
fun PlaceScreen(session: Session, insets: WindowInsets = WindowInsets.safeDrawing) {
    val team by session.placer.team.collectAsState()
    val said by session.lastLine.collectAsState()
    BoxWithConstraints(Modifier.fillMaxSize().border(2.dp, Palette.lines)) {
        Text(said, Modifier.windowInsetsPadding(insets).padding(16.dp).then(Polite))
        team.spots.forEachIndexed { i, at ->
            val x = maxWidth * (at.y / PITCH_W).toFloat() - (PLAYER_DP / 2).dp
            val y = maxHeight * (1 - at.x / PITCH_L).toFloat() - (PLAYER_DP / 2).dp
            Box(Modifier.offset(x, y).size(PLAYER_DP.dp).border(3.dp, Palette.player, CircleShape).clearAndSetSemantics {}, Alignment.Center) {
                Text("${i + 1}", color = Palette.player)
            }
        }
        Box(Modifier.fillMaxSize().touchSurface(session))
    }
}
