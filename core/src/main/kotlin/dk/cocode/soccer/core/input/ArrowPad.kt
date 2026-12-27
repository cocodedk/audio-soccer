package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.snap8

const val SHORT_PRESS_MS = 100L // a press counts for this long, however short it was

// The fingers on the arrow buttons (#62). A finger that lands on a button, or close to one (#96), is the pad's until it
// lifts: it holds the button nearest to it now, two where they meet (#106), none while it is far from them all. The run is the held
// buttons' together: two make a diagonal, and of two opposite ones the newest press counts (#192). A phone may hand over a press and its
// release at once, so a finger that lifts within SHORT_PRESS_MS holds its buttons until then, or until the next one lands (#197): call
// tick every frame. boxes gives the buttons where they are now, empty while the buttons are off.
class ArrowPad(private val nowMs: () -> Long, private val boxes: () -> Map<Arrow, Box>) {
    private class Press(val since: Long, var on: Set<Arrow>) {
        var lifted = false
    }

    private val fingers = LinkedHashMap<Int, Press>() // in the order they landed

    // Takes a finger's event and says whether the finger is the pad's; every other finger is for the gestures.
    fun on(phase: Phase, t: Touch): Boolean = when (phase) {
        Phase.DOWN -> at(t).also { land(t.id, it) }.isNotEmpty()
        Phase.MOVE -> fingers[t.id]?.also { it.on = at(t) } != null
        Phase.UP -> fingers[t.id]?.also { it.lifted = true } != null
        Phase.CANCEL -> fingers.remove(t.id) != null
    }

    private fun land(id: Int, on: Set<Arrow>) {
        fingers.remove(id) // a phone may give the next finger the same number, and a lift may be missed
        if (on.isEmpty()) return
        fingers.values.removeAll { it.lifted }
        fingers[id] = Press(nowMs(), on)
    }

    // Lets go of the buttons whose finger has lifted, once they were held long enough. True if there were any.
    fun tick(): Boolean = fingers.values.removeAll { it.lifted && nowMs() - it.since >= SHORT_PRESS_MS }

    // The buttons the fingers hold now, without one that a newer press opposes.
    val held: Set<Arrow>
        get() = fingers.values.reversed().flatMap { it.on }.fold(emptySet()) { on, a -> if (on.any(a::opposes)) on else on + a }

    val dir: Vec
        get() {
            val now = held
            return snap8(now.sumOf { it.forward }.toDouble(), now.sumOf { it.right }.toDouble())
        }

    fun reset() = fingers.clear()

    private fun at(t: Touch) = boxes().near(t.x, t.y)
}
