package dk.cocode.soccer.core.sim

// Offside in the full match, for both sides (the tester, #226). As one of them kicks, those of their side who are in the other half and nearer
// to the end line than the ball and the last opponent but one, the keeper counted, are marked. When one of these is the first to touch the
// ball, the other side has a free kick there. Nobody is told before that: players often do not know it themselves.

// How far up the pitch that is for the player's side, or for the opponents.
internal fun up(at: Vec, ours: Boolean) = if (ours) at.x else PITCH_L - at.x

// And how far up the last but one of those is that side plays against, the keeper counted. The front line asks for it all the time, so it
// makes no lists: that is less work for a weak phone (#265).
internal fun World.lastLine(ours: Boolean): Double {
    var last = Double.NEGATIVE_INFINITY
    var lastButOne = last
    fun count(at: Vec) {
        val far = up(at, ours)
        lastButOne = maxOf(lastButOne, minOf(far, last))
        last = maxOf(last, far)
    }
    if (ours) {
        rivals.forEach { count(it.pos) }
    } else {
        mates.forEach { count(it.pos) }
        count(player)
    }
    (if (ours) keeper else ownKeeper)?.let { count(it.pos) }
    return lastButOne
}

// by: the one who kicks, the world for the player. From a throw-in, a corner and a goal kick nobody is offside.
internal fun World.markOffside(by: Any) {
    offside = emptySet()
    val exempt = offsideExempt
    offsideExempt = false
    if (!crowded || exempt) return
    val ours = by !is Rival
    val line = maxOf(lastLine(ours), up(ball, ours), PITCH_L / 2)
    offside = if (ours) mates.filter { up(it.pos, ours) > line }.toSet() else rivals.filter { it !== by && up(it.pos, ours) > line }.toSet()
}

// The player and that teammate change places, and each takes the other's mark. The world stands for the player, as in Hits.kt.
internal fun World.swapOffside(mate: Mate) {
    offside = offside.map { if (it === this) mate else if (it === mate) this else it }.toSet()
}

// One of them gets the ball: true, and a free kick, when they were offside. Otherwise the marks are gone, since somebody else has it now.
internal fun World.isOffside(who: Any, events: MutableList<Event>): Boolean {
    val off = who in offside
    offside = emptySet()
    offsideExempt = false
    if (off) events.add(Event.Out(Restart.FREE_KICK, ours = who is Rival, ball.x, ball.y, offside = true))
    return off
}
