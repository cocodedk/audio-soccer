package dk.cocode.soccer.core.audio

// The numbers of the small dings and notes of the matches (Sfx.kt plays them).

// Small dings that say who has the ball (#114, #121): the player, one an octave lower for the opponent, and two quick ones
// between them for nobody.
internal const val GOT_HZ = 1319.0
internal const val LOST_HZ = GOT_HZ / 2
internal const val FREE_HZ = 932.0
internal const val FREE_GAP = 0.09
internal const val CHIME_LOW = 0.5 // the goal's chime an octave down: the player is to the left of the goal (#206)
internal const val CHIME_LOW_GAIN = 1.6 // as loud to the ear as the chime itself
internal const val CHIME_HIGH = 2.0 // and an octave up: to the right
internal const val CHIME_HIGH_GAIN = 0.7
internal const val DING_DUR = 0.14
internal const val DING_GAIN = 0.25
internal const val PASSED_HZ = 1047.0 // the player and an opponent passed each other: a ding that rises (#160)
internal const val PASSED_HIGH_HZ = 1568.0
internal const val EDGE_HZ = 620.0 // the ball is near a line: a soft note that sinks, over and over (#159)
internal const val EDGE_LOW_HZ = 470.0
internal const val EDGE_DUR = 0.08
internal const val EDGE_GAIN = 0.16
internal val CHANGE_HZ = doubleArrayOf(392.0, 587.0) // the player is another one of their side now: two short notes going up (#152)
internal const val CHANGE_DUR = 0.07
internal const val CHANGE_GAIN = 0.3
