package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.clamp
import dk.cocode.soccer.core.sim.dist
import kotlin.math.abs
import kotlin.random.Random

private const val FROM = 8.0 // m: an opponent begins to be heard this near
private const val FULL = 1.5 // m: and is heard in full from here
private const val OUT_OF_LINE = 4.0 // m to the side: no nearer to being in line than this is not heard
private const val IN_LINE = 1.0 // m to the side: in line

// 0.0 at far, 1.0 at near, and in between as it is.
private fun closeness(d: Double, far: Double, near: Double) = clamp((far - d) / (far - near), 0.0, 1.0)

// While the player has the ball in the full match, how near the opponent is who is nearest to them and in line with them, in front or
// behind (the tester, #193): it swells as that one closes in, and fades as the player gets out of the way.
internal class Pressing(private val hear: (Double, Boolean) -> Unit) {
    private var heard = false

    fun hush() {
        if (heard) hear(0.0, false)
        heard = false
    }

    fun update(w: World) {
        if (!w.crowded || !w.hasBall) return hush()
        val most = w.rivals.maxBy { level(w, it) }
        val level = level(w, most)
        if (level == 0.0) return hush()
        hear(level, isBehind(w, most.pos))
        heard = true
    }

    private fun level(w: World, r: Rival) = closeness(dist(r.pos, w.player), FROM, FULL) * closeness(abs(r.pos.y - w.player.y), OUT_OF_LINE, IN_LINE)
}

private const val PRESSING_RAMP = 0.12 // s: a new level is reached with no step to hear
private const val PRESSING_HZ = 660.0
private const val PRESSING_BEHIND = 0.5 // of its level is left behind the player
private const val PRESSING_LEVEL = 0.012 // at its loudest it is softer than a held arrow button

// Its sound: a soft hollow tone, one of the four the full match had before (#161).
internal class PressingSound(rng: Random) : Bed(rng, PRESSING_RAMP, 0.0) {
    private val dulling = Dulling(Dull.DEEP, PRESSING_BEHIND, PRESSING_RAMP)

    fun follow(level: Double, behind: Boolean) {
        ramp(level)
        dulling.behind = behind
    }

    override fun sample() = dulling.process(PRESSING_LEVEL * (wave(PRESSING_HZ) + 0.3 * wave(3 * PRESSING_HZ)) * swell(3.0, 0.2))
}
