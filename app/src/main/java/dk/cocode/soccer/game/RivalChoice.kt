package dk.cocode.soccer.game

import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.platform.Prefs
import dk.cocode.soccer.platform.after
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// How strong the player wants the opponent of the one-against-one match (#127). As VoiceChoices, from prefs and to them.
internal class RivalChoice(
    private val prefs: Prefs,
    private val scope: CoroutineScope,
    private val save: suspend (suspend () -> Unit) -> Unit,
    private val changed: () -> Unit,
) {
    var strength = Strength.MEDIUM
        private set

    fun load() {
        scope.launch { strength = prefs.strength.first() }
    }

    fun next() {
        val now = Strength.entries.after(strength)
        strength = now
        scope.launch { save { prefs.setStrength(now) } }
        changed()
    }
}
