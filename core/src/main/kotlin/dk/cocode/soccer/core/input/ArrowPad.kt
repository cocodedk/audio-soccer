package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.snap8

// The fingers on the arrow buttons (#62). A finger that lands on a button is the pad's until it lifts: it holds the button
// it is on now, none while it slides off them all. The run is the held buttons' together: two make a diagonal, opposites
// cancel. boxes gives the buttons where they are now, empty while the buttons are off.
class ArrowPad(private val boxes: () -> Map<Arrow, Box>) {
    private val fingers = HashMap<Int, Arrow?>()

    // Takes a finger's event and says whether the finger is the pad's; every other finger is for the gestures.
    fun on(phase: Phase, t: Touch): Boolean = when (phase) {
        Phase.DOWN -> at(t)?.also { fingers[t.id] = it } != null
        Phase.MOVE -> fingers.containsKey(t.id).also { if (it) fingers[t.id] = at(t) }
        Phase.UP, Phase.CANCEL -> fingers.containsKey(t.id).also { fingers.remove(t.id) }
    }

    // Whether a finger is the pad's: the run is then the pad's alone, a standstill included.
    val holding: Boolean get() = fingers.isNotEmpty()

    val dir: Vec
        get() {
            val held = fingers.values.filterNotNull().toSet()
            return snap8(held.sumOf { it.forward }.toDouble(), held.sumOf { it.right }.toDouble())
        }

    fun reset() = fingers.clear()

    private fun at(t: Touch): Arrow? = boxes().hit(t.x, t.y)?.key
}
