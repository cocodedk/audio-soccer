package dk.cocode.soccer.core.input

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ButtonHoldTest {
    private val hold = ButtonHold()

    private fun on(phase: Phase, id: Int, ms: Long) = hold.on(phase, Touch(id, 0f, 0f, ms))

    @Test
    fun theFingerThatLandedKicksAsItLifts() {
        assertNull(on(Phase.UP, 1, 50))
        hold.land(Touch(1, 0f, 0f, 100))
        assertNull(on(Phase.MOVE, 1, 200))
        assertNull(on(Phase.UP, 2, 300), "another finger")
        assertEquals(400L, on(Phase.UP, 1, 500))
        assertNull(on(Phase.UP, 1, 600), "only once")
    }

    @Test
    fun aFingerThatCutOffTheVoiceKicksOnlyWhenItHoldsOn() {
        for ((held, kick) in listOf(250L to null, 251L to 251L)) {
            hold.land(Touch(1, 0f, 0f, 100), hushed = true)
            assertEquals(kick, on(Phase.UP, 1, 100 + held))
        }
    }

    @Test
    fun aFingerTakenAwayOrLandedAnewDoesNotKick() {
        for (phase in listOf(Phase.CANCEL, Phase.DOWN)) {
            hold.land(Touch(1, 0f, 0f, 100))
            assertNull(on(phase, 1, 200))
            assertNull(on(Phase.UP, 1, 300))
        }
        hold.land(Touch(1, 0f, 0f, 100))
        hold.reset()
        assertNull(on(Phase.UP, 1, 300))
    }
}
