package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.Box
import dk.cocode.soccer.core.input.Pad
import dk.cocode.soccer.platform.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// The arrow buttons the player chose (#62): whether they are on, and the pad: where each button is. Loaded from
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

    // Whether the navigation bar is hidden on a screen: where the buttons are, while they are on (the tester, #80).
    fun hidesBar(screen: Screen) = on && (screen is Screen.Play || screen == Screen.Arrange)

    // Where the buttons are on that screen: none while they are off.
    fun boxes(): Map<Arrow, Box> = if (on) pad.boxes(widthDp, heightDp) else emptyMap()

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

    private val resized get() = pad.copy(small = !pad.small)

    // Whether the buttons have room for the other size where they are: grown, they could cover each other.
    val otherSizeFits: Boolean get() = resized.isClear(widthDp, heightDp)

    fun nextSize() {
        if (otherSizeFits) place(resized)
        changed()
    }

    fun toggleShot() {
        place(if (pad.shot) pad.copy(shot = false) else pad.withShot(widthDp, heightDp))
        changed()
    }

    // A button gets a copy, unless it has one; a copy goes (#151).
    fun duplicate(a: Arrow) = place(if (a.isCopy) pad.copy(spots = pad.spots - a) else pad.withCopy(a, widthDp, heightDp))

    // A pad drawn but not kept: a button being dragged.
    fun show(now: Pad) {
        shown.value = now
    }

    fun place(now: Pad) {
        show(now)
        scope.launch { save { prefs.setPad(now) } }
    }
}
