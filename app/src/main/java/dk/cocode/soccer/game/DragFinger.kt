package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Phase
import dk.cocode.soccer.core.input.Touch
import kotlin.math.hypot

private const val TAP_DP = 10f // a finger that moved no further than this tapped, and did not drag

// The one finger that drags something on a screen; the others do nothing meanwhile. pick says what is under a finger that lands, or null.
// Then come the moves and the drop, or, if it hardly moved, the tap, with where and when the finger landed and lifted. cancel: the drag is
// not to be.
internal class DragFinger<T : Any>(
    private val pick: (Touch) -> T?,
    private val move: (T, Touch) -> Unit,
    private val drop: (T) -> Unit,
    private val tap: (T, Touch, Touch) -> Unit,
    private val cancel: () -> Unit,
) {
    private class Held<T>(val what: T, val from: Touch) {
        var moved = false
    }

    private var held: Held<T>? = null

    fun touch(phase: Phase, t: Touch) {
        if (phase == Phase.DOWN && t.id == held?.from?.id) reset() // its lift was missed, and the phone gives the number again
        val h = held
        when {
            h == null -> if (phase == Phase.DOWN) held = pick(t)?.let { Held(it, t) }
            t.id != h.from.id -> Unit
            phase == Phase.CANCEL -> reset()
            else -> {
                h.moved = h.moved || hypot(t.x - h.from.x, t.y - h.from.y) > TAP_DP
                if (h.moved) move(h.what, t)
                if (phase == Phase.UP) {
                    held = null
                    if (h.moved) drop(h.what) else tap(h.what, h.from, t)
                }
            }
        }
    }

    // Also when the screen is left mid-drag.
    fun reset() {
        held = null
        cancel()
    }
}
