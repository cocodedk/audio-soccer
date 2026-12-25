package dk.cocode.soccer.game

private const val LISTEN = 1.5 // seconds the sound is heard
private const val FADE = 0.2 // and then given to go quiet

// A sound the player chose, heard for a moment in Settings once its name has been heard, as in play: what is chosen is what is
// heard there. Driven by update(dt) once a frame.
internal class Preview(
    private val nameHeard: (Double) -> Boolean, // given the seconds since the name was begun
    private val wanted: () -> Boolean, // whether the player is still on the item
    private val play: (Double) -> Unit, // each frame, given its seconds
    private val end: () -> Unit,
) {
    private var sounding = false
    private var clock = 0.0 // seconds into the name, then into the sound

    // True once it is over.
    fun update(dt: Double): Boolean {
        if (!wanted()) return true
        clock += dt
        if (!sounding) {
            if (!nameHeard(clock)) return false
            sounding = true
            clock = 0.0
        }
        if (clock < LISTEN) play(dt) else end()
        return clock >= LISTEN + FADE
    }
}
