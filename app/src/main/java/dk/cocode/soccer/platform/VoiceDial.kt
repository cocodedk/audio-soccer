package dk.cocode.soccer.platform

// The speech rates the player can pick, in the order the Settings item steps through them: null is the phone's own rate (the
// one in Android's text-to-speech settings), any other a multiple of the engine's normal speed.
val SPEECH_RATES = listOf(null, 1f, 1.5f, 2f, 2.5f, 3f)

// How the player wants the game's speech, shared by the session, which sets it, and the speech engine, which reads it at every
// line, so an engine switched to speaks the same way at once. On the main thread.
class VoiceDial {
    var rate: Float? = null

    // The next rate in SPEECH_RATES; after the last one, the first.
    fun nextRate() {
        rate = SPEECH_RATES[(SPEECH_RATES.indexOf(rate) + 1) % SPEECH_RATES.size]
    }
}
