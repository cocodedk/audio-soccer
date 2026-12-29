package dk.cocode.soccer.core.sim

import kotlin.math.PI
import kotlin.random.Random

const val FULL_HOLD = 0.6 // s the shot button is held for the strongest shot: nobody keeps the ball for long
private const val WEAKEST = 10.0 // m/s: from the middle of the pitch it stops in front of the goal, for a teammate
internal const val STRONGEST = 22.0 // it rolls from one goal to the other
private const val PASS_HOLD = 0.25 // s: held no longer than this, with an arrow, it is a pass where one can be
private const val WILD_AFTER = 0.6 // s past FULL_HOLD after which the shot goes as far off its line as it can
private const val WILD_ANGLE = PI * 15 / 180

// How the player kicks. aside: radians it goes off its line. passes: it goes to a teammate, as hard as that needs, when there is one that way.
// long: it goes to one far up the pitch (#54).
data class Strike(val speed: Double = KICK_SPEED, val aside: Double = 0.0, val passes: Boolean = true, val long: Boolean = false)

// The long pass. With nobody far ahead it is an ordinary kick: the strong shots are the shot button's.
internal val LONG_PASS = Strike(passes = false, long = true)

// The kick of the shot button, held for that long (the tester, #214): the longer the stronger, and too long, off its line.
fun strikeOf(heldMs: Long, rand: Random): Strike {
    val held = heldMs / 1000.0
    val wild = clamp((held - FULL_HOLD) / WILD_AFTER, 0.0, 1.0) * WILD_ANGLE
    return Strike(
        speed = WEAKEST + (STRONGEST - WEAKEST) * clamp(held / FULL_HOLD, 0.0, 1.0),
        aside = if (wild > 0 && rand.nextBoolean()) -wild else wild,
        passes = held <= PASS_HOLD,
    )
}
