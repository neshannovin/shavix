package com.alisohrabi.vazhix.core

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.alisohrabi.vazhix.MainActivity
import com.alisohrabi.vazhix.R
import com.alisohrabi.vazhix.data.Sched
import com.alisohrabi.vazhix.data.SettingsStore
import com.alisohrabi.vazhix.data.UserStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt

fun todayEpoch(): Long = LocalDate.now().toEpochDay()

/* ------------------------------------------------------------------ */
/*  Spaced repetition (advanced Leitner / SM-2 style)                  */
/* ------------------------------------------------------------------ */
object Srs {
    const val AGAIN = 0
    const val HARD = 1
    const val GOOD = 2
    const val EASY = 3
    const val NEVER = 4

    fun buttons(count: Int): List<Int> = when (count.coerceIn(2, 5)) {
        2 -> listOf(AGAIN, GOOD)
        3 -> listOf(AGAIN, GOOD, EASY)
        4 -> listOf(AGAIN, HARD, GOOD, EASY)
        else -> listOf(AGAIN, HARD, GOOD, EASY, NEVER)
    }

    fun label(r: Int): String = when (r) {
        AGAIN -> "بلد نبودم"
        HARD -> "سخت"
        GOOD -> "خوب"
        EASY -> "آسان"
        else -> "کاملاً بلدم"
    }

    fun description(r: Int): String = when (r) {
        AGAIN -> "معنی لغت را اصلاً به یاد نیاوردید"
        HARD -> "به یاد آوردن معنی لغت برای شما دشوار بود"
        GOOD -> "معنی لغت را به خاطر آوردید"
        EASY -> "به یاد آوردن معنی لغت بسیار آسان بود"
        else -> "کاملاً بلدید و نیازی به تکرار ندارید"
    }

    fun next(s: Sched, rating: Int, today: Long, maxInterval: Int): Sched {
        val first = if (s.first == 0L) today else s.first
        if (rating == NEVER) {
            return s.copy(state = Sched.STATE_IGNORED, last = today, first = first, reps = s.reps + 1,
                correct = s.correct + 1, lastRating = rating)
        }
        var ease = s.ease
        var lapses = s.lapses
        val interval: Int = when (rating) {
            AGAIN -> { ease = max(1.3f, ease - 0.2f); lapses += 1; 1 }
            HARD -> { ease = max(1.3f, ease - 0.15f); if (s.reps == 0) 1 else max(s.interval + 1, (s.interval * 1.2f).roundToInt()) }
            GOOD -> if (s.reps == 0) 2 else if (s.interval <= 1) 3 else max(s.interval + 1, (s.interval * ease).roundToInt())
            else -> { val v = if (s.reps == 0) 4 else max(s.interval + 2, (s.interval * ease * 1.3f).roundToInt()); ease += 0.15f; v }
        }
        val state = if (interval > maxInterval) Sched.STATE_LEARNED else Sched.STATE_LEARNING
        return s.copy(
            state = state, interval = interval, ease = ease, due = today + interval,
            reps = s.reps + 1, lapses = lapses, lastRating = rating, last = today, first = first,
            correct = if (rating == AGAIN) s.correct else s.correct + 1,
            wrong = if (rating == AGAIN) s.wrong + 1 else s.wrong
        )
    }

    /** Days until next review that a rating would give (-1 = never). */
    fun preview(s: Sched, rating: Int, maxInterval: Int): Int {
        if (rating == NEVER) return -1
        val n = next(s, rating, 0L, maxInterval)
        return if (n.state == Sched.STATE_LEARNED) -1 else n.interval
    }
}

/* ------------------------------------------------------------------ */
/*  Text-to-speech                                                     */
/* ------------------------------------------------------------------ */
class Speaker(context: Context) : TextToSpeech.OnInitListener {
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private val waiters = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
    private var seq = 0
    private var lastKey: String? = null
    private var lastTime = 0L

    var isReady by mutableStateOf(false)
        private set
    var problem by mutableStateOf<String?>(null)
        private set
    /** Logical id of the text being spoken (without sequence suffix). */
    var speakingId by mutableStateOf<String?>(null)
        private set

    var rate: Float = 0.9f
    var slowOnRepeat: Boolean = true
    var accentUk: Boolean = false
        set(value) {
            field = value
            if (isReady) applyLanguage()
        }

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        main.post {
            val engine = tts
            if (status == TextToSpeech.SUCCESS && engine != null) {
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        main.post { speakingId = utteranceId?.substringBefore('#') }
                    }

                    override fun onDone(utteranceId: String?) = finish(utteranceId)

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = finish(utteranceId)

                    override fun onError(utteranceId: String?, errorCode: Int) = finish(utteranceId)

                    override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId)
                })
                isReady = true
                applyLanguage()
            } else {
                problem = "موتور تبدیل متن به گفتار پیدا نشد. «Speech Services by Google» را نصب یا فعال کنید."
            }
        }
    }

    private fun finish(utteranceId: String?) {
        if (utteranceId == null) return
        waiters.remove(utteranceId)?.complete(Unit)
        main.post { if (speakingId == utteranceId.substringBefore('#')) speakingId = null }
    }

    private fun applyLanguage() {
        val engine = tts ?: return
        val r = engine.setLanguage(if (accentUk) Locale.UK else Locale.US)
        problem = if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED)
            "دادهٔ صوتی زبان انگلیسی روی گوشی نصب نیست. از تنظیمات، «نصب دادهٔ صوتی» را بزنید." else null
    }

    private fun start(text: String, id: String, slow: Boolean): String? {
        val engine = tts ?: return null
        if (!isReady) return null
        val now = System.currentTimeMillis()
        val repeat = slowOnRepeat && lastKey == id && now - lastTime < 10_000
        lastKey = id
        lastTime = now
        val useSlow = slow || repeat
        engine.setSpeechRate(if (useSlow) (rate * 0.6f).coerceAtLeast(0.3f) else rate)
        seq += 1
        val utterance = "$id#$seq"
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), utterance)
        return utterance
    }

    fun speak(text: String, id: String, slow: Boolean = false) {
        start(text, id, slow)
    }

    /** Speaks and suspends until finished (used by the story player & listening mode). */
    suspend fun speakAwait(text: String, id: String, slow: Boolean = false): Boolean {
        val deferred = CompletableDeferred<Unit>()
        lastKey = null
        val utterance = start(text, id, slow) ?: return false
        waiters[utterance] = deferred
        val timeout = 4_000L + text.length * 160L
        return withTimeoutOrNull(timeout) { deferred.await() } != null
    }

    fun stop() {
        tts?.stop()
        waiters.values.forEach { it.complete(Unit) }
        waiters.clear()
        speakingId = null
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}

/* ------------------------------------------------------------------ */
/*  Daily reminder                                                     */
/* ------------------------------------------------------------------ */
object Reminder {
    const val CHANNEL_ID = "vazhix_review"
    private const val REQUEST = 4000

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(CHANNEL_ID, "یادآوری مرور لغات", NotificationManager.IMPORTANCE_DEFAULT)
                ch.description = "یادآوری روزانه برای مرور لغات آماده"
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun pending(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).setAction("com.alisohrabi.vazhix.REMIND")
        return PendingIntent.getBroadcast(context, REQUEST, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun schedule(context: Context, hour: Int, minute: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        am.cancel(pending(context))
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pending(context))
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(context))
    }

    fun show(context: Context) {
        ensureChannel(context)
        val due = UserStore.countDue(context, todayEpoch())
        val text = if (due > 0) "$due لغت برای مرور آماده است. فقط چند دقیقه وقت بگذار!"
        else "وقت یادگیری چند لغت تازه است. بیا ادامه بدهیم!"
        val open = PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("واژیکس | وقت مرور است ✨")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setNumber(due)
            .build()
        try {
            if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                NotificationManagerCompat.from(context).notify(4001, n)
            }
        } catch (ignored: SecurityException) {
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = SettingsStore(context).load()
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == "android.intent.action.MY_PACKAGE_REPLACED") {
            if (settings.reminderEnabled) Reminder.schedule(context, settings.reminderHour, settings.reminderMinute)
            return
        }
        if (settings.reminderEnabled) Reminder.show(context)
    }
}
