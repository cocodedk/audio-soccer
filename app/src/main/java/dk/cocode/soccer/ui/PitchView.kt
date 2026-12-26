package dk.cocode.soccer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.POST_LEFT
import dk.cocode.soccer.core.sim.POST_RIGHT
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.game.Pitch
import kotlin.math.min

// Sizes as drawn, in metres of pitch: the ball and the posts larger than real, so they can be seen.
private const val BALL_DRAWN = 0.45
private const val PLAYER_DRAWN = 0.7
private const val POST_DRAWN = 0.3

// Where the pitch is on a canvas of width x height: as large as fits, in the middle, turned so that up the screen is toward the
// goal and right is the player's right. A point (x toward the goal, y from the player's left) lands at (y, PITCH_L - x).
internal class PitchFrame(width: Float, height: Float) {
    val scale = min(width / PITCH_W.toFloat(), height / PITCH_L.toFloat())
    val size = Size(scale * PITCH_W.toFloat(), scale * PITCH_L.toFloat())
    val left = (width - size.width) / 2
    val top = (height - size.height) / 2

    fun at(v: Vec) = Offset(left + scale * v.y.toFloat(), top + scale * (PITCH_L - v.x).toFloat())
}

// The pitch from above, as the shapes of Palette and no words. It takes no touches. The pitch is read as it is drawn, so a
// frame of play redraws this and recomposes nothing. Nothing but the field is drawn before a round has started.
@Composable
fun PitchView(pitch: () -> Pitch?) {
    Canvas(Modifier.fillMaxSize()) { drawPitch(pitch()) }
}

internal fun DrawScope.drawPitch(pitch: Pitch?) {
    val frame = PitchFrame(size.width, size.height)
    fun disc(colour: Color, v: Vec, radius: Double, style: DrawStyle = Fill) =
        drawCircle(colour, (radius * frame.scale).toFloat(), frame.at(v), style = style)

    drawRect(Palette.lines, Offset(frame.left, frame.top), frame.size, style = Stroke(frame.scale * 0.2f))
    // A goal on the end line at x: the line between its posts, and the posts.
    fun goal(colour: Color, x: Double) {
        val posts = listOf(Vec(x, POST_LEFT), Vec(x, POST_RIGHT))
        drawLine(colour, frame.at(posts[0]), frame.at(posts[1]), strokeWidth = frame.scale * 0.5f)
        posts.forEach { disc(colour, it, POST_DRAWN) }
    }
    goal(Palette.accent, PITCH_L)
    if (pitch == null) return
    if (pitch.ownKeeper != null) goal(Palette.player, 0.0) // the player's own, in a match where they have one to defend (#153)
    // An opponent is a ring in the keepers' colour, so he is told from them.
    listOfNotNull(pitch.keeper, pitch.ownKeeper).forEach { disc(Palette.keeper, it, PLAYER_DRAWN) }
    pitch.rivals.forEach { disc(Palette.keeper, it, PLAYER_DRAWN, Stroke(frame.scale * 0.4f)) }
    pitch.mates.forEach { disc(Palette.player, it, PLAYER_DRAWN, Stroke(frame.scale * 0.4f)) } // a ring in the player's colour
    disc(Palette.ball, pitch.ball, BALL_DRAWN)
    disc(Palette.player, pitch.player, PLAYER_DRAWN)
    if (pitch.hasBall) disc(Palette.lines, pitch.player, PLAYER_DRAWN, Stroke(frame.scale * 0.15f))
}
