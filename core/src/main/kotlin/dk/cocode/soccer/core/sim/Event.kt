package dk.cocode.soccer.core.sim

// Which side of the pitch: the player's left or right board, or the end wall (END only on a Bump).
enum class Side { LEFT, RIGHT, END }

// Where a teammate who calls for the ball is, in the full match; a kick with that arrow held goes to them (#194).
// Ahead comes first: who is straight ahead, and a little to one side, is ahead.
enum class Way(internal val dir: Vec) { AHEAD(Vec(1.0, 0.0)), LEFT(Vec(0.0, -1.0)), RIGHT(Vec(0.0, 1.0)), BACK(Vec(-1.0, 0.0)) }

// Whom a shot can hit: an opponent, the player, their teammate.
enum class Body { RIVAL, PLAYER, MATE, KEEPER }

// How play goes on when the ball is out, in the matches with an opponent (#138), and after a foul in the full match (#225). A penalty is only practised (#281).
enum class Restart { THROW_IN, CORNER, GOAL_KICK, FREE_KICK, PENALTY }

// What happened in a simulation step, one subtype per event name world.js and ball.js emit.
sealed interface Event {
    data class Bump(val side: Side, val x: Double, val y: Double) : Event
    data class Tap(val x: Double, val y: Double) : Event
    data class Take(val x: Double, val y: Double, val tackled: Boolean = false) : Event
    data object NoKick : Event
    data class Kick(val x: Double, val y: Double, val thrown: Boolean = false) : Event // thrown: by hand, at a throw-in (#230)
    data class Voy(val x: Double, val y: Double) : Event
    data class Board(val side: Side, val x: Double, val y: Double, val speed: Double) : Event
    data class Post(val x: Double, val y: Double, val speed: Double) : Event
    data class Save(val x: Double, val y: Double, val speed: Double, val own: Boolean = false) : Event // own: by the player's keeper
    data class Goal(val x: Double, val y: Double, val speed: Double) : Event
    data class RivalTake(val x: Double, val y: Double) : Event // the opponent has the ball
    data class RivalKick(val x: Double, val y: Double, val pass: Boolean = false, val thrown: Boolean = false) : Event // he shoots, or passes to his teammate
    data class Dive(val x: Double, val y: Double) : Event // a keeper away from his line throws himself at a shot
    data class Here(val side: Side) : Event // the teammate calls for the ball: a kick to that side reaches him
    data class Call(val way: Way) : Event // so does one in the full match
    data class Change(val x: Double, val y: Double) : Event // the player is another one of their side now, who is there (#152)
    data class MateTake(val x: Double, val y: Double) : Event // the teammate has the ball
    data class MateKick(val x: Double, val y: Double, val pass: Boolean) : Event // he passes to the player, or shoots
    data class Clear(val x: Double, val y: Double, val own: Boolean) : Event // a keeper kicks the ball away; own: the player's
    // ours: the player's side has the ball next. ownKeeper: the player's own keeper put it behind his goal (#229). offside: after an offside, not a foul (#226)
    data class Out(val restart: Restart, val ours: Boolean, val x: Double, val y: Double, val ownKeeper: Boolean = false, val offside: Boolean = false) : Event
    data class Hit(val x: Double, val y: Double, val on: Body) : Event // a shot hit a player (#150)
    data class Tackle(val x: Double, val y: Double) : Event // the player throws themselves at an opponent's ball (#225)
    data object Conceded : Event // a goal in the player's own
    data object Whistle : Event // a half of the full match is over (#272)
    data class Past(val x: Double, val y: Double) : Event // the drill's ball rolled past the player (#66)

    // wide: which side of the goal a kicked ball went past (LEFT or RIGHT), null for any other end-wall hit.
    data class EndWall(val x: Double, val y: Double, val speed: Double, val wide: Side?) : Event
}

// An event's name for a log, "Kick" of "Kick(x=…": a data class's toString starts with it, which R8 leaves alone.
val Event.name: String get() = toString().substringBefore('(')
