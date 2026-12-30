package dk.cocode.soccer.core.text

import dk.cocode.soccer.core.game.Practice
import dk.cocode.soccer.core.audio.ArrowTone
import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Tackles
import dk.cocode.soccer.core.input.Arrow

// فارسی: the same lines as EnUi. Formal "شما", plain everyday Persian, and a ZWNJ (U+200C) where Persian needs it. Lines
// taken word for word from prototype/js/i18n/fa-phone.js and fa.js; the new ones are in docs/persian-to-check.md.
internal object FaUi : UiStrings {
    override val greeting = "فوتبال صوتی. برای شنیدن گزینه‌ها انگشتتان را روی صفحه نگه دارید، یا انگشت را بکشید تا بین آن‌ها جابه‌جا شوید. برای شنیدن دوباره‌ی گزینه یک بار ضربه بزنید، و برای انتخاب دو بار."
    override val levelNames = listOf(
        "پیدا کردن توپ",
        "گل زدن",
        "شکست دادن دروازه‌بان",
    )
    override val match = "مسابقه: پنج دقیقه برای زدن هرچه بیشتر گل"
    override val duel = "یک به یک: پنج دقیقه در برابر یک حریف"
    override val team = "دو به دو: پنج دقیقه با یک هم‌تیمی"
    override fun keptMatch(size: Int, standing: String) = digits("ادامهٔ مسابقهٔ شما: $size به $size. $standing")
    override fun full(size: Int, minutes: Int) = digits("مسابقهٔ کامل: $size به $size، $minutes دقیقه")
    override val practice = "تمرین ضربهٔ آزاد، کرنر و پنالتی"
    override fun practiceName(kind: Practice) = when (kind) { Practice.FREE_KICKS -> "ضربه‌های آزاد"; Practice.CORNERS -> "کرنرها"; Practice.PENALTIES -> "پنالتی‌ها" }
    override val speedDrill = "تمرین سرعت: توپ غلتان را متوقف کنید"
    override fun stage(n: Int) = digits("سطح $n")
    override fun arrows(on: Boolean) = if (on) "دکمه‌های جهت: روشن" else "دکمه‌های جهت: خاموش"
    override fun arrowSize(small: Boolean, fits: Boolean) =
        if (!small) "اندازهٔ دکمه‌های جهت: معمولی" else "اندازهٔ دکمه‌های جهت: کوچک" + if (fits) "" else ". برای اندازهٔ معمولی، اول آن‌ها را از هم دور کنید."
    override fun shotButton(on: Boolean) = if (on) "دکمهٔ شوت: روشن. برای شوت آن را فشار دهید و برای شوت قوی‌تر آن را نگه دارید. ضربه با یک انگشت به قسمت‌های دیگر صفحه به عنوان شوت عمل نخواهد کرد." else "دکمهٔ شوت: خاموش"
    override fun defendButton(on: Boolean) = if (on) "دکمهٔ دفاع: روشن. در مسابقهٔ کامل آن را فشار دهید تا همهٔ تیم برای دفاع برگردد. برای فرستادن بازیکنان به جای خودشان، دوباره فشارش دهید. آن را نگه دارید تا خودکار تکل بزنید، و برای پایان دوباره نگهش دارید. وقتی توپ در اختیار شماست، فشارش دهید تا پاس بلند بدهید." else "دکمهٔ دفاع: خاموش"
    override val arrange = "چیدن دکمه‌ها"
    override val arrangeIntro =
        "هر دکمه را به جایی که می‌خواهید بکشید. برای ساختن یک دکمهٔ دوم، دو بار روی آن بزنید. با صفحه‌خوان، روی دکمه دو بار بزنید و نگه دارید، بعد آن را بکشید. وقتی تمام شد، از حرکت برگشت استفاده کنید."
    override val buttonSounds = "صدای دکمه‌های جهت"
    override val buttonSoundsIntro = "یک دکمه را انتخاب کنید، بعد یک دکمهٔ دیگر را. صدای این دو با هم عوض می‌شود."
    override fun swapWith(button: String) = "$button. حالا دکمه‌ای را انتخاب کنید که صدایش با این عوض شود. اگر نمی‌خواهید چیزی تغییر کند، دوباره همین را انتخاب کنید."
    override fun buttonSound(a: Arrow, sound: ArrowTone) = "${arrowName(a)}: " +
        when (sound) {
            ArrowTone.BREEZE -> "نسیم"
            ArrowTone.HUM -> "وزوز بم"
            ArrowTone.WAVES -> "موج"
            ArrowTone.CHIRR -> "جیرجیرک"
            ArrowTone.NOTE -> "نت"
            ArrowTone.PULSE -> "نت بریده‌بریده"
        }
    override fun arrowName(a: Arrow) = (if (a.isCopy) "دومین " else "") +
        when (a.of) { Arrow.UP -> "دکمهٔ بالا"; Arrow.DOWN -> "دکمهٔ پایین"; Arrow.LEFT -> "دکمهٔ چپ"; Arrow.RIGHT -> "دکمهٔ راست"; Arrow.DEFEND -> "دکمهٔ دفاع"; Arrow.SHOT -> "دکمهٔ شوت"; else -> error("$a") }
    override fun placed(name: String) = "$name گذاشته شد."
    override fun duplicate(a: Arrow) = if (a.isCopy) "برداشتن این دکمه" else "ساختن یک دکمهٔ دوم"
    override fun duplicated(copy: String) = "حالا $copy را دارید. آن را به جایی که می‌خواهید بکشید. برای برداشتنش دو بار روی آن بزنید."
    override fun removed(copy: String) = "$copy برداشته شد."
    override fun cantPlace(name: String) = "اینجا نمی‌شود گذاشت: روی $name می‌افتد."
    override val learnSounds = "آشنایی با صداها"
    override val headphoneCheck = "آزمایش هدفون: اول گوش چپ، بعد گوش راست"
    override val howToPlay = "راهنمای بازی"
    override val howToPlayLines = listOf(
        "انگشتتان را هر جای صفحه بگذارید و به سمتی که می‌خواهید بدوید بکشید.",
        "بالای صفحه به سمت دروازه است. تا انگشتتان روی صفحه است می‌دوید، و برای ایستادن آن را بردارید.",
        "برای شوت، با هر انگشتی ضربه بزنید، حتی وقتی دارید هدایت می‌کنید.",
        "با دو انگشت ضربه بزنید تا بشنوید کجا هستید.",
        "با سه انگشت ضربه بزنید تا بازی مکث کند، و دوباره تا بازی ادامه پیدا کند.",
        "شوت مستقیم به سمت جلوی زمین می‌رود. با دروازه هم‌راستا شوید، تا حدود بیست متر، و شوت بزنید.",
    )
    override val settings = "تنظیمات"
    override val language = "زبان: فارسی"
    override fun voiceEngine(name: String) = "صدا: $name"
    override fun speechSpeed(rate: Float?) = "سرعت گفتار: " + when (rate) {
        null -> "طبق تنظیم گوشی"
        NORMAL_RATE -> "عادی"
        else -> digits("${percentOf(rate)} درصد")
    }
    override fun speechVolume(volume: Float) = "بلندی گفتار: " + if (volume == FULL_VOLUME) "کامل" else digits("${percentOf(volume)} درصد")
    override fun sound(headphones: Boolean) = if (headphones) "صدا: برای هدفون، بلندتر، از چپ و راست" else "صدا: برای بلندگوی گوشی"
    override fun rollingBall(sound: BallSound) = "صدای توپ غلتان: " + when (sound) {
        BallSound.RATTLE -> "تق‌تق"
        BallSound.WOOD -> "روی چوب"
        BallSound.TILE -> "روی کاشی"
        BallSound.GLASS -> "روی شیشه"
    }
    override fun looseBall(sound: LooseBall) = "صدای توپ غلتان در مسابقهٔ کامل، وقتی دست حریف نیست: " + when (sound) {
        LooseBall.TILES -> "روی کاشی"
        LooseBall.GLASS -> "روی شیشه"
    }
    override fun matchLength(minutes: Int) = digits("مدت مسابقهٔ کامل، هر دو نیمه با هم: $minutes دقیقه")
    override fun teamSize(size: Int) = digits("تعداد بازیکنان هر تیم در مسابقهٔ کامل، با دروازه‌بان: $size")
    override val yourTeam = "تیم شما در مسابقهٔ کامل"
    override fun system(lines: List<Int>, own: Boolean) =
        digits(lines.joinToString(" ").let { if (own) "سیستم: چیدمان خودتان. برای برگشتن به $it این را انتخاب کنید." else "سیستم، از دفاع به حمله: $it" })
    override val placeTeam = "چیدن بازیکنان با انگشت"
    override val placeTeamIntro =
        "صفحه همان زمین است و دروازهٔ شما پایین آن است. صفحه را لمس کنید تا نزدیک‌ترین بازیکن به انگشتتان را بشنوید. انگشت را بکشید تا آن بازیکن همراهش بیاید، و هر جا که می‌خواهید بایستد انگشت را بردارید. با صفحه‌خوان، دو بار بزنید و نگه دارید، بعد بکشید. وقتی تمام شد، از حرکت برگشت استفاده کنید."
    override fun playerAt(n: Int, fromGoal: Int, fromSide: Int, left: Boolean) = digits("بازیکن $n، $fromGoal متر از خط دروازهٔ شما، $fromSide متر از ${if (left) "چپ" else "راست"}")
    override fun tooNear(n: Int) = digits("به بازیکن $n خیلی نزدیک است. این بازیکن به جای قبلی‌اش برگشت.")
    override val scatter = "پخش کردن بازیکنان در زمین"
    override val scattered = "حالا در جاهای تازه‌ای ایستاده‌اند"
    override fun stayBack(n: Int) = digits("بازیکنانی که در یک‌سوم دفاعی می‌مانند: ${count(n)}")
    override fun stayForward(n: Int) = digits("بازیکنانی که در یک‌سوم حمله می‌مانند: ${count(n)}")
    private fun count(n: Int) = if (n == 0) "هیچ‌کس" else "$n"
    override fun tackles(how: Tackles) = "تکل‌های شما و حریف‌ها: " + when (how) {
        Tackles.GENTLE -> "ملایم"
        Tackles.MEDIUM -> "متوسط"
        Tackles.VERY_STRONG -> "خیلی محکم"
    }
    override fun opponent(strength: Strength) = "حریف‌ها: " + when (strength) {
        Strength.EASY -> "آسان"
        Strength.MEDIUM -> "متوسط"
        Strength.HARD -> "سخت"
    }
    override val resume = "ادامه"
    override val paused = "مکث"
    override val giveUp = "رها کردن این دور"
    override val backToMenu = "برگشت به منو"
    override val leaveMatch = "برگشت به منو. می‌توانید بعداً این مسابقه را ادامه دهید."
    override val hearAgain = "شنیدن دوباره"
    override fun sendRound(round: Int) = digits("فرستادن دور $round برای سازندهٔ بازی. برنامهٔ ایمیل شما باز می‌شود، پس اگر صفحه‌خوان دارید، اول آن را روشن کنید.")
    override fun copyRound(round: Int) = digits("کپی کردن دور $round، تا خودتان آن را در ایمیل بچسبانید.")
    override val copied = "کپی شد. حالا می‌توانید آن را در ایمیل بچسبانید."
    override val noMail = "این گوشی برنامهٔ ایمیل ندارد، برای همین دور فرستاده نشد."
    override val handOver = "حالا صفحه‌خوان را خاموش کنید."
    override val dragIntro = listOf(
        "انگشتتان را هر جای صفحه بگذارید و به سمتی که می‌خواهید بدوید بکشید. بالای صفحه به سمت دروازه است. تا انگشتتان روی صفحه است می‌دوید، و برای ایستادن آن را بردارید.",
        "برای شوت، با هر انگشتی ضربه بزنید، حتی وقتی دارید هدایت می‌کنید.",
    )
    override val noEngine = "این گوشی موتور گفتار ندارد، برای همین بازی نمی‌تواند حرف بزند. یکی نصب کنید، مثلاً eSpeak. بعد از نصب، یک بار برنامه خود موتور گفتار را باز کنید تا صدایش آماده شود. بعد بازی را دوباره باز کنید."
    override val englishOnly = "این صدا فارسی حرف نمی‌زند، برای همین بازی انگلیسی حرف می‌زند."
}
