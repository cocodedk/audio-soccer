package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.game.KeptMatch
import dk.cocode.soccer.core.game.LevelResult
import dk.cocode.soccer.core.game.Records
import dk.cocode.soccer.core.speech.Priority
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.uiStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuItemsTest {
    private val ui = uiStrings(Lang.EN)
    private val calls = mutableListOf<String>()
    private val choices = object : Choices {
        override fun startLevel(n: Int, from: KeptMatch?) { calls += "level $n${from?.let { " from ${it.time}" }.orEmpty()}" }
        override fun open(screen: Screen) { calls += "open $screen" }
        override fun home() { calls += "home" }
        override fun nextLanguage() { calls += "language" }
        override fun nextEngine() { calls += "engine" }
        override val voice = VoiceChoices(FakePrefs(), CoroutineScope(Dispatchers.Unconfined), { it() }, FakeSink(), {}, {}) { calls += "said" }
        override val pad = PadChoices(FakePrefs(), CoroutineScope(Dispatchers.Unconfined), { it() }, FakeSink(), {}) { calls += "said" }
        override val rival = RivalChoice(FakePrefs(), CoroutineScope(Dispatchers.Unconfined), { it() }) { calls += "said" }
        override fun resume() { calls += "resume" }
        override fun giveUp() { calls += "giveUp" }
        override fun hearAgain() { calls += "hearAgain" }
        override fun send(round: Int) { calls += "send $round" }
        override fun copy(round: Int) { calls += "copy $round" }
    }
    private val result = LevelResult(2, emptyList(), "Level 2 done.", Records())
    private val summary = Screen.Summary(result, emptyList())

    private fun options(s: Screen) = optionsFor(s, ui, { "eSpeak NG" }, { n, name -> "$n $name" }, { "kept ${it.size}" }, choices)

    private fun choose(s: Screen, i: Int): String {
        calls.clear()
        options(s)[i].choose()
        return calls.single()
    }

    @Test
    fun homeHasTheLevelsTheMatchTheDrillThenLearnHelpAndSettings() {
        val o = options(Screen.Home)
        val levels = ui.levelNames.mapIndexed { i, name -> "${i + 1} $name" } // what levelLabel made of each
        assertEquals(levels + listOf("14 ${ui.match}", ui.duel, ui.team, ui.full(5, 5), ui.practice, ui.speedDrill, ui.learnSounds, ui.howToPlay, ui.settings), o.map { it.text })
        assertEquals(listOf("level 1", "level 2", "level 3", "level 14", "level 15", "level 16", "level 17"), (0..6).map { choose(Screen.Home, it) })
        assertEquals(listOf("open Practices", "open Drill", "open Learn", "open Help", "open Settings"), (7..11).map { choose(Screen.Home, it) })
    }

    @Test
    fun theDrillListsEveryStageOpenThenBack() {
        val o = options(Screen.Drill)
        assertEquals((1..10).map { "${it + 3} ${ui.stage(it)}" } + ui.backToMenu, o.map { it.text })
        assertEquals(listOf("level 4", "level 13", "home"), listOf(0, 9, 10).map { choose(Screen.Drill, it) })
    }

    @Test
    fun thePracticeListsTheThreeKicksThenBack() {
        assertEquals(listOf("Free kicks", "Corners", "Penalties", ui.backToMenu), options(Screen.Practices).map { it.text })
        assertEquals(listOf("level 18", "level 19", "level 20", "home"), (0..3).map { choose(Screen.Practices, it) })
        val over = summary.copy(result = result.copy(level = 18)) // and its summary goes back to them
        assertEquals("open Practices", choose(over, 1))
        assertEquals(listOf(Screen.Drill, Screen.Practices, null), listOf(4, 20, 17).map(::listFor))
    }

    @Test
    fun settingsStepsTheLanguageTheEngineAndTheSpeedAndGoesBack() {
        val texts = listOf(ui.language, "Voice: eSpeak NG", "Speech speed: as set on the phone", "Speech volume: full", "Sound: for the phone's speaker", "Rolling ball: rattle", ui.looseBall(LooseBall.TILES), "Arrow buttons: off", "Opponents: medium", ui.teamSize(5), ui.matchLength(5), ui.yourTeam, ui.backToMenu)
        assertEquals(texts, options(Screen.Settings).map { it.text })
        assertEquals(listOf("language", "engine", "said", "said", "said", "said", "said", "open HeadphoneCheck"), (0..7).map { choose(Screen.Settings, it) }) // Sound turned on the check
        assertEquals(true, choices.voice.headphones)
        assertEquals(1f, choices.voice.dial.rate)
        assertEquals(0.8f, choices.voice.dial.volume)
    }

    @Test
    fun pausedHasResumeSettingsGiveUpAndBackAndItsSettingsEndInResume() {
        assertEquals(listOf(ui.resume, ui.settings, ui.giveUp, ui.backToMenu), options(Screen.Paused(1)).map { it.text })
        val chosen = listOf("resume", "open PausedSettings", "giveUp", "home")
        assertEquals(chosen, (0..3).map { choose(Screen.Paused(1), it) })
        val settings = options(Screen.PausedSettings)
        assertEquals(options(Screen.Settings).subList(2, 7).map { it.text } + ui.resume, settings.map { it.text })
        assertEquals(listOf("said", "said", "said", "said", "said", "resume"), (0..5).map { choose(Screen.PausedSettings, it) })
    }

    @Test
    fun summaryHasHearAgainAndBack() {
        assertEquals(listOf(ui.hearAgain, ui.backToMenu), options(summary).map { it.text })
        assertEquals(listOf("hearAgain", "home"), (0..1).map { choose(summary, it) })
        val stage = summary.copy(result = result.copy(level = 4)) // a drill stage goes back to the stages
        assertEquals(listOf(ui.hearAgain, ui.speedDrill), options(stage).map { it.text })
        assertEquals("open Drill", choose(stage, 1))
        val logged = summary.copy(logs = listOf("a", "b", "c")) // every round can be sent, each by itself
        assertEquals(listOf(ui.hearAgain, ui.backToMenu) + (1..3).map(ui::sendRound) + (1..3).map(ui::copyRound), options(logged).map { it.text })
        assertEquals(listOf("send 1", "send 3", "copy 2"), listOf(2, 4, 6).map { choose(logged, it) })
    }

    @Test
    fun thePlainScreensOnlyGoBackAndPlayAndNoEngineHaveNothingToChoose() {
        for (s in listOf(Screen.Help, Screen.Learn, Screen.HandOver(1))) {
            assertEquals(listOf(ui.backToMenu), options(s).map { it.text })
            assertEquals("home", choose(s, 0))
        }
        assertTrue(options(Screen.NoEngine).isEmpty())
        assertTrue(options(Screen.Play(1)).isEmpty())
    }

    @Test
    fun screensShowTheirText() {
        assertEquals(ui.howToPlayLines, bodyFor(Screen.Help, ui))
        assertEquals(listOf(ui.handOver), bodyFor(Screen.HandOver(2), ui))
        assertEquals(listOf(ui.noEngine), bodyFor(Screen.NoEngine, ui))
        assertEquals(listOf("Level 2 done."), bodyFor(summary, ui))
        assertTrue(bodyFor(Screen.Home, ui).isEmpty())
    }

    @Test
    fun enteringAScreenSaysItsLines() {
        assertEquals(listOf(ui.greeting), entryLines(Screen.Home, ui).map { it.text })
        assertEquals(listOf(ui.paused), entryLines(Screen.Paused(3), ui).map { it.text })
        val help = entryLines(Screen.Help, ui)
        assertEquals(ui.howToPlayLines, help.map { it.text })
        assertTrue(help.all { it.many && it.key == "help" && it.waitMs >= 60000 && it.priority == Priority.HIGH })
        assertTrue(entryLines(summary, ui).isEmpty())
        assertTrue(entryLines(Screen.Settings, ui).isEmpty())
    }

    @Test
    fun screensAreLoggedByName() {
        assertEquals("Home", Screen.Home.logName)
        assertEquals("Play(level=2)", Screen.Play(2).logName)
        assertEquals("Paused(level=3)", Screen.Paused(3).logName)
        assertEquals("HandOver(level=1)", Screen.HandOver(1).logName)
        assertEquals("Summary(level=2)", summary.logName)
    }

    // The arrow buttons (#62): turned on, Settings offers the screen to arrange them.
    @Test
    fun turningTheArrowButtonsOnOffersTheArrangeScreen() {
        assertEquals("said", choose(Screen.Settings, 7))
        assertEquals(listOf("Arrow buttons: on", "Arrow button size: normal", "Shot button: off", "Defend button: off", ui.arrange, ui.buttonSounds), options(Screen.Settings).subList(7, 13).map { it.text })
        assertEquals(listOf("open Arrange", "open ButtonSounds"), listOf(11, 12).map { choose(Screen.Settings, it) })
        assertTrue(options(Screen.Arrange).isEmpty())
        assertEquals(listOf(true, true, false), listOf(Screen.Play(1), Screen.Arrange, Screen.Settings).map(choices.pad::hidesBar))
        choose(Screen.Settings, 7) // off
        assertEquals(false, choices.pad.hidesBar(Screen.Play(1)))
    }

    @Test
    fun withHeadphonesSettingsOffersTheHeadphoneCheckButNotWhilePaused() {
        options(Screen.Settings)[4].choose() // Sound: for headphones
        assertEquals(ui.headphoneCheck, options(Screen.Settings)[7].text)
        assertEquals("open HeadphoneCheck", choose(Screen.Settings, 7))
        assertEquals(ui.backToMenu, options(Screen.Settings).last().text)
        assertEquals("home", choose(Screen.Settings, 13))
        assertTrue(options(Screen.PausedSettings).none { it.text == ui.headphoneCheck })
        assertEquals("home", choose(Screen.HeadphoneCheck, 0))
    }

    @Test
    fun onlyPlayAndTheToursMakeSound() {
        assertTrue(Screen.Play(1).makesSound && Screen.Learn.makesSound && Screen.HeadphoneCheck.makesSound)
        assertTrue(listOf(Screen.Home, Screen.Paused(1), Screen.Settings, Screen.Help, Screen.NoEngine).none { it.makesSound })
    }
}
