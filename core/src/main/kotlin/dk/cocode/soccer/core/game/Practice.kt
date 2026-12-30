package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.Restart
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.text.GameStrings
import kotlin.random.Random

// Practising one kind of kick (the tester, #281): ten turns, the player's and an opponent's in turn, with the sounds of the full match. At an
// opponent's kick the player keeps goal, and the automatic keeper is still behind them. Every turn is a round of the level.
enum class Practice(internal val restart: Restart) {
    FREE_KICKS(Restart.FREE_KICK), CORNERS(Restart.CORNER), PENALTIES(Restart.PENALTY)
}

const val PRACTICE_TURNS = 10
internal const val TURN_SECONDS = 12.0 // of play, after which a turn is over
internal const val READY_LEAST = 0.5 // s from the player's tap to an opponent's kick, at the least
internal const val READY_MOST = 2.0 // and at the most, so that nobody can count on it
private const val EACH_SIDE = 3 // players, the goalkeepers counted
private const val NEAREST = 16.0 // m from the goal line: a free kick, at the nearest
private const val FURTHEST = 28.0
private const val OFF_SIDE = 6.0 // m from the side lines it is, at least
private const val GUARD_X = 1.5 // m in front of their goal line the player stands as the goalkeeper

internal fun isOurTurn(round: Int) = round % 2 == 1

// The world a turn starts in: as after a foul or a ball out in the full match.
internal fun practiceTurn(kind: Practice, ours: Boolean, rand: Random): World {
    val corner = kind == Practice.CORNERS
    val far = if (corner) 0.0 else rand.nextDouble(NEAREST, FURTHEST)
    val y = if (!corner) rand.nextDouble(OFF_SIDE, PITCH_W - OFF_SIDE) else if (rand.nextBoolean()) 0.0 else PITCH_W
    val before = fullSetup(Team.of(EACH_SIDE), !ours, rand).toWorld()
    return restart(before, Event.Out(kind.restart, ours, if (ours) PITCH_L - far else far, y), rand).also { w ->
        if (kind == Practice.PENALTIES) { // everybody else waits at the middle of the pitch
            w.mates.forEach { it.pos = Vec(PITCH_L / 2, it.pos.y) }
            w.rivals.filter { !it.hasBall }.forEach { it.pos = Vec(PITCH_L / 2, it.pos.y) }
        }
        if (!ours) w.player = Vec(GUARD_X, PITCH_W / 2)
        w.guards = !ours
    }
}

// What is said when a turn is over with that event, or null while it goes on.
internal fun turnEnd(e: Event, ours: Boolean, s: GameStrings): String? = when (e) {
    is Event.Goal -> s.goal
    is Event.Conceded -> s.conceded
    is Event.Save -> if (e.own) s.ownSaved else s.saved
    is Event.Take -> s.youSaved.takeIf { !ours }
    is Event.RivalTake -> s.noGoal.takeIf { ours }
    is Event.MateTake -> s.noGoal.takeIf { !ours }
    is Event.Clear, is Event.Out -> s.noGoal // a keeper kicks it away
    else -> null
}
