package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.cues.nearBoard
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.Side
import dk.cocode.soccer.core.sim.Keeper
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World

private const val STEP_EVERY = 0.35
private const val KEEPER_STEP_EVERY = 0.42
private const val RIVAL_STEP_EVERY = 0.4
private const val MATE_STEP_EVERY = 0.38
private const val OTHERS_GAIN = 0.7

// The footsteps: the player's own, but not in the full match (#193), with the brush of a board near them, and those of the keeper, or of the opponent when there is
// one (#111). The keepers are silent on their lines then, so that steps mean him; one who has come out is heard, the player's with
// the player's kind of step, the other with the opponent's (#122). spatial is the soundscape's: a sound, where, its gain, dull or not.
internal class Footsteps(private val sink: SoundSink, private val spatial: (Sound, World, Vec, Double, Boolean) -> Unit) {
    private var own = 0.0
    private val others = HashMap<Any, Double>() // seconds to the next step of each of the others

    fun reset() {
        own = 0.0
        others.clear()
    }

    fun update(w: World, dt: Double) {
        mine(w, dt)
        val keeper = w.keeper
        if (w.rivals.isEmpty()) {
            if (keeper?.moving == true) theirs(keeper, Sound.KEEPER_STEP, KEEPER_STEP_EVERY, keeper.pos, false, w, dt)
            return
        }
        val (rivals, mates) = heard(w)
        for (r in rivals) if (r.moving) theirs(r, Sound.RIVAL_STEP, RIVAL_STEP_EVERY, r.pos, isBehind(w, r.pos), w, dt)
        for (m in mates) if (m.moving) theirs(m, Sound.STEP, MATE_STEP_EVERY, m.pos, isBehind(w, m.pos), w, dt)
        keeper?.let { out(it, Sound.RIVAL_STEP, w, dt) }
        w.ownKeeper?.let { out(it, Sound.STEP, w, dt) }
    }

    private fun out(k: Keeper, sound: Sound, w: World, dt: Double) {
        if (k.isOut && k.moving) theirs(k, sound, KEEPER_STEP_EVERY, k.pos, isBehind(w, k.pos), w, dt)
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
        if (!w.crowded) sink.play(Sound.STEP, STEP_GAIN) // a footstep is at the player's own feet
        nearBoard(p)?.let { spatial(Sound.BRUSH, w, Vec(p.x, if (it == Side.LEFT) 0.0 else PITCH_W), OTHERS_GAIN, false) }
    }

    private fun theirs(who: Any, sound: Sound, every: Double, at: Vec, behind: Boolean, w: World, dt: Double) {
        val wait = (others[who] ?: 0.0) - dt
        others[who] = if (wait > 0) wait else every
        if (wait <= 0) spatial(sound, w, at, OTHERS_GAIN, behind)
    }
}
