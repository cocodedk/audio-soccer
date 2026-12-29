package dk.cocode.soccer.core.sim

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

// Where the players of a team stand in the full match (#152): in lines, from the back to the front, and the whole team moves along
// with the ball. Everybody keeps to a place, so that they are spread over the pitch and not in a crowd around the ball.

private const val FOLLOW_X = 0.5 // how much of the ball's way along the pitch the team goes along
private const val FOLLOW_Y = 0.3 // and across it
private const val SPREAD = 0.5 // how much of the team's width is left when everybody is called back
private const val RUN = 8.0 // m further forward than their place that one of the front line runs, at the most
private const val SWAY = 3.0 // m that they are in front of the last defender, or past him, at the most
private const val SWAY_EVERY = 7.0 // s from the one to the other and back
private const val SWAY_APART = 0.38 // of that, from one place to the next, so that they do not run together
internal const val INSIDE = 3.0 // m from the lines that everybody stays

// A place in the team: where it is with the ball in the middle of the pitch, and how far back and forward it goes with the ball (#200).
// number: which of the team's places it is. front: it is in the front line, which makes runs.
class Place internal constructor(internal val number: Int, internal val at: Vec, internal val from: Double = INSIDE, internal val to: Double = PITCH_L - INSIDE, internal val front: Boolean = false) {
    // The same place on the other side, which attacks the other way.
    internal fun mirrored() = Place(number, at.mirrored(), PITCH_L - to, PITCH_L - from, front)
}

internal fun Vec.inside() = Vec(clamp(x, INSIDE, PITCH_L - INSIDE), clamp(y, INSIDE, PITCH_W - INSIDE))

internal val MIDDLE = Vec(PITCH_L / 2, PITCH_W / 2)

internal fun Vec.mirrored() = Vec(PITCH_L - x, PITCH_W - y)

// Where the player of that place is to be while the ball is there.
internal fun placeAt(home: Place, ball: Vec) = Vec(
    clamp(home.at.x + (ball.x - MIDDLE.x) * FOLLOW_X, home.from, home.to),
    clamp(home.at.y + (ball.y - MIDDLE.y) * FOLLOW_Y, INSIDE, PITCH_W - INSIDE),
)

// And where they run to in play: the front line of the side that had the ball last runs up to the last defender, and at times a little past him, so
// that now and then one of them is offside (the tester, #226). ours: of the player's side.
internal fun World.runTo(home: Place, ours: Boolean): Vec {
    val at = placeAt(home, ball)
    if (!home.front || lastOurs != ours) return at
    val from = up(at, ours)
    val run = lastLine(ours) + SWAY * sin(2 * PI * (t / SWAY_EVERY + home.number * SWAY_APART))
    val to = clamp(run, from, from + RUN)
    return Vec(if (ours) to else PITCH_L - to, at.y).inside()
}

// Where the player of that place is to be when everybody is called back to defend (#201): between the ball and their own goal, those of the
// back nearest to the goal, wherever they stay otherwise.
internal fun guardAt(home: Place, ball: Vec): Vec {
    val share = home.at.x / PITCH_L
    val aside = (home.at.y - MIDDLE.y) * SPREAD
    return Vec(max(INSIDE, ball.x * share), clamp(OWN_GOAL.y + (ball.y - OWN_GOAL.y) * share + aside, INSIDE, PITCH_W - INSIDE))
}

// The player's side takes these places, everybody the one of their number (#198).
internal fun World.arrange(team: Team): World {
    val places = team.places()
    control?.let { me ->
        mates.forEach { it.home = places[checkNotNull(it.home).number] }
        me.home = places[me.home.number]
    }
    return this
}
