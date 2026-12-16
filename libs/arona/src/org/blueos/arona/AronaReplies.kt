/*
 * SPDX-FileCopyrightText: 2026 m89wppy (BlueOS)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Part of BlueOS by m89wppy: https://github.com/m89wppy/BlueOS
 * Reusing this code (as it is, changed or renamed)? Keep this notice, copy NOTICE and say
 * "based on BlueOS by m89wppy" with the link in your project's description. See LICENSE.
 */

package org.blueos.arona

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaPlayer
import android.provider.Settings
import android.util.Log
import java.io.File
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.sqrt

/**
 * What Arona (or Plana, 0.7.2) says. Voices are their Japanese lines from the game (bluearchive.wiki
 * Arona/audio, Plana/audio), the emotion sounds are the game's SFX Emoticon Motion; texts are shown in ONE
 * language the user picked. Weather and holiday lines are only used when they match; lines without a game voice
 * play their SFX.
 */
object AronaReplies {
    private const val TAG = "BlueOSArona"
    /** 0.8.1: on /product or added by the user (BlueOSMedia). */
    private val SFX_DIR: String get() = BlueOSMedia.dir("arona/sfx")

    data class Line(
        val voice: String?, val sfx: String?, val emo: String,
        val ru: String, val en: String, val ja: String,
        val zh: String = en, val ko: String = en, val hi: String = en, val es: String = en,
        val weather: Boolean = false,
        val fixedText: String? = null,
        val faceClip: String? = null,
        val speechOgg: File? = null,
        val absent: Boolean = false,
    ) {
        fun text(lang: String) = fixedText ?: when (lang) {
            "en" -> en
            "ja" -> ja
            "zh" -> zh
            "ko" -> ko
            "hi" -> hi
            "es" -> es
            else -> ru
        }
    }

    /**
     * 0.7.2: SIT = she sat down at her desk (the widget, a chip only), SIT_EXIT = tapped while sitting there.
     * 0.9: CHARGE / FULL / LOW_BATTERY = her reactions to the phone.
     * 1.0.1: 7-language subtitles (ru, en, zh, ko, ja, hi, es) + BlueOS_*.ogg voice hooks with graceful SFX fallback.
     */
    enum class Kind { TAP, PAT, WAKE, SLEEP, SLEEP_WAKE, GROW, NOTIFICATION, ANGRY, FALL, SHAKE, SIT, SIT_EXIT,
        CHARGE, FULL, LOW_BATTERY }

    private val WEATHER = Line(null, null, "", "", "", "", "", "", "", "", weather = true)

    private val ARONA: Map<Kind, List<Line>> = mapOf(
        Kind.TAP to listOf(
            Line("Work_Sit_Exit_1", "Surprise", "!",
                "А?", "Eh?", "あっ？",
                "哎？", "어?", "अरे?", "¿Eh?"),
            Line("Work_Sit_Exit_2", "Question", "?",
                "Хм?", "Huh?", "あれ？",
                "嗯？", "응?", "हूँ?", "¿Hmm?"),
            Line("Work_Watch_Exit_1", "Exclaim", "!",
                "Ой!", "Ah!", "あっ！",
                "啊！", "앗!", "आह!", "¡Ay!"),
            Line("Work_In_1", "Respond", "♪",
                "Сэнсэй! Я вас ждала!", "Sensei! I've been waiting for you!", "先生！お待ちしておりました！",
                "老师！我一直在等你呢！", "선생님! 기다리고 있었어요!", "सेंसेई! मैं आपका इंतज़ार कर रही थी!", "¡Sensei! ¡Te estaba esperando!"),
            Line("Work_Talk_7_1", "Twinkle", "✦",
                "Вперёд, Сэнсэй! У вас всё получится!", "You got this, Sensei!", "さあ、頑張りましょう！先生！",
                "加油，老师！你一定可以的！", "화이팅이에요, 선생님! 잘하실 수 있어요!", "शाबाश सेंसेई! आप कर सकते हैं!", "¡Tú puedes, Sensei! ¡Ánimo!"),
            Line("Work_Talk_5", "Sweat", "💧",
                "Берегите здоровье, Сэнсэй, я волнуюсь!", "Take care of your health too!", "先生の健康が心配です！",
                "老师也要注意身体健康哦，我会担心的！", "선생님, 건강도 꼭 챙기세요! 걱정돼요!", "अपनी सेहत का भी ध्यान रखिए सेंसेई, मुझे चिंता होती है!", "¡Cuida tu salud también, Sensei, me preocupo por ti!"),
            Line("Work_In_2", "Respond", "♪",
                "Ну что, пора за работу!", "Let's get to work!", "さあ、お仕事を始める時間です！",
                "好啦，该开始工作了！", "자, 이제 일을 시작할 시간이에요!", "चलिए, काम शुरू करने का समय हो गया!", "¡Bueno, hora de trabajar!"),
            Line("Work_In_4", "Twinkle", "✦",
                "Я помогу вам с любой работой, Сэнсэй!", "I can give you a hand with whatever you want!", "私が先生のお仕事を手伝います！",
                "不管什么工作，我都会帮老师分担的！", "어떤 일이든 제가 도와드릴게요, 선생님!", "मैं आपके हर काम में मदद करूँगी, सेंसेई!", "¡Te ayudaré con cualquier trabajo, Sensei!"),
            Line("Work_Talk_4", "Exclaim", "!",
                "Дел очень много! Но у вас всё получится!", "There's lots of work to do, but I know you can do it!", "解決するべきことがいっぱいですね！頑張りましょう！",
                "要处理的事情好多呀！不过老师一定没问题的！", "처리할 일이 정말 많네요! 그래도 선생님이라면 해내실 거예요!", "बहुत सारा काम है! पर मुझे यकीन है आप कर लेंगे!", "¡Hay mucho trabajo, pero sé que podrás con todo!"),
            Line("Work_Talk_6", "Sweat", "💧",
                "Ух… Сколько же тут работы.", "Oh… That's a lot of work.", "うわぁ…。ものすごい量の仕事ですね。",
                "哇……这工作量可真不少啊。", "우와… 일이 정말 어마어마하네요.", "उफ़… यहाँ तो बहुत सारा काम है।", "Uf… cuánto trabajo hay aquí."),
            Line("Work_Talk_3", "Think", "…",
                "Столько дел ждёт вас… Взрослым непросто, да?", "Here's everything on your docket. Adults have it rough, huh?", "解決していただかねばならないお仕事がたくさんです。大人って大変ですね。",
                "好多工作等着您处理呢……大人真不容易呀。", "해야 할 일이 산더미네요… 어른은 정말 힘들죠?", "इतने सारे काम बाकी हैं… बड़ों की ज़िंदगी मुश्किल होती है ना?", "Tantas tareas pendientes… ser adulto es difícil, ¿verdad?"),
            Line("Academy_Talk_1", "Question", "?",
                "Какой урок начнём сегодня?", "What class will you be teaching today?", "今日は何の授業を始めますか？",
                "今天要开始哪一门课程呢？", "오늘은 어떤 수업을 시작하실 건가요?", "आज कौन सी क्लास शुरू करेंगे?", "¿Qué clase empezamos hoy?"),
            Line("Academy_Talk_5", "Sweat", "💧",
                "Работа Сэнсэя, оказывается, такая тяжёлая…", "Is teaching supposed to be this hard…?", "先生のお仕事はこんなにハードなものなんですね…。",
                "原来老师的工作这么辛苦啊……", "선생님 일은 원래 이렇게 힘든 건가요…?", "सेंसेई का काम इतना कठिन होता है क्या…?", "El trabajo de Sensei es tan duro…"),
            Line("Work_Watch_Talk_1", "Think", "…",
                "Интересно, что там, далеко за небом…", "I wonder what's out there…", "遥か空の向こうには、何があるんだろう…。",
                "不知道遥远的天空彼端有什么呢……", "저 먼 하늘 너머에는 무엇이 있을까요…", "पता नहीं उस दूर आसमान के पार क्या होगा…", "Me pregunto qué habrá más allá del cielo…"),
            Line("Work_Watch_Talk_3", "Think", "…",
                "…Хм-м.", "…Hmm.", "…うーん。",
                "……唔嗯。", "…음.", "…हम्म।", "…Hmm."),
            Line("Work_Watch_Exit_2", "Question", "?",
                "А?", "Huh?", "あれ。",
                "哎？", "어라?", "अरे?", "¿Eh?"),
            Line("EventArchive_Idle_1", "Think", "…",
                "Если вспомнить, столько всего было…", "Thinking about it, an awful lot has happened…", "思い返すと色んな事がありましたね……",
                "仔细想想，发生过好多事情呢……", "돌이켜보면 정말 많은 일이 있었네요…", "सोचें तो बहुत कुछ हुआ है ना…", "Pensándolo bien, han pasado tantas cosas…"),
            Line("EventArchive_Idle_2", "Question", "?",
                "Сэнсэй, а какое воспоминание вам дороже всего?", "What's the most memorable moment for you, Sensei?", "先生はどの思い出が一番印象深いですか？",
                "老师，对你来说最珍贵的回忆是哪一段呢？", "선생님은 어떤 추억이 가장 기억에 남으세요?", "सेंसेई, आपकी सबसे प्यारी याद कौन सी है?", "Sensei, ¿cuál es tu recuerdo más preciado?"),
            Line("EventArchive_Idle_3", "Heart", "♥",
                "Хи-хи. Как вспомнишь — было весело, правда?", "Heehee. It's really nice to reminisce with you!", "ふふ。こうして振り返ってみると、楽しかったですね。",
                "嘻嘻，这样回想起来，真的很开心呢！", "후후, 이렇게 돌아보니 정말 즐거웠어요!", "हीही, याद करके कितना अच्छा लगता है ना!", "Jeje. Qué bonito es recordar esto contigo, ¿verdad?"),
            WEATHER),
        Kind.PAT to listOf(
            Line("Work_Sit_In_1", "Music", "♪",
                "Рун-рун~", "Mm-hmm…", "ルンルン～",
                "啦啦啦～", "룰루~", "लुन-लुन~", "Tarara~"),
            Line("Work_Sit_Talk_1", "Music", "♪",
                "Ла-ла-ла~", "Lalala!", "ランララン、ララ～ン",
                "啦啦啦～♪", "랄라라~", "ला-ला-ला~", "¡Lalala~"),
            Line("Work_Sit_Talk_2", "Heart", "♥",
                "Хм-хм-хм~", "Hmm hmm hmm…", "ふんふんふん～",
                "哼哼哼～", "흥흥흥~", "हम्म-हम्म-हम्म~", "Hmm hmm hmm~"),
            Line("Work_Sleep_Talk_2", "Shy", "♥",
                "…хи-хи-хи", "…Heeheehee.", "…うひひひひ。",
                "……嘻嘻嘻。", "…히히히.", "…हीहीही।", "…Jejeje."),
            Line("Work_Sit_Talk_3", "Music", "♪",
                "Интересно, что же сегодня нас ждёт~♪", "Oh, I wonder what today will bring! ♬", "今日はまたっ、どんなことがっ待ってるのかな～♪",
                "不知道今天又会有什么事等着我们呢～♪", "오늘은 또 어떤 일이 기다리고 있을까요~♪", "आज जाने क्या-क्या होने वाला है~♪", "¡Me pregunto qué nos traerá el día de hoy~♪")),
        Kind.WAKE to listOf(
            Line("Attendance_Enter_1", "Respond", "♪",
                "С возвращением, Сэнсэй. Я вас ждала!", "Welcome, Sensei. I've been waiting for you.", "先生、おかえりなさい。お待ちしておりました！",
                "欢迎回来，老师。我一直在等你哦！", "어서 오세요, 선생님. 기다리고 있었어요!", "वापस आने पर स्वागत है, सेंसेई। मैं आपका इंतज़ार कर रही थी!", "Bienvenido, Sensei. ¡Te estaba esperando!"),
            Line("Attendance_Enter_3", "Exclaim", "!",
                "Сэнсэй! С возвращением!", "Sensei, you're back!", "先生！おかえりなさい！",
                "老师！欢迎回来！", "선생님! 어서 오세요!", "सेंसेई! स्वागत है!", "¡Sensei, has vuelto!"),
            Line("Attendance_Enter_4", "Twinkle", "✦",
                "Спасибо за ваш труд сегодня, Сэнсэй!", "Welcome back, Sensei!", "先生、今日もお疲れさまです♪",
                "老师，今天也辛苦啦♪", "선생님, 오늘도 수고하셨어요♪", "आज की मेहनत के लिए धन्यवाद, सेंसेई♪", "¡Gracias por tu esfuerzo hoy, Sensei!"),
            Line("Attendance_Enter_2", "Respond", "♪",
                "Сэнсэй, и сегодня рассчитываю на вас!", "Sensei! I'm ready when you are.", "先生、今日もよろしくお願いしますね！",
                "老师，今天也请多多关照哦！", "선생님, 오늘도 잘 부탁드려요!", "सेंसेई, आज भी आप पर भरोसा है!", "¡Sensei, hoy también cuento contigo!"),
            WEATHER, WEATHER),
        Kind.SLEEP to listOf(
            Line("Work_Sleep_In_1", "Zzz", "z",
                "Мням… клубничное молоко… хи-хи", "Zzz. Strawberry milk… Heeheehee.", "むにゃ、イチゴミルクは…うひひ。",
                "唔姆……草莓牛奶……嘻嘻。", "음냐… 딸기우유… 히히.", "मम्… स्ट्रॉबेरी मिल्क… हीही।", "Zzz… leche de fresa… jeje."),
            Line("Work_Sleep_Talk_4", "Zzz", "z",
                "Я вовсе не дремлю… мням", "Me? Doze off? Never… Zzz.", "居眠りしているわけではないですよぉ…むにゃ。",
                "我才没有打瞌睡呢……唔姆。", "조는 게 아니에요… 음냐.", "मैं बिल्कुल नहीं सो रही… मम्।", "Yo no estoy durmiendo… zzz."),
            Line("Work_Sleep_Talk_3", "Zzz", "z",
                "Мням…", "Zzz.", "むにゃ。",
                "唔姆……", "음냐…", "मम्…", "Zzz…"),
            Line("Work_Sleep_In_2", "Zzz", "z",
                "Столько я не съем…", "Eat all that? No, I couldn't…", "そんなに食べられません……。",
                "这么多我吃不下啦……", "그렇게 많이는 못 먹어요……", "इतना सारा मैं नहीं खा पाऊँगी…", "No puedo comer tanto…"),
            Line("Work_Sleep_Talk_1", "Zzz", "z",
                "Ох, Сэнсэй…", "Sensei, you're so…", "先生ったら…。",
                "真是的，老师……", "선생님도 참…", "अरे, सेंसेई…", "Ay, Sensei…"),
            Line("Work_Sleep_Talk_5", "Zzz", "z",
                "Хи-хи… ням…", "Heehee. Yummy…", "うひっ、にゃあ…。",
                "嘻嘻……好吃……", "히히… 냠…", "हीही… स्वादिष्ट…", "Jeje… qué rico…")),
        Kind.SLEEP_WAKE to listOf(
            Line("Work_Sleep_Exit_1", "Surprise", "!",
                "А? Что?!", "Wh-What? Huh?!", "んっ、うひゃっ？",
                "咦？什、什么？！", "어? 뭐예요?!", "अं? क्या?!", "¿Eh? ¡¿Qué?!"),
            Line("Work_Sleep_Exit_3", "Question", "?",
                "…М?", "…Huh?", "…んぃ？",
                "……嗯？", "…응?", "…हूँ?", "…¿Mm?")),
        Kind.GROW to listOf(
            Line("Work_In_1", "Heart", "♥",
                "Сэнсэй! Я вас ждала!", "Sensei! I've been waiting for you!", "先生！お待ちしておりました！",
                "老师！我一直在等你哦！", "선생님! 기다리고 있었어요!", "सेंसेई! मैं आपका इंतज़ार कर रही थी!", "¡Sensei! ¡Te estaba esperando!"),
            Line("AttendanceEvent17_Enter_2", "Heart", "♥",
                "Вот, держите! Мы всегда будем вместе, Сэнсэй!", "This way! Let us always stand together, Sensei!", "こちらをどうぞ！これからもずっと一緒ですよ、先生！",
                "请收下！以后我们也要一直在一起哦，老师！", "여기 있어요! 앞으로도 계속 함께해요, 선생님!", "यह लीजिए! हम हमेशा साथ रहेंगे, सेंसेई!", "¡Toma! ¡Siempre estaremos juntos, Sensei!"),
            Line("AttendanceEvent18_Enter_2", "Heart", "♥",
                "Вот, Сэнсэй. Будьте со мной и дальше!", "Here, Sensei. Please stay with me from now on too!", "どうぞ、先生。これからも一緒にいてくださいね！",
                "给您，老师。今后也请一直陪在我身边哦！", "자, 선생님. 앞으로도 저와 함께 있어 주세요!", "लीजिए सेंसेई। आगे भी मेरे साथ रहिएगा!", "Aquí tienes, Sensei. ¡Sigue conmigo siempre!")),
        Kind.NOTIFICATION to listOf(
            Line(null, null, "!",
                "Сэнсэй, вам уведомление!", "Sensei, you've got a notification!", "先生、お知らせです！",
                "老师，您有新通知！", "선생님, 알림이 왔어요!", "सेंसेई, आपको एक नोटिफिकेशन आया है!", "¡Sensei, tienes una notificación!")),
        Kind.ANGRY to listOf(
            Line("BlueOS_Angry_1", "Steam", "💢",
                "Сэнсэй, ну хватит!", "Sensei, that's enough!", "もう、先生ったら！",
                "老师，别闹啦！", "선생님, 이제 그만해요!", "सेंसेई, अब बस भी कीजिए!", "¡Sensei, ya basta!")),
        Kind.FALL to listOf(
            Line("Work_Sleep_Exit_1", "Surprise", "!",
                "А? Что?!", "Wh-What? Huh?!", "んっ、うひゃっ？",
                "咦？什、什么？！", "어? 뭐예요?!", "अं? क्या?!", "¿Eh? ¡¿Qué?!"),
            Line("Work_Watch_Exit_1", "Sweat", "💧",
                "Ой!", "Ah!", "あっ！",
                "哎呀！", "앗!", "अरे!", "¡Uy!")),
        Kind.SHAKE to listOf(
            Line("Work_Sleep_Exit_2", "Upset", "💢",
                "Ай?!", "Ah?!", "あひゃっ！？",
                "呀啊？！", "아야?!", "अरे?!", "¡¿Ay?!"),
            Line("Work_Sleep_Talk_6", "Angry", "💢",
                "Сэнсэй, ну ведите себя прилично…", "No, Sensei… You can't do that…", "先生、ちゃんとしてください…",
                "老师，请正经一点啦……", "선생님, 제대로 행동하세요…", "सेंसेई, ठीक से व्यवहार कीजिए…", "Sensei, compórtate por favor…")),
        // 0.7.2: at her desk — the game's own lines for that pose
        Kind.SIT to listOf(
            Line("Work_Sit_In_1", "Music", "♪",
                "Рун-рун~", "Mm-hmm…", "ルンルン～",
                "啦啦啦～", "룰루~", "लुन-लुन~", "Tarara~"),
            Line("Work_Sit_Talk_1", "Music", "♪",
                "Ла-ла-ла~", "Lalala!", "ランララン、ララ～ン",
                "啦啦啦～♪", "랄라라~", "ला-ला-ला~", "¡Lalala~"),
            Line("Work_Sit_Talk_2", "Music", "♪",
                "Хм-хм-хм~", "Hmm hmm hmm…", "ふんふんふん～",
                "哼哼哼～", "흥흥흥~", "हम्म-हम्म-हम्म~", "Hmm hmm hmm~"),
            Line("Work_Sit_Talk_3", "Music", "♪",
                "Интересно, что же сегодня нас ждёт~♪", "Oh, I wonder what today will bring! ♬", "今日はまたっ、どんなことがっ待ってるのかな～♪",
                "不知道今天又会有什么事等着我们呢～♪", "오늘은 또 어떤 일이 기다리고 있을까요~♪", "आज जाने क्या-क्या होने वाला है~♪", "¡Me pregunto qué nos traerá el día de hoy~♪")),
        Kind.SIT_EXIT to listOf(
            Line("Work_Sit_Exit_1", "Surprise", "!",
                "А?", "Eh?", "あっ？",
                "啊？", "어?", "अं?", "¿Eh?"),
            Line("Work_Sit_Exit_2", "Question", "?",
                "Хм?", "Huh?", "あれ？",
                "咦？", "어라?", "हूँ?", "¿Mmm?"),
            Line("Work_Sit_Exit_3", "Exclaim", "!",
                "Ой!", "Ah!", "あっ！",
                "哎呀！", "앗!", "ओह!", "¡Uy!")),
        // 0.9: reactions to the phone
        Kind.CHARGE to listOf(
            Line("BlueOS_Charge_1", "Twinkle", "⚡",
                "Ура, подзарядка! Спасибо, Сэнсэй!", "Yay, charging! Thank you, Sensei!", "わーい、充電です！ありがとうございます、先生！",
                "太好啦，开始充电了！谢谢老师！", "야호, 충전이에요! 감사합니다, 선생님!", "वाह, चार्जिंग शुरू! धन्यवाद, सेंसेई!", "¡Genial, cargando! ¡Gracias, Sensei!"),
            Line("BlueOS_Charge_2", "Respond", "⚡",
                "Ням-ням… электричество! Сил прибавляется!", "Nom nom… electricity! I'm feeling stronger already!", "もぐもぐ…電気です！元気が出てきました！",
                "啊呜啊呜……电力满满！感觉力气回来了！", "냠냠… 전기예요! 힘이 솟아나요!", "नम-नम… बिजली! अब ताक़त बढ़ रही है!", "¡Ñam ñam… electricidad! ¡Ya siento más energía!")),
        Kind.FULL to listOf(
            Line("BlueOS_Full_1", "Twinkle", "🔋",
                "Заряд полный, Сэнсэй! Я готова ко всему!", "Fully charged, Sensei! I'm ready for anything!", "充電完了です、先生！準備万端です！",
                "电量充满啦，老师！我随时准备好了！", "충전 완료예요, 선생님! 무엇이든 준비됐어요!", "बैटरी पूरी चार्ज हो गई, सेंसेई! मैं हर चीज़ के लिए तैयार हूँ!", "¡Carga completa, Sensei! ¡Estoy lista para todo!")),
        Kind.LOW_BATTERY to listOf(
            Line("BlueOS_LowBattery_1", "Sweat", "🪫",
                "Сэнсэй… батарея почти села. Мне бы подзарядиться…", "Sensei… the battery's almost empty. Could I get a charge…?", "先生…バッテリーがもうすぐ切れちゃいます。充電してほしいです…",
                "老师……电量快耗尽了。能给我充一下电吗……", "선생님… 배터리가 거의 다 됐어요. 충전해 주세요…", "सेंसेई… बैटरी लगभग खत्म हो गई है। मुझे थोड़ा चार्ज कर दीजिए…", "Sensei… la batería casi se agota. ¿Podrías cargarme…?")),
    )

    private val ARONA_WEATHER = mapOf(
        Weather.Kind.CLEAR to Line("Work_Watch_In_1", "Twinkle", "☀",
            "Отлично! Сегодня снова хорошая погода.", "Another day means another clear sky.", "うん、よし！今日も良い天気ですね。",
            "太好了！今天也是晴朗的好天气呢。", "좋아요! 오늘도 맑고 좋은 날씨네요.", "बढ़िया! आज फिर से मौसम साफ़ है।", "¡Genial! Hoy hace buen tiempo otra vez."),
        Weather.Kind.CLOUDY to Line("Work_Watch_In_2", "Think", "…",
            "Хмм… интересно, будет ли дождь.", "Hmm… Maybe it'll rain.", "うーん…雨、降るのかな。",
            "嗯……不知道会不会下雨呢。", "음… 비가 올까요?", "हम्म… पता नहीं बारिश होगी क्या।", "Hmm… me pregunto si lloverá."),
        Weather.Kind.RAIN to Line("BlueOS_Weather_Rain", "Sweat", "☔",
            "Дождь идёт… Не забудьте зонтик, Сэнсэй!", "It's raining… Don't forget your umbrella, Sensei!", "雨が降っていますね…先生、傘を忘れないでください！",
            "下雨了……老师别忘了带伞哦！", "비가 오고 있어요… 선생님, 우산 챙기세요!", "बारिश हो रही है… सेंसेई, छाता मत भूलिएगा!", "Está lloviendo… ¡No olvides tu paraguas, Sensei!"),
        Weather.Kind.SNOW to Line("BlueOS_Weather_Snow", "Twinkle", "❄",
            "Снег! Оденьтесь потеплее, Сэнсэй!", "Snow! Dress warmly, Sensei!", "雪です！先生、暖かくしてくださいね！",
            "下雪啦！老师要穿暖和点哦！", "눈이 와요! 선생님, 따뜻하게 입으세요!", "बर्फ़ गिर रही है! सेंसेई, गर्म कपड़े पहनिए!", "¡Está nevando! ¡Abrígate bien, Sensei!"),
        Weather.Kind.STORM to Line("BlueOS_Weather_Storm", "Surprise", "⚡",
            "Гроза… Лучше побыть дома, Сэнсэй.", "A thunderstorm… Better stay inside, Sensei.", "雷です…先生、おうちにいましょう。",
            "打雷了……老师还是待在室内比较好。", "천둥번개가 쳐요… 선생님, 실내에 계세요.", "तूफ़ान और बिजली… सेंसेई, अंदर ही रहना बेहतर है।", "Tormenta eléctrica… Mejor quédate en casa, Sensei."),
    )

    // 0.7.2: the game's holiday greetings, on that day only (when she greets Sensei after the screen comes on)
    private val ARONA_HALLOWEEN = listOf(
        Line("AttendanceEvent04_Enter_1", "Heart", "🎃",
            "С Хэллоуином! С-сладостей у меня нет… но для вас, Сэнсэй, я приготовила особый подарок!",
            "Happy Halloween! I-I don't have any candy… but I prepared a special present for you, Sensei!",
            "ハッピー・ハロウィーン！お、お菓子は無いのですが……先生のために、特別なプレゼントをご用意しましたよ！",
            "万圣节快乐！虽、虽然没有糖果……但我为老师准备了特别的礼物哦！",
            "해피 할로윈! 사, 사탕은 없지만… 선생님을 위해 특별한 선물을 준비했어요!",
            "हैप्पी हैलोवीन! मिठाई तो नहीं है… पर मैंने आपके लिए खास तोहफ़ा तैयार किया है, सेंसेई!",
            "¡Feliz Halloween! N-no tengo dulces… ¡pero preparé un regalo especial para ti, Sensei!"),
        Line("AttendanceEvent04_Enter_2", "Twinkle", "🎃",
            "Сладость или гадость! Сейчас как набедокурю~! Ой, но сначала — вот вам подарок, Сэнсэй!",
            "Trick or treat! I'm gonna play a prank~! Oh, but first, here's a present for you, Sensei!",
            "トリック・オア・トリート！いたずらしちゃいますよ〜！あ、その前にこちら、先生へのプレゼントです！",
            "不给糖就捣蛋！我要恶作剧咯~！啊，不过先送上给老师的礼物！",
            "트릭 오어 트릿! 장난칠 거예요~! 아, 그 전에 선생님께 드리는 선물이에요!",
            "ट्रिक ऑर ट्रीट! मैं शरारत करने वाली हूँ~! अरे, पर पहले यह रहा आपका तोहफ़ा, सेंसेई!",
            "¡Dulce o truco! ¡Voy a hacer una travesura~! ¡Oh, pero primero aquí tienes tu regalo, Sensei!"))
    private val ARONA_CHRISTMAS = listOf(
        Line("AttendanceEvent05_Enter_1", "Twinkle", "🎄",
            "С Рождеством! Подарок я тоже приготовила!",
            "Merry Christmas! I've got a present ready for you too!",
            "メリークリスマス！プレゼントもちゃーんと用意しましたよ！",
            "圣诞快乐！礼物我也好好准备好啦！",
            "메리 크리스마스! 선물도 제대로 준비해 뒀어요!",
            "मेरी क्रिसमस! मैंने आपके लिए तोहफ़ा भी तैयार रखा है!",
            "¡Feliz Navidad! ¡También preparé un regalo para ti!"),
        Line("AttendanceEvent12_Enter_1", "Heart", "🎄",
            "С Рождеством, Сэнсэй! Я приготовила подарок!",
            "Merry Christmas, Sensei! You have a special Christmas gift waiting for you!",
            "メリークリスマス、先生！プレゼントを用意しました！",
            "圣诞快乐，老师！我为您准备了特别的圣诞礼物！",
            "메리 크리스마스, 선생님! 특별한 크리스마스 선물을 준비했어요!",
            "मेरी क्रिसमस, सेंसेई! आपके लिए एक खास क्रिसमस तोहफ़ा तैयार है!",
            "¡Feliz Navidad, Sensei! ¡Tengo un regalo navideño esperando por ti!"))

    private val PLANA: Map<Kind, List<Line>> = mapOf(
        Kind.TAP to listOf(
            Line("Work_In_1_2", "Respond", "…",
                "Сэнсэй. Я вас ждала.", "Sensei. I've been waiting for you.", "先生。お待ちしておりました。",
                "老师。我一直在等您。", "선생님. 기다리고 있었습니다.", "सेंसेई। मैं आपका इंतज़ार कर रही थी।", "Sensei. Te estaba esperando."),
            Line("Work_In_2", "Respond", "…",
                "Пора за работу, Сэнсэй.", "It's time for work, Sensei.", "お仕事を始める時間です。先生。",
                "该开始工作了，老师。", "업무를 시작할 시간입니다, 선생님.", "काम शुरू करने का समय है, सेंसेई।", "Es hora de trabajar, Sensei."),
            Line("Work_In_3", "Question", "?",
                "С какой задачи начнём, Сэнсэй?", "Any task you'd like to start in particular, Sensei?", "どのお仕事から始めますか。先生？",
                "老师，想从哪项任务开始？", "어떤 업무부터 시작하시겠습니까, 선생님?", "सेंसेई, किस कार्य से शुरुआत करें?", "¿Con qué tarea empezamos, Sensei?"),
            Line("Work_In_4", "Think", "…",
                "Ожидаю. Накопилось много задач.", "I'm on standby… There are many tasks that need to be addressed.", "待機中。解決しなければならない作業が多数存在しています。",
                "待命中。存在大量待处理任务。", "대기 중. 처리해야 할 작업이 다수 존재합니다.", "स्टैंडबाय पर हूँ। कई कार्य लंबित हैं।", "En espera. Hay muchas tareas pendientes."),
            Line("Work_Talk_5", "Think", "…",
                "Поняла. Сейчас у вас нет срочных дел. Вам скучно.", "Understood. You don't have much to do right now. You're bored.", "理解しました。先生は今特にやるべきことがないのですね。暇なのですね。",
                "明白了。您现在没有紧急事务。您很无聊。", "이해했습니다. 지금 급한 일이 없으시군요. 심심하신 거네요.", "समझ गई। अभी कोई ज़रूरी काम नहीं है। आप बोर हो रहे हैं।", "Entendido. No tienes nada urgente. Estás aburrido."),
            Line("Work_PlanaSitPeek_Talk_1", "Question", "?",
                "…Чувствую на себе взгляд.", "…We're being watched.", "……視線を感じます。",
                "……感觉到视线了。", "……시선이 느껴집니다.", "…मुझे किसी की नज़र महसूस हो रही है।", "…Siento una mirada sobre mí."),
            Line("Work_Cabinet_Talk_2", "Think", "…",
                "Хм… вот как это устроено.", "Hmm… That's how it works.", "ふむ……そういう構造なんですね。",
                "唔……原来是这种结构。", "흐음… 이런 구조로 되어 있군요.", "हम्म… तो यह ऐसे काम करता है।", "Hmm… así es como funciona."),
            Line("Work_Sit_Exit_1", "Surprise", "!",
                "А…!", "Oh!", "あ……！",
                "啊……！", "앗…!", "आह…!", "¡Oh…!"),
            WEATHER),
        Kind.PAT to listOf(
            Line("Work_Sit_In_1", "Shy", "…",
                "Хм-м…", "Um…", "うーん……。",
                "唔……", "으음…", "हम्म…", "Mmm…"),
            Line("Work_Sit_Talk_1", "Heart", "…",
                "……", "……", "……。",
                "……", "……", "……", "……"),
            Line("Work_PlanaSitPeek_Talk_2", "Shy", "…",
                "…Это неловко.", "…This is tricky.", "……困ります。",
                "……这让我很为难。", "……곤란합니다.", "…यह थोड़ा असहज है।", "…Esto es incómodo."),
            Line("Work_Cabinet_Talk_1", "Heart", "…",
                "Хм… понятно.", "Hmm, indeed.", "ふむ……なるほど。",
                "唔……明白了。", "흐음… 그렇군요.", "हम्म… समझ गई।", "Hmm… entiendo.")),
        Kind.WAKE to listOf(
            Line("Work_In_1_1", "Respond", "✓",
                "Подключение подтверждено.", "Connection confirmed.", "接続確認。",
                "连接已确认。", "연결 확인.", "कनेक्शन की पुष्टि हो गई।", "Conexión confirmada."),
            Line("MultiFloorRaid_Enter_1_2", "Respond", "…",
                "Добро пожаловать, Сэнсэй.", "Welcome, Sensei.", "ようこそ、先生。",
                "欢迎回来，老师。", "어서 오십시오, 선생님.", "स्वागत है, सेंसेई।", "Bienvenido, Sensei."),
            Line("MultiFloorRaid_Enter_2", "Respond", "✓",
                "Подключение Сэнсэя подтверждено. Рассчитываю на вас.", "Connection process verified. Thank you, Sensei.", "先生の接続プロセスを確認。よろしくお願いします。",
                "已确认老师连接流程。请多指教。", "선생님의 접속 프로세스를 확인했습니다. 잘 부탁드립니다.", "सेंसेई का कनेक्शन सत्यापित हुआ। धन्यवाद।", "Proceso de conexión verificado. Cuento contigo, Sensei."),
            Line("MultiFloorRaid_Enter_1_1", "Respond", "✓",
                "Проверка завершена.", "Verification complete.", "認証完了。",
                "验证完成。", "인증 완료.", "सत्यापन पूर्ण हुआ।", "Verificación completada."),
            WEATHER),
        Kind.SLEEP to listOf(
            Line("BlueOS_Sleep_1", "Zzz", "z",
                "…Zzz", "…Zzz", "……すぅ。",
                "……Zzz。", "…Zzz.", "…ज़्ज़।", "…Zzz.")),
        Kind.SLEEP_WAKE to listOf(
            Line("Work_PlanaWatchSky_Exit_1", "Surprise", "!",
                "…Ах.", "…Oh.", "……あっ。",
                "……啊。", "…앗.", "…आह।", "…Ah."),
            Line("Work_Cabinet_Exit_1", "Surprise", "!",
                "…А.", "…Oh.", "……あ。",
                "……哎。", "…아.", "…अरे।", "…Oh.")),
        Kind.GROW to listOf(
            Line("MultiFloorRaid_Idle_2", "Respond", "…",
                "Ожидаю. Ваши указания, Сэнсэй.", "Standing by. Please issue your commands, Sensei.", "待機中。先生、ご命令を。",
                "待命中。请下达指令，老师。", "대기 중. 명령을 내려주십시오, 선생님.", "स्टैंडबाय पर हूँ। कृपया निर्देश दें, सेंसेई।", "En espera. Indique sus órdenes, Sensei."),
            Line("MultiFloorRaid_Idle_3", "Twinkle", "✦",
                "Сейчас я непобедима. Вдвое сильнее обычного.", "I'm twice as strong as usual. I feel invincible.", "今の私は無敵です、普段の2倍は強いです。",
                "现在的我是无敌的。比平时强两倍。", "지금의 저는 무적입니다. 평소보다 두 배는 강합니다.", "अभी मैं अजेय हूँ। सामान्य से दोगुनी मज़बूत।", "Ahora soy invencible. El doble de fuerte de lo normal."),
            Line("MultiFloorRaid_Idle_4", "Respond", "…",
                "Вместе с Ароной-сэмпай я поддержу вас, Сэнсэй.", "I'll join my power with Arona's to support you, Sensei.", "アロナ先輩と力を合わせて、先生をサポートします。",
                "我会与阿罗娜前辈齐心协力支援您，老师。", "아로나 선배와 힘을 합쳐 선생님을 지원하겠습니다.", "मैं अरोना-सेनपाई के साथ मिलकर आपका सहयोग करूँगी, सेंसेई।", "Uniré fuerzas con Arona-senpai para apoyarte, Sensei.")),
        Kind.NOTIFICATION to listOf(
            Line(null, null, "!",
                "Сэнсэй, уведомление.", "Sensei, a notification.", "先生、通知です。",
                "老师，有新通知。", "선생님, 알림입니다.", "सेंसेई, एक नोटिफ़िकेशन है।", "Sensei, una notificación.")),
        Kind.ANGRY to listOf(
            Line("Work_Talk_4", "Steam", "💢",
                "Ошибка. Непонятное действие. Не тыкайте в меня, пожалуйста. Я сломаюсь.",
                "I'm confused. I don't understand this behavior… Please don't poke me or I'll break down.",
                "混乱。理解できない行動です。つつかないでください。故障します。",
                "混乱。无法理解该行为。请不要一直戳我，会故障的。",
                "혼란. 이해할 수 없는 행동입니다. 찌르지 말아 주세요. 고장 납니다.",
                "त्रुटि। यह व्यवहार समझ नहीं आ रहा… कृपया मुझे बार-बार न छुएँ, मैं खराब हो जाऊँगी।",
                "Confusión. No comprendo esta acción… Por favor, no me toques así o me averiaré.")),
        Kind.FALL to listOf(
            Line("Work_Sit_Exit_1", "Surprise", "!",
                "А…!", "Oh!", "あ……！",
                "啊……！", "앗…!", "आह…!", "¡Oh…!")),
        Kind.SHAKE to listOf(
            Line("Work_Talk_4", "Upset", "💢",
                "Ошибка. Непонятное действие. Не тыкайте в меня, пожалуйста. Я сломаюсь.",
                "I'm confused. I don't understand this behavior… Please don't poke me or I'll break down.",
                "混乱。理解できない行動です。つつかないでください。故障します。",
                "混乱。无法理解该行为。请不要一直戳我，会故障的。",
                "혼란. 이해할 수 없는 행동입니다. 찌르지 말아 주세요. 고장 납니다.",
                "त्रुटि। यह व्यवहार समझ नहीं आ रहा… कृपया मुझे बार-बार न छुएँ, मैं खराब हो जाऊँगी।",
                "Confusión. No comprendo esta acción… Por favor, no me toques así o me averiaré.")),
        Kind.CHARGE to listOf(
            Line("BlueOS_Charge_1", "Respond", "⚡",
                "Питание подключено. Благодарю, Сэнсэй.", "Power connected. Thank you, Sensei.", "電源の接続を確認。ありがとうございます、先生。",
                "已连接电源。谢谢您，老师。", "전원 연결을 확인했습니다. 감사합니다, 선생님.", "पावर कनेक्ट हो गया। धन्यवाद, सेंसेई।", "Alimentación conectada. Gracias, Sensei.")),
        Kind.FULL to listOf(
            Line("BlueOS_Full_1", "Respond", "✓",
                "Заряд 100 %. Зарядку можно отключить.", "Charged to 100 %. You may unplug it now.", "充電100%。電源を外しても大丈夫です。",
                "电量已达100%。可以拔掉充电器了。", "충전 100%. 충전기를 분리하셔도 됩니다.", "बैटरी 100% चार्ज हो गई है। आप चार्जर हटा सकते हैं।", "Carga al 100 %. Ya puedes desconectar el cargador.")),
        Kind.LOW_BATTERY to listOf(
            Line("BlueOS_LowBattery_1", "Sweat", "!",
                "Предупреждение: заряд низкий. Рекомендую подключить зарядку.", "Warning: the battery is low. I recommend connecting the charger.", "警告。バッテリー残量が少なくなっています。充電を推奨します。",
                "警告：电量偏低。建议连接充电器。", "경고: 배터리가 부족합니다. 충전을 권장합니다.", "चेतावनी: बैटरी कम है। चार्जर जोड़ने की सलाह देती हूँ।", "Advertencia: batería baja. Recomiendo conectar el cargador.")),
    )

    private val PLANA_WEATHER = mapOf(
        Weather.Kind.CLEAR to Line("BlueOS_Weather_Clear", "Think", "☀",
            "Ясно. Хорошая погода.", "Clear skies. Good weather.", "晴れ。良い天気です。",
            "晴朗。天气良好。", "맑음. 좋은 날씨입니다.", "आसमान साफ़ है। मौसम अच्छा है।", "Despejado. Buen tiempo."),
        Weather.Kind.CLOUDY to Line("BlueOS_Weather_Cloudy", "Think", "☁",
            "Облачно. Возможен дождь.", "Cloudy. Rain is possible.", "曇り。雨の可能性があります。",
            "多云。可能会下雨。", "흐림. 비가 올 가능성이 있습니다.", "बादल छाए हैं। बारिश की संभावना है।", "Nublado. Posibilidad de lluvia."),
        Weather.Kind.RAIN to Line("Work_Umbrella_In_1", "Think", "☔",
            "Если пойдёт дождь, то вот это…", "When it rains…", "雨が降ったらこれで……",
            "如果下雨的话，就用这个……", "비가 오면 이걸로……", "अगर बारिश हुई तो यह…", "Si llueve, usaré esto…"),
        Weather.Kind.SNOW to Line("BlueOS_Weather_Snow", "Twinkle", "❄",
            "Снег. Оденьтесь потеплее, Сэнсэй.", "Snow. Please dress warmly, Sensei.", "雪です。先生、暖かくしてください。",
            "下雪了。请穿暖和些，老师。", "눈입니다. 따뜻하게 입으십시오, 선생님.", "बर्फ़बारी हो रही है। कृपया गर्म कपड़े पहनें, सेंसेई।", "Nieve. Abrígate bien, Sensei."),
        Weather.Kind.STORM to Line("BlueOS_Weather_Storm", "Sweat", "⚡",
            "Гроза. Рекомендую остаться дома.", "A thunderstorm. I recommend staying inside.", "雷です。屋内にいることを推奨します。",
            "雷暴天气。建议留在室内。", "천둥번개. 실내에 머무르시길 권장합니다.", "आँधी-तूफ़ान है। अंदर रहने की सलाह देती हूँ।", "Tormenta. Recomiendo permanecer en interiores."),
    )

    fun pick(context: Context, kind: Kind, c: Character = Character.ARONA): Line {
        val cr = context.contentResolver
        if (c == Character.BLUECHAN) return BlueChanDialogue.pick(kind, BlueOSSettings.lang(cr))
        val table = if (c == Character.PLANA) PLANA else ARONA
        val all = table[kind] ?: table.getValue(if (kind == Kind.SIT_EXIT) Kind.TAP else Kind.PAT)
        if (kind == Kind.WAKE && c == Character.ARONA) holiday()?.let { if (Math.random() < 0.6) return it.random() }
        var line = all.random()
        if (line.weather) {
            val w = if (BlueOSSettings.on(cr, BlueOSSettings.WEATHER_TALK)) Weather.read(cr)?.takeIf { it.fresh } else null
            val lines = if (c == Character.PLANA) PLANA_WEATHER else ARONA_WEATHER
            line = w?.let { lines[it.kind] } ?: all.filter { !it.weather }.random()
        }
        return line
    }

    private fun holiday(): List<Line>? {
        val now = java.util.Calendar.getInstance()
        val m = now.get(java.util.Calendar.MONTH)
        val d = now.get(java.util.Calendar.DAY_OF_MONTH)
        return when {
            m == java.util.Calendar.OCTOBER && d == 31 -> ARONA_HALLOWEEN
            m == java.util.Calendar.DECEMBER && (d == 24 || d == 25) -> ARONA_CHRISTMAS
            else -> null
        }
    }

    /**
     * 0.7.1: her face for a line — one of the model's expression animations (Arona "00"…"32", Plana "00"…"20",
     * looked through one by one in spine-models/expressions.html), by the line's emotion; null = keep her face.
     */
    fun face(kind: Kind, line: Line, c: Character = Character.ARONA): String? {
        if (c == Character.BLUECHAN) return BlueChanDialogue.face(kind, line)
        if (c == Character.PLANA) return planaFace(kind, line)
        if (kind == Kind.FALL) return "28"                     // a round, shocked eye
        if (kind == Kind.NOTIFICATION) return "20"
        // 0.7.2: patting is a pleasure — the shy face (blush, sweat, open mouth) looked like horror there
        if (kind == Kind.PAT || kind == Kind.SIT) return if (line.sfx == "Music") "10" else "03"
        return when (line.sfx) {
            "Surprise" -> "02"                                 // wide eyes, «o» mouth
            "Question" -> "14"
            "Exclaim" -> "20"
            "Respond" -> "04"                                  // happy, talking
            "Twinkle" -> "21"                                  // stars in her eyes
            "Sweat" -> "16"                                    // worried
            "Music" -> "10"                                    // eyes shut, singing
            "Heart" -> "03"                                    // eyes shut, blushing smile
            "Shy" -> "19"
            "Steam" -> "12"                                    // >_<
            "Upset" -> "18"
            "Angry" -> "23"                                    // flat, annoyed eyes
            "Think" -> "26"
            else -> null
        }
    }

    /** Plana's faces are quieter: mostly her calm look, a blush, «o», a squint, >_<, spiral eyes. */
    private fun planaFace(kind: Kind, line: Line): String? {
        if (kind == Kind.FALL) return "10"                     // wide open mouth
        if (kind == Kind.NOTIFICATION) return "08"
        if (kind == Kind.PAT) return if (line.sfx == "Shy") "18" else "16"   // blushing / eyes shut, a small smile
        return when (line.sfx) {
            "Surprise" -> "05"                                 // small «o»
            "Question" -> "07"
            "Exclaim" -> "10"
            "Respond" -> "01"
            "Twinkle" -> "08"
            "Sweat" -> "11"
            "Music" -> "17"
            "Heart" -> "16"
            "Shy" -> "18"
            "Steam" -> "14"                                    // >_<
            "Upset" -> "15"
            "Angry" -> "12"                                    // squint
            "Think" -> "02"
            else -> null
        }
    }

    private var player: MediaPlayer? = null
    private var ownerToken: Any? = null
    private var stopObservingVolume: (() -> Unit)? = null

    private fun releasePlayer() {
        stopObservingVolume?.invoke()
        stopObservingVolume = null
        val previous = player
        player = null
        ownerToken = null
        previous?.release()
    }

    /** Stops active voice or SFX playback immediately (e.g. when hiding or unlocking). */
    fun stop() = releasePlayer()

    /** Release only this host's speech, never speech from a different visible widget. */
    fun stopOwned(owner: Any) {
        if (ownerToken === owner) releasePlayer()
    }

    /** True while a voice or SFX is actively playing. */
    fun isPlaying(): Boolean =
            player?.let { runCatching { it.isPlaying }.getOrDefault(false) } == true

    fun isPlayingOwned(owner: Any): Boolean = ownerToken === owner && isPlaying()

    /** A voice line that started playing: its file (path) and length (her mouth follows it). */
    data class Voice(val name: String, val ms: Int)

    /** Honors voice/SFX/silent, device mute and independent character volume for audio-capable hosts. */
    @JvmOverloads
    fun play(context: Context, kind: Kind, line: Line, c: Character = Character.ARONA,
             owner: Any? = null): Voice? {
        if (kind == Kind.NOTIFICATION || line.absent) return null
        val independent = BlueOSCharacterVolume.independent(context.contentResolver)
        val gain = BlueOSCharacterVolume.gain(context, independent)
        val mode = BlueOSSettings.int(context.contentResolver, BlueOSSettings.ARONA_VOICE)
        if (gain <= 0f || mode == 2) {
            if (owner != null) stopOwned(owner)
            return null
        }
        val file = when (mode) {
            0 -> if (c == Character.BLUECHAN) line.speechOgg else
                line.voice?.let { File(c.voiceDir, "$it.ogg").takeIf(File::isFile) } ?: line.sfx?.let { sfx(it) }
            1 -> line.sfx?.let { sfx(it) }
            else -> null
        } ?: return null
        if (!file.isFile) return null
        return try {
            releasePlayer()
            ownerToken = owner
            val p = MediaPlayer().also { player = it }.apply {
                setAudioAttributes(BlueOSCharacterVolume.attributes(
                    AudioAttributes.CONTENT_TYPE_SPEECH, independent))
                setVolume(gain, gain)
                setDataSource(file.path)
                setOnCompletionListener { if (player === it) releasePlayer() }
                setOnErrorListener { failed, _, _ ->
                    if (player === failed) releasePlayer()
                    true
                }
                prepare()
                start()
            }
            observePlayback(context, independent, mode, { player === p }) { p.setVolume(it, it) }
            if (file.extension.equals("ogg", ignoreCase = true)) Voice(file.path, p.duration) else null
        } catch (e: Exception) {
            releasePlayer()
            Log.w(TAG, "Can't play $file", e)
            null
        }
    }

    private fun observePlayback(context: Context, independent: Boolean, mode: Int,
                                active: () -> Boolean, gain: (Float) -> Unit) {
        val unwatchMode = BlueOSSettings.observe(context, listOf(BlueOSSettings.ARONA_VOICE)) {
            if (active() && BlueOSSettings.int(context.contentResolver, BlueOSSettings.ARONA_VOICE) != mode) {
                releasePlayer()
            }
        }
        val unwatchVolume = BlueOSCharacterVolume.observe(context) { newRoute, volume ->
            if (active()) {
                if (newRoute != independent || volume <= 0f) releasePlayer() else gain(volume)
            }
        }
        stopObservingVolume = { unwatchMode(); unwatchVolume() }
    }

    // ---------------------------------------------------------------- 0.7.1: loudness of the voices, for her mouth

    /** One loudness value per this many ms. */
    const val ENV_MS = 40
    private val envelopes = ConcurrentHashMap<String, FloatArray>()
    private val warmed = ConcurrentHashMap.newKeySet<String>()

    /** Loudness 0…1 of a voice file (its path) every [ENV_MS] ms; null until decoded (in the background, [warmUp]). */
    fun envelope(path: String): FloatArray? = envelopes[path]

    /** Decodes every voice of [c] once per process, off the main thread (~50 short files). */
    @JvmOverloads
    fun warmUp(c: Character = Character.ARONA, locale: String? = null) {
        // Blue-chan has 105 files. Warm only the chosen language on an audio-capable host.
        if (c == Character.BLUECHAN && locale == null) return
        val key = if (c == Character.BLUECHAN) c.name + ":" + BlueChanDialogue.language(locale!!) else c.name
        if (!warmed.add(key)) return
        Thread({
            val files = if (c == Character.BLUECHAN) BlueChanDialogue.voices(locale!!) else
                File(c.voiceDir).listFiles()?.filter { it.isFile && it.extension.equals("ogg", true) }.orEmpty()
            for (f in files) {
                try {
                    envelopes[f.path] = decode(f)
                } catch (e: Exception) {
                    Log.w(TAG, "Can't measure $f", e)
                    if (e is SecurityException || e.message?.contains("extractor", ignoreCase = true) == true) break
                }
            }
        }, "BlueOSAronaVoice").start()
    }

    private fun decode(f: File): FloatArray {
        val ex = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            ex.setDataSource(f.path)
            val fmt = ex.getTrackFormat(0)
            ex.selectTrack(0)
            val rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val c = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
            codec = c
            c.configure(fmt, null, null, 0)
            c.start()
            val win = (rate * ENV_MS / 1000).coerceAtLeast(1)
            val rms = ArrayList<Float>()
            var acc = 0.0
            var n = 0
            val info = MediaCodec.BufferInfo()
            var inDone = false
            var guard = 0
            while (guard++ < 20000) {
                if (!inDone) {
                    val i = c.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val size = ex.readSampleData(c.getInputBuffer(i)!!, 0)
                        if (size < 0) { c.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                        else { c.queueInputBuffer(i, 0, size, ex.sampleTime, 0); ex.advance() }
                    }
                }
                val o = c.dequeueOutputBuffer(info, 10_000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) ch = c.outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                if (o < 0) continue
                val pcm = c.getOutputBuffer(o)!!.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                while (pcm.remaining() >= ch) {
                    var s = 0f
                    repeat(ch) { s += pcm.get() / 32768f }
                    s /= ch
                    acc += s * s
                    if (++n == win) { rms += sqrt(acc / n).toFloat(); acc = 0.0; n = 0 }
                }
                c.releaseOutputBuffer(o, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            }
            val peak = rms.maxOrNull()?.takeIf { it > 0f } ?: 1f
            return FloatArray(rms.size) { (rms[it] / peak).coerceIn(0f, 1f) }
        } finally {
            codec?.let { runCatching { it.stop() }; it.release() }
            ex.release()
        }
    }

    private fun sfx(name: String) = File(SFX_DIR, "SFX_Emoticon_Motion_$name.wav")
}

object BlueOSCharacterVolume {
    private const val AUDIO_TAG = "blueos_character"
    // This library also builds against the public SDK for Launcher. The ROM exposes
    // the platform builder method to its system apps without adding a new public API.
    private val addAudioTag by lazy {
        runCatching { AudioAttributes.Builder::class.java.getMethod("addTag", String::class.java) }
            .onFailure { Log.w("BlueOSCharacterVolume", "Character audio tag unavailable", it) }
            .getOrNull()
    }

    fun independent(resolver: ContentResolver): Boolean =
        BlueOSSettings.int(resolver, BlueOSSettings.CHARACTER_VOLUME_MODE) in
            BlueOSSettings.CHARACTER_VOLUME_PANEL..BlueOSSettings.CHARACTER_VOLUME_SETTINGS

    fun level(resolver: ContentResolver): Int =
        BlueOSSettings.int(resolver, BlueOSSettings.CHARACTER_VOLUME).coerceIn(0, 100)

    fun setLevel(resolver: ContentResolver, level: Int) {
        Settings.Secure.putInt(resolver, BlueOSSettings.CHARACTER_VOLUME, level.coerceIn(0, 100))
    }

    fun gain(
        context: Context,
        independent: Boolean = independent(context.contentResolver),
    ): Float {
        if (!independent) {
            val audio = context.getSystemService(AudioManager::class.java)
            return if (audio?.ringerMode == AudioManager.RINGER_MODE_NORMAL) 1f else 0f
        }
        val filter = context.getSystemService(NotificationManager::class.java)?.currentInterruptionFilter
        if (filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN) return 0f
        val fraction = level(context.contentResolver) / 100f
        return fraction * fraction
    }

    /** Updates active playback on the main thread. The owner unregisters when it releases its audio. */
    fun observe(context: Context, onChange: (independent: Boolean, gain: Float) -> Unit): () -> Unit {
        var observing = true
        fun update() {
            if (!observing) return
            val independent = independent(context.contentResolver)
            onChange(independent, gain(context, independent))
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = update()
        }
        context.registerReceiver(receiver, IntentFilter().apply {
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
        }, Context.RECEIVER_NOT_EXPORTED)
        val unregisterSettings = BlueOSSettings.observe(context, listOf(
            BlueOSSettings.CHARACTER_VOLUME_MODE, BlueOSSettings.CHARACTER_VOLUME,
        ), ::update)
        context.mainExecutor.execute(::update)
        return {
            observing = false
            unregisterSettings()
            context.unregisterReceiver(receiver)
        }
    }

    fun attributes(contentType: Int, independent: Boolean): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(contentType)
            .apply {
                if (independent) {
                    runCatching { addAudioTag?.invoke(this, AUDIO_TAG) }
                        .onFailure { Log.w("BlueOSCharacterVolume", "Could not tag character audio", it) }
                }
            }
            .build()
}
