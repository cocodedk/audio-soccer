package dk.cocode.soccer.platform

// The speech rates the player can pick, in the order the Settings item steps through them: null is the phone's own rate (the
// one in Android's text-to-speech settings), any other a multiple of the engine's normal speed.
val SPEECH_RATES = listOf(null, 1f, 1.5f, 2f, 2.5f, 3f, 3.5f, 4f)

// The speech volumes the player can pick, in the order the Settings item steps through them: a share of the engine's full
// volume. The game's other sounds stay as loud as they are, so a lower one lets them stand out.
val SPEECH_VOLUMES = listOf(1f, 0.8f, 0.6f, 0.4f, 0.2f, 0.15f, 0.1f)

// How the player wants the game's speech, shared by the session, which sets it, and the speech engine, which reads it at every
// line, so an engine switched to speaks the same way at once. On the main thread.
class VoiceDial {
    var rate: Float? = null
    var volume = SPEECH_VOLUMES.first()

    // The next rate in SPEECH_RATES; after the last one, the first.
    fun nextRate() {
        rate = SPEECH_RATES.after(rate)
    }

    // The next volume in SPEECH_VOLUMES; after the last one, the first.
    fun nextVolume() {
        volume = SPEECH_VOLUMES.after(volume)
    }
}

// The one after now; after the last one, the first.
internal fun <T> List<T>.after(now: T) = this[(indexOf(now) + 1) % size]
