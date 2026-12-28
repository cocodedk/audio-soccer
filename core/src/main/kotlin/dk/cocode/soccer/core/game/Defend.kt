package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.LONG_PASS
import dk.cocode.soccer.core.sim.Strike
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.speech.Line
import dk.cocode.soccer.core.speech.Priority
import dk.cocode.soccer.core.text.GameStrings

private const val TACKLE_HOLD_MS = 400L // the defend button held longer than this starts the tackles

// What the defend button does, held for that long.
fun defendAction(heldMs: Long) = if (heldMs > TACKLE_HOLD_MS) Action.TACKLE else Action.DEFEND

// While the player has the ball in the full match, a short press of the defend button is a long pass (#54).
internal fun Action.longPass(w: World): Strike? = LONG_PASS.takeIf { this == Action.DEFEND && w.crowded && w.hasBall }

// The defend button (#201): everybody of the player's side runs back to defend, or, called back already, to their places again. Returns what
// is said: with the ball there is nothing to defend, and the smaller matches have nobody to call. Held, it starts the tackles, which the next
// press without the ball ends (#225).
internal fun defend(w: World, held: Boolean, s: GameStrings): Line {
    val control = w.control
    val text = when {
        control == null -> s.onlyInFull
        held || control.tackling -> {
            control.tackling = !control.tackling
            if (control.tackling) s.tacklesOn else s.tacklesOff
        }
        w.oursHold -> s.haveBall
        else -> {
            control.recalled = !control.recalled
            if (control.recalled) s.allBack else s.toPlaces
        }
    }
    return Line(text, Priority.HIGH, cut = true, key = "defend")
}
