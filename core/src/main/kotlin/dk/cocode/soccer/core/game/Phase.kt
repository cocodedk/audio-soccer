package dk.cocode.soccer.core.game

// What the player can do in a round. (The trial's H, help, has no phone gesture.)
enum class Action { KICK, WHERE, DEFEND, TACKLE, GIVE_UP }

// IDLE: no level, or one that is finished. PLAY: a round. BETWEEN: the pause between rounds, and after a goal in the match.
// PAUSED: from PLAY or BETWEEN.
enum class Phase { IDLE, PLAY, BETWEEN, PAUSED }
