package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.CHIME_FULL_BEAT
import dk.cocode.soccer.core.audio.CHIME_GAIN
import dk.cocode.soccer.core.audio.STEP_GAIN
import dk.cocode.soccer.core.audio.Floor
import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.audio.Sound
import dk.cocode.soccer.core.audio.SoundSink
import dk.cocode.soccer.core.audio.TICK_BEHIND_MAKEUP
import dk.cocode.soccer.core.audio.TICK_GAIN
import dk.cocode.soccer.core.cues.beaconEvery
import dk.cocode.soccer.core.cues.distanceGain
import dk.cocode.soccer.core.speech.Line
import dk.cocode.soccer.core.text.GameStrings

private const val NAME_KEY = "learn"
private const val READER_WAIT_BASE = 1.0 // seconds a name is given to be heard in the screen reader's voice
private const val READER_WAIT_PER_CHAR = 0.1
internal const val SPOT = 5.0 // m: the ball ahead of the listener, or behind
private const val BOARD_DISTANCE = 3.0 // m from the listener to the board knocked
private const val CHECK_KICK_GAIN = 0.9 // the headphone check's kicks, as in the prototype
private const val LEFT_EAR = -1.0 // pans of the check's kicks: all in one ear
private const val RIGHT_EAR = 1.0

// Whether a name begun clock seconds ago has been heard: the game knows when its own voice is done, and guesses for a screen reader.
internal fun nameHeard(name: String, clock: Double, readerOn: Boolean, isSaying: () -> Boolean) =
    if (readerOn) clock >= READER_WAIT_BASE + READER_WAIT_PER_CHAR * name.length else !isSaying()

// The sound tour of "Learn the sounds", from prototype/js/learn.js, speakers path (no panning), or with check the
// headphone check (headphoneCheck there: "Left" and kicks in the left ear, then the right). Each step is named,
// the name is given time to be heard, then its sound plays. Driven by update(dt) once a frame. A sound is a time in
// seconds after the name and what to do then. isSaying asks the speech queue; readerOn says the player's own screen
// reader speaks the lines, so the queue is silent and the wait is a guess as long as the trial's. loose: the player's choice for the ball no opponent has.
internal class Learn(
    private val strings: GameStrings,
    private val say: (Line) -> Unit,
    private val isSaying: (String) -> Boolean,
    private val sink: SoundSink,
    private val readerOn: () -> Boolean,
    loose: LooseBall,
    private val check: Boolean = false,
) {
    private class Cue(val at: Double, val go: () -> Unit)

    private class Step(val name: String, val length: Double, val cues: List<Cue>)

    private val steps = if (check) listOf(side(strings.callLeft, LEFT_EAR), side(strings.callRight, RIGHT_EAR)) else listOf(
        Step(strings.learnCalls, 3.2, listOf(strings.callAhead, strings.callLeft, strings.callRight, strings.callBehind)
            .mapIndexed { i, word -> Cue(i * 0.8) { say(menuLine(word)) } }),
        Step(strings.learnTarget, 0.0, emptyList()),
        Step(strings.learnAhead, 2.0, ticks(behind = false)),
        Step(strings.learnBehind, 2.0, ticks(behind = true)),
        Step(strings.learnChimeNear, 4.5, chimes(Sound.CHIME, 30.0, 18.0, 6.0, 6.0, 6.0)),
        Step(strings.learnChimeLeft, 2.0, chimes(Sound.CHIME_LEFT, 14.0, 14.0)),
        Step(strings.learnChimeRight, 2.0, chimes(Sound.CHIME_RIGHT, 14.0, 14.0)),
        Step(strings.learnBoard, 0.9, listOf(Cue(0.0) { sink.play(Sound.BOARD, distanceGain(BOARD_DISTANCE)) })),
        Step(strings.learnFeet, 1.5, listOf(0.0, 0.35, 0.7, 1.05).map { Cue(it) { sink.play(Sound.STEP, STEP_GAIN) } }),
        Step(strings.learnGot, 0.6, listOf(Cue(0.0) { sink.play(Sound.GOT_BALL) })),
        Step(strings.learnLost, 0.6, listOf(Cue(0.0) { sink.play(Sound.LOST_BALL) })),
        Step(strings.learnFree, 0.6, listOf(Cue(0.0) { sink.play(Sound.FREE_BALL) })),
        Step(strings.learnPassed, 0.6, listOf(Cue(0.0) { sink.play(Sound.PASSED) })),
        Step(strings.learnChange, 0.6, listOf(Cue(0.0) { sink.play(Sound.CHANGE) })),
        rolling(strings.learnRival(strings.dirLeft), Floor.BARREL),
        rolling(strings.learnRival(strings.dirRight), Floor.METAL),
        rolling(strings.learnLoose(strings.dirLeft), loose.left),
        rolling(strings.learnLoose(strings.dirRight), loose.right),
        pressing(strings.learnPressing, behind = false),
        pressing(strings.learnPressingBehind, behind = true),
        Step(strings.learnEdge, 1.2, listOf(0.0, 0.35, 0.7).map { Cue(it) { sink.play(Sound.EDGE) } }),
        Step(strings.learnVoy, 1.2, listOf(Cue(0.0) { say(menuLine(strings.voy).copy(pitch = 1.4f)) })),
    )

    private var index = 0
    private var naming = false
    private var clock = 0.0 // seconds into the name, then into the sounds
    private var fired = 0

    private fun side(word: String, pan: Double) =
        Step(word, 1.0, listOf(0.0, 0.25, 0.5).map { Cue(it) { sink.play(Sound.KICK, CHECK_KICK_GAIN, pan = pan) } })

    private fun rolling(name: String, floor: Floor) =
        Step(name, 1.6, listOf(Cue(0.0) { sink.roll(floor, distanceGain(SPOT)) }, Cue(1.2) { sink.endRoll() }))

    // An opponent comes nearer: louder five times, then gone.
    private fun pressing(name: String, behind: Boolean) =
        Step(name, 2.4, (1..5).map { Cue(it * 0.4 - 0.4) { sink.pressing(it / 5.0, behind) } } + Cue(2.0) { sink.pressing(0.0, behind) })

    private fun ticks(behind: Boolean): List<Cue> {
        val gain = TICK_GAIN * (if (behind) TICK_BEHIND_MAKEUP else 1.0) * distanceGain(SPOT)
        return listOf(0.0, 0.6, 1.2).map { Cue(it) { sink.play(Sound.TICK, gain, behind) } }
    }

    // One of the goal's chimes from these distances in metres, as far apart as in play: two seconds from 30 m, one from 14, half a one from 6.
    private fun chimes(sound: Sound, vararg from: Double): List<Cue> {
        var at = 0.0
        return from.map { d ->
            val every = beaconEvery(d)
            Cue(at) { sink.play(sound, CHIME_GAIN, stretch = every / CHIME_FULL_BEAT) }.also { at += every }
        }
    }

    fun start() = name()

    private fun name() {
        naming = true
        clock = 0.0
        fired = 0
        say(menuLine(steps[index].name).copy(key = NAME_KEY))
    }

    // Advances the tour by dt seconds. True once it has ended.
    fun update(dt: Double): Boolean {
        val step = steps.getOrNull(index) ?: return true
        clock += dt
        if (naming) {
            if (!nameHeard(step.name, clock, readerOn()) { isSaying(NAME_KEY) }) return false
            naming = false
            clock = 0.0
        }
        while (fired < step.cues.size && step.cues[fired].at <= clock) step.cues[fired++].go()
        if (clock < step.length) return false
        index += 1
        if (index < steps.size) {
            name()
            return false
        }
        if (!check) say(menuLine(strings.learnEnd))
        return true
    }
}
