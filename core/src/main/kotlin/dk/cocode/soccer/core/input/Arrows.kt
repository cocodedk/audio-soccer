package dk.cocode.soccer.core.input

import kotlin.math.hypot

// The on-screen arrow buttons (#62), for players who find holding a button easier than steering with a swipe: each runs
// one way, forward toward the goal (screen up), back, or to the player's left or right. glyph is what the button shows.
enum class Arrow(val forward: Int, val right: Int, val glyph: String) { UP(1, 0, "↑"), DOWN(-1, 0, "↓"), LEFT(0, -1, "←"), RIGHT(0, 1, "→");

    fun opposes(o: Arrow) = forward + o.forward == 0 && right + o.right == 0
}

// Each button is this many dp square: the tester found the bigger ones of no use (#80), and asked for a small size to try (#106).
const val BUTTON_DP = 96f
const val SMALL_BUTTON_DP = 64f

// A finger this close to a button, in dp, still holds it: in the tester's rounds one press in four landed just outside, the
// furthest 34 dp away, and did nothing (#96).
const val NEAR_DP = 40f

// A finger this close to a second button, in dp, holds it too, so one finger where two buttons meet runs diagonally (#106). It is
// well under NEAR_DP: a press that misses one button must not take in another.
const val BOTH_DP = 20f

private const val SMALL = "SMALL" // the first word of a kept pad with small buttons

private val OLD_SIZES = setOf("NORMAL", "LARGE", "LONG", "LONGER") // the sizes 0.1.7 kept in a pad's line

// A rectangle on the screen, in dp, y growing down.
data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun contains(x: Float, y: Float) = x in left..right && y in top..bottom

    // How far a point is from the box, 0 on it.
    fun distance(x: Float, y: Float) = hypot(x - x.coerceIn(left, right), y - y.coerceIn(top, bottom))

    fun overlaps(o: Box) = left < o.right && o.left < right && top < o.bottom && o.top < bottom
}

// The button a point is on, and its box: the first in Arrow order where buttons overlap.
fun Map<Arrow, Box>.hit(x: Float, y: Float): Map.Entry<Arrow, Box>? = entries.firstOrNull { it.value.contains(x, y) }

// The buttons a finger at a point holds: the nearest, none when it is not within NEAR_DP, and the next one too when that is within
// BOTH_DP and does not run the opposite way.
fun Map<Arrow, Box>.near(x: Float, y: Float): Set<Arrow> {
    val byDistance = mapValues { it.value.distance(x, y) }.entries.sortedBy { it.value }
    val first = byDistance.firstOrNull()?.takeIf { it.value <= NEAR_DP } ?: return emptySet()
    val second = byDistance.drop(1).firstOrNull { it.value <= BOTH_DP && !it.key.opposes(first.key) }
    return setOfNotNull(first.key, second?.key)
}

// Where a button's centre is, as fractions of the screen's width and height, so a layout fits any screen.
data class Spot(val x: Float, val y: Float)

// The four buttons, where each is and their size. Each box is kept whole on the screen.
data class Pad(val spots: Map<Arrow, Spot>, val small: Boolean = false) {
    fun box(a: Arrow, widthDp: Float, heightDp: Float): Box {
        val size = if (small) SMALL_BUTTON_DP else BUTTON_DP
        val w = minOf(size, widthDp)
        val h = minOf(size, heightDp)
        val s = spots.getValue(a)
        val left = (s.x * widthDp - w / 2).coerceIn(0f, widthDp - w)
        val top = (s.y * heightDp - h / 2).coerceIn(0f, heightDp - h)
        return Box(left, top, left + w, top + h)
    }

    fun boxes(widthDp: Float, heightDp: Float): Map<Arrow, Box> = Arrow.entries.associateWith { box(it, widthDp, heightDp) }

    // The button whose centre is moved to (x, y) dp.
    fun moved(a: Arrow, x: Float, y: Float, widthDp: Float, heightDp: Float) =
        copy(spots = spots + (a to Spot((x / widthDp).coerceIn(0f, 1f), (y / heightDp).coerceIn(0f, 1f))))

    // A button that button a covers, or null when it is clear of them all.
    fun clash(a: Arrow, widthDp: Float, heightDp: Float): Arrow? {
        val b = box(a, widthDp, heightDp)
        return Arrow.entries.firstOrNull { it != a && box(it, widthDp, heightDp).overlaps(b) }
    }

    // Whether no button covers another.
    fun isClear(widthDp: Float, heightDp: Float) = Arrow.entries.all { clash(it, widthDp, heightDp) == null }

    // The pad as one line to keep on the phone: SMALL when it is, then each button's spot in Arrow order, "0.5 0.15 …".
    fun encode(): String =
        (listOfNotNull(SMALL.takeIf { small }) + Arrow.entries.flatMap { spots.getValue(it).let { s -> listOf("${s.x}", "${s.y}") } }).joinToString(" ")

    companion object {
        // Up above down in the top half, left and right side by side in the bottom half: clear of each other on a phone of
        // 360 x 640 dp or more.
        val DEFAULT = Pad(
            mapOf(
                Arrow.UP to Spot(0.5f, 0.15f),
                Arrow.DOWN to Spot(0.5f, 0.36f),
                Arrow.LEFT to Spot(0.25f, 0.75f),
                Arrow.RIGHT to Spot(0.75f, 0.75f),
            ),
        )

        // A pad kept by encode, or the default when there is none or it cannot be read. A line kept by 0.1.7 starts with
        // one of its sizes, which is passed over.
        fun decode(line: String?): Pad = runCatching {
            val parts = checkNotNull(line).split(" ")
            val n = parts.takeLast(2 * Arrow.entries.size).map { it.toFloat() }
            val size = parts.dropLast(n.size)
            check(n.size == 2 * Arrow.entries.size && (size.isEmpty() || size.single() in OLD_SIZES + SMALL) && n.all { it in 0f..1f })
            Pad(Arrow.entries.mapIndexed { i, a -> a to Spot(n[2 * i], n[2 * i + 1]) }.toMap(), small = SMALL in size)
        }.getOrDefault(DEFAULT)
    }
}
