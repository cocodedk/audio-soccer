package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.snap8

// The fingers on the arrow buttons (#62). A finger that lands on a button, or close to one (#96), is the pad's until it
// lifts: it holds the button nearest to it now, two where they meet (#106), none while it is far from them all. The run is the held
// buttons' together: two make a diagonal, and of two opposite ones the newest press counts (#192). boxes gives the buttons where they are now, empty while the buttons are off.
class ArrowPad(private val boxes: () -> Map<Arrow, Box>) {
    private val fingers = LinkedHashMap<Int, Set<Arrow>>() // in the order they landed

    // Takes a finger's event and says whether the finger is the pad's; every other finger is for the gestures.
    fun on(phase: Phase, t: Touch): Boolean = when (phase) {
        Phase.DOWN -> at(t).also { if (it.isNotEmpty()) fingers[t.id] = it }.isNotEmpty()
        Phase.MOVE -> fingers.containsKey(t.id).also { if (it) fingers[t.id] = at(t) }
        Phase.UP, Phase.CANCEL -> fingers.containsKey(t.id).also { fingers.remove(t.id) }
    }

    // The buttons the fingers hold now, without one that a newer press opposes.
    val held: Set<Arrow>
        get() = fingers.values.reversed().flatten().fold(emptySet()) { on, a -> if (on.any(a::opposes)) on else on + a }

    val dir: Vec
        get() {
            val now = held
            return snap8(now.sumOf { it.forward }.toDouble(), now.sumOf { it.right }.toDouble())
        }

    fun reset() = fingers.clear()

    private fun at(t: Touch) = boxes().near(t.x, t.y)
}
