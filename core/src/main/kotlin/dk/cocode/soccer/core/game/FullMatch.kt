package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Mate
import dk.cocode.soccer.core.sim.MIDDLE
import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.homes
import dk.cocode.soccer.core.sim.mirrored
import kotlin.random.Random

// The full match (#152): from 3 to 11 on each side, the goalkeepers counted. A kick-off is in the middle of the pitch, everybody is
// in their own half and off the ball, and the one in front of the side that has the ball takes it.

// What the player chose for the matches with an opponent: how strong the opponents are (#127), and how many are on each side in the full
// match, the goalkeeper counted.
class Sides(val strength: Strength, val size: Int)

internal fun fullSetup(size: Int, rivalStarts: Boolean, rand: Random): RoundSetup {
    val homes = homes(size)
    val front = homes.last() // whose place it is to take the kick-off
    fun start(home: Vec) = Vec(home.x * (MIDDLE.x - STAND_BACK) / front.x, home.y) // the whole team pushed back into its half
    val rivals = homes.map { home ->
        val taker = rivalStarts && home == front
        Rival(if (taker) Vec(MIDDLE.x + FEET, MIDDLE.y) else start(home).mirrored(), rand, hasBall = taker, home = home.mirrored())
    }
    val player = if (rivalStarts) start(front) else Vec(MIDDLE.x - FEET, MIDDLE.y)
    val mates = homes.dropLast(1).map { Mate(start(it), rand, home = it) }
    return RoundSetup(player, MIDDLE, hasBall = !rivalStarts, keeper = false, reach = DUEL_REACH, rivals = rivals, mates = mates, home = front)
}
