package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Strike
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.step
import kotlin.math.ceil
import kotlin.math.max

private const val SUB_STEP = 1.0 / 120 // physics sub-step, seconds

// Moves the world on by a frame of dt seconds. on is told each event, and says whether play goes on in this world after it.
internal fun World.frame(dt: Double, dir: Vec, kick: Strike?, on: (Event) -> Boolean) {
    val n = max(1, ceil(dt / SUB_STEP).toInt())
    for (i in 0 until n) for (e in step(this, dt / n, dir, kick.takeIf { i == 0 })) if (!on(e)) return
}
