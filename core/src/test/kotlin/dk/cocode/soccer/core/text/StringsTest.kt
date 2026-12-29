package dk.cocode.soccer.core.text

import dk.cocode.soccer.core.audio.ArrowTone
import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.sim.Body
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Tackles
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// From prototype/test/strings.test.mjs and i18n.test.mjs. What those test of the lookup, of index.html and of the
// level texts has no counterpart here: the interface is the lookup, the app has no page, and Task 4 ports levels.js.
// A ZWNJ (U+200C) is written as the escape, so it can be seen.
class StringsTest {
    private val en = gameStrings(Lang.EN)
    private val fa = gameStrings(Lang.FA)

    // Every member of an interface called with arg for a String, 1.5 for a speech rate and 2 for an Int; a list gives one text per
    // element. Member name and arguments to the text it returns. (Java reflection: the tests run on the JVM.)
    private fun walk(target: Any, type: Class<*>, arg: String): List<Pair<String, String>> =
        type.methods.flatMap { m ->
            val args: List<Any> = m.parameterTypes.map {
                when (it) {
                    String::class.java -> arg
                    java.lang.Float::class.java, java.lang.Float.TYPE -> 1.5f
                    java.lang.Boolean.TYPE -> true
                    Arrow::class.java -> Arrow.UP
                    ArrowTone::class.java -> ArrowTone.HUM
                    BallSound::class.java -> BallSound.WOOD
                    Strength::class.java -> Strength.HARD
                    Tackles::class.java -> Tackles.GENTLE
                    Body::class.java -> Body.MATE
                    List::class.java -> listOf(4, 3, 3)
                    else -> it.enumConstants?.last() ?: 2
                }
            }
            val result = m.invoke(target, *args.toTypedArray())
            val texts = (result as? List<*>)?.map { it as String } ?: listOf(result as String)
            assertTrue(texts.isNotEmpty(), "${m.name} is empty")
            texts.mapIndexed { i, text -> "${m.name}$args[$i]" to text }
        }

    private fun gameTexts(lang: Lang, arg: String = "1.5") = walk(gameStrings(lang), GameStrings::class.java, arg)
    private fun uiTexts(lang: Lang, arg: String = "eSpeak") = walk(uiStrings(lang), UiStrings::class.java, arg)

    @Test
    fun everyStringSetInBothLanguages() {
        for (lang in Lang.entries) {
            val all = gameTexts(lang) + uiTexts(lang)
            assertTrue(all.size > 70, "$lang: only ${all.size} strings")
            for ((name, text) in all) assertTrue(text.isNotBlank(), "$lang $name")
        }
    }

    @Test
    fun persianNumbersUsePersianDigits() {
        assertEquals("۱۲ متر", metresText(12.0, fa))
        assertFalse(metresText(12.0, fa).any { it in '0'..'9' })
        for ((name, text) in gameTexts(Lang.FA) + uiTexts(Lang.FA, "موتور")) assertFalse(text.any { it in '0'..'9' }, "$name: $text")
    }

    @Test
    fun digitsTurnADecimalPointBetweenDigitsIntoThePersianSeparator() {
        assertEquals("پیدایش کردید. ۴٫۵ ثانیه.", fa.gotIt("4.5"))
        assertEquals("پیدایش کردید. ۱۲٫۴ ثانیه.", fa.gotIt("12.4"))
        assertEquals("پیدایش کردید. ۵. ثانیه.", fa.gotIt("5."), "a full stop after a digit stays")
        assertEquals("Got it. 4.5 seconds.", en.gotIt("4.5"), "English has no digits to turn")
    }

    @Test
    fun persianTextIsPersianNoEnglishWordsButProductNamesZwnjWhereNeeded() {
        val allowed = Regex("eSpeak")
        val texts = gameTexts(Lang.FA) + uiTexts(Lang.FA, "موتور")
        for ((name, text) in texts) {
            assertFalse(text.replace(allowed, "").any { it in 'A'..'Z' || it in 'a'..'z' }, "$name: Latin letters in \"$text\"")
            assertFalse(Regex("(^|\\s)ن?می ").containsMatchIn(text), "$name: می needs a ZWNJ after it: \"$text\"")
            assertFalse(Regex("\\s(ها|های|تر|ترین)(\\s|$|[.،:؛!؟])").containsMatchIn(text), "$name: a suffix needs a ZWNJ: \"$text\"")
        }
        for (word in listOf("دروازه‌بان", "می‌شود", "یک‌سوم", "نمی‌تواند")) {
            assertTrue(texts.any { it.second.contains(word) }, word)
        }
    }

    @Test
    fun lookupSlotsNumbersAndTheLevelTables() {
        assertEquals("1 metre", en.metres(1))
        assertEquals("3 metres", en.metres(3))
        assertEquals("۳ متر", fa.metres(3))
        assertEquals("پشت سر", fa.callBehind)
        assertEquals(3, en.thirds.size)
        assertEquals(listOf("Find the ball.", "Score a goal.", "Beat the keeper."), (1..3).map { en.levelTask(it) })
        assertEquals(listOf("not found", "not scored", "not scored"), (1..3).map { en.levelMiss(it) })
        assertEquals("Round 2. Score a goal.", en.roundIntro(2, en.levelTask(2)))
        assertEquals("دور ۲. گل بزنید.", fa.roundIntro(2, fa.levelTask(2)))
    }

    @Test
    fun summaryPartsFitTogetherInBothLanguages() {
        assertEquals("Level 1 done. Times: 12.4, not found.", en.summaryTimes(en.summaryDone(1), "12.4" + en.summarySep + en.levelMiss(1)))
        assertEquals("مرحله ۱ تمام شد. زمان‌ها: ۱۲٫۴، پیدا نشد.", fa.summaryTimes(fa.summaryDone(1), "12.4" + fa.summarySep + fa.levelMiss(1)))
    }

    @Test
    fun theLanguagesNameThemselves() {
        assertEquals("Language: English", uiStrings(Lang.EN).language)
        assertEquals("زبان: فارسی", uiStrings(Lang.FA).language)
    }

    @Test
    fun theLinesTheBriefFixesInEnglish() {
        val ui = uiStrings(Lang.EN)
        assertEquals("Audio Soccer. Hold a finger on the screen to hear the options, or swipe to move through them. Tap to hear the option again, double-tap to choose.", ui.greeting)
        assertEquals(listOf("Find the ball", "Score a goal", "Beat the keeper"), ui.levelNames)
        assertEquals("Learn the sounds", ui.learnSounds)
        assertEquals("How to play", ui.howToPlay)
        assertEquals("Settings", ui.settings)
        assertEquals("Voice: eSpeak NG", ui.voiceEngine("eSpeak NG"))
        assertEquals("This phone has no speech engine, so the game cannot speak. Install one, for example eSpeak. After installing it, open the speech engine's own app once, so it can get its voices ready. Then open the game again.", ui.noEngine)
        assertEquals("This voice cannot speak Persian, so the game speaks English.", ui.englishOnly)
        assertEquals("Resume", ui.resume)
        assertEquals("Give up this round", ui.giveUp)
        assertEquals("Back to menu", ui.backToMenu)
        assertEquals("Hear again", ui.hearAgain)
    }

    // A freshly installed engine has no voice data until its own app has been opened once, so the screen says so (the English
    // is checked in full above).
    @Test
    fun thePersianNoEngineTextTellsThePlayerToOpenTheEnginesOwnAppOnce() {
        assertTrue(uiStrings(Lang.FA).noEngine.contains("یک بار برنامه خود موتور گفتار را باز کنید"))
    }

    @Test
    fun theDragIntroIsTwoShortLinesRunStopKickAndTheFingerTapsAreOnlyInHowToPlay() {
        for (lang in Lang.entries) {
            val ui = uiStrings(lang)
            assertEquals(2, ui.dragIntro.size, "$lang")
            assertEquals(6, ui.howToPlayLines.size, "$lang")
        }
        val intro = uiStrings(Lang.EN).dragIntro.joinToString(" ")
        for (word in listOf("drag", "run", "goal", "stop", "kick")) assertTrue(intro.contains(word), word)
        assertFalse(intro.contains("two fingers") || intro.contains("three fingers"))
        val how = uiStrings(Lang.EN).howToPlayLines
        val words = listOf("drag", "lift it to stop", "Tap to kick", "two fingers", "three fingers", "A kick goes straight")
        for ((line, word) in how.zip(words)) assertTrue(line.contains(word), "$word in $line")
        assertTrue(how[4].contains("pause"))
    }

    @Test
    fun theFirstDragIntroLineIsTheTrialsTwoSentencesAndHowToPlayEndsWithItsKickingTip() {
        assertEquals(
            "Put a finger anywhere on the screen and drag it the way you want to run. " +
                "Up the screen is toward the goal. Keep your finger down to keep running, and lift it to stop.",
            uiStrings(Lang.EN).dragIntro[0],
        )
        assertEquals(
            "A kick goes straight up the pitch. Line up with the goal, within about twenty metres, and kick.",
            uiStrings(Lang.EN).howToPlayLines[5],
        )
        // the trial's Persian, with its ZWNJ (U+200C) in the same places
        assertEquals(uiStrings(Lang.FA).howToPlayLines[0] + " " + uiStrings(Lang.FA).howToPlayLines[1], uiStrings(Lang.FA).dragIntro[0])
        assertEquals("شوت مستقیم به سمت جلوی زمین می\u200Cرود. با دروازه هم\u200Cراستا شوید، تا حدود بیست متر، و شوت بزنید.", uiStrings(Lang.FA).howToPlayLines[5])
    }

    @Test
    fun theSpeechSpeedItemSaysThePhonesOwnNormalOrAPercent() {
        val en = uiStrings(Lang.EN)
        val fa = uiStrings(Lang.FA)
        assertEquals(listOf("Speech speed: as set on the phone", "Speech speed: normal", "Speech speed: 250 percent"), listOf(null, 1f, 2.5f).map(en::speechSpeed))
        assertEquals(listOf("سرعت گفتار: طبق تنظیم گوشی", "سرعت گفتار: عادی", "سرعت گفتار: ۲۵۰ درصد"), listOf(null, 1f, 2.5f).map(fa::speechSpeed))
        assertEquals(listOf("Speech volume: full", "Speech volume: 40 percent"), listOf(1f, 0.4f).map(en::speechVolume))
        assertEquals(listOf("بلندی گفتار: کامل", "بلندی گفتار: ۴۰ درصد"), listOf(1f, 0.4f).map(fa::speechVolume))
        assertEquals(listOf("Sound: for the phone's speaker", "Sound: for headphones, louder, from left and right"), listOf(false, true).map(en::sound))
        assertEquals(listOf("صدا: برای بلندگوی گوشی", "صدا: برای هدفون، بلندتر، از چپ و راست"), listOf(false, true).map(fa::sound))
        assertEquals(listOf("Rolling ball: rattle", "Rolling ball: on wood", "Rolling ball: on tiles", "Rolling ball: on glass"), BallSound.entries.map(en::rollingBall))
        assertEquals(listOf("breeze", "low hum", "waves", "cricket", "note", "pulse").map { "The left button: $it" }, ArrowTone.entries.map { en.buttonSound(Arrow.LEFT, it) })
        assertEquals(listOf("نسیم", "وزوز بم", "موج", "جیرجیرک", "نت", "نت بریده‌بریده").map { "دکمهٔ چپ: $it" }, ArrowTone.entries.map { fa.buttonSound(Arrow.LEFT, it) })
        assertEquals(listOf("صدای توپ غلتان: تق‌تق", "صدای توپ غلتان: روی چوب", "صدای توپ غلتان: روی کاشی", "صدای توپ غلتان: روی شیشه"), BallSound.entries.map(fa::rollingBall))
        assertEquals(listOf("Rolling ball in the full match, when no opponent has it: on tiles", "Rolling ball in the full match, when no opponent has it: on glass", "صدای توپ غلتان در مسابقهٔ کامل، وقتی دست حریف نیست: روی کاشی", "صدای توپ غلتان در مسابقهٔ کامل، وقتی دست حریف نیست: روی شیشه"), listOf(en, fa).flatMap { LooseBall.entries.map(it::looseBall) })
    }

    @Test
    fun theOpponentItemSaysHowStrongHeIs() {
        val (en, fa) = listOf(Lang.EN, Lang.FA).map(::uiStrings)
        assertEquals(listOf("easy", "medium", "hard").map { "Opponents: $it" }, Strength.entries.map(en::opponent))
        assertEquals("سیستم، از دفاع به حمله: ۴ ۳ ۳", fa.system(listOf(4, 3, 3), own = false))
        assertEquals("سیستم: چیدمان خودتان. برای برگشتن به ۴ ۳ ۳ این را انتخاب کنید.", fa.system(listOf(4, 3, 3), own = true))
        assertEquals("Player 3, 14 metres from your goal line, 6 metres from the right", en.playerAt(3, 14, 6, left = false))
        assertEquals("بازیکن ۳، ۱۴ متر از خط دروازهٔ شما، ۶ متر از چپ", fa.playerAt(3, 14, 6, left = true))
        assertEquals(listOf("بازیکنانی که در یک‌سوم دفاعی می‌مانند: هیچ‌کس", "بازیکنانی که در یک‌سوم حمله می‌مانند: ۲"), listOf(fa.stayBack(0), fa.stayForward(2)))
        assertEquals(listOf("none", "3").map { "Players who stay in the attacking third: $it" }, listOf(0, 3).map(en::stayForward))
        assertEquals(listOf("آسان", "متوسط", "سخت").map { "حریف‌ها: $it" }, Strength.entries.map(fa::opponent))
        assertEquals(listOf("gentle", "medium", "very strong").map { "Tackles, yours and your opponents': $it" }, Tackles.entries.map(en::tackles))
        assertEquals(listOf("ملایم", "متوسط", "خیلی محکم").map { "تکل‌های شما و حریف‌ها: $it" }, Tackles.entries.map(fa::tackles))
    }
}
