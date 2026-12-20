package dk.cocode.soccer.core.input

// The on-screen arrow buttons (#62), for players who find holding a button easier than steering with a swipe: each runs
// one way, forward toward the goal (screen up), back, or to the player's left or right. glyph is what the button shows.
enum class Arrow(val forward: Int, val right: Int, val glyph: String) { UP(1, 0, "↑"), DOWN(-1, 0, "↓"), LEFT(0, -1, "←"), RIGHT(0, 1, "→") }

// The sizes a player can choose, in dp: long is the length across the way a button points (up and down are wide, left and
// right are tall), deep the other side. The tester expects mainly to make them longer (#62).
enum class ArrowSize(val long: Float, val deep: Float) { NORMAL(96f, 96f), LARGE(128f, 128f), LONG(192f, 96f), LONGER(256f, 112f) }

// A rectangle on the screen, in dp, y growing down.
data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun contains(x: Float, y: Float) = x in left..right && y in top..bottom

    fun overlaps(o: Box) = left < o.right && o.left < right && top < o.bottom && o.top < bottom
}

// The button a point is on, and its box: the first in Arrow order where buttons overlap.
fun Map<Arrow, Box>.hit(x: Float, y: Float): Map.Entry<Arrow, Box>? = entries.firstOrNull { it.value.contains(x, y) }

// Where a button's centre is, as fractions of the screen's width and height, so a layout fits any screen.
data class Spot(val x: Float, val y: Float)

// The four buttons: where each is and how big they all are. Each box is kept whole on the screen.
data class Pad(val spots: Map<Arrow, Spot>, val size: ArrowSize) {
    fun box(a: Arrow, widthDp: Float, heightDp: Float): Box {
        val wide = a == Arrow.UP || a == Arrow.DOWN
        val w = minOf(if (wide) size.long else size.deep, widthDp)
        val h = minOf(if (wide) size.deep else size.long, heightDp)
        val s = spots.getValue(a)
        val left = (s.x * widthDp - w / 2).coerceIn(0f, widthDp - w)
        val top = (s.y * heightDp - h / 2).coerceIn(0f, heightDp - h)
        return Box(left, top, left + w, top + h)
    }

    fun boxes(widthDp: Float, heightDp: Float): Map<Arrow, Box> = Arrow.entries.associateWith { box(it, widthDp, heightDp) }

    // The button whose centre is moved to (x, y) dp.
    fun moved(a: Arrow, x: Float, y: Float, widthDp: Float, heightDp: Float) =
        copy(spots = spots + (a to Spot((x / widthDp).coerceIn(0f, 1f), (y / heightDp).coerceIn(0f, 1f))))

    // Whether any two buttons cover each other: a size grown on a crowded layout (they are then arranged again).
    fun crowded(widthDp: Float, heightDp: Float) = Arrow.entries.any { clash(it, widthDp, heightDp) != null }

    // A button that button a covers, or null when it is clear of them all.
    fun clash(a: Arrow, widthDp: Float, heightDp: Float): Arrow? {
        val b = box(a, widthDp, heightDp)
        return Arrow.entries.firstOrNull { it != a && box(it, widthDp, heightDp).overlaps(b) }
    }

    // The pad as one line to keep on the phone: the size, then each button's spot in Arrow order, "NORMAL 0.15 0.75 …".
    fun encode(): String =
        (listOf(size.name) + Arrow.entries.flatMap { spots.getValue(it).let { s -> listOf("${s.x}", "${s.y}") } }).joinToString(" ")

    companion object {
        // Up above down in the top half, left and right side by side in the bottom half: clear of each other at every size
        // on a phone of 360 x 640 dp or more.
        val DEFAULT = Pad(
            mapOf(
                Arrow.UP to Spot(0.5f, 0.15f),
                Arrow.DOWN to Spot(0.5f, 0.36f),
                Arrow.LEFT to Spot(0.25f, 0.75f),
                Arrow.RIGHT to Spot(0.75f, 0.75f),
            ),
            ArrowSize.NORMAL,
        )

        // A pad kept by encode, or the default when there is none or it cannot be read.
        fun decode(line: String?): Pad = runCatching {
            val parts = checkNotNull(line).split(" ")
            val n = parts.drop(1).map { it.toFloat() }
            check(n.size == 2 * Arrow.entries.size && n.all { it in 0f..1f })
            Pad(Arrow.entries.mapIndexed { i, a -> a to Spot(n[2 * i], n[2 * i + 1]) }.toMap(), ArrowSize.valueOf(parts[0]))
        }.getOrDefault(DEFAULT)
    }
}
