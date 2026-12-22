# Persian to check before release

Every Persian string the Android app has that the browser trial did not already have, next to its English. They are in
`core/src/main/kotlin/dk/cocode/soccer/core/text/`, and each row names its file. Please read them and say what to change.

Written for a screen reader user: formal "شما", the same words as the trial (صفحه‌خوان، شوت بزنید، دروازه‌بان، مکث),
and ZWNJ where Persian needs it. `eSpeak` stays in Latin letters, as a product name.

## New

| Member | English | Persian |
|---|---|---|
| greeting | Audio Soccer. Hold a finger on the screen to hear the options, or swipe to move through them. Tap to hear the option again, double-tap to choose. | فوتبال صوتی. برای شنیدن گزینه‌ها انگشتتان را روی صفحه نگه دارید، یا انگشت را بکشید تا بین آن‌ها جابه‌جا شوید. برای شنیدن دوباره‌ی گزینه یک بار ضربه بزنید، و برای انتخاب دو بار. |
| howToPlay | How to play | راهنمای بازی |
| howToPlayLines\[4] | Tap with three fingers to pause, and again to go on playing. | با سه انگشت ضربه بزنید تا بازی مکث کند، و دوباره تا بازی ادامه پیدا کند. |
| settings | Settings | تنظیمات |
| language | Language: English | زبان: فارسی |
| voiceEngine(name) | Voice: {name} | صدا: {name} |
| speechSpeed(rate) | Speech speed: as set on the phone; normal; 150 percent | سرعت گفتار: طبق تنظیم گوشی؛ عادی؛ ۱۵۰ درصد |
| speechVolume(volume) | Speech volume: full; 80 percent | بلندی گفتار: کامل؛ ۸۰ درصد |
| sound(headphones) | Sound: for the phone's speaker; Sound: for headphones, louder, from left and right | صدا: برای بلندگوی گوشی؛ صدا: برای هدفون، بلندتر، از چپ و راست |
| headphoneCheck | Headphone check: left ear, then right ear | آزمایش هدفون: اول گوش چپ، بعد گوش راست |
| resume | Resume | ادامه |
| giveUp | Give up this round | رها کردن این دور |
| noEngine | This phone has no speech engine, so the game cannot speak. Install one, for example eSpeak. After installing it, open the speech engine's own app once, so it can get its voices ready. Then open the game again. | این گوشی موتور گفتار ندارد، برای همین بازی نمی‌تواند حرف بزند. یکی نصب کنید، مثلاً eSpeak. بعد از نصب، یک بار برنامه خود موتور گفتار را باز کنید تا صدایش آماده شود. بعد بازی را دوباره باز کنید. |
| englishOnly | This voice cannot speak Persian, so the game speaks English. | این صدا فارسی حرف نمی‌زند، برای همین بازی انگلیسی حرف می‌زند. |
| bestTime(time), in FaGame.kt | Best {time} seconds. (after a level's name on the menu) | بهترین زمان {time} ثانیه. |
| newRecord(time), in FaGame.kt | New record: {time} seconds. (in the level summary) | رکورد جدید: {time} ثانیه. |
| allWon, in FaGame.kt, reworded #61 | Every round won. (in the summary, and after a level's name once it happened) | همهٔ دورها را بردید. |
| arrows(on), in FaUi.kt, new #62 | Arrow buttons: on / Arrow buttons: off | دکمه‌های جهت: روشن / دکمه‌های جهت: خاموش |
| arrange, in FaUi.kt, new #62 | Arrange the arrow buttons | چیدن دکمه‌های جهت |
| arrangeIntro, in FaUi.kt, new #62 | Drag each arrow button to where you want it. With a screen reader, double-tap and hold a button, then drag it. When you are done, use the back gesture. | هر دکمهٔ جهت را به جایی که می‌خواهید بکشید. با صفحه‌خوان، روی دکمه دو بار بزنید و نگه دارید، بعد آن را بکشید. وقتی تمام شد، از حرکت برگشت استفاده کنید. |
| arrowName(a), in FaUi.kt, new #62 | the up / down / left / right button | دکمهٔ بالا / پایین / چپ / راست |
| placed(name), in FaUi.kt, new #62 | The up button is placed. | {name} گذاشته شد. |
| cantPlace(name), in FaUi.kt, new #62 | You can't put it here: it would cover the left button. | اینجا نمی‌شود گذاشت: روی {name} می‌افتد. |
| speedDrill, in FaUi.kt, new #66 | Speed drill: stop the rolling ball | تمرین سرعت: توپ غلتان را متوقف کنید |
| stage(n), in FaUi.kt, new #66 | Stage {n} (an item of the drill's menu) | سطح {n} |
| drillTask, in FaGame.kt, new #66 | Stop the ball before it reaches your goal. | توپ را پیش از رسیدن به دروازهٔ خودتان متوقف کنید. |
| stageIntro(stage, task), in FaGame.kt, new #66 | Stage {stage}. {task} | سطح {stage}. {task} |
| stageStopped(stage, time, metres), in FaGame.kt, reworded #74 | Stage {stage}: stopped in {time} seconds, {metres} from your goal. | سطح {stage}: در {time} ثانیه متوقف شد، در فاصلهٔ {metres} از دروازهٔ شما. |
| sendRound(round), in FaUi.kt, new #79 | Send round {round} to the developer. This opens your email app, so if you use a screen reader, turn it on first. | فرستادن دور {round} برای سازندهٔ بازی. برنامهٔ ایمیل شما باز می‌شود، پس اگر صفحه‌خوان دارید، اول آن را روشن کنید. |
| noMail, in FaUi.kt, new #79 | This phone has no email app, so the round was not sent. | این گوشی برنامهٔ ایمیل ندارد، برای همین دور فرستاده نشد. |
| stageMissed(stage), in FaGame.kt, new #66 | Stage {stage}: not stopped. | سطح {stage}: متوقف نشد. |
| ballPast, in FaGame.kt, new #66 | The ball reached your goal. | توپ به دروازهٔ شما رسید. |

## Reused word for word from the trial

These come from `prototype/js/i18n/fa.js`, `fa-ui.js` and `fa-phone.js`, which the trial already shipped, so only the
place they are used is new: a menu item, the how-to-play list, the hand-over line. A line that is a trimmed or split
version of a trial line (the first sentence of the hand-over, one half of the two-finger and three-finger line) is
still the same words.

| Member | English | Persian |
|---|---|---|
| levelNames\[0] | Find the ball | پیدا کردن توپ |
| levelNames\[1] | Score a goal | گل زدن |
| levelNames\[2] | Beat the keeper | شکست دادن دروازه‌بان |
| learnSounds | Learn the sounds | آشنایی با صداها |
| howToPlayLines\[0] | Put a finger anywhere on the screen and drag it the way you want to run. | انگشتتان را هر جای صفحه بگذارید و به سمتی که می‌خواهید بدوید بکشید. |
| howToPlayLines\[1] | Up the screen is toward the goal. Keep your finger down to keep running, and lift it to stop. | بالای صفحه به سمت دروازه است. تا انگشتتان روی صفحه است می‌دوید، و برای ایستادن آن را بردارید. |
| howToPlayLines\[2] | Tap to kick, with any finger, even while you steer. | برای شوت، با هر انگشتی ضربه بزنید، حتی وقتی دارید هدایت می‌کنید. |
| howToPlayLines\[3] | Tap with two fingers to hear where you are. | با دو انگشت ضربه بزنید تا بشنوید کجا هستید. |
| howToPlayLines\[5] | A kick goes straight up the pitch. Line up with the goal, within about twenty metres, and kick. | شوت مستقیم به سمت جلوی زمین می‌رود. با دروازه هم‌راستا شوید، تا حدود بیست متر، و شوت بزنید. |
| paused | Paused | مکث |
| backToMenu | Back to menu | برگشت به منو |
| hearAgain | Hear again | شنیدن دوباره |
| handOver | Turn your screen reader off now. | حالا صفحه‌خوان را خاموش کنید. |
| dragIntro\[0] | Put a finger anywhere on the screen and drag it the way you want to run. Up the screen is toward the goal. Keep your finger down to keep running, and lift it to stop. | انگشتتان را هر جای صفحه بگذارید و به سمتی که می‌خواهید بدوید بکشید. بالای صفحه به سمت دروازه است. تا انگشتتان روی صفحه است می‌دوید، و برای ایستادن آن را بردارید. |
| dragIntro\[1] | Tap to kick, with any finger, even while you steer. | برای شوت، با هر انگشتی ضربه بزنید، حتی وقتی دارید هدایت می‌کنید. |

## Store texts

The texts F-Droid shows for the app, in `fastlane/metadata/android/fa/`, with the English they come from in
`fastlane/metadata/android/en-US/`. Plain everyday Persian, formal "شما", for people who read it with a screen reader. The
short description may be no longer than 80 characters. `eSpeak NG` stays in Latin letters. Please read them and say what to change.

| File | English | Persian |
|---|---|---|
| title.txt | Audio Soccer | فوتبال صوتی |
| short_description.txt | Play football by ear, for blind and low-vision players. No internet, no ads. | با گوش فوتبال بازی کنید، برای نابینایان و کم‌بینایان. بدون اینترنت و تبلیغ |
| full_description.txt, paragraph 1 | Audio Soccer is a football game you play by ear, made for blind and low-vision players. | فوتبال صوتی یک بازی فوتبال است که با گوش بازی می‌شود و برای بازیکنان نابینا و کم‌بینا ساخته شده است. |
| full_description.txt, paragraph 2, reworded #66 | There are three levels. In the first you find the ball. In the second you take the ball to the goal and score. In the third you beat the keeper. Each level has three rounds. There is also a speed drill of ten stages: in each, a ball rolls toward your goal and you stop it before it gets there. Each stage is faster than the one before, and every stage is open from the start. A fanfare plays for every round you win. Each level remembers your best time and whether you won every round: the level's menu option tells you, and the summary at the end of the level tells you when you set a new record. | بازی سه مرحله دارد. در مرحله اول توپ را پیدا می‌کنید. در مرحله دوم توپ را به دروازه می‌برید و گل می‌زنید. در مرحله سوم دروازه‌بان را شکست می‌دهید. هر مرحله سه دور دارد. یک تمرین سرعت با ده سطح هم هست: در هر سطح توپی به سمت دروازهٔ شما می‌غلتد و باید پیش از رسیدنش آن را متوقف کنید. هر سطح تندتر از سطح قبلی است و همهٔ سطح‌ها از اول باز هستند. برای هر دوری که می‌برید یک آهنگ پیروزی پخش می‌شود. هر مرحله بهترین زمان شما را به خاطر می‌سپارد، و اینکه همهٔ دورهایش را برده‌اید یا نه: گزینه‌ی همان مرحله در منو این را می‌گوید، و خلاصه‌ی پایان مرحله رکورد جدید را اعلام می‌کند. |
| full_description.txt, paragraph 3 | You play on the phone's speaker, with the screen reader turned off. While the screen reader is on, the menus are ordinary buttons it reads, so you can set things up first. If the screen reader is still on when a level is about to start, the game asks you to turn it off and waits. When you are done, you turn it back on yourself. | بازی را روی بلندگوی گوشی و با صفحه‌خوان خاموش بازی می‌کنید. تا وقتی صفحه‌خوان روشن است، منوها دکمه‌های معمولی هستند که صفحه‌خوان آن‌ها را می‌خواند، پس می‌توانید اول تنظیمات را انجام دهید. اگر هنگام شروع یک مرحله صفحه‌خوان هنوز روشن باشد، بازی از شما می‌خواهد آن را خاموش کنید و صبر می‌کند. وقتی بازی تمام شد، خودتان دوباره آن را روشن می‌کنید. |
| full_description.txt, paragraph 4 | While the screen reader is off, the game speaks its own menus. Hold a finger on the screen to hear an option, swipe to move from one option to the next (quickly with one finger, or at any speed with two), tap once to hear the current option again, and double-tap to choose it. | تا وقتی صفحه‌خوان خاموش است، بازی خودش منوهایش را می‌خواند. انگشتتان را روی صفحه نگه دارید تا گزینه را بشنوید، برای رفتن از یک گزینه به گزینه‌ی بعد انگشت را بکشید (با یک انگشت سریع، یا با دو انگشت با هر سرعتی)، برای شنیدن دوباره‌ی گزینه‌ی فعلی یک بار ضربه بزنید، و برای انتخاب دو بار ضربه بزنید. |
| full_description.txt, paragraph 5, reworded #62 | To run, put a finger anywhere on the screen and drag it the way you want to go. Up the screen is toward the goal. Or turn on Arrow buttons in Settings: hold a button to run that way, and arrange the buttons where you want them. Tap to kick. Tap with two fingers to hear where you are, and with three fingers to pause. The phone vibrates when the ball comes into reach and when you line up with the goal. | برای دویدن، انگشتتان را هر جای صفحه بگذارید و به سمتی که می‌خواهید بروید بکشید. بالای صفحه به سمت دروازه است. یا «دکمه‌های جهت» را در تنظیمات روشن کنید: دکمه‌ای را نگه دارید تا به آن سمت بدوید، و دکمه‌ها را هر جا که می‌خواهید بچینید. برای شوت ضربه بزنید. با دو انگشت ضربه بزنید تا بشنوید کجا هستید، و با سه انگشت تا بازی مکث کند. وقتی به توپ می‌رسید و وقتی با دروازه هم‌راستا می‌شوید، گوشی می‌لرزد. |
| full_description.txt, paragraph 6 | If you can see some of the screen, the menus are white text on black with the option in focus in yellow, and the pitch is drawn in bright colours on black: you in cyan, the ball in orange, the keeper in pink and the goal in yellow. | اگر بخشی از صفحه را می‌بینید، متن منوها سفید روی زمینه‌ی سیاه است و گزینه‌ای که روی آن هستید زرد است، و زمین بازی با رنگ‌های روشن روی زمینه‌ی سیاه کشیده شده است: خودتان فیروزه‌ای، توپ نارنجی، دروازه‌بان صورتی و دروازه زرد. |
| full_description.txt, paragraph 7 | The game speaks English and Persian. It uses the speech engines installed on your phone, for example eSpeak NG, and in Settings you choose which one it uses. If your phone has no speech engine, install one first. | بازی انگلیسی و فارسی حرف می‌زند. از موتورهای گفتاری استفاده می‌کند که روی گوشی شما نصب است، مثلاً eSpeak NG، و در تنظیمات می‌توانید یکی را انتخاب کنید. اگر گوشی شما موتور گفتار ندارد، اول یکی نصب کنید. |
| full_description.txt, paragraph 8 | The game has no internet permission, no ads, no tracking and no analytics. It uses two permissions: one to make the phone vibrate, and one added by an Android library that only apps signed with the same key can hold. Your settings and records stay on your phone. They are not backed up, and they are deleted when you uninstall the app or clear its data. | بازی مجوز اینترنت ندارد، و تبلیغ، ردیابی و تحلیل آماری هم ندارد. دو مجوز دارد: یکی برای لرزاندن گوشی، و یکی که یک کتابخانه‌ی اندروید اضافه می‌کند و فقط برنامه‌هایی که با همان کلید امضا شده‌اند می‌توانند آن را داشته باشند. تنظیمات و رکوردهای شما فقط روی گوشی خودتان می‌ماند. از آن‌ها نسخه‌ی پشتیبان گرفته نمی‌شود، و وقتی برنامه را حذف کنید یا داده‌هایش را پاک کنید، پاک می‌شوند. |
| full_description.txt, paragraph 9 | It needs Android 7.0 or newer. | به اندروید ۷ یا جدیدتر نیاز دارد. |
| changelogs/1000.txt | First release (0.1.0). A football game you play by ear, for blind and low-vision players, in English and Persian. It has three levels: find the ball, score a goal and beat the keeper. You play with the screen reader turned off, while the game speaks its own menus with the speech engine you choose. A fanfare plays for every round you win, and each level remembers your best time and whether you won all three rounds. | اولین نسخه (0.1.0). یک بازی فوتبال که با گوش بازی می‌شود، برای بازیکنان نابینا و کم‌بینا، به فارسی و انگلیسی. سه مرحله دارد: پیدا کردن توپ، گل زدن و شکست دادن دروازه‌بان. بازی را با صفحه‌خوان خاموش بازی می‌کنید و بازی خودش منوهایش را با موتور گفتاری که انتخاب می‌کنید می‌خواند. برای هر دوری که می‌برید یک آهنگ پیروزی پخش می‌شود، و هر مرحله بهترین زمان شما را به خاطر می‌سپارد و اینکه هر سه دورش را برده‌اید یا نه. |
| changelogs/1001.txt | Version 0.1.1, with changes asked for by a tester. After you swipe and lift your finger, the player keeps running that way. To stop, touch and hold the screen. A quick tap still kicks, without stopping you. The ball's ticking now gets faster all the way as you come close to it. Settings has two new items, Speech speed and Speech volume, so the game's voice can be faster, slower or quieter than its sounds. When you run into the side of the pitch, you now stop and your footsteps stop too. | نسخه ۰٫۱٫۱، با تغییرهایی که یک آزماینده خواسته بود. وقتی انگشتتان را می‌کشید و برمی‌دارید، بازیکن به همان سمت به دویدن ادامه می‌دهد. برای ایستادن، انگشتتان را روی صفحه نگه دارید. یک ضربهٔ کوتاه همچنان شوت می‌زند و شما را متوقف نمی‌کند. تیک‌تیک توپ حالا تا لحظه‌ای که به آن می‌رسید تندتر می‌شود. تنظیمات دو گزینهٔ تازه دارد، سرعت گفتار و بلندی گفتار، تا گفتار بازی بتواند تندتر، کندتر یا آرام‌تر از صداهای دیگر بازی باشد. وقتی به کنارهٔ زمین می‌خورید، حالا می‌ایستید و صدای قدم‌هایتان هم قطع می‌شود. |
| changelogs/1002.txt | Version 0.1.2, with changes asked for by a tester. When you stop with the ball, the ball now stops with you, so you keep it when you set off in another direction. Lifting your finger stops the player again: keep your finger on the screen to keep running. The pause menu has Settings, so you can change the speech speed and volume without leaving the game. Speech speed now goes up to 400 percent, and speech volume down to 10 percent. | نسخه ۰٫۱٫۲، با تغییرهایی که یک آزماینده خواسته بود. وقتی با توپ می‌ایستید، توپ هم حالا با شما می‌ایستد، و وقتی به سمت دیگری راه می‌افتید توپ را از دست نمی‌دهید. برداشتن انگشت دوباره بازیکن را متوقف می‌کند: برای ادامهٔ دویدن، انگشتتان را روی صفحه نگه دارید. منوی مکث حالا تنظیمات دارد، تا بتوانید سرعت و بلندی گفتار را بدون ترک بازی تغییر دهید. سرعت گفتار حالا تا ۴۰۰ درصد بالا می‌رود و بلندی گفتار تا ۱۰ درصد پایین می‌آید. |
| changelogs/1003.txt | Version 0.1.3, with changes asked for by a tester. Settings, in the main menu and in the pause menu, has a new item, Sound. Set it to headphones, and the sounds on the pitch come from your left or your right, from where they are, and the game's sounds get louder. Your phone's volume buttons are still the main way to turn the whole game up. After a long swipe, a short move of your finger back now turns you the other way. | نسخه ۰٫۱٫۳، با تغییرهایی که یک آزماینده خواسته بود. تنظیمات، در منوی اصلی و در منوی مکث، یک گزینهٔ تازه دارد: صدا. اگر آن را روی هدفون بگذارید، صداهای زمین از چپ یا راست شما می‌آیند، از جایی که هستند، و صداهای بازی بلندتر می‌شوند. دکمه‌های صدای گوشی همچنان راه اصلی بلندتر کردن کل بازی است. پس از یک کشیدن بلند انگشت، حالا یک حرکت کوتاه انگشت به عقب شما را به سمت دیگر برمی‌گرداند. |
| changelogs/1004.txt | Version 0.1.4, with changes asked for by a tester. While Sound is set for headphones, Settings has a Headphone check: the game says left and kicks in your left ear, then does the same on the right, so you can tell if your headphones are on the right way round. At the start of a round or after a pause, a tap or a swipe now stops the spoken guidance, and that tap does not kick. On the pause menu, tapping with three fingers takes you back to the game, the same gesture that paused it. | نسخه ۰٫۱٫۴، با تغییرهایی که یک آزماینده خواسته بود. وقتی صدا روی هدفون است، تنظیمات گزینهٔ آزمایش هدفون را دارد: بازی می‌گوید چپ و در گوش چپ شما ضربه می‌زند، و بعد همین را در سمت راست انجام می‌دهد، تا بفهمید هدفون را درست گذاشته‌اید یا نه. در شروع هر دور یا بعد از مکث، حالا یک ضربهٔ کوتاه یا کشیدن انگشت راهنمای گفتاری را قطع می‌کند، و آن ضربه شوت نمی‌زند. در منوی مکث، ضربه با سه انگشت شما را به بازی برمی‌گرداند، همان حرکتی که بازی را متوقف کرده بود. |
| changelogs/1005.txt | Version 0.1.5, with changes asked for by a tester. The pitch is bigger: 60 by 30 metres, with a goal 4.5 metres wide. A new level, Speed drill: a ball rolls toward your goal, and you catch it before it gets there. The ball starts when you first move. It gets faster each round, and so do you. The drill ends when a ball gets past you. | نسخه ۰٫۱٫۵، با تغییرهایی که یک آزماینده خواسته بود. زمین بزرگ‌تر شده است: ۶۰ در ۳۰ متر، با دروازه‌ای به پهنای ۴٫۵ متر. یک مرحلهٔ تازه، تمرین سرعت: توپی به سمت دروازهٔ شما می‌غلتد و باید پیش از رسیدنش آن را بگیرید. توپ با اولین حرکت شما راه می‌افتد. هر دور تندتر می‌شود، شما هم همین‌طور. تمرین وقتی تمام می‌شود که توپی از شما رد شود. |
| changelogs/1006.txt | Version 0.1.6, with changes asked for by a tester. The speed drill now has ten stages, and every stage is open from the start: choose Speed drill on the main menu, then a stage. Each stage is one ball and about 10% faster than the one before. The ball may come at an angle, and you stop it from a little farther away. A short beep tells you when the ball rolls past you. During a stage, the game speaks only when you move away from the ball: one word toward it. | نسخه ۰٫۱٫۶، با تغییرهایی که یک آزماینده خواسته بود. تمرین سرعت حالا ده سطح دارد و همهٔ سطح‌ها از اول باز هستند: در منوی اصلی «تمرین سرعت» و بعد یک سطح را انتخاب کنید. هر سطح یک توپ است و حدود ۱۰ درصد تندتر از سطح قبلی. توپ ممکن است کج بیاید، و از کمی دورتر می‌توانید آن را متوقف کنید. یک بوق کوتاه می‌گوید کی توپ از کنار شما رد شد. در هر سطح، بازی فقط وقتی حرف می‌زند که از توپ دور شوید: یک کلمه به سمت آن. |
| changelogs/1007.txt | Version 0.1.7, with changes asked for by a tester. You can now run with on-screen arrow buttons. Turn them on in Settings with Arrow buttons. Hold a button to run that way, or two buttons to run at an angle. In Settings you can also choose their size and arrange them: drag each button where you want it. A button cannot cover another one, and the game tells you which button is in the way. With a screen reader, double-tap and hold a button, then drag it. | نسخه ۰٫۱٫۷، با تغییرهایی که یک آزماینده خواسته بود. حالا می‌توانید با دکمه‌های جهت روی صفحه بدوید. آن‌ها را در تنظیمات با «دکمه‌های جهت» روشن کنید. دکمه‌ای را نگه دارید تا به آن سمت بدوید، یا دو دکمه را تا کج بدوید. در تنظیمات می‌توانید اندازهٔ آن‌ها را هم انتخاب کنید و آن‌ها را بچینید: هر دکمه را به جایی که می‌خواهید بکشید. دکمه‌ای نمی‌تواند روی دکمهٔ دیگری بیفتد، و بازی می‌گوید کدام دکمه سر راه است. با صفحه‌خوان، روی دکمه دو بار بزنید و نگه دارید، بعد آن را بکشید. |
| changelogs/1008.txt | Version 0.1.8. Turns are quicker: when you steer with a swipe, the player turns after a short move of your finger. Sliding your finger back now turns the player around at once; lift your finger to stop. The arrow buttons: while a finger is on a button you hear a soft wind, a different one for each button. While the buttons are on, only they move the player; tapping still kicks. The navigation bar is hidden, so you can place buttons down to the bottom edge. The buttons now have one size. | نسخه ۰٫۱٫۸. چرخیدن سریع‌تر شده است: وقتی با کشیدن انگشت هدایت می‌کنید، بازیکن پس از حرکتی کوتاه از انگشت می‌چرخد. حالا اگر انگشت را به عقب بکشید، بازیکن فوراً برمی‌گردد؛ برای ایستادن انگشت را بردارید. دکمه‌های جهت: وقتی انگشتتان روی یک دکمه است، صدای باد ملایمی می‌شنوید، برای هر دکمه صدایی جدا. وقتی دکمه‌ها روشن‌اند، فقط آن‌ها بازیکن را حرکت می‌دهند؛ ضربه زدن همچنان شوت می‌کند. نوار پیمایش پنهان است، تا بتوانید دکمه‌ها را تا لبهٔ پایین صفحه بچینید. دکمه‌ها حالا یک اندازه دارند. |

## Site and trial

The two Persian site pages are new from start to finish: `site/fa/app/index.html` (about the app) and
`site/fa/privacy/index.html` (the privacy policy, the Persian twin of `site/privacy/index.html`). Merging to main publishes them at
once, so please read them before that. The Persian footer under the trial is in `site/foot.html`.

The trial's own new lines, in `prototype/js/i18n/`. The trial writes the ezafe with «ٔ» (برنامهٔ), the app, the store texts
and the site with «‌ی» (برنامه‌ی); say if one of the two should be used everywhere.

| Key | English | Persian |
|---|---|---|
| ui.appLink (fa-ui.js) | The Android app is coming. Read about it. | برنامهٔ اندروید در راه است. دربارهٔ آن بخوانید. |
| ui.skip (fa-ui.js) | Skip to the levels | پرش به مرحله‌ها |
| ui.canvasLabel (fa-ui.js), reworded | Top-down picture of the pitch, for low-vision players and a sighted friend. You attack to the right; your left is the top board. | تصویر زمین از بالا، برای بازیکنان کم‌بینا و یک دوست بینا. شما به سمت راست حمله می‌کنید؛ سمت چپ شما، دیواره بالایی است. |
| ui.back (fa-phone.js) | Back to the Audio Soccer trial | بازگشت به آزمایش فوتبال صوتی |
