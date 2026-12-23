package dk.cocode.soccer.core.sim

// How strong the opponent of the one-against-one match is, chosen in Settings (#127). speed: how fast he runs, in m/s, always less
// than PLAYER_SPEED. dribble: the same with the ball. tackles: how often he gets the ball from a player who has it. The tester
// called MEDIUM "normal, not easy and not difficult".
enum class Strength(internal val speed: Double, internal val dribble: Double, internal val tackles: Double) {
    EASY(2.2, 1.5, 0.1),
    MEDIUM(3.0, 2.4, 0.4),
    HARD(3.6, 2.9, 0.6),
}
