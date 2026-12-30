package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.clamp
import dk.cocode.soccer.core.sim.dist
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

private const val FROM = 8.0 // m: an opponent begins to be heard this near
private const val FULL = 1.5 // m: and is heard in full from here
private const val OUT_OF_LINE = 4.0 // m to the side: no nearer to being in line than this is not heard
private const val IN_LINE = 1.0 // m to the side: in line

// 0.0 at far, 1.0 at near, and in between as it is.
private fun closeness(d: Double, far: Double, near: Double) = clamp((far - d) / (far - near), 0.0, 1.0)

// While the player has the ball in the full match, how near an opponent is who comes into line with them: the nearest to that in front, and the
// nearest behind, each with a sound of its own (the tester, #193, #276). It swells as that one closes in, and fades as the player gets out of the way.
internal class Pressing(private val hear: (Double, Boolean) -> Unit) {
    private val heard = mutableSetOf<Boolean>() // false: one in front, true: one behind

    fun hush() {
        tell(0.0, behind = false)
        tell(0.0, behind = true)
    }

    fun update(w: World) {
        if (!w.crowded || !w.hasBall) return hush()
        var front = 0.0
        var back = 0.0
        for (r in w.rivals) if (isBehind(w, r.pos)) back = max(back, level(w, r)) else front = max(front, level(w, r))
        tell(front, behind = false)
        tell(back, behind = true)
    }

    private fun tell(level: Double, behind: Boolean) {
        if (level > 0) heard += behind else if (!heard.remove(behind)) return
        hear(level, behind)
    }

    private fun level(w: World, r: Rival) = closeness(dist(r.pos, w.player), FROM, FULL) * closeness(abs(r.pos.y - w.player.y), OUT_OF_LINE, IN_LINE)
}

private const val PRESSING_RAMP = 0.12 // s: a new level is reached with no step to hear

// Its sound: a soft hollow tone, high for one in front and low for one behind. They are the two the teammates had before (#161), which the tester
// asked to keep. At its loudest each is softer than a held arrow button.
internal class PressingSound(rng: Random, behind: Boolean) : Bed(rng, PRESSING_RAMP, 0.0) {
    private val hz = if (behind) 392.0 else 660.0
    private val loudest = if (behind) 0.013 else 0.012

    override fun sample() = loudest * (wave(hz) + 0.3 * wave(3 * hz)) * swell(3.0, 0.2)
}
