package dk.cocode.soccer.core.game

import kotlin.math.roundToInt
import kotlin.random.Random

private const val LEAST_ADDED = 0.02 // of the length of a half: 3 seconds in a match of five minutes
private const val MOST_ADDED = 0.16 // 24 seconds there, and about 7 minutes in a half of 45

// What a match is in: the WHOLE of one without halves, a half, or the time added to one.
enum class Part { WHOLE, FIRST, SECOND, ADDED }

// What the clock of play has reached. ADDED: a half's own time is over, and the added time begins.
internal enum class Mark { ADDED, HALF_TIME, OVER }

// When each part of a round ends, on its clock of play. The full match has two halves of the same length, each with some time added, drawn
// as it begins (the tester, #272); every other round is one part of so many seconds. from: the kept match that goes on (#280).
internal class Halves(seconds: Double, val two: Boolean, from: KeptMatch? = null) {
    private val length = if (two) seconds / 2 else seconds
    private val second get() = ends >= 2 * length // the added time of the first half is far shorter than a half
    var ends = from?.ends ?: length
        private set
    var part = from?.part ?: if (two) Part.FIRST else Part.WHOLE
        private set

    fun left(time: Double): Double = ends - time

    // Goes on to the next part when time has reached the end of this one, and says which end that was.
    fun reached(time: Double, rand: Random): Mark? {
        if (time < ends) return null
        if (!two || part == Part.ADDED && second) return Mark.OVER
        if (part == Part.ADDED) {
            part = Part.SECOND
            ends += length
            return Mark.HALF_TIME
        }
        part = Part.ADDED
        ends += rand.nextInt((length * LEAST_ADDED).roundToInt(), (length * MOST_ADDED).roundToInt() + 1)
        return Mark.ADDED
    }
}
