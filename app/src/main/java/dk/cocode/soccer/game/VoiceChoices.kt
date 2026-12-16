package dk.cocode.soccer.game

import dk.cocode.soccer.platform.Prefs
import dk.cocode.soccer.platform.VoiceDial
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// What the player chose for the game's speech: the dial the speech engine reads, loaded from prefs and saved there through save,
// which keeps a failed write from stopping the game (Talk.save).
internal class VoiceChoices(
    private val prefs: Prefs,
    private val scope: CoroutineScope,
    private val save: suspend (suspend () -> Unit) -> Unit,
) {
    val dial = VoiceDial()

    fun load() {
        scope.launch { dial.rate = prefs.speechRate.first() }
    }

    fun nextRate() {
        dial.nextRate()
        val rate = dial.rate
        scope.launch { save { prefs.setSpeechRate(rate) } }
    }
}
