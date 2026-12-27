package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.MenuGestures
import dk.cocode.soccer.core.input.Phase
import dk.cocode.soccer.core.input.PlayGestures
import dk.cocode.soccer.core.input.PlayInput
import dk.cocode.soccer.core.input.Touch
import dk.cocode.soccer.platform.Reader

private const val DEFAULT_HEIGHT_DP = 640f

// The fingers on the screen of a player with no screen reader (on the screens to arrange and to place with one too, #62, #199), and what the screen
// up does with them: the arrange screen drags the arrow buttons, the place screen the player's team, the round takes them for
// steering and tapping, the sound tour ends on a touch, and a menu hears them through the touch-to-hear recognizer, whose bands
// are equal parts of the height it is told (resize). On the pause menu a three-finger tap also resumes, as it paused (#56).
// home() leaves the sound tour. nowMs is the clock of Touch.tMs.
internal class Fingers(
    private val stage: Stage,
    private val run: Run,
    private val reader: Reader,
    private val nowMs: () -> Long,
    private val home: () -> Unit,
    private val arranger: Arranger,
    private val placer: Placer,
) {
    private var heightDp = DEFAULT_HEIGHT_DP
    private val menuGestures = MenuGestures({ stage.options.size }, { heightDp })
    private val taps = PlayGestures() // on the pause menu, heard only for its three-finger tap

    fun resize(widthDp: Float, heightDp: Float) {
        this.heightDp = heightDp
        placer.resize(widthDp, heightDp)
    }

    fun touch(phase: Phase, t: Touch) {
        if (!stage.ready) return
        if (stage.current == Screen.Arrange) return arranger.touch(phase, t) // a screen reader's drag too (#62)
        if (stage.current is Screen.Place) return placer.touch(phase, t)
        if (reader.on.value) return
        when (stage.current) {
            is Screen.Play -> run.touch(phase, t)
            Screen.Learn, Screen.HeadphoneCheck -> if (phase == Phase.DOWN) home()
            is Screen.Paused -> if (taps.on(phase, t) == PlayInput.PAUSE) run.resume() else menu(phase, t)
            else -> menu(phase, t)
        }
    }

    private fun menu(phase: Phase, t: Touch) {
        menuGestures.on(phase, t)?.let(stage::menu)
    }

    // Once a frame on a menu: a finger held down explores, a tap with no second one is heard.
    fun tick() {
        if (!reader.on.value) menuGestures.tick(nowMs())?.let(stage::menu)
    }

    fun reset() {
        menuGestures.reset()
        taps.reset()
        arranger.reset()
        placer.reset()
        run.reset()
    }
}
