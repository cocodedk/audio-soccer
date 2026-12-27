package dk.cocode.soccer.core.text

import dk.cocode.soccer.core.sim.AIM_HIGH
import dk.cocode.soccer.core.sim.AIM_LOW
import dk.cocode.soccer.core.sim.BY_BOARD
import dk.cocode.soccer.core.sim.DRIBBLE_DIST
import dk.cocode.soccer.core.sim.GOAL
import dk.cocode.soccer.core.sim.GoalSide
import dk.cocode.soccer.core.sim.KICK_ANGLE
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.SHOT_RANGE
import dk.cocode.soccer.core.sim.THIRD
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.aimedIn
import dk.cocode.soccer.core.sim.crossingY
import dk.cocode.soccer.core.sim.dist
import dk.cocode.soccer.core.sim.goalSide
import dk.cocode.soccer.core.sim.nearestOnRun
import dk.cocode.soccer.core.sim.roundHalfUp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

// Pure text descriptions: clock positions, thirds, where-am-I, the goal guide. From prototype/js/describe.js. No audio.
// The words come from GameStrings, so every function takes the strings of the language to speak.

// 12 o'clock = toward the goal you attack (+x), 3 = your right (+y), 6 = behind, 9 = your left.
fun clockHour(ahead: Double, right: Double): Int {
    val h = roundHalfUp(atan2(right, ahead) / (PI / 6)).toInt()
    val m = ((h % 12) + 12) % 12
    return if (m == 0) 12 else m
}

fun metresText(d: Double, s: GameStrings): String = s.metres(roundHalfUp(d).toInt())

// A relative offset (metres ahead, metres to the right) as "2 o'clock, 3 metres", or "at your feet" (within
// DRIBBLE_DIST, the distance at which a free ball is taken).
fun clockText(ahead: Double, right: Double, s: GameStrings): String {
    val d = hypot(ahead, right)
    return if (d < DRIBBLE_DIST) s.clockFeet else s.clockAt(clockHour(ahead, right), metresText(d, s))
}

fun clockTo(from: Vec, to: Vec, s: GameStrings): String = clockText(to.x - from.x, to.y - from.y, s)

fun thirdIndex(x: Double): Int = if (x < THIRD) 0 else if (x < 2 * THIRD) 1 else 2

fun thirdName(i: Int, s: GameStrings): String = s.thirds[i]

fun sideText(y: Double, s: GameStrings): String = when {
    y < BY_BOARD -> s.sideLeft
    y > PITCH_W - BY_BOARD -> s.sideRight
    else -> s.sideCentre
}

private const val MATES_NAMED = 1 // the nearest, of the many in the full match (#152)
private const val RIVALS_NAMED = 2

// "Middle third, by the left board. Ball 2 o'clock, 3 metres. Goal, 23 metres, slightly right."
// The goal part is guideText: it names the direction in words, which is what lining up needs.
fun whereText(w: World, s: GameStrings): String {
    val p = w.player
    val from = if (w.hasBall) w.ball else p // a kick leaves from the ball, which can sit 2 m to one side
    val places = listOfNotNull(
        s.wherePlace(thirdName(thirdIndex(p.x), s), sideText(p.y, s)),
        s.whereBall(clockTo(p, w.ball, s)),
        s.whereGuide(guideText(p, s, from)),
        w.keeper?.let { s.whereKeeper(clockTo(p, it.pos, s)) },
    ) + w.mates.map { it.pos }.nearest(p, MATES_NAMED).map { s.whereMate(clockTo(p, it, s)) } +
        w.rivals.map { it.pos }.nearest(p, RIVALS_NAMED).map { s.whereRival(clockTo(p, it, s)) }
    return places.joinToString(" ")
}

// The n nearest to p, or, when there are no more than that, all as they are.
private fun List<Vec>.nearest(p: Vec, n: Int) = if (size <= n) this else sortedBy { dist(p, it) }.take(n)

// What the goal part of W says, judged by the kick itself: "straight ahead" only when a straight kick would score
// (with aim help), "slightly left/right" only when the 15 degree kick toward the goal would, otherwise the side and
// how many metres to move. Beyond SHOT_RANGE: far out, only a strong shot (#214) reaches.
//   "Goal, 9 metres, straight ahead" / "Goal, 23 metres, slightly right" /
//   "Goal, 10 metres, move 6 metres right" / "Goal, 30 metres, far out for a shot"
// p is where the player stands (the distance they hear); from is where a kick would leave (the ball).
fun guideText(p: Vec, s: GameStrings, from: Vec = p): String {
    val head = s.guideHead(metresText(dist(p, GOAL), s))
    if (PITCH_L - from.x > SHOT_RANGE) return s.guideFar(head)
    val way = goalSide(from.y)
    if (way == GoalSide.AHEAD) return s.guideAhead(head)
    val left = way == GoalSide.LEFT
    val side = if (left) s.dirLeft else s.dirRight
    if (aimedIn(crossingY(from.x, from.y, if (left) -KICK_ANGLE else KICK_ANGLE))) return s.guideSlightly(head, side)
    // to the nearest line a straight kick would score from
    val move = if (from.y > AIM_HIGH) from.y - AIM_HIGH else AIM_LOW - from.y
    return s.guideMove(head, metresText(max(1.0, move), s), side)
}

// At a corner of the opponent's (#173): the shortest way to his run at the goal, to take the ball or be in the way of the shot. "To be
// in the way of the shot, move 5 metres back and 3 metres left." Null when the player is there already.
fun blockText(w: World, s: GameStrings): String? {
    val to = nearestOnRun(w.ball, w.player)
    val ahead = to.x - w.player.x
    val right = to.y - w.player.y
    return listOf(ahead to if (ahead > 0) s.dirForward else s.dirBack, right to if (right > 0) s.dirRight else s.dirLeft)
        .mapNotNull { (m, name) -> if (roundHalfUp(abs(m)) > 0) s.moveBy(metresText(abs(m), s), name) else null }
        .reduceOrNull(s::moveBoth)?.let(s::blockMove)
}
