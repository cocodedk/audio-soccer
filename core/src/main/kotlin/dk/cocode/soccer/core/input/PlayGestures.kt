package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.snap8
import kotlin.math.hypot

enum class PlayInput { KICK, WHERE, PAUSE }

private const val PAUSE_FINGERS = 3

// The play rules of prototype/phone/js/gestures.js. One finger steers by dragging: the first to move DEAD_DP becomes
// the steering finger, dir is its drag from where it landed (screen up runs toward the goal, right runs to the player's
// right) and lifting it stops the run. Where it landed follows the steering finger, never more than LEASH_DP behind it,
// so turning back is a short move however far the finger has gone (#39: turns felt slow after a long run). A sharp turn
// (TURN_COS or more away from the run) moves where it landed to where the finger turned, so the new way runs once the
// finger has gone DEAD_DP that way (#76: a turn to the side took 80 dp, a turn back 72 dp with a stop on the way). Other
// fingers can tap meanwhile: a finger joins the tap of the fingers that landed within CHORD_MS before it, and the tap is reported once all of them are up, so two fingers together are one
// WHERE, never two KICKs. Three that were down at the same moment are a PAUSE. The steering finger never counts as a tap.
//
// Each call returns at most one input. A tap whose last finger timed out is returned by the next on() or tick() (call
// tick every frame), and if two taps complete at once the second is returned by the call after, so none is lost.
// CANCEL ends only the finger it names: after a lost gesture, send one for each finger down or call reset().
class PlayGestures {
    private class Chord(val t0: Long) {
        var waiting = 0
            set(n) {
                field = n
                most = maxOf(most, n)
            }
        var taps = 0
        private var most = 0 // fingers down at the same moment: quick presses of two thumbs are three taps, and no pause (#223)

        val isPause get() = waiting + taps >= PAUSE_FINGERS && most >= PAUSE_FINGERS
    }

    private class Finger(val id: Int, var x0: Float, var y0: Float, val t0: Long, var chord: Chord?) {
        var x = x0
        var y = y0
        var tx = x0 // see turn()
        var ty = y0
        var hx = 0f // the run at (tx, ty)
        var hy = 0f
    }

    private val fingers = ArrayList<Finger>()
    private var steering: Finger? = null
    private var lastChord: Chord? = null

    // Three or more fingers are tapping together now, or have just done so: that is a pause, and nothing else.
    val pausing: Boolean get() = lastChord?.isPause == true

    // The steering direction now, or Vec.ZERO: no steering finger, or it stands inside the dead zone.
    val dir: Vec
        get() {
            val f = steering ?: return Vec.ZERO
            val dx = f.x - f.x0
            val dy = f.y - f.y0
            return if (pastDead(dx, dy)) snap8(-dy.toDouble(), dx.toDouble()) else Vec.ZERO
        }

    fun on(phase: Phase, t: Touch): PlayInput? = when (phase) {
        Phase.DOWN -> down(t)
        Phase.MOVE -> move(t)
        Phase.UP -> up(t)
        Phase.CANCEL -> find(t.id)?.let { release(it, false) }
    }

    // A finger held still past the tap time is no longer a tap candidate.
    fun tick(nowMs: Long): PlayInput? = expire(nowMs)

    fun reset() {
        fingers.clear()
        steering = null
        lastChord = null
    }

    private fun down(t: Touch): PlayInput? {
        val reported = find(t.id)?.let { release(it, false) } ?: expire(t.tMs) // a finger down again: its lift was missed
        val last = lastChord
        val chord = if (last != null && last.waiting > 0 && t.tMs - last.t0 <= CHORD_MS) last else Chord(t.tMs).also { lastChord = it }
        chord.waiting += 1
        fingers.add(Finger(t.id, t.x, t.y, t.tMs, chord))
        return reported
    }

    private fun move(t: Touch): PlayInput? {
        val f = find(t.id) ?: return null
        if (f === steering) turn(f, t.x, t.y)
        f.x = t.x
        f.y = t.y
        // The steering finger is no tap candidate any more, so only the others need the distance test.
        if (f === steering) leash(f)
        if (f === steering || !pastDead(t.x - f.x0, t.y - f.y0)) return expire(t.tMs)
        if (steering == null) steering = f.also(::leash).also { mark(it, t.x, t.y) }
        return drop(f, false) ?: expire(t.tMs)
    }

    // A move to (x, y) the way the finger runs keeps (tx, ty) and the run there, (hx, hy), up with it. Once the finger has
    // gone DEAD_DP from there in a way TURN_COS or more off that run, the run starts again from there. The run there, not
    // the run now: the leash turns the run toward the finger as it goes. Called before the finger's position is updated.
    private fun turn(f: Finger, x: Float, y: Float) {
        val onRun = !pastDead(f.x - f.x0, f.y - f.y0) || along(x - f.x, y - f.y, f.hx, f.hy)
        val turned = !onRun && pastDead(x - f.tx, y - f.ty) && !along(x - f.tx, y - f.ty, f.hx, f.hy)
        if (turned) {
            f.x0 = f.tx
            f.y0 = f.ty
        }
        if (onRun || turned) mark(f, x, y)
    }

    private fun mark(f: Finger, x: Float, y: Float) {
        f.tx = x
        f.ty = y
        f.hx = x - f.x0
        f.hy = y - f.y0
    }

    private fun along(ax: Float, ay: Float, bx: Float, by: Float) = ax * bx + ay * by >= TURN_COS * hypot(ax, ay) * hypot(bx, by)

    // Brings where the finger landed to within LEASH_DP of it, along the line between them.
    private fun leash(f: Finger) {
        val dx = f.x - f.x0
        val dy = f.y - f.y0
        val d = hypot(dx, dy)
        if (d <= LEASH_DP) return
        f.x0 = f.x - dx * LEASH_DP / d
        f.y0 = f.y - dy * LEASH_DP / d
    }

    private fun up(t: Touch): PlayInput? {
        val f = find(t.id) ?: return null
        val tap = t.tMs - f.t0 <= TAP_MS && !pastDead(t.x - f.x0, t.y - f.y0)
        return release(f, tap) ?: expire(t.tMs)
    }

    private fun find(id: Int): Finger? {
        for (i in fingers.indices) if (fingers[i].id == id) return fingers[i]
        return null
    }

    private fun release(f: Finger, tapped: Boolean): PlayInput? {
        fingers.remove(f)
        if (steering === f) steering = null
        return drop(f, tapped)
    }

    // A finger is no longer a tap candidate: it moved, was held, was lifted late or was cancelled, or it tapped.
    private fun drop(f: Finger, tapped: Boolean): PlayInput? {
        val c = f.chord ?: return null
        f.chord = null
        c.waiting -= 1
        if (tapped) c.taps += 1
        if (c.waiting > 0 || c.taps == 0) return null
        return when {
            c.isPause -> PlayInput.PAUSE
            c.taps >= 2 -> PlayInput.WHERE
            else -> PlayInput.KICK
        }
    }

    // Drops the fingers held past the tap time, until one of them completes a tap; the rest wait for the next call.
    private fun expire(nowMs: Long): PlayInput? {
        for (i in fingers.indices) {
            val f = fingers[i]
            if (f.chord != null && nowMs - f.t0 > TAP_MS) drop(f, false)?.let { return it }
        }
        return null
    }
}
