package dk.cocode.soccer.core.sim

// What a keeper of the full match knows of the game (the tester, #162): where in his goal he covers most of it, and when to come out.
// In the smaller matches he follows the ball along his line, and comes out whenever it is near.

private const val COVERED = 2.5 // m: a defender this near the ball, or its way to the goal, will reach the one who has it

// He stays in front of the goal, or just beside it.
internal fun inBand(y: Double) = clamp(y, KEEPER_MIN_Y, KEEPER_MAX_Y)

// On his line, where he halves the angle that a shot has between the posts.
internal fun bestPlace(ball: Vec, line: Double): Double {
    val left = dist(ball, Vec(line, POST_LEFT))
    return POST_LEFT + GOAL_WIDTH * left / (left + dist(ball, Vec(line, POST_RIGHT)))
}

// Whether coming out is better than staying: the attacker with the ball is alone with him, or the free ball is his before any attacker's.
// own: he is the player's keeper. attacked: an attacker has the ball.
internal fun shouldComeOut(w: World, own: Boolean, goal: Vec, keeper: Vec, attacked: Boolean): Boolean {
    if (!w.crowded) return true
    val ours = w.mates.map { it.pos } + w.player
    val theirs = w.rivals.map { it.pos }
    if (!attacked) return (if (own) theirs else ours).none { dist(it, w.ball) < dist(keeper, w.ball) }
    val way = toward(w.ball, goal)
    return (if (own) ours else theirs).none { dist(it, nearestOn(it, w.ball, way, dist(w.ball, goal))) < COVERED }
}
