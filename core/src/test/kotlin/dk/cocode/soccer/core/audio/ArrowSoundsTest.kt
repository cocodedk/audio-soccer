package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.audio.ArrowTone.BREEZE
import dk.cocode.soccer.core.audio.ArrowTone.CHIRR
import dk.cocode.soccer.core.audio.ArrowTone.HUM
import dk.cocode.soccer.core.audio.ArrowTone.NOTE
import dk.cocode.soccer.core.audio.ArrowTone.WAVES
import dk.cocode.soccer.core.input.Arrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// The player swaps the sounds of the arrow buttons with each other (#166).
class ArrowSoundsTest {
    private val own = ArrowSounds()

    private fun ArrowSounds.all() = RUNS.map(::of)

    @Test
    fun twoButtonsSwapTheirSoundsAndACopySoundsLikeItsButton() {
        assertEquals(listOf(BREEZE, HUM, WAVES, CHIRR), own.all())
        val swapped = own.next(Arrow.UP)
        assertEquals(listOf(HUM, BREEZE, WAVES, CHIRR), swapped.all())
        assertEquals(HUM, swapped.of(Arrow.UP_COPY))
        assertEquals(listOf(NOTE, NOTE), listOf(Arrow.SHOT, Arrow.SHOT_COPY).map(swapped::of))
    }

    @Test
    fun aButtonStepsThroughEverySoundAndNoTwoEverShareOne() {
        val steps = generateSequence(own) { it.next(Arrow.RIGHT) }.take(5).toList()
        assertEquals(listOf(CHIRR, BREEZE, HUM, WAVES, CHIRR), steps.map { it.of(Arrow.RIGHT) })
        for (s in steps) assertEquals(own.all().toSet(), s.all().toSet())
    }

    @Test
    fun theyAreKeptAsALineAndOneThatCannotBeReadIsTheFirstSounds() {
        val swapped = own.next(Arrow.LEFT)
        assertEquals(swapped, ArrowSounds.decode(swapped.encode()))
        for (line in listOf(null, "", "BREEZE HUM WAVES", "HUM HUM WAVES CHIRR", "BREEZE HUM WAVES CHIRR HUM", "BREEZE HUM WAVES NOTE")) assertEquals(own, ArrowSounds.decode(line))
    }
}
