package dk.cocode.soccer.platform

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

// The names Settings.kt keeps the player's choices and records under.

internal val LANG = stringPreferencesKey("lang")
internal val ENGINE = stringPreferencesKey("engine")
internal val SPEECH_RATE = floatPreferencesKey("speechRate")
internal val SPEECH_VOLUME = floatPreferencesKey("speechVolume")
internal val HEADPHONES = booleanPreferencesKey("headphones")
internal val MOST_GOALS = intPreferencesKey("mostGoals")
internal val BALL_SOUND = stringPreferencesKey("ballSound")
internal val LOOSE_BALL = stringPreferencesKey("looseBall")
internal val STRENGTH = stringPreferencesKey("strength")
internal val TACKLES = stringPreferencesKey("tackles")
internal val TEAM_SIZE_KEPT = intPreferencesKey("teamSize")
internal val MATCH_MINUTES = intPreferencesKey("matchMinutes")
internal val KEPT_MATCH = stringPreferencesKey("keptMatch")
internal val ARROWS = booleanPreferencesKey("arrows")
internal val PAD = stringPreferencesKey("pad")
internal val ARROW_SOUNDS = stringPreferencesKey("arrowSounds")
internal fun teamKey(size: Int) = stringPreferencesKey("team$size")
internal fun bestKey(level: Int) = intPreferencesKey("best$level") // tenths of a second
internal fun allWonKey(level: Int) = booleanPreferencesKey("allWon$level")
