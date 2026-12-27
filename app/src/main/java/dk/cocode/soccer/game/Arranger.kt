package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.DOUBLE_MS
import dk.cocode.soccer.core.input.Pad
import dk.cocode.soccer.core.input.Phase
import dk.cocode.soccer.core.input.Touch
import dk.cocode.soccer.core.input.hit
import dk.cocode.soccer.core.text.UiStrings

// Placing the arrow buttons (#62). A finger that lands on a button names it and takes it along; letting go leaves it there,
// unless it would cover another button: then it goes back where it was and the game says which button is in the way (the
// tester's wish). With a screen reader on, its double-tap and hold on a button hands the drag over from that button. Two taps on a
// button give it a copy, and two on a copy remove it (#151); a screen reader's double tap comes to duplicate() directly.
internal class Arranger(private val pad: PadChoices, private val ui: () -> UiStrings, private val say: (String) -> Unit) {
    // The button dragged, the pad before the drag, and how far the button's centre is from the finger.
    private class Drag(val arrow: Arrow, val before: Pad, val dx: Float, val dy: Float)

    private var drag: Drag? = null
    private var tapped: Pair<Arrow, Long>? = null // the button tapped last, and when it was let go
    private val finger = DragFinger(::pick, ::move, ::drop, ::tap, ::putBack)

    fun touch(phase: Phase, t: Touch) = finger.touch(phase, t)

    fun reset() = finger.reset()

    private fun putBack() {
        drag?.let { pad.show(it.before) }
        drag = null
        tapped = null
    }

    private fun pick(t: Touch): Drag? {
        val (arrow, box) = pad.boxes().hit(t.x, t.y) ?: return null.also { putBack() }
        say(ui().arrowName(arrow))
        return Drag(arrow, pad.pad, (box.left + box.right) / 2 - t.x, (box.top + box.bottom) / 2 - t.y).also { drag = it }
    }

    private fun move(d: Drag, t: Touch) = pad.show(d.before.moved(d.arrow, t.x + d.dx, t.y + d.dy, pad.widthDp, pad.heightDp))

    private fun tap(d: Drag, from: Touch, to: Touch) {
        val twice = tapped?.let { (arrow, at) -> arrow == d.arrow && from.tMs - at <= DOUBLE_MS } == true
        drag = null
        tapped = if (twice) null else d.arrow to to.tMs
        if (twice) duplicate(d.arrow)
    }

    fun duplicate(a: Arrow) {
        pad.duplicate(a)
        say(if (a.isCopy) ui().removed(ui().arrowName(a)) else ui().duplicated(ui().arrowName(a.copy)))
    }

    private fun drop(d: Drag) {
        val clash = pad.pad.clash(d.arrow, pad.widthDp, pad.heightDp)
        if (clash != null) {
            putBack()
            say(ui().cantPlace(ui().arrowName(clash)))
        } else {
            drag = null
            tapped = null
            pad.place(pad.pad)
            say(ui().placed(ui().arrowName(d.arrow)))
        }
    }
}
