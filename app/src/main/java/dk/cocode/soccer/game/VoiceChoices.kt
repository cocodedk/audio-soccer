package dk.cocode.soccer.game

import dk.cocode.soccer.core.after
import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.audio.BallSounds
import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.audio.SoundSink
import dk.cocode.soccer.platform.Prefs
import dk.cocode.soccer.platform.VoiceDial
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// What the player chose for how the game sounds: the dial the speech engine reads, headphones or the speaker for
// the sink, and the sounds of a rolling ball.
// Loaded from prefs and saved there through save, which keeps a failed write from stopping the game (Talk.save). changed is
// called after each choice, to say it, and listen or listenLoose after a ball's, to let the player hear it.
internal class VoiceChoices(
    private val prefs: Prefs,
    private val scope: CoroutineScope,
    private val save: suspend (suspend () -> Unit) -> Unit,
    private val sink: SoundSink,
    private val listen: () -> Unit,
    private val listenLoose: () -> Unit,
    private val changed: () -> Unit,
) {
    val dial = VoiceDial()
    var headphones = false
        private set(on) {
            field = on
            sink.headphones(on)
        }
    var ball = BallSounds()
        private set

    fun load() {
        scope.launch {
            dial.rate = prefs.speechRate.first()
            dial.volume = prefs.speechVolume.first()
            headphones = prefs.headphones.first()
            ball = BallSounds(prefs.ballSound.first(), prefs.looseBall.first())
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

    fun nextBall() {
        val sound = BallSound.entries.after(ball.rolling)
        ball = ball.copy(rolling = sound)
        scope.launch { save { prefs.setBallSound(sound) } }
        changed()
        listen()
    }

    fun nextLoose() {
        val sound = LooseBall.entries.after(ball.loose)
        ball = ball.copy(loose = sound)
        scope.launch { save { prefs.setLooseBall(sound) } }
        changed()
        listenLoose()
    }
}
