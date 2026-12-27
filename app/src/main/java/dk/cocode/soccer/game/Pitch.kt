package dk.cocode.soccer.game

import dk.cocode.soccer.core.sim.Vec

// Where the pieces on the pitch are, for drawing: the world as the screen needs it.
data class Pitch(val player: Vec, val ball: Vec, val keeper: Vec?, val hasBall: Boolean, val rivals: List<Vec> = emptyList(), val ownKeeper: Vec? = null, val mates: List<Vec> = emptyList())
