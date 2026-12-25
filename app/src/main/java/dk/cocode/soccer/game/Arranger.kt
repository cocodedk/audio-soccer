package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.DOUBLE_MS
import dk.cocode.soccer.core.input.Pad
import dk.cocode.soccer.core.input.Phase
import dk.cocode.soccer.core.input.Touch
import dk.cocode.soccer.core.input.hit
import dk.cocode.soccer.core.text.UiStrings
import kotlin.math.hypot

private const val TAP_DP = 10f // a finger that moved no further than this tapped the button, and did not drag it

// Placing the arrow buttons (#62). A finger that lands on a button names it and takes it along; letting go leaves it there,
// unless it would cover another button: then it goes back where it was and the game says which button is in the way (the
// tester's wish). With a screen reader on, its double-tap and hold on a button hands the drag over from that button. Two taps on a
// button give it a copy, and two on a copy remove it (#151); a screen reader's double tap comes to duplicate() directly.
internal class Arranger(private val pad: PadChoices, private val ui: () -> UiStrings, private val say: (String) -> Unit) {
    // The finger dragging a button, the pad before the drag, and how far the button's centre is from the finger.
    private class Drag(val from: Touch, val arrow: Arrow, val before: Pad, val dx: Float, val dy: Float) {
        var moved = false
    }

    private var drag: Drag? = null
    private var tapped: Pair<Arrow, Long>? = null // the button tapped last, and when it was let go

    fun touch(phase: Phase, t: Touch) {
        val d = drag
        when {
            d == null -> if (phase == Phase.DOWN) pick(t)
            t.id != d.from.id -> Unit
            phase == Phase.MOVE -> move(d, t)
            phase == Phase.UP -> {
                move(d, t)
                if (d.moved) drop(d) else tap(d, t.tMs)
            }
            else -> reset() // a cancelled drag: the button goes back
        }
    }

    // Leaving the screen mid-drag puts the button back.
    fun reset() {
        drag?.let { pad.show(it.before) }
        drag = null
        tapped = null
    }

    private fun move(d: Drag, t: Touch) {
        d.moved = d.moved || hypot(t.x - d.from.x, t.y - d.from.y) > TAP_DP
        pad.show(d.before.moved(d.arrow, t.x + d.dx, t.y + d.dy, pad.widthDp, pad.heightDp))
    }

    private fun pick(t: Touch) {
        val (arrow, box) = pad.boxes().hit(t.x, t.y) ?: return reset()
        drag = Drag(t, arrow, pad.pad, (box.left + box.right) / 2 - t.x, (box.top + box.bottom) / 2 - t.y)
        say(ui().arrowName(arrow))
    }

    private fun tap(d: Drag, now: Long) {
        val twice = tapped?.let { (arrow, at) -> arrow == d.arrow && d.from.tMs - at <= DOUBLE_MS } == true
        reset()
        tapped = if (twice) null else d.arrow to now
        if (twice) duplicate(d.arrow)
    }

    fun duplicate(a: Arrow) {
        pad.duplicate(a)
        say(if (a.isCopy) ui().removed(ui().arrowName(a)) else ui().duplicated(ui().arrowName(a.copy)))
    }

    private fun drop(d: Drag) {
        drag = null
        tapped = null
        val clash = pad.pad.clash(d.arrow, pad.widthDp, pad.heightDp)
        if (clash != null) {
            pad.show(d.before)
            say(ui().cantPlace(ui().arrowName(clash)))
        } else {
            pad.place(pad.pad)
            say(ui().placed(ui().arrowName(d.arrow)))
        }
    }
}
