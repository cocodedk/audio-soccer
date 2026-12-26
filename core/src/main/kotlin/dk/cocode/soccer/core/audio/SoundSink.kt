package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.input.Arrow

// The game's sounds. Every one is synthesized (recipes in Sfx.kt); the app has no audio files.
enum class Sound { RATTLE, TICK, TAP, KICK, BOARD, END_WALL, BRUSH, STEP, CHIME, POST, SAVE, GOAL, KEEPER_STEP, FANFARE, PAST, RIVAL_STEP, CONCEDED, GOT_BALL, LOST_BALL, FREE_BALL, BODY, EDGE, PASSED, CHANGE }

// What a rolling ball sounds like, the player's choice (#87): the rattle, whose grains come faster the faster it rolls, or a
// steady sound without gaps (Roll.kt), of a ball on wood, on tiles or on glass (#90).
enum class BallSound { RATTLE, WOOD, TILE, GLASS }

// A kicked ball that nobody has rolls on glass, so it is not taken for one that somebody runs with; for a player whose ball always
// rolls on glass, on wood (the tester, #142).
internal fun BallSound.kicked() = if (this == BallSound.GLASS) BallSound.WOOD else BallSound.GLASS

// What the soundscape plays into. behind runs the sound through a 2000 Hz lowpass; stretch (0.35 to 1) shortens the chime;
// pan places it from -1 (left ear) to 1 (right ear), heard only with headphones.
interface SoundSink {
    fun play(sound: Sound, gain: Double = 1.0, behind: Boolean = false, stretch: Double = 1.0, pan: Double = 0.0)

    // The player's Sound setting: on, sounds are panned and the mix is louder (Loudness.HEADPHONES); off, both ears hear the
    // same mix as the phone's speaker. Takes effect for the sounds played after it.
    fun headphones(on: Boolean)

    // The crowd bed's level, reached in a straight ramp of a second or so; 0.0 stops it once the ramp has run out.
    fun crowd(level: Double)

    // Fades out everything that sounds, the crowd bed too. For the moment the game stops: a pause, a menu, the background.
    fun silence()

    // The arrow buttons a finger is on now (#80): each has a sound of its own (ArrowSound.kt) until it is no longer in the set.
    fun hold(held: Set<Arrow>)

    // Which sound each of them makes, the player's choice (#166). Takes effect for the buttons held after it.
    fun arrowSounds(sounds: ArrowSounds)

    // A steady ball (any but RATTLE) rolls here now, told every frame: its sound follows until endRoll().
    fun roll(sound: BallSound, gain: Double, behind: Boolean = false, pan: Double = 0.0)

    fun endRoll()

    // Who comes toward the player from the side now, and how loud each is (Coming.kt). Each goes on until a later call leaves it out.
    fun coming(levels: Map<Coming, Double>)
}
