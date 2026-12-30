package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.input.Arrow

// The game's sounds. Every one is synthesized (recipes in Sfx.kt); the app has no audio files.
enum class Sound { RATTLE, TICK, TAP, KICK, BOARD, END_WALL, BRUSH, STEP, CHIME, CHIME_LEFT, CHIME_RIGHT, POST, SAVE, GOAL, KEEPER_STEP, FANFARE, PAST, RIVAL_STEP, CONCEDED, GOT_BALL, LOST_BALL, FREE_BALL, BODY, EDGE, PASSED, CHANGE, WHISTLE }

// What a rolling ball sounds like, the player's choice (#87): the rattle, whose grains come faster the faster it rolls, or a
// steady sound without gaps (Roll.kt), of a ball on wood, on tiles or on glass (#90).
enum class BallSound(internal val floor: Floor?) { RATTLE(null), WOOD(Floor.WOOD), TILE(Floor.TILE), GLASS(Floor.GLASS) }

// What a ball rolls on in a steady sound. BARREL and METAL are no choice of the player's: in the full match an opponent runs with the ball
// on them, to the player's left and to their right (the tester, #193). The last four are for a ball no opponent has there (LooseBall).
enum class Floor { WOOD, TILE, GLASS, BARREL, METAL, TILE_LEFT, TILE_RIGHT, GLASS_LEFT, GLASS_RIGHT }

// What a ball no opponent has rolls on in the full match, to the player's left, in line with them and to their right: tiles (#257) or glass,
// the player's choice (the tester, #268).
enum class LooseBall(val left: Floor, val inLine: Floor, val right: Floor) {
    TILES(Floor.TILE_LEFT, Floor.TILE, Floor.TILE_RIGHT),
    GLASS(Floor.GLASS_LEFT, Floor.GLASS, Floor.GLASS_RIGHT),
}

// The player's two choices for a rolling ball.
data class BallSounds(val rolling: BallSound = BallSound.RATTLE, val loose: LooseBall = LooseBall.TILES)

// A kicked ball that nobody has rolls on glass, so it is not taken for one that somebody runs with; for a player whose ball always
// rolls on glass, on wood (the tester, #142). Not in the full match (LooseBall).
internal fun BallSound.kicked() = if (this == BallSound.GLASS) Floor.WOOD else Floor.GLASS

// An opponent's ball in line with the player, in the full match: the player's choice, but on wood where that is what a ball no opponent has
// rolls on, or is close to it as tiles are to glass (#257, #268).
internal fun BallSounds.rivals() = if (rolling == BallSound.TILE || rolling.floor == loose.inLine) Floor.WOOD else rolling.floor

// What the soundscape plays into. behind runs the sound through a lowpass, deep through a lower one that also takes from its level; stretch (0.35 to 1) shortens the chime;
// pan places it from -1 (left ear) to 1 (right ear), heard only with headphones.
interface SoundSink {
    fun play(sound: Sound, gain: Double = 1.0, behind: Boolean = false, stretch: Double = 1.0, pan: Double = 0.0, deep: Boolean = false)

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

    // A ball rolls here now in a steady sound, told every frame: its sound follows until endRoll().
    fun roll(floor: Floor, gain: Double, behind: Boolean = false, pan: Double = 0.0, deep: Boolean = false)

    fun endRoll()

    // How near an opponent is to being in line with the player who has the ball (Pressing.kt), from 0.0, which ends the sound, to 1.0. One in front and one behind have a sound each.
    fun pressing(level: Double, behind: Boolean = false)
}
