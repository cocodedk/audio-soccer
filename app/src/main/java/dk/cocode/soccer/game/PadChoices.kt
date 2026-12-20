package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.ArrowSize
import dk.cocode.soccer.core.input.Pad
import dk.cocode.soccer.platform.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// The arrow buttons the player chose (#62): whether they are on, and the pad, its size and where each button is. Loaded from
// prefs and saved there through save (Talk.save). changed is called after a choice made on the Settings menu, to say it.
internal class PadChoices(
    private val prefs: Prefs,
    private val scope: CoroutineScope,
    private val save: suspend (suspend () -> Unit) -> Unit,
    private val changed: () -> Unit,
) {
    var on = false
        private set
    var pad = Pad.DEFAULT
        private set

    fun load() {
        scope.launch {
            on = prefs.arrows.first()
            pad = prefs.pad.first()
        }
    }

    fun toggle() {
        val now = !on
        on = now
        scope.launch { save { prefs.setArrows(now) } }
        changed()
    }

    fun nextSize() {
        place(pad.copy(size = ArrowSize.entries[(pad.size.ordinal + 1) % ArrowSize.entries.size]))
        changed()
    }

    fun place(now: Pad) {
        pad = now
        scope.launch { save { prefs.setPad(now) } }
    }
}
