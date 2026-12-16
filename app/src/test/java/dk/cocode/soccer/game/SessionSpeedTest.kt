package dk.cocode.soccer.game

import dk.cocode.soccer.platform.SPEECH_RATES
import dk.cocode.soccer.platform.VoiceDial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// The speech speed item of Settings: it steps through the rates, says itself at the new one, and the choice is kept.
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
}
