package dk.cocode.soccer.core.input

import kotlin.math.hypot

// The on-screen arrow buttons (#62), for players who find holding a button easier than steering with a swipe: each runs
// one way, forward toward the goal (screen up), back, or to the player's left or right. glyph is what the button shows.
// SHOT, when the player wants it, runs no way: pressing it kicks (#135).
enum class Arrow(val forward: Int, val right: Int, val glyph: String) { UP(1, 0, "↑"), DOWN(-1, 0, "↓"), LEFT(0, -1, "←"), RIGHT(0, 1, "→"), SHOT(0, 0, "●");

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

// The words a kept pad starts with: small buttons, and a shot button.
private const val SMALL = "SMALL"
private const val WITH_SHOT = "SHOT"

private const val GRID = 10 // a clear place for the shot button is looked for at tenths of the screen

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
// BOTH_DP and does not run the opposite way. The shot button is held alone, by a
// finger on it, or beside it with no arrow within NEAR_DP: a press that just misses an arrow must not shoot (#135).
fun Map<Arrow, Box>.near(x: Float, y: Float): Set<Arrow> {
    val shot = get(Arrow.SHOT)?.distance(x, y) ?: Float.MAX_VALUE
    if (shot == 0f) return setOf(Arrow.SHOT)
    val byDistance = minus(Arrow.SHOT).mapValues { it.value.distance(x, y) }.entries.sortedBy { it.value }
    val first = byDistance.firstOrNull()?.takeIf { it.value <= NEAR_DP } ?: return if (shot <= NEAR_DP) setOf(Arrow.SHOT) else emptySet()
    val second = byDistance.drop(1).firstOrNull { it.value <= BOTH_DP && !it.key.opposes(first.key) }
    return setOfNotNull(first.key, second?.key)
}

// Where a button's centre is, as fractions of the screen's width and height, so a layout fits any screen.
data class Spot(val x: Float, val y: Float)

// The buttons, where each is and their size. Each box is kept whole on the screen. shot: with the shot button.
data class Pad(val spots: Map<Arrow, Spot>, val small: Boolean = false, val shot: Boolean = false) {
    private val buttons get() = Arrow.entries.filter { it != Arrow.SHOT || shot }

    fun box(a: Arrow, widthDp: Float, heightDp: Float): Box {
        val size = if (small) SMALL_BUTTON_DP else BUTTON_DP
        val w = minOf(size, widthDp)
        val h = minOf(size, heightDp)
        val s = spots.getValue(a)
        val left = (s.x * widthDp - w / 2).coerceIn(0f, widthDp - w)
        val top = (s.y * heightDp - h / 2).coerceIn(0f, heightDp - h)
        return Box(left, top, left + w, top + h)
    }

    fun boxes(widthDp: Float, heightDp: Float): Map<Arrow, Box> = buttons.associateWith { box(it, widthDp, heightDp) }

    // The button whose centre is moved to (x, y) dp.
    fun moved(a: Arrow, x: Float, y: Float, widthDp: Float, heightDp: Float) =
        copy(spots = spots + (a to Spot((x / widthDp).coerceIn(0f, 1f), (y / heightDp).coerceIn(0f, 1f))))

    // A button that button a covers, or null when it is clear of them all.
    fun clash(a: Arrow, widthDp: Float, heightDp: Float): Arrow? {
        val b = box(a, widthDp, heightDp)
        return buttons.firstOrNull { it != a && box(it, widthDp, heightDp).overlaps(b) }
    }

    // Whether no button covers another.
    fun isClear(widthDp: Float, heightDp: Float) = buttons.all { clash(it, widthDp, heightDp) == null }

    // The pad with a shot button: where it was last, or when it would cover another there, at the clear place nearest to that.
    fun withShot(widthDp: Float, heightDp: Float): Pad {
        val now = copy(shot = true)
        val at = spots.getValue(Arrow.SHOT)
        val places = (1 until GRID).flatMap { x -> (1 until GRID).map { y -> Spot(x.toFloat() / GRID, y.toFloat() / GRID) } }
            .sortedBy { hypot((it.x - at.x) * widthDp, (it.y - at.y) * heightDp) }
        return (listOf(at) + places).map { now.copy(spots = spots + (Arrow.SHOT to it)) }
            .firstOrNull { it.clash(Arrow.SHOT, widthDp, heightDp) == null } ?: now
    }

    // The pad as one line to keep on the phone: SMALL and SHOT when they hold, then each button's spot in Arrow order, "0.5 0.15 …".
    fun encode(): String =
        (listOfNotNull(SMALL.takeIf { small }, WITH_SHOT.takeIf { shot }) + Arrow.entries.flatMap { spots.getValue(it).let { s -> listOf("${s.x}", "${s.y}") } }).joinToString(" ")

    companion object {
        // Up above down in the top half, left and right side by side in the bottom half, the shot between: clear of each other on a phone of
        // 360 x 640 dp or more.
        val DEFAULT = Pad(
            mapOf(
                Arrow.UP to Spot(0.5f, 0.15f),
                Arrow.DOWN to Spot(0.5f, 0.36f),
                Arrow.LEFT to Spot(0.25f, 0.75f),
                Arrow.RIGHT to Spot(0.75f, 0.75f),
                Arrow.SHOT to Spot(0.5f, 0.55f),
            ),
        )

        // A pad kept by encode, or the default when there is none or it cannot be read. A line kept by 0.1.7 starts with
        // one of its sizes, which is passed over; one kept before 0.1.21 has no spot for the shot button.
        fun decode(line: String?): Pad = runCatching {
            val parts = checkNotNull(line).split(" ")
            val words = parts.takeWhile { it.toFloatOrNull() == null }
            val spots = parts.drop(words.size).map { it.toFloat() }.chunked(2) { (x, y) -> Spot(x, y) }
            check(spots.size in Arrow.entries.size - 1..Arrow.entries.size && spots.all { it.x in 0f..1f && it.y in 0f..1f })
            check(words.all { it in OLD_SIZES + SMALL + WITH_SHOT })
            Pad(DEFAULT.spots + Arrow.entries.zip(spots), small = SMALL in words, shot = WITH_SHOT in words)
        }.getOrDefault(DEFAULT)
    }
}
