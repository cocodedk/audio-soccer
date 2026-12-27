package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.speech.Line
import dk.cocode.soccer.core.speech.Priority
import dk.cocode.soccer.core.text.GameStrings

// The defend button (#201): everybody of the player's side runs back to defend, or, called back already, to their places again. Returns what
// is said: with the ball there is nothing to defend, and the smaller matches have nobody to call.
internal fun callBack(w: World, s: GameStrings): Line {
    val control = w.control
    val text = when {
        control == null -> s.onlyInFull
        w.oursHold -> s.haveBall
        else -> {
            control.recalled = !control.recalled
            if (control.recalled) s.allBack else s.toPlaces
        }
    }
    return Line(text, Priority.HIGH, cut = true, key = "defend")
}
