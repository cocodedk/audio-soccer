package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.Pad
import dk.cocode.soccer.core.input.Phase
import dk.cocode.soccer.core.input.Touch
import dk.cocode.soccer.core.input.hit
import dk.cocode.soccer.core.text.UiStrings

// Placing the arrow buttons (#62). A finger that lands on a button names it and takes it along; letting go leaves it there,
// unless it would cover another button: then it goes back where it was and the game says which button is in the way (the
// tester's wish). With a screen reader on, its double-tap and hold on a button hands the drag over from that button.
internal class Arranger(private val pad: PadChoices, private val ui: () -> UiStrings, private val say: (String) -> Unit) {
    // The finger dragging a button, the pad before the drag, and how far the button's centre is from the finger.
    private class Drag(val id: Int, val arrow: Arrow, val before: Pad, val dx: Float, val dy: Float)

    private var drag: Drag? = null

    fun touch(phase: Phase, t: Touch) {
        val d = drag
        when {
            d == null -> if (phase == Phase.DOWN) pick(t)
            t.id != d.id -> Unit
            phase == Phase.MOVE -> pad.show(d.before.moved(d.arrow, t.x + d.dx, t.y + d.dy, pad.widthDp, pad.heightDp))
            phase == Phase.UP -> drop(d)
            else -> reset() // a cancelled drag: the button goes back
        }
    }

    // Leaving the screen mid-drag puts the button back.
    fun reset() {
        drag?.let { pad.show(it.before) }
        drag = null
    }

    private fun pick(t: Touch) {
        val (arrow, box) = pad.boxes().hit(t.x, t.y) ?: return
        drag = Drag(t.id, arrow, pad.pad, (box.left + box.right) / 2 - t.x, (box.top + box.bottom) / 2 - t.y)
        say(ui().arrowName(arrow))
    }

    private fun drop(d: Drag) {
        drag = null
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
