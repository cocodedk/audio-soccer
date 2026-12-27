package dk.cocode.soccer.core.input

import kotlin.math.hypot

// The on-screen arrow buttons (#62), for players who find holding a button easier than steering with a swipe: each runs
// one way, forward toward the goal (screen up), back, or to the player's left or right. glyph is what the button shows.
// SHOT and DEFEND, when the player wants them, run no way: pressing one kicks (#135), the other calls the team back to defend (#201).
// A copy does what its button does, from a second place, so one finger can hold up and left as well as up and right (#151).
enum class Arrow(val forward: Int, val right: Int, val glyph: String, original: Arrow? = null) {
    UP(1, 0, "↑"), DOWN(-1, 0, "↓"), LEFT(0, -1, "←"), RIGHT(0, 1, "→"), SHOT(0, 0, "●"), DEFEND(0, 0, "◆"),
    UP_COPY(UP), DOWN_COPY(DOWN), LEFT_COPY(LEFT), RIGHT_COPY(RIGHT), SHOT_COPY(SHOT), DEFEND_COPY(DEFEND);

    constructor(original: Arrow) : this(original.forward, original.right, original.glyph, original)

    val of: Arrow = original ?: this
    val isCopy: Boolean get() = of != this
    val runs: Boolean get() = forward != 0 || right != 0
    val copy: Arrow get() = entries.first { it.isCopy && it.of == of }

    fun opposes(o: Arrow) = runs && forward + o.forward == 0 && right + o.right == 0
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

// The word a kept pad starts with when its buttons are small. The names of its extra buttons come after it.
private const val SMALL = "SMALL"

private const val GRID = 10 // a clear place for a new button is looked for at tenths of the screen

private val EXTRAS = Arrow.entries.filter { !it.runs && !it.isCopy }
private const val FIRST_SPOTS = 4 // the pads of the first versions, before the extra buttons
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
// BOTH_DP and does not run the opposite way. A button that runs no way is held alone,
// by a finger on it, or beside it with no arrow within NEAR_DP: a press that just misses an arrow must not shoot (#135).
fun Map<Arrow, Box>.near(x: Float, y: Float): Set<Arrow> {
    val distances = entries.groupBy({ it.key.of }, { it.value.distance(x, y) }).mapValues { it.value.min() } // a button and its copy are one
    val (runs, others) = distances.entries.filter { it.value <= NEAR_DP }.sortedBy { it.value }.partition { it.key.runs }
    val other = others.firstOrNull()
    val first = runs.firstOrNull()
    if (first == null || other?.value == 0f) return setOfNotNull(other?.key)
    val second = runs.drop(1).firstOrNull { it.value <= BOTH_DP && !it.key.opposes(first.key) }
    return setOfNotNull(first.key, second?.key)
}

// Where a button's centre is, as fractions of the screen's width and height, so a layout fits any screen.
data class Spot(val x: Float, val y: Float)

// The buttons, where each is and their size. Each box is kept whole on the screen. extras: the buttons that run no way which the player
// wants. A copy is there when it has a spot, one of an extra button only while that is.
data class Pad(val spots: Map<Arrow, Spot>, val small: Boolean = false, val extras: Set<Arrow> = emptySet()) {
    private val buttons get() = Arrow.entries.filter { it in spots && (it.of.runs || it.of in extras) }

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

    // The pad with an extra button, and its copy if it had one: where it was last, or when it would cover another there, at the clear
    // place nearest to that.
    fun with(extra: Arrow, widthDp: Float, heightDp: Float): Pad =
        listOf(extra, extra.copy).filter { it in spots }.fold(copy(extras = extras + extra)) { pad, a -> pad.placed(a, spots.getValue(a), widthDp, heightDp) }

    // The pad with a copy of a button, at the clear place nearest to it; the same pad when it has one.
    fun withCopy(a: Arrow, widthDp: Float, heightDp: Float): Pad =
        if (a.copy in spots) this else placed(a.copy, spots.getValue(a), widthDp, heightDp)

    private fun placed(a: Arrow, at: Spot, widthDp: Float, heightDp: Float): Pad {
        val places = (1 until GRID).flatMap { x -> (1 until GRID).map { y -> Spot(x.toFloat() / GRID, y.toFloat() / GRID) } }
            .sortedBy { hypot((it.x - at.x) * widthDp, (it.y - at.y) * heightDp) }
        val tries = (listOf(at) + places).map { copy(spots = spots + (a to it)) }
        return tries.firstOrNull { it.clash(a, widthDp, heightDp) == null } ?: tries.first()
    }

    // The pad as one line to keep on the phone: SMALL when they are, the extra buttons, then each button's spot in Arrow order, "0.5 0.15 …", then
    // each copy with its name before its spot.
    fun encode(): String {
        val (copies, all) = Arrow.entries.filter { it in spots }.partition { it.isCopy }
        fun spot(a: Arrow) = spots.getValue(a).let { "${it.x} ${it.y}" }
        return (listOfNotNull(SMALL.takeIf { small }) + extras.map { it.name } + all.map(::spot) + copies.map { "${it.name} ${spot(it)}" }).joinToString(" ")
    }

    companion object {
        // Up above down in the top half, left and right side by side in the bottom half, the shot between, defend at the bottom: clear of each other on a phone of
        // 360 x 640 dp or more.
        val DEFAULT = Pad(
            mapOf(
                Arrow.UP to Spot(0.5f, 0.15f),
                Arrow.DOWN to Spot(0.5f, 0.36f),
                Arrow.LEFT to Spot(0.25f, 0.75f),
                Arrow.RIGHT to Spot(0.75f, 0.75f),
                Arrow.SHOT to Spot(0.5f, 0.55f),
                Arrow.DEFEND to Spot(0.5f, 0.93f),
            ),
        )

        // A pad kept by encode, or the default when there is none or it cannot be read. A line kept by 0.1.7 starts with
        // one of its sizes, which is passed over; an older one has no spot for the extra buttons.
        fun decode(line: String?): Pad = runCatching {
            val parts = checkNotNull(line).split(" ")
            val words = parts.takeWhile { it.toFloatOrNull() == null }
            val numbers = parts.drop(words.size).takeWhile { it.toFloatOrNull() != null }
            val spots = numbers.chunked(2) { (x, y) -> Spot(x.toFloat(), y.toFloat()) }
            val copies = parts.drop(words.size + numbers.size).chunked(3) { (name, x, y) -> Arrow.valueOf(name) to Spot(x.toFloat(), y.toFloat()) }
            check(spots.size in FIRST_SPOTS..DEFAULT.spots.size && (spots + copies.map { it.second }).all { it.x in 0f..1f && it.y in 0f..1f })
            val extras = EXTRAS.filter { it.name in words }.toSet()
            check(words.all { it in OLD_SIZES + SMALL + extras.map(Arrow::name) } && copies.all { it.first.isCopy })
            Pad(DEFAULT.spots + Arrow.entries.zip(spots) + copies, small = SMALL in words, extras = extras)
        }.getOrDefault(DEFAULT)
    }
}
