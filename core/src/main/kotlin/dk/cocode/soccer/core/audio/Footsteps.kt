package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.cues.nearBoard
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.Side
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World

private const val STEP_EVERY = 0.35
private const val KEEPER_STEP_EVERY = 0.42
private const val RIVAL_STEP_EVERY = 0.4
private const val OTHERS_GAIN = 0.7

// The footsteps: the player's own, with the brush of a board near them, and those of the keeper, or of the opponent when there is
// one (#111): the keepers are silent then, so that steps mean him. spatial is the soundscape's: a sound, where, its gain, dull or not.
internal class Footsteps(private val sink: SoundSink, private val spatial: (Sound, World, Vec, Double, Boolean) -> Unit) {
    private var own = 0.0
    private var other = 0.0

    fun reset() {
        own = 0.0
        other = 0.0
    }

    fun update(w: World, dt: Double) {
        mine(w, dt)
        val rival = w.rival
        if (rival == null) w.keeper?.let { if (it.moving) theirs(Sound.KEEPER_STEP, KEEPER_STEP_EVERY, it.pos, false, w, dt) }
        else if (rival.moving) theirs(Sound.RIVAL_STEP, RIVAL_STEP_EVERY, rival.pos, isBehind(w, rival.pos), w, dt)
    }

    private fun mine(w: World, dt: Double) {
        val p = w.player
        if (!w.playerMoving) {
            own = 0.05
            return
        }
        own -= dt
        if (own > 0) return
        own = STEP_EVERY
        sink.play(Sound.STEP, STEP_GAIN) // a footstep is at the player's own feet
        nearBoard(p)?.let { spatial(Sound.BRUSH, w, Vec(p.x, if (it == Side.LEFT) 0.0 else PITCH_W), OTHERS_GAIN, false) }
    }

    private fun theirs(sound: Sound, every: Double, at: Vec, behind: Boolean, w: World, dt: Double) {
        other -= dt
        if (other > 0) return
        other = every
        spatial(sound, w, at, OTHERS_GAIN, behind)
    }
}
