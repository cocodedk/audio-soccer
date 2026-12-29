package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.audio.Floor
import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.audio.Sound
import dk.cocode.soccer.core.input.MenuInput
import dk.cocode.soccer.core.input.PlayInput
import dk.cocode.soccer.core.sim.Vec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The rolling ball item of Settings (#87): it steps through the sounds, says each, lets the player hear it, and keeps the choice.
class SessionBallSoundTest {
    private fun Rig.settings() = apply { choose(en.settings) }

    private fun Rig.next(from: BallSound) = choose(en.rollingBall(from))

    @Test
    fun theItemStepsThroughTheSoundsAndKeepsTheChoice() {
        val r = Rig().settings()
        for ((from, to) in BallSound.entries.zipWithNext() + (BallSound.GLASS to BallSound.RATTLE)) {
            r.next(from)
            assertEquals(to, r.prefs.ballSoundNow())
            assertEquals(r.en.rollingBall(to), r.spoken.last())
        }
    }

    @Test
    fun theBallNoOpponentHasIsOnTilesOrOnGlassAndIsHeardToo() { // #268
        val r = Rig().settings()
        r.choose(r.en.looseBall(LooseBall.TILES))
        assertEquals(LooseBall.GLASS, r.prefs.looseBall.value)
        assertEquals(r.en.looseBall(LooseBall.GLASS), r.spoken.last())
        r.frames(1.0)
        assertEquals(setOf(Floor.GLASS), r.sink.rolls.toSet())
        r.frames(2.0)
        assertFalse(r.sink.rolling)
        r.choose(r.en.looseBall(LooseBall.GLASS))
        assertEquals(LooseBall.TILES, r.prefs.looseBall.value)
        assertEquals(BallSound.RATTLE, r.prefs.ballSoundNow())
    }

    @Test
    fun theKeptSoundIsUsedFromTheStart() {
        val r = Rig(ballSound = BallSound.GLASS)
        assertTrue(r.en.rollingBall(BallSound.GLASS) in r.settings().items)
        r.choose(r.en.backToMenu)
        r.start(3) // the player starts with the ball
        r.session.steer(Vec(1.0, 0.0))
        r.frames(1.0)
        assertTrue(r.sink.rolls.isEmpty()) // their own ball is silent (#114)
        r.session.play(PlayInput.KICK)
        r.frames(0.5)
        assertEquals(setOf(Floor.WOOD), r.sink.rolls.toSet()) // a kicked ball, for a player who chose glass (#142)
        assertFalse(Sound.RATTLE in r.sink.plays)
    }

    @Test
    fun theBallIsHeardAfterItsNameForAMoment() {
        val r = Rig().settings().holding()
        r.next(BallSound.RATTLE)
        r.frames(1.0)
        assertTrue(r.sink.rolls.isEmpty() && r.sink.plays.isEmpty()) // its name is still being said
        r.speech.release()
        r.frames(1.0)
        assertEquals(Floor.WOOD, r.sink.rolls.last())
        assertTrue(r.sink.rolling)
        assertEquals(listOf("start"), r.audio.calls)
        r.frames(1.0)
        assertFalse(r.sink.rolling)
        assertEquals(listOf("start", "stop"), r.audio.calls)
        assertEquals(Screen.Settings, r.screen)
    }

    @Test
    fun withAScreenReaderOnTheBallWaitsAsLongAsTheNameTakes() {
        val r = Rig(readerOn = true).settings()
        r.next(BallSound.RATTLE)
        r.frames(1.0)
        assertTrue(r.sink.rolls.isEmpty())
        r.frames(3.5)
        assertFalse(r.sink.rolls.isEmpty())
    }

    @Test
    fun theNextSoundTakesOverFromTheOneBeingHeard() {
        val r = Rig().settings()
        r.next(BallSound.RATTLE)
        r.frames(0.5)
        r.next(BallSound.WOOD)
        assertEquals(listOf("start"), r.audio.calls)
        assertEquals(1, r.sink.silences)
        r.frames(1.0)
        assertEquals(listOf(Floor.WOOD, Floor.TILE), r.sink.rolls.distinct())
        r.frames(2.0)
        assertEquals(listOf("start", "stop"), r.audio.calls)
    }

    @Test
    fun movingToAnotherOptionLeavingOrTheBackgroundEndsIt() {
        val leave = listOf<Rig.() -> Unit>({ session.menu(MenuInput.Next) }, { choose(en.backToMenu) }, { session.foreground(false) })
        for (go in leave) {
            val r = Rig().settings()
            r.next(BallSound.RATTLE)
            r.frames(0.5)
            r.go()
            r.frames(0.1)
            assertEquals(listOf("start", "stop"), r.audio.calls)
            val heard = r.sink.rolls.size
            r.frames(1.0)
            assertEquals(heard, r.sink.rolls.size)
        }
    }

    @Test
    fun itCanBeChosenInTheMiddleOfALevelAndPlayGoesOnWithTheAudio() {
        val r = Rig()
        r.start(1)
        r.pause()
        r.choose(r.en.settings)
        r.next(BallSound.RATTLE)
        r.frames(0.2)
        r.choose(r.en.resume)
        assertTrue(r.screen is Screen.Play)
        assertEquals(listOf("start", "stop", "start"), r.audio.calls) // the preview's audio is the round's: no stop between
    }

    // The drill's ball reaches the player's goal, which ends the round, while it still rolls.
    @Test
    fun aRoundThatIsOverEndsTheRoll() {
        val r = Rig(ballSound = BallSound.WOOD)
        r.choose(r.en.speedDrill)
        r.session.choose(0)
        r.beginRound()
        r.session.steer(Vec(0.0, 1.0)) // the ball waits for the first move; this one is out of its way
        r.frames(1.5)
        r.session.steer(Vec.ZERO)
        assertTrue(r.sink.rolling)
        while (r.logged("event EndWall").isEmpty() && r.now < 60_000) r.frames(0.1)
        r.frames(0.1)
        assertTrue(r.screen is Screen.Play)
        assertFalse(r.sink.rolling)
    }
}
