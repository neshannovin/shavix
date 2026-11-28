package com.alisohrabi.vazhix.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

data class Settings(
    // appearance
    val themeMode: Int = 0,          // 0 system, 1 light, 2 dark
    val palette: Int = 0,
    val fontScale: Float = 1f,
    // learning
    val dailyGoal: Int = 10,
    val frontMode: Int = 0,          // 0 word+ipa, 1 word only, 2 persian meaning, 3 definition, 4 example (blank)
    val buttonCount: Int = 4,        // 2..5
    val showIntervals: Boolean = true,
    val maxInterval: Int = 180,
    val repeatUnknown: Boolean = true,
    val hardAtEnd: Boolean = false,
    val showTranslations: Boolean = true,
    val showIpa: Boolean = true,
    val showDefinition: Boolean = true,
    val showExample: Boolean = true,
    val showSynAnt: Boolean = true,
    // pronunciation
    val speechRate: Float = 0.9f,
    val accentUk: Boolean = false,
    val autoPlayOnOpen: Boolean = true,
    val autoPlayOnReveal: Boolean = true,
    val slowOnRepeat: Boolean = true,
    val ttsWord: Boolean = true,
    val ttsDefinition: Boolean = true,
    val ttsExample: Boolean = true,
    val ttsStory: Boolean = true,
    // story
    val storyHighlight: Boolean = true,
    val storyTranslation: Boolean = false,
    val storyFont: Float = 19f,
    // listening player
    val listenWord: Boolean = true,
    val listenDefinition: Boolean = true,
    val listenExample: Boolean = true,
    val listenGapMs: Int = 900,
    val listenRepeat: Int = 1,
    val listenNextLesson: Boolean = false,
    val listenLoop: Boolean = false,
    // reminder & screen
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val keepScreenOn: Boolean = false,
    val orientation: Int = 0,        // 0 system, 1 portrait, 2 landscape
    val translator: Int = 0,         // 0 Google Translate, 1 online dictionary, 2 copy
    val onboarded: Boolean = false
)

class SettingsStore(context: Context) {
    private val sp = context.getSharedPreferences("vazhix_settings", Context.MODE_PRIVATE)

    fun load(): Settings {
        val d = Settings()
        return Settings(
            themeMode = sp.getInt("themeMode", d.themeMode),
            palette = sp.getInt("palette", d.palette),
            fontScale = sp.getFloat("fontScale", d.fontScale),
            dailyGoal = sp.getInt("dailyGoal", d.dailyGoal),
            frontMode = sp.getInt("frontMode", d.frontMode),
            buttonCount = sp.getInt("buttonCount", d.buttonCount),
            showIntervals = sp.getBoolean("showIntervals", d.showIntervals),
            maxInterval = sp.getInt("maxInterval", d.maxInterval),
            repeatUnknown = sp.getBoolean("repeatUnknown", d.repeatUnknown),
            hardAtEnd = sp.getBoolean("hardAtEnd", d.hardAtEnd),
            showTranslations = sp.getBoolean("showTranslations", d.showTranslations),
            showIpa = sp.getBoolean("showIpa", d.showIpa),
            showDefinition = sp.getBoolean("showDefinition", d.showDefinition),
            showExample = sp.getBoolean("showExample", d.showExample),
            showSynAnt = sp.getBoolean("showSynAnt", d.showSynAnt),
            speechRate = sp.getFloat("speechRate", d.speechRate),
            accentUk = sp.getBoolean("accentUk", d.accentUk),
            autoPlayOnOpen = sp.getBoolean("autoPlayOnOpen", d.autoPlayOnOpen),
            autoPlayOnReveal = sp.getBoolean("autoPlayOnReveal", d.autoPlayOnReveal),
            slowOnRepeat = sp.getBoolean("slowOnRepeat", d.slowOnRepeat),
            ttsWord = sp.getBoolean("ttsWord", d.ttsWord),
            ttsDefinition = sp.getBoolean("ttsDefinition", d.ttsDefinition),
            ttsExample = sp.getBoolean("ttsExample", d.ttsExample),
            ttsStory = sp.getBoolean("ttsStory", d.ttsStory),
            storyHighlight = sp.getBoolean("storyHighlight", d.storyHighlight),
            storyTranslation = sp.getBoolean("storyTranslation", d.storyTranslation),
            storyFont = sp.getFloat("storyFont", d.storyFont),
            listenWord = sp.getBoolean("listenWord", d.listenWord),
            listenDefinition = sp.getBoolean("listenDefinition", d.listenDefinition),
            listenExample = sp.getBoolean("listenExample", d.listenExample),
            listenGapMs = sp.getInt("listenGapMs", d.listenGapMs),
            listenRepeat = sp.getInt("listenRepeat", d.listenRepeat),
            listenNextLesson = sp.getBoolean("listenNextLesson", d.listenNextLesson),
            listenLoop = sp.getBoolean("listenLoop", d.listenLoop),
            reminderEnabled = sp.getBoolean("reminderEnabled", d.reminderEnabled),
            reminderHour = sp.getInt("reminderHour", d.reminderHour),
            reminderMinute = sp.getInt("reminderMinute", d.reminderMinute),
            keepScreenOn = sp.getBoolean("keepScreenOn", d.keepScreenOn),
            orientation = sp.getInt("orientation", d.orientation),
            translator = sp.getInt("translator", d.translator),
            onboarded = sp.getBoolean("onboarded", d.onboarded)
        )
    }

    fun save(s: Settings) {
        sp.edit()
            .putInt("themeMode", s.themeMode)
            .putInt("palette", s.palette)
            .putFloat("fontScale", s.fontScale)
            .putInt("dailyGoal", s.dailyGoal)
            .putInt("frontMode", s.frontMode)
            .putInt("buttonCount", s.buttonCount)
            .putBoolean("showIntervals", s.showIntervals)
            .putInt("maxInterval", s.maxInterval)
            .putBoolean("repeatUnknown", s.repeatUnknown)
            .putBoolean("hardAtEnd", s.hardAtEnd)
            .putBoolean("showTranslations", s.showTranslations)
            .putBoolean("showIpa", s.showIpa)
            .putBoolean("showDefinition", s.showDefinition)
            .putBoolean("showExample", s.showExample)
            .putBoolean("showSynAnt", s.showSynAnt)
            .putFloat("speechRate", s.speechRate)
            .putBoolean("accentUk", s.accentUk)
            .putBoolean("autoPlayOnOpen", s.autoPlayOnOpen)
            .putBoolean("autoPlayOnReveal", s.autoPlayOnReveal)
            .putBoolean("slowOnRepeat", s.slowOnRepeat)
            .putBoolean("ttsWord", s.ttsWord)
            .putBoolean("ttsDefinition", s.ttsDefinition)
            .putBoolean("ttsExample", s.ttsExample)
            .putBoolean("ttsStory", s.ttsStory)
            .putBoolean("storyHighlight", s.storyHighlight)
            .putBoolean("storyTranslation", s.storyTranslation)
            .putFloat("storyFont", s.storyFont)
            .putBoolean("listenWord", s.listenWord)
            .putBoolean("listenDefinition", s.listenDefinition)
            .putBoolean("listenExample", s.listenExample)
            .putInt("listenGapMs", s.listenGapMs)
            .putInt("listenRepeat", s.listenRepeat)
            .putBoolean("listenNextLesson", s.listenNextLesson)
            .putBoolean("listenLoop", s.listenLoop)
            .putBoolean("reminderEnabled", s.reminderEnabled)
            .putInt("reminderHour", s.reminderHour)
            .putInt("reminderMinute", s.reminderMinute)
            .putBoolean("keepScreenOn", s.keepScreenOn)
            .putInt("orientation", s.orientation)
            .putInt("translator", s.translator)
            .putBoolean("onboarded", s.onboarded)
            .apply()
    }

    fun toJson(s: Settings): JSONObject = JSONObject().apply {
        put("themeMode", s.themeMode); put("palette", s.palette); put("fontScale", s.fontScale.toDouble())
        put("dailyGoal", s.dailyGoal); put("frontMode", s.frontMode); put("buttonCount", s.buttonCount)
        put("showIntervals", s.showIntervals); put("maxInterval", s.maxInterval)
        put("repeatUnknown", s.repeatUnknown); put("hardAtEnd", s.hardAtEnd)
        put("showTranslations", s.showTranslations); put("showIpa", s.showIpa)
        put("showDefinition", s.showDefinition); put("showExample", s.showExample); put("showSynAnt", s.showSynAnt)
        put("speechRate", s.speechRate.toDouble()); put("accentUk", s.accentUk)
        put("autoPlayOnOpen", s.autoPlayOnOpen); put("autoPlayOnReveal", s.autoPlayOnReveal)
        put("slowOnRepeat", s.slowOnRepeat); put("storyHighlight", s.storyHighlight)
        put("storyTranslation", s.storyTranslation); put("storyFont", s.storyFont.toDouble())
        put("reminderEnabled", s.reminderEnabled); put("reminderHour", s.reminderHour)
        put("reminderMinute", s.reminderMinute); put("keepScreenOn", s.keepScreenOn)
        put("orientation", s.orientation); put("translator", s.translator)
    }

    fun fromJson(o: JSONObject, base: Settings): Settings = base.copy(
        themeMode = o.optInt("themeMode", base.themeMode),
        palette = o.optInt("palette", base.palette),
        fontScale = o.optDouble("fontScale", base.fontScale.toDouble()).toFloat(),
        dailyGoal = o.optInt("dailyGoal", base.dailyGoal),
        frontMode = o.optInt("frontMode", base.frontMode),
        buttonCount = o.optInt("buttonCount", base.buttonCount),
        showIntervals = o.optBoolean("showIntervals", base.showIntervals),
        maxInterval = o.optInt("maxInterval", base.maxInterval),
        repeatUnknown = o.optBoolean("repeatUnknown", base.repeatUnknown),
        hardAtEnd = o.optBoolean("hardAtEnd", base.hardAtEnd),
        showTranslations = o.optBoolean("showTranslations", base.showTranslations),
        showIpa = o.optBoolean("showIpa", base.showIpa),
        showDefinition = o.optBoolean("showDefinition", base.showDefinition),
        showExample = o.optBoolean("showExample", base.showExample),
        showSynAnt = o.optBoolean("showSynAnt", base.showSynAnt),
        speechRate = o.optDouble("speechRate", base.speechRate.toDouble()).toFloat(),
        accentUk = o.optBoolean("accentUk", base.accentUk),
        autoPlayOnOpen = o.optBoolean("autoPlayOnOpen", base.autoPlayOnOpen),
        autoPlayOnReveal = o.optBoolean("autoPlayOnReveal", base.autoPlayOnReveal),
        slowOnRepeat = o.optBoolean("slowOnRepeat", base.slowOnRepeat),
        storyHighlight = o.optBoolean("storyHighlight", base.storyHighlight),
        storyTranslation = o.optBoolean("storyTranslation", base.storyTranslation),
        storyFont = o.optDouble("storyFont", base.storyFont.toDouble()).toFloat(),
        reminderEnabled = o.optBoolean("reminderEnabled", base.reminderEnabled),
        reminderHour = o.optInt("reminderHour", base.reminderHour),
        reminderMinute = o.optInt("reminderMinute", base.reminderMinute),
        keepScreenOn = o.optBoolean("keepScreenOn", base.keepScreenOn),
        orientation = o.optInt("orientation", base.orientation),
        translator = o.optInt("translator", base.translator)
    )
}

/** Everything the user creates: progress, bookmarks, notes, flashcards, statistics. */
data class UserSnapshot(
    val progress: Map<Int, Sched> = emptyMap(),
    val cardProgress: Map<Int, Sched> = emptyMap(),
    val bookmarks: Map<Int, Long> = emptyMap(),
    val notes: Map<Int, String> = emptyMap(),
    val cards: List<Flashcard> = emptyList(),
    val stats: Map<Long, DayStat> = emptyMap(),
    val quizBest: Map<Int, Int> = emptyMap(),
    val storyQuizBest: Map<Int, Int> = emptyMap(),
    val storyRead: Set<Int> = emptySet(),
    val nextCardId: Int = 1,
    val lastUnit: Int = 1
)

object UserJson {

    private fun schedToJson(s: Sched): JSONObject = JSONObject().apply {
        put("s", s.state); put("i", s.interval); put("e", s.ease.toDouble()); put("d", s.due)
        put("r", s.reps); put("l", s.lapses); put("lr", s.lastRating); put("la", s.last)
        put("f", s.first); put("c", s.correct); put("w", s.wrong)
    }

    private fun schedFromJson(o: JSONObject): Sched = Sched(
        state = o.optInt("s", 0), interval = o.optInt("i", 0),
        ease = o.optDouble("e", 2.5).toFloat(), due = o.optLong("d", 0L),
        reps = o.optInt("r", 0), lapses = o.optInt("l", 0), lastRating = o.optInt("lr", -1),
        last = o.optLong("la", 0L), first = o.optLong("f", 0L),
        correct = o.optInt("c", 0), wrong = o.optInt("w", 0)
    )

    fun toJson(u: UserSnapshot): JSONObject {
        val root = JSONObject()
        root.put("version", 2)
        root.put("progress", JSONObject().apply { u.progress.forEach { (k, v) -> put(k.toString(), schedToJson(v)) } })
        root.put("cardProgress", JSONObject().apply { u.cardProgress.forEach { (k, v) -> put(k.toString(), schedToJson(v)) } })
        root.put("bookmarks", JSONObject().apply { u.bookmarks.forEach { (k, v) -> put(k.toString(), v) } })
        root.put("notes", JSONObject().apply { u.notes.forEach { (k, v) -> put(k.toString(), v) } })
        root.put("cards", JSONArray().apply {
            u.cards.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("front", c.front); put("back", c.back)
                    put("note", c.note); put("created", c.created)
                })
            }
        })
        root.put("stats", JSONObject().apply {
            u.stats.forEach { (k, v) ->
                put(k.toString(), JSONObject().apply {
                    put("r", v.reviews); put("c", v.correct); put("l", v.learned); put("s", v.seconds)
                })
            }
        })
        root.put("quizBest", JSONObject().apply { u.quizBest.forEach { (k, v) -> put(k.toString(), v) } })
        root.put("storyQuizBest", JSONObject().apply { u.storyQuizBest.forEach { (k, v) -> put(k.toString(), v) } })
        root.put("storyRead", JSONArray().apply { u.storyRead.forEach { put(it) } })
        root.put("nextCardId", u.nextCardId)
        root.put("lastUnit", u.lastUnit)
        return root
    }

    fun fromJson(root: JSONObject): UserSnapshot {
        val progress = HashMap<Int, Sched>()
        root.optJSONObject("progress")?.let { o -> o.keys().forEach { k -> o.optJSONObject(k)?.let { progress[k.toInt()] = schedFromJson(it) } } }
        val cardProgress = HashMap<Int, Sched>()
        root.optJSONObject("cardProgress")?.let { o -> o.keys().forEach { k -> o.optJSONObject(k)?.let { cardProgress[k.toInt()] = schedFromJson(it) } } }
        val bookmarks = HashMap<Int, Long>()
        root.optJSONObject("bookmarks")?.let { o -> o.keys().forEach { k -> bookmarks[k.toInt()] = o.optLong(k, 0L) } }
        val notes = HashMap<Int, String>()
        root.optJSONObject("notes")?.let { o -> o.keys().forEach { k -> notes[k.toInt()] = o.optString(k, "") } }
        val cards = ArrayList<Flashcard>()
        root.optJSONArray("cards")?.let { a ->
            for (i in 0 until a.length()) {
                val c = a.getJSONObject(i)
                cards.add(Flashcard(c.getInt("id"), c.optString("front"), c.optString("back"), c.optString("note"), c.optLong("created")))
            }
        }
        val stats = HashMap<Long, DayStat>()
        root.optJSONObject("stats")?.let { o ->
            o.keys().forEach { k ->
                val v = o.getJSONObject(k)
                stats[k.toLong()] = DayStat(v.optInt("r"), v.optInt("c"), v.optInt("l"), v.optInt("s"))
            }
        }
        val quizBest = HashMap<Int, Int>()
        root.optJSONObject("quizBest")?.let { o -> o.keys().forEach { k -> quizBest[k.toInt()] = o.optInt(k) } }
        val storyQuizBest = HashMap<Int, Int>()
        root.optJSONObject("storyQuizBest")?.let { o -> o.keys().forEach { k -> storyQuizBest[k.toInt()] = o.optInt(k) } }
        val storyRead = HashSet<Int>()
        root.optJSONArray("storyRead")?.let { a -> for (i in 0 until a.length()) storyRead.add(a.getInt(i)) }
        return UserSnapshot(
            progress, cardProgress, bookmarks, notes, cards, stats, quizBest, storyQuizBest, storyRead,
            root.optInt("nextCardId", (cards.maxOfOrNull { it.id } ?: 0) + 1),
            root.optInt("lastUnit", 1)
        )
    }
}

/** Writes the user file in the background (debounced). */
class UserStore(context: Context) {
    private val file = File(context.filesDir, "vazhix_user.json")
    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private var pending: Runnable? = null

    fun read(): UserSnapshot = try {
        if (file.exists()) UserJson.fromJson(JSONObject(file.readText(Charsets.UTF_8))) else UserSnapshot()
    } catch (e: Exception) {
        UserSnapshot()
    }

    fun scheduleSave(producer: () -> String) {
        pending?.let { handler.removeCallbacks(it) }
        val r = Runnable {
            val text = producer()
            executor.execute {
                try {
                    val tmp = File(file.parentFile, file.name + ".tmp")
                    tmp.writeText(text, Charsets.UTF_8)
                    if (!tmp.renameTo(file)) {
                        file.writeText(text, Charsets.UTF_8)
                        tmp.delete()
                    }
                } catch (ignored: Exception) {
                }
            }
        }
        pending = r
        handler.postDelayed(r, 400)
    }

    companion object {
        /** Used by the reminder receiver without starting the whole app. */
        fun countDue(context: Context, today: Long): Int = try {
            val f = File(context.filesDir, "vazhix_user.json")
            if (!f.exists()) 0 else {
                val u = UserJson.fromJson(JSONObject(f.readText(Charsets.UTF_8)))
                u.progress.values.count { it.state == Sched.STATE_LEARNING && it.due <= today } +
                    u.cardProgress.values.count { it.state == Sched.STATE_LEARNING && it.due <= today }
            }
        } catch (e: Exception) {
            0
        }
    }
}
