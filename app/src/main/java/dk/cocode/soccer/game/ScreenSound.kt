package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.BallSounds
import dk.cocode.soccer.core.audio.SoundSink
import dk.cocode.soccer.core.audio.Soundscape
import dk.cocode.soccer.core.cues.distanceGain
import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.platform.Audio

private const val ROLL_SPEED = 5.0 // m/s
private val LISTENER = Vec(10.0, 10.0)

// What sounds outside a round, and when the audio runs: on a screen that makes sound, and for as long as a sound chosen in
// Settings is heard. It runs the sound tours and that preview.
internal class ScreenSound(
    private val audio: Audio,
    private val sink: SoundSink,
    private val talk: Talk,
    private val readerOn: () -> Boolean,
    private val ballSounds: () -> BallSounds,
    private val option: () -> String, // the text of the option the cursor is on
) {
    private var learn: Learn? = null
    private var preview: Preview? = null

    fun screenChanged(before: Screen, now: Screen) {
        val running = before.makesSound || preview != null
        if (preview != null || running != now.makesSound) sink.silence()
        preview = null
        if (now.makesSound && !running) audio.start()
        if (running && !now.makesSound) audio.stop()
        learn = if (now.isTour) startTour(check = now == Screen.HeadphoneCheck) else null
    }

    private fun startTour(check: Boolean): Learn {
        talk.clear()
        return Learn(talk.strings, talk::say, talk.queue::isSaying, sink, readerOn, ballSounds().loose, check).also { it.start() }
    }

    // Advances the tour on the screen by dt seconds. True once it is over.
    fun tourOver(dt: Double): Boolean = learn?.update(dt) == true

    // The rolling ball (#87): one a few metres ahead rolls, played by the game's own soundscape.
    fun previewBall() {
        val scape = Soundscape(sink, ballSounds)
        val world = World(LISTENER, Vec(LISTENER.x + SPOT, LISTENER.y), ballVel = Vec(ROLL_SPEED, 0.0))
        listen({ scape.update(world, it, emptyList()) }, scape::hush)
    }

    // The ball no opponent has (#268), in line with the player; Learn the sounds has the ones to the sides.
    fun previewLoose() = listen({ sink.roll(ballSounds().loose.inLine, distanceGain(SPOT)) }, sink::endRoll)

    // An arrow button (#166), as if a finger held it.
    fun previewArrow(a: Arrow) = listen({ sink.hold(setOf(a)) }, { sink.hold(emptySet()) })

    // Lets the player hear the sound just chosen, once the option that names it has been said, while the cursor stays on it.
    private fun listen(play: (Double) -> Unit, end: () -> Unit) {
        if (preview == null) audio.start() else sink.silence()
        val name = option()
        preview = Preview({ nameHeard(name, it, readerOn()) { talk.queue.isSaying(OPTION_KEY) } }, { option() == name }, play, end)
    }

    fun updatePreview(dt: Double) {
        if (preview?.update(dt) == true) stopPreview()
    }

    fun stopPreview() {
        if (preview == null) return
        preview = null
        sink.silence()
        audio.stop()
    }
}
