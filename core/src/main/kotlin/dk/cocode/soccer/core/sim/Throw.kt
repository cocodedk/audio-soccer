package dk.cocode.soccer.core.sim

import kotlin.math.sign

// A throw-in is thrown by hand to somebody of one's own side, near by or far away (the tester, #230).

private const val FURTHEST = 30.0 // m
private const val ITS_WAY = 2.0 // m further up or back than the ball is that way

// The player ran with the ball, or lost it: their corner or throw-in is over.
internal fun World.endSetPiece() {
    cross = null
    throwIn = false
}

// Whom the player throws to: with an arrow held somebody that way, else anybody, the nearest of them or, far, the furthest. Who has
// room goes before who has an opponent close by.
internal fun World.thrownTo(dir: Vec, far: Boolean): Vec {
    val all = mates.map { it.pos }
    val side = all.filter { isThere(it, dir) }.ifEmpty { all }
    val near = side.filter { dist(it, ball) <= FURTHEST }.ifEmpty { listOf(side.minBy { dist(it, ball) }) }
    val free = near.filter { at -> room(at) >= CROWDED }.ifEmpty { near }
    return if (far) free.maxBy { dist(it, ball) } else free.minBy { dist(it, ball) }
}

private fun World.isThere(at: Vec, dir: Vec): Boolean =
    (dir.x == 0.0 || (at.x - ball.x) * sign(dir.x) > ITS_WAY) && (dir.y == 0.0 || (at.y - ball.y) * dir.y > 0)

// Of those an opponent may throw to, the ones within reach of a throw.
internal fun List<Vec>.inThrow(ball: Vec) = filter { dist(it, ball) <= FURTHEST }.ifEmpty { this }
