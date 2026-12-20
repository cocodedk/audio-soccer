package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.ArrowSize
import dk.cocode.soccer.core.input.Box
import dk.cocode.soccer.core.input.Pad
import dk.cocode.soccer.platform.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    private val shown = MutableStateFlow(Pad.DEFAULT)
    val pads: StateFlow<Pad> = shown // the pad as drawn, a button mid-drag included
    val pad: Pad get() = shown.value
    var widthDp = 0f // the screen the touches come from
        private set
    var heightDp = 0f
        private set

    fun resize(widthDp: Float, heightDp: Float) {
        this.widthDp = widthDp
        this.heightDp = heightDp
    }

    // Where the buttons are on that screen: none while they are off.
    fun boxes(): Map<Arrow, Box> = if (on) pad.boxes(widthDp, heightDp) else emptyMap()

    // Whether buttons cover each other on that screen, as a bigger size can make them.
    fun crowded() = pad.crowded(widthDp, heightDp)

    fun load() {
        scope.launch {
            on = prefs.arrows.first()
            shown.value = prefs.pad.first()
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

    // A pad drawn but not kept: a button being dragged.
    fun show(now: Pad) {
        shown.value = now
    }

    fun place(now: Pad) {
        show(now)
        scope.launch { save { prefs.setPad(now) } }
    }
}
