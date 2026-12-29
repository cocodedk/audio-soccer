package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Mate
import dk.cocode.soccer.core.sim.MIDDLE
import dk.cocode.soccer.core.sim.Place
import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Tackles
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.mirrored
import kotlin.math.min
import kotlin.random.Random

// The full match (#152): from 3 to 11 on each side, the goalkeepers counted. A kick-off is in the middle of the pitch, everybody is
// in their own half and off the ball, and the one in front of the side that has the ball takes it.

// What the player chose for the matches with an opponent: how strong the opponents are (#127), and how their own team stands in the full
// match, which also says how many are on each side (#198), how strong the tackles are there (#239), and how many minutes it lasts (#273).
class Sides(val strength: Strength, val team: Team, val tackles: Tackles, val minutes: Int)

val MATCH_LENGTHS: List<Int> = listOf(5, 10, 20, 30, 60, 90) // minutes, both halves together
val MATCH_LENGTH: Int = MATCH_LENGTHS.first() // if none was chosen

// The opponents stand in the first system of that size.
internal fun fullSetup(ours: Team, rivalStarts: Boolean, rand: Random): RoundSetup {
    val places = ours.places()
    val theirs = Team.of(ours.size).places()
    val theirFront = theirs.maxBy { it.at.x }
    val rivals = theirs.map { home ->
        val taker = rivalStarts && home === theirFront
        Rival(if (taker) Vec(MIDDLE.x + FEET, MIDDLE.y) else start(home, theirFront).mirrored(), rand, hasBall = taker, home = home.mirrored())
    }
    val front = places.maxBy { it.at.x } // whose place it is to take the kick-off
    val player = if (rivalStarts) start(front, front) else Vec(MIDDLE.x - FEET, MIDDLE.y)
    val mates = (places - front).map { Mate(start(it, front), rand, home = it) }
    return RoundSetup(player, MIDDLE, hasBall = !rivalStarts, keeper = false, reach = DUEL_REACH, rivals = rivals, mates = mates, home = front)
}

// A team whose foremost is in the other half is pushed back into its own.
private fun start(home: Place, front: Place) = Vec(home.at.x * min(1.0, (MIDDLE.x - STAND_BACK) / front.at.x), home.at.y)
