package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.after
import kotlin.random.Random

// How the player wants their team to stand in the full match (#198, #199, #200).

// The systems for each number of players on a side: the players in each line, from the back to the front. The goalkeeper is counted
// in the number, but not in a system. The first is the one a team has until the player chooses another, and the opponents'.
private val SYSTEMS = mapOf(
    3 to listOf(listOf(1, 1), listOf(2)),
    5 to listOf(listOf(1, 2, 1), listOf(2, 2), listOf(2, 1, 1), listOf(1, 1, 2)),
    7 to listOf(listOf(2, 3, 1), listOf(3, 2, 1), listOf(2, 2, 2), listOf(1, 3, 2)),
    9 to listOf(listOf(3, 3, 2), listOf(4, 3, 1), listOf(3, 4, 1), listOf(2, 4, 2)),
    11 to listOf(listOf(4, 4, 2), listOf(4, 3, 3), listOf(4, 3, 2, 1), listOf(3, 5, 2), listOf(5, 3, 2)),
)
val TEAM_SIZES: List<Int> = SYSTEMS.keys.toList()
const val TEAM_SIZE = 5 // until the player chooses another

private const val BACK_LINE = 14.0 // m from their own goal line, with the ball in the middle of the pitch
private const val FRONT_LINE = 40.0

private const val STAGGER = 10.0 // m of a third over which the lines that stay in it stand one behind the other

private const val APART = 2.0 // m: two players are not placed nearer to each other than this
private const val SCATTERED = 4.0 // and scattered no nearer than this

private const val PARTS = ";"
private const val NUMBERS = " "

// back and forward: how many stay in the defending third, and how many in the attacking third. own: where the player put each of them,
// in place of the system (#199).
data class Team(val lines: List<Int>, val back: Int = 0, val forward: Int = 0, val own: List<Vec>? = null) {
    val size: Int get() = lines.sum() + 1

    // Where everybody is with the ball in the middle of the pitch.
    val spots: List<Vec> get() = own ?: inLines()

    // From the player's own places first back to the system they had before.
    fun nextSystem() = if (own != null) copy(own = null) else copy(lines = SYSTEMS.getValue(size).after(lines))

    fun nearest(at: Vec): Int = spots.map { dist(it, at) }.let { it.indexOf(it.min()) }
    fun moved(i: Int, to: Vec) = copy(own = spots.mapIndexed { n, at -> if (n == i) to.inside() else at })

    // One who stands where that one is, or null.
    fun clash(i: Int): Int? = spots.let { s -> s.indices.firstOrNull { it != i && dist(s[it], s[i]) < APART } }

    fun scattered(rand: Random): Team {
        val at = mutableListOf<Vec>()
        while (at.size < size - 1) {
            val next = Vec(rand.nextDouble(INSIDE, PITCH_L - INSIDE), rand.nextDouble(INSIDE, PITCH_W - INSIDE))
            if (at.all { dist(it, next) >= SCATTERED }) at += next
        }
        return copy(own = at)
    }

    // One more of them, and after as many as there are, nobody.
    fun nextBack() = copy(back = (back + 1) % (size - forward))
    fun nextForward() = copy(forward = (forward + 1) % (size - back))

    // The places. Of them the rearmost and the foremost stay in their third, each line at its own distance from the edge of it, so that two
    // lines never end up as one.
    internal fun places(): List<Place> {
        val spots = spots
        val fromBack = spots.indices.sortedBy { spots[it].x }
        val rear = fromBack.take(back)
        val front = fromBack.takeLast(forward)
        fun apart(stay: List<Int>, beyond: (Double) -> Boolean): Double {
            val lines = stay.map { spots[it].x }.distinct()
            return STAGGER * lines.count(beyond) / lines.size
        }
        val foremost = spots.maxOf { it.x } - APART
        return spots.mapIndexed { i, at ->
            val leads = at.x > foremost
            when {
                i in rear -> Place(i, at, to = THIRD - apart(rear) { it > at.x })
                i in front -> Place(i, at, from = 2 * THIRD + apart(front) { it < at.x }, front = leads)
                else -> Place(i, at, front = leads)
            }
        }
    }

    // Where the lines are with the ball in the middle of the pitch. One line alone stands halfway.
    private fun inLines(): List<Vec> = lines.flatMapIndexed { line, count ->
        val share = if (lines.size == 1) 0.5 else line.toDouble() / (lines.size - 1)
        List(count) { Vec(BACK_LINE + (FRONT_LINE - BACK_LINE) * share, PITCH_W * (it + 1) / (count + 1)) }
    }

    // One line to keep on the phone: "4 4 2;2;1", and then the player's own places, "14.0 6.0 …".
    fun encode() = listOfNotNull(lines.joinToString(NUMBERS), back, forward, own?.joinToString(NUMBERS) { "${it.x} ${it.y}" }).joinToString(PARTS)

    companion object {
        // The team of that size until the player chooses.
        fun of(size: Int) = Team(SYSTEMS.getValue(size).first())

        // The team kept by encode, or the first of that size when there is none or it cannot be read.
        fun decode(line: String?, size: Int): Team = if (line == null) of(size) else runCatching {
            val parts = line.split(PARTS)
            check(parts.size in 3..4)
            val own = parts.getOrNull(3)?.split(NUMBERS)?.chunked(2) { (x, y) -> Vec(x.toDouble(), y.toDouble()) }
            val (lines, back, forward) = parts
            Team(lines.split(NUMBERS).map(String::toInt), back.toInt(), forward.toInt(), own).also {
                check(it.lines in SYSTEMS.getValue(size) && it.back >= 0 && it.forward >= 0 && it.back + it.forward < size)
                check(it.spots.size == size - 1 && it.spots.all { at -> at == at.inside() })
            }
        }.getOrDefault(of(size))
    }
}
