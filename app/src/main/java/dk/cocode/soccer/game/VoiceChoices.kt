package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.SoundSink
import dk.cocode.soccer.platform.Prefs
import dk.cocode.soccer.platform.VoiceDial
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// What the player chose for how the game sounds: the dial the speech engine reads, and headphones or the speaker for the sink.
// Loaded from prefs and saved there through save, which keeps a failed write from stopping the game (Talk.save). changed is
// called after each choice, to say it.
internal class VoiceChoices(
    private val prefs: Prefs,
    private val scope: CoroutineScope,
    private val save: suspend (suspend () -> Unit) -> Unit,
    private val sink: SoundSink,
    private val changed: () -> Unit,
) {
    val dial = VoiceDial()
    var headphones = false
        private set(on) {
            field = on
            sink.headphones(on)
        }

    fun load() {
        scope.launch {
            dial.rate = prefs.speechRate.first()
            dial.volume = prefs.speechVolume.first()
            headphones = prefs.headphones.first()
        }
    }

    fun nextRate() {
        dial.nextRate()
        val rate = dial.rate
        scope.launch { save { prefs.setSpeechRate(rate) } }
        changed()
    }

    fun nextVolume() {
        dial.nextVolume()
        val volume = dial.volume
        scope.launch { save { prefs.setSpeechVolume(volume) } }
        changed()
    }

    fun nextSound() {
        val on = !headphones
        headphones = on
        scope.launch { save { prefs.setHeadphones(on) } }
        changed()
    }
}
