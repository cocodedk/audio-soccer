package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Strike
import dk.cocode.soccer.core.sim.Vec

internal const val FOUL_STOPS = 1.5 // seconds after a foul or an offside in which nothing starts play

// The clock of a round. It starts at the player's first move: an arrow, or the kick, which alone starts it where the arrows only aim (#230).
// Before a free kick it stands for a moment whatever the player does, so that one who still runs does not lose it (the tester, #252). After
// half-time only a tap or the shot button starts it, so that no finger on the screen does by accident (the tester, #277);
// so it is at an opponent's kick in the practice, a moment after the tap (#281).
internal class Clock {
    var runs = false
        private set
    private var stopped = 0.0 // seconds it still stands
    private var kick: Strike? = null
    private var tapped = false
    private var ready = 0.0 // seconds from the tap to the start
    var waitsForTap = false
        private set

    fun stop(seconds: Double) {
        runs = false
        stopped = seconds
        kick = null
        tapped = false
    }

    fun waitForTap(then: Double = 0.0) {
        waitsForTap = true
        ready = then
    }

    fun kick(strike: Strike) {
        if (stopped > 0) return
        if (waitsForTap) {
            waitsForTap = false
            tapped = true
            stopped = ready
        } else {
            kick = strike
        }
    }

    // A frame of dt seconds, with the direction dir held. aims: the arrows only aim now.
    fun update(dt: Double, dir: Vec, aims: Boolean) {
        if (stopped > 0) stopped -= dt else runs = runs || tapped || kick != null || dir != Vec.ZERO && !aims && !waitsForTap
    }

    // The kick that waits, once.
    fun takeKick(): Strike? = kick.also { kick = null }
}
