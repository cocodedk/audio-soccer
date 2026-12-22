package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.audio.SoundSink
import dk.cocode.soccer.core.audio.Soundscape
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World

private const val LISTEN = 1.5 // seconds the ball is heard
private const val FADE = 0.2 // and then given to go quiet
private const val ROLL_SPEED = 5.0 // m/s
private val LISTENER = Vec(10.0, 10.0)

// The rolling ball as the player chose it, heard for a moment in Settings (#87): once its name has been heard, a ball a few
// metres ahead rolls, played by the game's own soundscape, so what is chosen is what is heard in play. wanted: whether the
// player is still on the item. Driven by update(dt) once a frame.
internal class BallPreview(
    sink: SoundSink,
    sound: BallSound,
    private val nameHeard: (Double) -> Boolean, // given the seconds since the name was begun
    private val wanted: () -> Boolean,
) {
    private val scape = Soundscape(sink, { sound })
    private val world = World(LISTENER, Vec(LISTENER.x + SPOT, LISTENER.y), ballVel = Vec(ROLL_SPEED, 0.0))
    private var rolling = false
    private var clock = 0.0 // seconds into the name, then into the ball

    // True once it is over.
    fun update(dt: Double): Boolean {
        if (!wanted()) return true
        clock += dt
        if (!rolling) {
            if (!nameHeard(clock)) return false
            rolling = true
            clock = 0.0
        }
        if (clock < LISTEN) scape.update(world, dt, emptyList()) else scape.endRoll()
        return clock >= LISTEN + FADE
    }
}
