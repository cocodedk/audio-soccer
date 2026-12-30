package dk.cocode.soccer.platform

import dk.cocode.soccer.core.audio.ArrowSounds
import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.Pad
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dk.cocode.soccer.core.game.KeptMatch
import dk.cocode.soccer.core.game.Part
import dk.cocode.soccer.core.game.Records
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Tackles
import dk.cocode.soccer.core.sim.TEAM_SIZES
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.text.Lang
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class SettingsTest {
    @get:Rule
    val tmp = TemporaryFolder()

    // A store on a file of its own: two stores on one file in one process is an error.
    private fun store(garbage: Boolean = false): DataStore<Preferences> {
        val file = File(tmp.newFolder(), "settings.preferences_pb")
        if (garbage) file.writeBytes(byteArrayOf(-1, -1, -1, -1))
        return PreferenceDataStoreFactory.create(corruptionHandler = settingsCorruptionHandler) { file }
    }

    @Test
    fun langDefaultsToTheSystemLanguage() = runTest {
        assertEquals(Lang.EN, Settings(store(), Lang.EN).lang.first())
        assertEquals(Lang.FA, Settings(store(), Lang.FA).lang.first())
    }

    @Test
    fun engineDefaultsToTheSystemDefault() = runTest {
        assertNull(Settings(store(), Lang.EN).enginePkg.first())
    }

    @Test
    fun theChosenLanguageAndEngineAreKept() = runTest {
        val settings = Settings(store(), Lang.EN)
        settings.setLang(Lang.FA)
        settings.setEngine("com.example.tts")
        assertEquals(Lang.FA, settings.lang.first())
        assertEquals("com.example.tts", settings.enginePkg.first())
    }

    @Test
    fun theSpeechRateIsKeptAndNoneMeansThePhonesOwn() = runTest {
        val settings = Settings(store(), Lang.EN)
        assertNull(settings.speechRate.first())
        settings.setSpeechRate(2.5f)
        assertEquals(2.5f, settings.speechRate.first())
        settings.setSpeechRate(null)
        assertNull(settings.speechRate.first())
        assertEquals(1f, settings.speechVolume.first())
        settings.setSpeechVolume(0.6f)
        assertEquals(0.6f, settings.speechVolume.first())
        assertEquals(false, settings.headphones.first())
        settings.setHeadphones(true)
        assertEquals(true, settings.headphones.first())
        assertEquals(BallSound.RATTLE, settings.ballSound.first())
        settings.setBallSound(BallSound.GLASS)
        assertEquals(BallSound.GLASS, settings.ballSound.first())
        assertEquals(LooseBall.TILES, settings.looseBall.first())
        settings.setLooseBall(LooseBall.GLASS)
        assertEquals(LooseBall.GLASS, settings.looseBall.first())
        assertEquals(Strength.MEDIUM, settings.strength.first())
        settings.setStrength(Strength.HARD)
        assertEquals(Strength.HARD, settings.strength.first())
        assertEquals(Tackles.MEDIUM, settings.tackles.first())
        settings.setTackles(Tackles.VERY_STRONG)
        assertEquals(Tackles.VERY_STRONG, settings.tackles.first())
        assertEquals(5, settings.teamSize.first())
        assertEquals(5, settings.matchMinutes.first())
        settings.setMatchMinutes(90)
        assertEquals(90, settings.matchMinutes.first())
        settings.setMatchMinutes(7)
        assertEquals("no such length", 5, settings.matchMinutes.first())
        assertEquals(null, settings.keptMatch.first())
        val match = KeptMatch(5, 10, 2, 1, 65.5, Part.FIRST, 300.0, ours = true)
        settings.setKeptMatch(match)
        assertEquals(match, settings.keptMatch.first())
        settings.setKeptMatch(null)
        assertEquals(null, settings.keptMatch.first())
        settings.setTeamSize(11)
        assertEquals(11, settings.teamSize.first())
        settings.setTeamSize(4)
        assertEquals("no such size", 5, settings.teamSize.first())
        assertEquals(TEAM_SIZES.associateWith(Team::of), settings.teams.first())
        val team = Team(listOf(3, 5, 2), back = 1)
        settings.setTeam(team)
        assertEquals(listOf(team, Team.of(5)), listOf(11, 5).map(settings.teams.first()::get))
        assertEquals(false, settings.arrows.first())
        settings.setArrows(true)
        assertEquals(true, settings.arrows.first())
        assertEquals(Pad.DEFAULT, settings.pad.first())
        val moved = Pad.DEFAULT.moved(Arrow.UP, 10f, 10f, 100f, 100f)
        settings.setPad(moved)
        assertEquals(moved, settings.pad.first())
        assertEquals(ArrowSounds(), settings.arrowSounds.first())
        val swapped = ArrowSounds().swapped(Arrow.LEFT, Arrow.RIGHT)
        settings.setArrowSounds(swapped)
        assertEquals(swapped, settings.arrowSounds.first())
    }

    @Test
    fun theChosenLanguageBeatsTheSystemLanguage() = runTest {
        val settings = Settings(store(), Lang.FA)
        settings.setLang(Lang.EN)
        assertEquals(Lang.EN, settings.lang.first())
    }

    @Test
    fun anUnknownStoredLanguageReadsAsTheDefault() = runTest {
        val store = store()
        store.edit { it[stringPreferencesKey("lang")] = "KLINGON" }
        assertEquals(Lang.FA, Settings(store, Lang.FA).lang.first())
    }

    @Test
    fun anUnparsableFileReadsAsTheDefaults() = runTest {
        val settings = Settings(store(garbage = true), Lang.FA)
        assertEquals(Lang.FA, settings.lang.first())
        assertNull(settings.enginePkg.first())
    }

    @Test
    fun aChoiceCanBeMadeAfterTheFileWasFoundUnparsable() = runTest {
        val settings = Settings(store(garbage = true), Lang.EN)
        settings.setLang(Lang.FA)
        settings.setEngine("com.example.tts")
        assertEquals(Lang.FA, settings.lang.first())
        assertEquals("com.example.tts", settings.enginePkg.first())
    }

    @Test
    fun aFileThatCannotBeReadAtAllReadsAsTheDefaults() = runTest {
        val broken = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("disk") }
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences = throw IOException("disk")
        }
        val settings = Settings(broken, Lang.FA)
        assertEquals(Lang.FA, settings.lang.first())
        assertNull(settings.enginePkg.first())
    }

    @Test
    fun theRecordsAreKeptAndStartEmpty() = runTest {
        val settings = Settings(store(), Lang.EN)
        assertEquals(Records(), settings.records.first())
        settings.setRecords(Records(mapOf(1 to 98, 3 to 210), setOf(1)))
        assertEquals(Records(mapOf(1 to 98, 3 to 210), setOf(1)), settings.records.first())
        settings.setRecords(Records(mapOf(1 to 82, 3 to 210), setOf(1, 3), mostGoals = 4))
        assertEquals(Records(mapOf(1 to 82, 3 to 210), setOf(1, 3), mostGoals = 4), settings.records.first())
        assertEquals("an unparsable file: none", Records(), Settings(store(garbage = true), Lang.EN).records.first())
    }

    @Test
    fun theAppStoreStartsInEnglishOnAnEnglishPhone() = runTest {
        assertEquals(Lang.EN, Settings(RuntimeEnvironment.getApplication()).lang.first())
    }

    @Test
    @Config(qualifiers = "fa")
    fun theAppStoreStartsInPersianOnAPersianPhone() = runTest {
        assertEquals(Lang.FA, Settings(RuntimeEnvironment.getApplication()).lang.first())
    }
}
