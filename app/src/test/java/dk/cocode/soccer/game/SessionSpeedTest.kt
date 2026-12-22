package dk.cocode.soccer.game

import dk.cocode.soccer.platform.SPEECH_RATES
import dk.cocode.soccer.platform.SPEECH_VOLUMES
import dk.cocode.soccer.platform.VoiceDial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The speech and sound items of Settings. The speed: it steps through the rates, says itself at the new one, and the choice is kept.
class SessionSpeedTest {
    @Test
    fun theSpeedItemStepsThroughTheRatesAndKeepsTheChoice() {
        val r = Rig()
        r.choose(r.en.settings)
        r.choose(r.en.speechSpeed(null))
        assertEquals(1f, r.dial!!.rate)
        assertEquals(1f, r.prefs.speechRateNow())
        assertEquals(r.en.speechSpeed(1f), r.items[2])
        assertEquals(r.en.speechSpeed(1f), r.spoken.last())
    }

    @Test
    fun theKeptRateIsUsedFromTheStart() {
        val r = Rig(speechRate = 2f)
        assertEquals(2f, r.dial!!.rate)
        r.choose(r.en.settings)
        assertEquals(r.en.speechSpeed(2f), r.items[2])
    }

    @Test
    fun theLastRateIsFollowedByThePhonesOwn() {
        val dial = VoiceDial()
        repeat(SPEECH_RATES.size) { dial.nextRate() }
        assertNull(dial.rate)
    }

    @Test
    fun theVolumeItemStepsDownAndKeepsTheChoiceAndTheKeptOneIsUsedFromTheStart() {
        val r = Rig(speechVolume = 0.4f)
        assertEquals(0.4f, r.dial!!.volume)
        r.choose(r.en.settings)
        r.choose(r.en.speechVolume(0.4f))
        assertEquals(0.2f, r.dial!!.volume)
        assertEquals(0.2f, r.prefs.speechVolumeNow())
        assertEquals(r.en.speechVolume(0.2f), r.spoken.last())
    }

    @Test
    fun theSoundItemSwitchesToHeadphonesAndBackAndTheKeptOneIsUsedFromTheStart() {
        val r = Rig(headphones = true)
        assertEquals(true, r.sink.headphones)
        r.choose(r.en.settings)
        r.choose(r.en.sound(true))
        assertEquals(false, r.sink.headphones)
        assertEquals(false, r.prefs.headphonesNow())
        assertEquals(r.en.sound(false), r.spoken.last())
        r.choose(r.en.sound(false))
        assertEquals(true, r.prefs.headphonesNow())
    }

    @Test
    fun theLastVolumeIsFollowedByFull() {
        val dial = VoiceDial()
        repeat(SPEECH_VOLUMES.size) { dial.nextVolume() }
        assertEquals(1f, dial.volume)
    }

    @Test
    fun theSideOfTheBallIsRepeatedOnTheSpeakerButNotWithHeadphones() {
        fun words(headphones: Boolean) = Rig(headphones = headphones).run {
            start(1)
            frames(1.0) // the player stands still, and this engine says each word at once
            spoken.count { it in listOf(game.callLeft, game.callRight, game.callAhead, game.callBehind) }
        }
        assertEquals(1, words(headphones = true))
        assertTrue(words(headphones = false) > 10)
    }
}
