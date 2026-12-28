package dk.cocode.soccer.core.sim

import kotlin.random.Random

// Tackles in the full match (the tester, #225). While the player wants them they throw themselves at an opponent's ball from further away
// than they can take it. That is quicker, but it can miss, or be a foul, and from behind it is more often one.

private const val TACKLE_REACH = 2.2 // m
private const val WON = 0.65 // how many tackles win the ball
private const val FOUL = 0.12 // and how many are fouls; the others miss
private const val WON_BEHIND = 0.45
private const val FOUL_BEHIND = 0.35
private const val MISSED = 1.2 // s in which the player then cannot take the ball
private const val LANDS = 0.5 // m from the ball the player is after a tackle that won it
private const val RIVAL_FOUL = 0.1 // how many of the opponents' tries at the player's ball that fail are fouls

// The player tackles by themselves as soon as they can.
internal fun tackle(w: World, events: MutableList<Event>) {
    if (w.control?.tackling != true || w.rest > 0 || dist(w.player, w.ball) > TACKLE_REACH) return
    val foe = w.rivals.firstOrNull { it.hasBall } ?: return
    events.add(Event.Tackle(w.ball.x, w.ball.y))
    val behind = w.player.x > foe.pos.x // he runs at the player's goal
    val won = if (behind) WON_BEHIND else WON
    val draw = foe.rand.nextDouble()
    when {
        draw < won -> {
            w.player = w.ball.along(toward(w.ball, w.player), LANDS)
            w.ballVel = Vec.ZERO
            w.gets(events, tackled = true)
        }
        draw < won + (if (behind) FOUL_BEHIND else FOUL) -> foul(w, byOurs = true, events)
        else -> w.rest = MISSED
    }
}

// An opponent did not get the ball from the player: sometimes that was a foul.
internal fun mayFoul(w: World, draws: Random, events: MutableList<Event>) {
    if (w.crowded && w.hasBall && draws.nextDouble() < RIVAL_FOUL) foul(w, byOurs = false, events)
}

private fun foul(w: World, byOurs: Boolean, events: MutableList<Event>) {
    w.lastOurs = byOurs
    out(w, Restart.FREE_KICK, w.ball.x, w.ball.y, events)
}
