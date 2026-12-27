package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.GOAL
import dk.cocode.soccer.core.sim.Side
import dk.cocode.soccer.core.sim.Way
import dk.cocode.soccer.core.speech.Line
import dk.cocode.soccer.core.speech.Priority
import dk.cocode.soccer.core.text.GameStrings

private const val CALL_WAIT_MS = 2000L // it is said once, so it waits for the voice; later it might no longer be true

// What the game says of a world event, or null. full: in the full match, where nobody shouts voy (#193).
internal fun eventLine(e: Event, s: GameStrings, full: Boolean): Line? = when (e) {
    is Event.Save -> Line(if (e.own) s.ownSaved else s.saved, Priority.HIGH, cut = true, key = "saved", gapMs = 1500)
    is Event.Post -> Line(s.post, key = "post", gapMs = 800)
    is Event.Voy -> if (full) null else Line(s.voy, pitch = 1.4f)
    is Event.NoKick -> Line(s.noKick, Priority.LOW, key = "nokick", gapMs = 2000)
    is Event.RivalTake -> Line(s.rivalBall, key = "rival", gapMs = 1500)
    is Event.Clear -> Line(if (e.own) s.ownClears else s.keeperClears, key = "clear", gapMs = 1500)
    is Event.Here -> Line(s.here(if (e.side == Side.LEFT) s.dirLeft else s.dirRight), pitch = 1.2f)
    is Event.Call -> Line(callText(e.way, s), key = "call", waitMs = CALL_WAIT_MS, pitch = 1.2f)
    is Event.MateTake -> Line(s.mateBall, key = "mate", gapMs = 1500)
    is Event.MateKick -> Line(if (e.pass) s.matePasses else s.mateShoots, Priority.HIGH, cut = true)
    is Event.Hit -> Line(s.hit(e.on), Priority.HIGH, cut = true)
    is Event.RivalKick -> if (e.pass) null else Line(s.rivalShoots, Priority.HIGH, cut = true)
    else -> null
}

private fun callText(way: Way, s: GameStrings) = when (way) {
    Way.LEFT -> s.callLeft
    Way.RIGHT -> s.callRight
    Way.AHEAD -> s.callAhead
    Way.BACK -> s.callBack
}

// The player has the ball. In a match with an opponent it is said at once, over any other line (#185).
internal fun gotLine(duel: Boolean, s: GameStrings) =
    Line(s.gotBall, if (duel) Priority.HIGH else Priority.NORMAL, cut = duel, key = "got", gapMs = 1500)

// The ball hit the end wall beside the goal: a shot that went wide, or, at a lower rate, a dribble.
internal fun wideLine(e: Event.EndWall, s: GameStrings): Line {
    fun name(side: Side) = if (side == Side.LEFT) s.dirLeft else s.dirRight
    if (e.wide != null) return Line(s.wide(name(e.wide)), key = "wide", gapMs = 1000)
    return Line(s.wideGoal(name(if (e.y < GOAL.y) Side.LEFT else Side.RIGHT)), key = "wide", gapMs = 2500)
}
