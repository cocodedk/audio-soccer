package dk.cocode.soccer.core.text

import dk.cocode.soccer.core.game.Practice
import dk.cocode.soccer.core.game.Part
import dk.cocode.soccer.core.sim.Body

// فارسی: what the game says, word for word from prototype/js/i18n/fa.js but for the new records lines. Formal "شما" throughout and
// a ZWNJ (U+200C) where Persian needs it. Persian digits: digits() turns any ASCII digit that reaches a result into
// one, and a decimal point into ٫, so every member that takes a parameter goes through it.
internal object FaGame : GameStrings {
    // describe.js: clock positions, thirds, where am I, the goal guide
    override fun metres(n: Int) = digits("$n متر")
    override val clockFeet = "جلوی پایتان"
    override fun clockAt(hour: Int, metres: String) = digits("ساعت $hour، $metres")
    override val thirds = listOf(
        "یک‌سوم دفاعی",
        "یک‌سوم میانی",
        "یک‌سوم حمله",
    )
    override val sideLeft = "کنار دیواره چپ"
    override val sideRight = "کنار دیواره راست"
    override val sideCentre = "وسط"
    override val dirLeft = "چپ"
    override val dirRight = "راست"
    override fun wherePlace(third: String, side: String) = digits("$third، $side.")
    override fun whereBall(pos: String) = digits("توپ $pos.")
    override fun whereGuide(text: String) = digits("$text.")
    override fun whereKeeper(pos: String) = digits("دروازه‌بان $pos.")
    override fun whereRound(round: Int, total: Int, text: String) = digits("دور $round از $total. $text")
    override fun guideHead(m: String) = digits("دروازه، $m")
    override fun guideFar(head: String) = digits("$head، برای شوت زدن دور است")
    override fun guideAhead(head: String) = digits("$head، درست جلو")
    override fun guideSlightly(head: String, side: String) = digits("$head، کمی به $side")
    override fun guideMove(head: String, m: String, side: String) = digits("$head، $m به $side بروید")

    // spoken side calls (speakers mode) and ambient cues
    override val callAhead = "جلو"
    override val callLeft = "چپ"
    override val callRight = "راست"
    override val callBehind = "پشت سر"
    override val callBack = "عقب"
    override val boardCallLeft = "دیواره چپ"
    override val boardCallRight = "دیواره راست"
    override val behind = "توپ پشت سر شماست"

    // game events
    override fun gotIt(time: String) = digits("پیدایش کردید. $time ثانیه.")
    override val gotBall = "توپ را گرفتید"
    override val goodTackle = "تکل خوب!"
    override val goal = "گل!"
    override val saved = "دروازه‌بان گرفت!"
    override val post = "تیرک!"
    override fun wide(side: String) = digits("بیرون، سمت $side")
    override fun wideGoal(side: String) = digits("بیرون از دروازه، سمت $side")
    override val voy = "میام!"
    override val noKick = "برای شوت زدن باید توپ داشته باشید"
    override val timeUp = "وقت تمام شد."
    override val drillTask = "توپ را پیش از رسیدن به دروازهٔ خودتان متوقف کنید."
    override fun stageIntro(stage: Int, task: String) = digits("سطح $stage. $task")
    override fun stageStopped(stage: Int, time: String, metres: String) = digits("سطح $stage: در $time ثانیه متوقف شد، در فاصلهٔ $metres از دروازهٔ شما.")
    override fun stageMissed(stage: Int) = digits("سطح $stage: متوقف نشد.")
    override val ballPast = "توپ به دروازهٔ شما رسید."
    override val gaveUp = "دور را رها کردید."
    override val nextRound = "دور بعد چند لحظه دیگر شروع می‌شود."

    // levels.js: the levels are numbered from 1 (the drill's stages have their own lines)
    override fun levelTask(level: Int) = listOf("توپ را پیدا کنید.", "گل بزنید.", "دروازه‌بان را شکست بدهید.")[level - 1]
    override fun levelMiss(level: Int) = listOf("پیدا نشد", "گل نشد", "گل نشد")[level - 1]
    override fun roundIntro(round: Int, task: String) = digits("دور $round. $task")
    override fun summaryDone(level: Int) = digits("مرحله $level تمام شد.")
    override fun summaryTimes(head: String, list: String) = digits("$head زمان‌ها: $list.")
    override val summarySep = "، "

    // records: new, not from the trial (docs/persian-to-check.md)
    override fun bestTime(time: String) = digits("بهترین زمان $time ثانیه.")
    override fun newRecord(time: String) = digits("رکورد جدید: $time ثانیه.")
    override val allWon = "همهٔ دورها را بردید."

    // the match: new, not from the trial (docs/persian-to-check.md)
    override val matchIntro = "مسابقه. پنج دقیقه وقت دارید. هرچه می‌توانید گل بزنید."
    override fun goals(n: Int) = if (n == 0) "بدون گل" else digits("$n گل")
    override fun soFar(goals: String) = digits("تا اینجا $goals.")
    override fun timeLeft(minutes: Int, seconds: Int, part: Part): String {
        val m = "$minutes دقیقه".takeIf { minutes > 0 }
        val s = "$seconds ثانیه".takeIf { seconds > 0 || minutes == 0 }
        val left = listOfNotNull(m, s).joinToString(" و ")
        return digits(when (part) { Part.WHOLE -> "$left مانده."; Part.FIRST -> "$left از نیمهٔ اول مانده."; Part.SECOND -> "$left از نیمهٔ دوم مانده."; Part.ADDED -> "وقت اضافه: $left مانده." })
    }
    override fun turn(n: Int, of: Int, kind: Practice, ours: Boolean) = digits("ضربهٔ $n از $of. ${when (kind) { Practice.FREE_KICKS -> "ضربهٔ آزاد"; Practice.CORNERS -> "کرنر"; Practice.PENALTIES -> "پنالتی" }} ${if (ours) "شما" else "حریف"}.")
    override fun aimHint(kind: Practice) = "برای نشانه گرفتن، چپ یا راست را نگه دارید. " + when (kind) {
        Practice.FREE_KICKS -> "فشار کوتاه دکمهٔ شوت پاس می‌دهد و فشار طولانی‌تر شوت می‌زند."
        Practice.CORNERS -> "فشار طولانی دکمهٔ شوت به سمت دروازه شوت می‌زند."
        Practice.PENALTIES -> "برای شوت محکم‌تر، دکمهٔ شوت را بیشتر نگه دارید."
    }
    override val guardHint = "شما دروازه‌بان هستید. وقتی آماده بودید، یک بار وسط صفحه ضربه بزنید و بعد به چپ یا راست، به طرف توپ بروید."
    override val noGoal = "گل نشد."
    override val youSaved = "توپ را گرفتید!"
    override fun practiceOver(score: String) = digits("تمرین تمام شد. $score")
    override val startHalf = "برای شروع نیمهٔ دوم، یک بار وسط صفحه ضربه بزنید."
    override fun goesOn(ours: Boolean) = "مسابقه ادامه پیدا می‌کند. توپ با ${if (ours) "شماست" else "حریف است"}."
    override fun halfTime(score: String) = digits("پایان نیمهٔ اول. $score نیمهٔ دوم را حریف شروع می‌کند.")
    override fun matchOver(goals: String) = digits("مسابقه تمام شد: $goals.")
    override fun mostGoals(goals: String) = digits("بهترین نتیجه $goals.")
    override fun newGoalRecord(goals: String) = digits("رکورد جدید: $goals.")

    // the one-against-one match
    override val duelIntro = "یک به یک. پنج دقیقه وقت دارید. بیشتر از حریف گل بزنید."
    override val allBack = "همه برگردید عقب"
    override val toPlaces = "برگردید سر جای خودتان"
    override val haveBall = "توپ دست تیم شماست"
    override val onlyInFull = "این دکمه برای مسابقهٔ کامل است"
    override val rivalShoots = "شوت!"
    override val ownClears = "دروازه‌بان شما توپ را دور کرد"
    override val keeperClears = "دروازه‌بان حریف توپ را دور کرد"
    override val ownSaved = "دروازه‌بان شما گرفت!"
    override val conceded = "گل برای حریف!"
    override fun hit(on: Body) = when (on) { Body.RIVAL -> "به حریف خورد!"; Body.PLAYER -> "به شما خورد!"; Body.MATE -> "به هم‌تیمی شما خورد!"; Body.KEEPER -> "به دروازه‌بان خورد!" }
    override fun score(you: Int, rival: Int) = digits("شما $you، حریف $rival.")
    override fun whereRival(pos: String) = digits("حریف $pos.")
    override fun duelOver(you: Int, rival: Int) = digits("مسابقه تمام شد. " + when {
        you > rival -> "شما $you بر $rival بردید."
        you == rival -> "$you بر $rival مساوی شد."
        else -> "شما $you بر $rival باختید."
    })

    // the two-against-two match
    override val teamIntro = "دو به دو. پنج دقیقه وقت دارید. برای پاس به هم‌تیمی، چپ یا راست را نگه دارید و شوت کنید."
    override fun fullIntro(size: Int, minutes: Int) =
        digits("$size به $size. $minutes دقیقه وقت دارید، در دو نیمه. شما همیشه بازیکنی هستید که از همه به توپ نزدیک‌تر است، و وقتی بازیکن دیگری می‌شوید، صدای کوتاهی می‌شنوید. هم‌تیمی‌ها با یک کلمه می‌گویند کجا هستند. برای پاس، همان جهت را نگه دارید و شوت کنید.")
    override fun here(side: String) = digits("اینجا، $side!")
    override val mateBall = "توپ دست هم‌تیمی شماست"
    override val matePasses = "پاس به شما!"
    override val mateShoots = "هم‌تیمی شما شوت می‌زند!"
    override fun whereMate(pos: String) = digits("هم‌تیمی $pos.")

    private fun whose(ours: Boolean) = if (ours) "برای شما" else "برای حریف"
    override fun throwIn(ours: Boolean, side: String) = digits("اوت ${whose(ours)}، سمت $side.")
    override fun corner(ours: Boolean, side: String) = digits("کرنر ${whose(ours)}، سمت $side.")
    override val ownKeeperOut = "دروازه‌بان شما توپ را پشت دروازه فرستاد."
    override fun goalKick(ours: Boolean) = "ضربهٔ دروازه ${whose(ours)}."
    override fun freeKick(ours: Boolean) = "خطا. ضربهٔ آزاد ${whose(ours)}."
    override fun offside(ours: Boolean) = "آفساید. ضربهٔ آزاد ${whose(ours)}."
    override val tacklesOn = "تکل روشن"
    override val tacklesOff = "تکل خاموش"
    override val crossHint = "شوت کنید تا توپ جلوی دروازه به هم‌تیمی برسد."
    override val dirForward = "جلو"
    override val dirBack = "عقب"
    override fun moveBy(m: String, way: String) = digits("$m به $way")
    override fun moveBoth(a: String, b: String) = digits("$a و $b")
    override fun blockMove(move: String) = digits("برای اینکه در مسیر شوت باشید، $move بروید.")

    // the sound tour
    override val learnEnd = "صداها همین‌ها بود."
    override val learnCalls = "یک صدا می‌گوید هدف کجاست."
    override val learnTarget = "هدف توپ است، یا وقتی توپ با شماست، دروازه."
    override val learnAhead = "توپ تیک‌تیک می‌کند، جلوی شما."
    override val learnBehind = "همان توپ، پشت سر شما. صدایش گرفته‌تر است."
    override val learnChimeNear = "زنگ دروازه، وقتی روبه‌روی دروازه هستید. هرچه نزدیک‌تر شوید، تندتر می‌شود."
    override val learnChimeLeft = "شما سمت چپ دروازه هستید. دروازه سمت راست شماست."
    override val learnChimeRight = "شما سمت راست دروازه هستید. دروازه سمت چپ شماست."
    override val learnBoard = "ضربه به یک دیواره."
    override val learnFeet = "صدای قدم‌های شما."
    override val learnVoy = "دروازه‌بان داد می‌زند: میام!"
    override val learnGot = "توپ را می‌گیرید."
    override val learnLost = "حریف توپ را می‌گیرد."
    override val learnFree = "توپ دست هیچ‌کس نیست."
    override val learnPassed = "از حریف رد می‌شوید، یا حریف از شما رد می‌شود."
    override val learnChange = "در مسابقهٔ کامل: حالا بازیکن دیگری از تیم خود هستید."
    override fun learnRival(side: String) = digits("در مسابقهٔ کامل: حریف در سمت $side شما با توپ می‌دود.")
    override fun learnLoose(side: String) = digits("در مسابقهٔ کامل: توپ در سمت $side شما می‌غلتد و دست حریف نیست.")
    override val learnPressing = "در مسابقهٔ کامل: توپ با شماست و حریفی از روبه‌رو نزدیک می‌شود."
    override val learnPressingBehind = "همان، ولی حریف پشت سر شماست. این صدا بم‌تر است."
    override val learnEdge = "توپ نزدیک خط زمین است."
}

private const val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
private val DECIMAL_POINT = Regex("(\\d)\\.(\\d)")

internal fun digits(s: String): String {
    if (s.none { it in '0'..'9' }) return s // most results: their parts were turned already
    val withSeparator = DECIMAL_POINT.replace(s, "\$1٫\$2")
    return buildString(withSeparator.length) { for (c in withSeparator) append(if (c in '0'..'9') PERSIAN_DIGITS[c - '0'] else c) }
}
