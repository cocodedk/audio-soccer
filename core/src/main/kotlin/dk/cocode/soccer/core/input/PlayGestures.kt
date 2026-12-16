package dk.cocode.soccer.core.input

import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.snap8

enum class PlayInput { KICK, WHERE, PAUSE }

// The play rules of prototype/phone/js/gestures.js. One finger steers by dragging: the first to move DEAD_DP becomes
// the steering finger, dir is its drag from where it landed (screen up runs toward the goal, right runs to the player's
// right). Lifted, it leaves the run going in its last direction (dragged back into the dead zone first, it leaves the
// player standing) until a finger is held still past TAP_MS or the next one steers; a tap kicks without stopping it.
// Other fingers can tap meanwhile: a finger joins the tap of the fingers that landed within CHORD_MS before it, and
// the tap is reported once all of them are up, so two fingers together are one WHERE, never two KICKs. The steering finger never counts as a tap.
//
// Each call returns at most one input. A tap whose last finger timed out is returned by the next on() or tick() (call
// tick every frame), and if two taps complete at once the second is returned by the call after, so none is lost.
// CANCEL ends only the finger it names: after a lost gesture, send one for each finger down or call reset().
class PlayGestures {
    private class Chord(val t0: Long) {
        var waiting = 0
        var taps = 0
    }

    private class Finger(val id: Int, val x0: Float, val y0: Float, val t0: Long, var chord: Chord?) {
        var x = x0
        var y = y0
    }

    private val fingers = ArrayList<Finger>()
    private var steering: Finger? = null
    private var coast = Vec.ZERO // the run a lifted steering finger left going
    private var lastChord: Chord? = null

    // The steering direction now: the steering finger's, Vec.ZERO while it stands inside the dead zone, or with none
    // the coast.
    val dir: Vec
        get() {
            val f = steering ?: return coast
            val dx = f.x - f.x0
            val dy = f.y - f.y0
            return if (pastDead(dx, dy)) snap8(-dy.toDouble(), dx.toDouble()) else Vec.ZERO
        }

    fun on(phase: Phase, t: Touch): PlayInput? = when (phase) {
        Phase.DOWN -> down(t)
        Phase.MOVE -> move(t)
        Phase.UP -> up(t)
        Phase.CANCEL -> find(t.id)?.let {
            coast = Vec.ZERO // the system took the gesture: stand still
            release(it, false)
        }
    }

    // A finger held still past the tap time is no longer a tap candidate.
    fun tick(nowMs: Long): PlayInput? = expire(nowMs)

    fun reset() {
        fingers.clear()
        steering = null
        lastChord = null
        coast = Vec.ZERO
    }

    private fun down(t: Touch): PlayInput? {
        val reported = find(t.id)?.let { // a finger down again: its lift was missed, so stand still
            coast = Vec.ZERO
            release(it, false)
        } ?: expire(t.tMs)
        val last = lastChord
        val chord = if (last != null && last.waiting > 0 && t.tMs - last.t0 <= CHORD_MS) last else Chord(t.tMs).also { lastChord = it }
        chord.waiting += 1
        fingers.add(Finger(t.id, t.x, t.y, t.tMs, chord))
        return reported
    }

    private fun move(t: Touch): PlayInput? {
        val f = find(t.id) ?: return null
        f.x = t.x
        f.y = t.y
        // The steering finger is no tap candidate any more, so only the others need the distance test.
        if (f === steering || !pastDead(t.x - f.x0, t.y - f.y0)) return expire(t.tMs)
        if (steering == null) steering = f
        return drop(f, false) ?: expire(t.tMs)
    }

    private fun up(t: Touch): PlayInput? {
        val f = find(t.id) ?: return null
        if (f === steering) coast = dir
        val tap = t.tMs - f.t0 <= TAP_MS && !pastDead(t.x - f.x0, t.y - f.y0)
        if (held(f, t.tMs)) coast = Vec.ZERO // lifted before a tick saw it held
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
        return when (c.taps) {
            1 -> PlayInput.KICK
            2 -> PlayInput.WHERE
            else -> PlayInput.PAUSE
        }
    }

    // Drops the fingers held past the tap time, until one of them completes a tap; the rest wait for the next call.
    private fun expire(nowMs: Long): PlayInput? {
        for (i in fingers.indices) {
            val f = fingers[i]
            if (!held(f, nowMs)) continue // an earlier one already resting stops the run as well
            coast = Vec.ZERO // a finger held still stops the run a lifted one left going
            drop(f, false)?.let { return it }
        }
        return null
    }

    // A finger other than the steering one, down past the tap time.
    private fun held(f: Finger, nowMs: Long) = f !== steering && nowMs - f.t0 > TAP_MS
}
