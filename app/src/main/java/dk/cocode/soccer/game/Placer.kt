package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Phase
import dk.cocode.soccer.core.input.Touch
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.roundHalfUp
import dk.cocode.soccer.core.text.UiStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// The screen to place the players of the full match with a finger (#199). The pitch fills it, the player's own goal at the bottom. A finger
// takes the one nearest to where it lands and says who that is and where they stand. Dragged, that one goes where the finger is, and let go
// the game says where they stand now, or, on another one, that they went back.
internal class Placer(private val choice: RivalChoice, private val ui: () -> UiStrings, private val say: (String) -> Unit) {
    private var widthDp = 1f
    private var heightDp = 1f
    private val shown = MutableStateFlow(choice.team)
    val team: StateFlow<Team> = shown // as drawn, one mid-drag included
    private val finger = DragFinger(::take, { player, t -> shown.value = shown.value.moved(player, onPitch(t)) }, ::drop, { _, _, _ -> }) { shown.value = choice.team }

    fun resize(widthDp: Float, heightDp: Float) {
        this.widthDp = widthDp
        this.heightDp = heightDp
    }

    fun touch(phase: Phase, t: Touch) = finger.touch(phase, t)

    // Also as the screen opens.
    fun reset() = finger.reset()

    private fun onPitch(t: Touch) = Vec((1 - t.y / heightDp) * PITCH_L, t.x / widthDp * PITCH_W)

    private fun take(t: Touch): Int = shown.value.nearest(onPitch(t)).also { say(standing(it)) }

    private fun drop(player: Int) {
        val clash = shown.value.clash(player)
        if (clash == null) {
            choice.keep(shown.value)
            say(standing(player))
        } else {
            reset()
            say(ui().tooNear(clash + 1))
        }
    }

    private fun standing(player: Int): String {
        val at = shown.value.spots[player]
        val left = at.y < PITCH_W / 2
        return ui().playerAt(player + 1, roundHalfUp(at.x).toInt(), roundHalfUp(if (left) at.y else PITCH_W - at.y).toInt(), left)
    }
}
