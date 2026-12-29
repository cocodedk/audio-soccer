package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.cues.distanceGain
import dk.cocode.soccer.core.cues.kickFade
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.clamp
import dk.cocode.soccer.core.sim.dist
import kotlin.math.abs
import kotlin.math.min

private const val OWN_GAIN = 0.5 // the player's own ball, so that the arrow buttons' sounds are heard over it (#114)
private const val IN_LINE = 1.0 // m to the side: a ball that is not the player's own is in line with them from here
private const val STAYS_IN_LINE = 1.6 // and until here, so that it does not flutter

// The sound of a ball that rolls: the player's choice (#87), another when it was kicked (#142, not in the full match), and in the full match one for each side
// that a ball not the player's own is on (#193), an opponent's or any other (#257). A rattle is one knock after another, played by rattle: a gain, and whether it is deep behind. The player's own ball is silent, so that
// the arrow buttons are heard (the tester, #114), but in the full match, where their steps are, it rattles softly (#193).
internal class RollingBall(private val sink: SoundSink, private val choice: () -> BallSounds, private val rattle: (World, Double, Boolean) -> Unit) {
    private var grain = 0.0
    private var steady = false // a steady ball sounds now
    private var inLine = false

    fun reset() {
        grain = 0.0
        inLine = false
    }

    // The ball is still: a steady ball goes quiet, as the rattle does by itself.
    fun end() {
        inLine = false
        quiet()
    }

    private fun quiet() {
        if (steady) sink.endRoll()
        steady = false
    }

    // pan: how far the ball is to the side. kicked: it was kicked, and nobody has had it since.
    fun update(w: World, speed: Double, dt: Double, kicked: Boolean, pan: Double) {
        if (w.hasBall) inLine = false
        val floor = when {
            w.hasBall -> null
            w.crowded -> crowdedFloor(w)
            kicked -> choice().rolling.kicked()
            else -> choice().rolling.floor
        }
        if (floor != null) {
            steady = true
            // A kicked ball fades as it goes away from the player, more than other sounds do, so it is heard to leave (the tester, #121).
            val away = dist(w.player, w.ball)
            sink.roll(floor, distanceGain(away) * (if (kicked) kickFade(away) else 1.0), isBehind(w, w.ball), pan, deep(w))
            return
        }
        quiet()
        if (!w.hasBall) knock(w, speed, dt, 1.0) else if (w.crowded) knock(w, speed, dt, OWN_GAIN)
    }

    private fun crowdedFloor(w: World): Floor? {
        val aside = w.ball.y - w.player.y
        inLine = abs(aside) < if (inLine) STAYS_IN_LINE else IN_LINE
        val theirs = w.rivalsHaveBall
        val chosen = choice()
        return when {
            inLine -> if (theirs) chosen.rivals() else chosen.loose.inLine
            aside < 0 -> if (theirs) Floor.BARREL else chosen.loose.left
            else -> if (theirs) Floor.METAL else chosen.loose.right
        }
    }

    private fun knock(w: World, speed: Double, dt: Double, gain: Double) {
        grain -= dt
        if (grain > 0) return
        grain = clamp(0.16 - speed * 0.009, 0.035, 0.16)
        rattle(w, gain * (0.45 + min(speed / 14, 1.0) * 0.55), deep(w))
    }

    private fun deep(w: World) = w.crowded && w.rivalsHaveBall
}
