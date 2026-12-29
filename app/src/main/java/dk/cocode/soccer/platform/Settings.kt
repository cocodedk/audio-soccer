package dk.cocode.soccer.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dk.cocode.soccer.core.audio.ArrowSounds
import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.input.Pad
import androidx.datastore.preferences.preferencesDataStore
import dk.cocode.soccer.core.game.LEVEL_COUNT
import dk.cocode.soccer.core.game.MATCH_LENGTH
import dk.cocode.soccer.core.game.MATCH_LENGTHS
import dk.cocode.soccer.core.game.Records
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Tackles
import dk.cocode.soccer.core.sim.TEAM_SIZE
import dk.cocode.soccer.core.sim.TEAM_SIZES
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.text.Lang
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val LANG = stringPreferencesKey("lang")
private val ENGINE = stringPreferencesKey("engine")
private val SPEECH_RATE = floatPreferencesKey("speechRate")
private val SPEECH_VOLUME = floatPreferencesKey("speechVolume")
private val HEADPHONES = booleanPreferencesKey("headphones")
private val MOST_GOALS = intPreferencesKey("mostGoals")
private val BALL_SOUND = stringPreferencesKey("ballSound")
private val LOOSE_BALL = stringPreferencesKey("looseBall")
private val STRENGTH = stringPreferencesKey("strength")
private val TACKLES = stringPreferencesKey("tackles")
private val TEAM_SIZE_KEPT = intPreferencesKey("teamSize")
private val MATCH_MINUTES = intPreferencesKey("matchMinutes")
private val ARROWS = booleanPreferencesKey("arrows")
private val PAD = stringPreferencesKey("pad")
private val ARROW_SOUNDS = stringPreferencesKey("arrowSounds")
private fun teamKey(size: Int) = stringPreferencesKey("team$size")
private fun bestKey(level: Int) = intPreferencesKey("best$level") // tenths of a second
private fun allWonKey(level: Int) = booleanPreferencesKey("allWon$level")

// A file that cannot be parsed is replaced by an empty one, for writes as much as for reads: without it every setLang and
// setEngine would throw from then on.
internal val settingsCorruptionHandler = ReplaceFileCorruptionHandler<Preferences> { emptyPreferences() }

// One DataStore per file for the whole process: this is what keeps a second Settings from opening the same file.
private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = settingsCorruptionHandler,
)

private fun phoneLang(context: Context): Lang =
    if (context.resources.configuration.locales[0].language == "fa") Lang.FA else Lang.EN

// What the player chose, and their records, kept in a DataStore. systemLang is what a language not chosen yet reads as.
class Settings internal constructor(
    private val store: DataStore<Preferences>,
    private val systemLang: Lang,
) : Prefs {
    constructor(context: Context) : this(context.settingsStore, phoneLang(context))

    // The corruption handler replaces an unparsable file; any other read error reads as nothing chosen, so a damaged
    // setting never stops the app from starting.
    private val prefs: Flow<Preferences> = store.data.catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    override val lang: Flow<Lang> = prefs
        .map { p -> Lang.entries.firstOrNull { it.name == p[LANG] } ?: systemLang }
        .distinctUntilChanged()

    override val enginePkg: Flow<String?> = prefs.map { it[ENGINE] }.distinctUntilChanged()

    override val speechRate: Flow<Float?> = prefs.map { it[SPEECH_RATE] }.distinctUntilChanged()

    override val speechVolume: Flow<Float> = prefs.map { it[SPEECH_VOLUME] ?: SPEECH_VOLUMES.first() }.distinctUntilChanged()

    override val headphones: Flow<Boolean> = prefs.map { it[HEADPHONES] ?: false }.distinctUntilChanged()

    override val ballSound: Flow<BallSound> = chosen(BALL_SOUND, BallSound.RATTLE)

    override val looseBall: Flow<LooseBall> = chosen(LOOSE_BALL, LooseBall.TILES)

    override val strength: Flow<Strength> = chosen(STRENGTH, Strength.MEDIUM)

    override val tackles: Flow<Tackles> = chosen(TACKLES, Tackles.MEDIUM)

    override val teamSize: Flow<Int> = oneOf(TEAM_SIZE_KEPT, TEAM_SIZES, TEAM_SIZE)

    override val matchMinutes: Flow<Int> = oneOf(MATCH_MINUTES, MATCH_LENGTHS, MATCH_LENGTH)

    override val teams: Flow<Map<Int, Team>> = prefs
        .map { p -> TEAM_SIZES.associateWith { Team.decode(p[teamKey(it)], it) } }
        .distinctUntilChanged()

    override val arrows: Flow<Boolean> = prefs.map { it[ARROWS] ?: false }.distinctUntilChanged()

    override val pad: Flow<Pad> = prefs.map { Pad.decode(it[PAD]) }.distinctUntilChanged()

    override val arrowSounds: Flow<ArrowSounds> = prefs.map { ArrowSounds.decode(it[ARROW_SOUNDS]) }.distinctUntilChanged()

    override val records: Flow<Records> = prefs.map { p ->
        val levels = 1..LEVEL_COUNT
        Records(
            best = levels.mapNotNull { n -> p[bestKey(n)]?.let { n to it } }.toMap(),
            allWon = levels.filter { p[allWonKey(it)] == true }.toSet(),
            mostGoals = p[MOST_GOALS] ?: 0,
        )
    }.distinctUntilChanged()

    override suspend fun setLang(lang: Lang) {
        store.edit { it[LANG] = lang.name }
    }

    override suspend fun setEngine(pkg: String) {
        store.edit { it[ENGINE] = pkg }
    }

    override suspend fun setSpeechRate(rate: Float?) {
        store.edit { if (rate == null) it.remove(SPEECH_RATE) else it[SPEECH_RATE] = rate }
    }

    override suspend fun setSpeechVolume(volume: Float) {
        store.edit { it[SPEECH_VOLUME] = volume }
    }

    override suspend fun setHeadphones(on: Boolean) {
        store.edit { it[HEADPHONES] = on }
    }

    override suspend fun setBallSound(sound: BallSound) {
        store.edit { it[BALL_SOUND] = sound.name }
    }

    override suspend fun setLooseBall(sound: LooseBall) {
        store.edit { it[LOOSE_BALL] = sound.name }
    }

    override suspend fun setStrength(strength: Strength) {
        store.edit { it[STRENGTH] = strength.name }
    }

    override suspend fun setTackles(tackles: Tackles) {
        store.edit { it[TACKLES] = tackles.name }
    }

    override suspend fun setTeamSize(size: Int) {
        store.edit { it[TEAM_SIZE_KEPT] = size }
    }

    override suspend fun setMatchMinutes(minutes: Int) {
        store.edit { it[MATCH_MINUTES] = minutes }
    }

    override suspend fun setTeam(team: Team) {
        store.edit { it[teamKey(team.size)] = team.encode() }
    }

    override suspend fun setArrows(on: Boolean) {
        store.edit { it[ARROWS] = on }
    }

    override suspend fun setPad(pad: Pad) {
        store.edit { it[PAD] = pad.encode() }
    }

    override suspend fun setArrowSounds(sounds: ArrowSounds) {
        store.edit { it[ARROW_SOUNDS] = sounds.encode() }
    }

    override suspend fun setRecords(records: Records) {
        store.edit { p ->
            records.best.forEach { (n, t) -> p[bestKey(n)] = t }
            records.allWon.forEach { p[allWonKey(it)] = true }
            p[MOST_GOALS] = records.mostGoals
        }
    }

    // A kept number that is one of these, or the default.
    private fun oneOf(key: Preferences.Key<Int>, all: List<Int>, default: Int): Flow<Int> =
        prefs.map { it[key]?.takeIf(all::contains) ?: default }.distinctUntilChanged()

    // The value of an enum kept by its name, or the default when none or no such one is kept.
    private inline fun <reified E : Enum<E>> chosen(key: Preferences.Key<String>, default: E): Flow<E> = prefs
        .map { p -> enumValues<E>().firstOrNull { it.name == p[key] } ?: default }
        .distinctUntilChanged()
}
