package dk.cocode.soccer.core.sim

// Where the players of a team stand in the full match (#152): in lines, from the back to the front, and the whole team moves along
// with the ball. Everybody keeps to a place, so that they are spread over the pitch and not in a crowd around the ball.

// The players in each line, for each number of players on a side. The goalkeeper is counted in the number, but has no place here.
private val LINES = mapOf(
    3 to listOf(1, 1),
    5 to listOf(1, 2, 1),
    7 to listOf(2, 3, 1),
    9 to listOf(3, 3, 2),
    11 to listOf(4, 4, 2),
)
val TEAM_SIZES: List<Int> = LINES.keys.toList()
const val TEAM_SIZE = 5 // until the player chooses another

private const val BACK_LINE = 14.0 // m from their own goal line, with the ball in the middle of the pitch
private const val FRONT_LINE = 40.0
private const val FOLLOW_X = 0.5 // how much of the ball's way along the pitch the team goes along
private const val FOLLOW_Y = 0.3 // and across it
private const val INSIDE = 3.0 // m from the lines that everybody stays

// The places of the player's side, with the ball in the middle of the pitch.
internal fun homes(size: Int): List<Vec> {
    val lines = LINES.getValue(size)
    return lines.flatMapIndexed { line, count ->
        val x = BACK_LINE + (FRONT_LINE - BACK_LINE) * line / (lines.size - 1)
        List(count) { Vec(x, PITCH_W * (it + 1) / (count + 1)) }
    }
}

internal val MIDDLE = Vec(PITCH_L / 2, PITCH_W / 2)

// The same place on the other side, which attacks the other way.
internal fun Vec.mirrored() = Vec(PITCH_L - x, PITCH_W - y)

// Where the player of that place is to be while the ball is there.
internal fun placeAt(home: Vec, ball: Vec) = Vec(
    clamp(home.x + (ball.x - MIDDLE.x) * FOLLOW_X, INSIDE, PITCH_L - INSIDE),
    clamp(home.y + (ball.y - MIDDLE.y) * FOLLOW_Y, INSIDE, PITCH_W - INSIDE),
)
