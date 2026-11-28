package com.alisohrabi.vazhix

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.alisohrabi.vazhix.core.Reminder
import com.alisohrabi.vazhix.core.Speaker
import com.alisohrabi.vazhix.core.Srs
import com.alisohrabi.vazhix.core.todayEpoch
import com.alisohrabi.vazhix.data.Content
import com.alisohrabi.vazhix.data.DayStat
import com.alisohrabi.vazhix.data.Flashcard
import com.alisohrabi.vazhix.data.Sched
import com.alisohrabi.vazhix.data.Settings
import com.alisohrabi.vazhix.data.SettingsStore
import com.alisohrabi.vazhix.data.Story
import com.alisohrabi.vazhix.data.UserJson
import com.alisohrabi.vazhix.data.UserSnapshot
import com.alisohrabi.vazhix.data.UserStore
import com.alisohrabi.vazhix.data.Word
import org.json.JSONObject

class AppState(context: Context) {
    val appContext: Context = context.applicationContext

    val words: List<Word> = Content.loadWords(appContext)
    val stories: List<Story> = Content.loadStories(appContext)
    val wordById: Map<Int, Word> = words.associateBy { it.id }
    val units: Map<Int, List<Word>> = words.groupBy { it.unit }
    val unitNumbers: List<Int> = units.keys.sorted()
    val storyByUnit: Map<Int, Story> = stories.associateBy { it.unit }

    private val settingsStore = SettingsStore(appContext)
    private val userStore = UserStore(appContext)
    val speaker = Speaker(appContext)

    var settings by mutableStateOf(settingsStore.load())
        private set

    val progress = mutableStateMapOf<Int, Sched>()
    val cardProgress = mutableStateMapOf<Int, Sched>()
    val bookmarks = mutableStateMapOf<Int, Long>()
    val notes = mutableStateMapOf<Int, String>()
    val cards = mutableStateListOf<Flashcard>()
    val stats = mutableStateMapOf<Long, DayStat>()
    val quizBest = mutableStateMapOf<Int, Int>()
    val storyQuizBest = mutableStateMapOf<Int, Int>()
    val storyRead = mutableStateMapOf<Int, Boolean>()
    private var nextCardId = 1
    var lastUnit by mutableIntStateOf(1)
        private set

    init {
        applySnapshot(userStore.read())
        applySpeakerSettings()
    }

    /* ---------------- persistence ---------------- */

    private fun snapshot(): UserSnapshot = UserSnapshot(
        progress = progress.toMap(), cardProgress = cardProgress.toMap(), bookmarks = bookmarks.toMap(),
        notes = notes.toMap(), cards = cards.toList(), stats = stats.toMap(), quizBest = quizBest.toMap(),
        storyQuizBest = storyQuizBest.toMap(), storyRead = storyRead.keys.toSet(),
        nextCardId = nextCardId, lastUnit = lastUnit
    )

    private fun applySnapshot(u: UserSnapshot) {
        progress.clear(); progress.putAll(u.progress)
        cardProgress.clear(); cardProgress.putAll(u.cardProgress)
        bookmarks.clear(); bookmarks.putAll(u.bookmarks)
        notes.clear(); notes.putAll(u.notes)
        cards.clear(); cards.addAll(u.cards)
        stats.clear(); stats.putAll(u.stats)
        quizBest.clear(); quizBest.putAll(u.quizBest)
        storyQuizBest.clear(); storyQuizBest.putAll(u.storyQuizBest)
        storyRead.clear(); u.storyRead.forEach { storyRead[it] = true }
        nextCardId = u.nextCardId
        lastUnit = u.lastUnit.coerceIn(1, 30)
    }

    private fun persist() {
        userStore.scheduleSave { UserJson.toJson(snapshot()).toString() }
    }

    fun exportBackup(): String {
        val root = JSONObject()
        root.put("app", "Vazhix")
        root.put("created", System.currentTimeMillis())
        root.put("user", UserJson.toJson(snapshot()))
        root.put("settings", settingsStore.toJson(settings))
        return root.toString(2)
    }

    fun importBackup(text: String): Boolean = try {
        val root = JSONObject(text)
        val user = root.optJSONObject("user") ?: root
        applySnapshot(UserJson.fromJson(user))
        root.optJSONObject("settings")?.let { s -> updateSettings { settingsStore.fromJson(s, it) } }
        persist()
        true
    } catch (e: Exception) {
        false
    }

    /* ---------------- settings ---------------- */

    fun updateSettings(transform: (Settings) -> Settings) {
        val old = settings
        val new = transform(old)
        settings = new
        settingsStore.save(new)
        applySpeakerSettings()
        if (old.reminderEnabled != new.reminderEnabled || old.reminderHour != new.reminderHour || old.reminderMinute != new.reminderMinute) {
            if (new.reminderEnabled) Reminder.schedule(appContext, new.reminderHour, new.reminderMinute) else Reminder.cancel(appContext)
        }
    }

    private fun applySpeakerSettings() {
        speaker.rate = settings.speechRate
        speaker.slowOnRepeat = settings.slowOnRepeat
        if (speaker.accentUk != settings.accentUk) speaker.accentUk = settings.accentUk
    }

    /* ---------------- words & progress ---------------- */

    fun today(): Long = todayEpoch()

    fun sched(id: Int): Sched = progress[id] ?: Sched()

    fun stateOf(id: Int): Int = progress[id]?.state ?: Sched.STATE_NEW

    fun rateWord(id: Int, rating: Int, cram: Boolean) {
        val before = sched(id)
        val correct = rating != Srs.AGAIN
        if (!cram) {
            val after = Srs.next(before, rating, today(), settings.maxInterval)
            progress[id] = after
            val learnedNow = before.state == Sched.STATE_NEW && after.state != Sched.STATE_NEW
            record(correct, if (learnedNow) 1 else 0)
        } else {
            record(correct, 0)
        }
        wordById[id]?.let { lastUnit = it.unit }
        persist()
    }

    private fun record(correct: Boolean, learned: Int) {
        val t = today()
        val d = stats[t] ?: DayStat()
        stats[t] = d.copy(reviews = d.reviews + 1, correct = d.correct + if (correct) 1 else 0, learned = d.learned + learned)
    }

    fun addStudySeconds(seconds: Int) {
        if (seconds <= 0) return
        val t = today()
        val d = stats[t] ?: DayStat()
        stats[t] = d.copy(seconds = d.seconds + seconds.coerceAtMost(3 * 3600))
        persist()
    }

    fun resetWord(id: Int) { progress.remove(id); persist() }

    fun ignoreWord(id: Int) {
        val s = sched(id)
        progress[id] = s.copy(state = Sched.STATE_IGNORED, first = if (s.first == 0L) today() else s.first)
        persist()
    }

    fun restoreWord(id: Int) {
        val s = sched(id)
        progress[id] = s.copy(state = Sched.STATE_LEARNING, due = today(), interval = 1)
        persist()
    }

    fun resetUnit(unit: Int) {
        units[unit].orEmpty().forEach { progress.remove(it.id) }
        quizBest.remove(unit); storyQuizBest.remove(unit); storyRead.remove(unit)
        persist()
    }

    fun dueWords(unit: Int? = null): List<Word> {
        val t = today()
        val list = words.filter { w ->
            val s = progress[w.id]
            s != null && s.state == Sched.STATE_LEARNING && s.due <= t && (unit == null || w.unit == unit)
        }
        return if (settings.hardAtEnd) list.sortedBy { -(progress[it.id]?.ease ?: 2.5f) } else list.sortedBy { progress[it.id]?.due ?: 0L }
    }

    fun dueCount(): Int {
        val t = today()
        return progress.values.count { it.state == Sched.STATE_LEARNING && it.due <= t }
    }

    fun dueOn(day: Long): Int = progress.values.count { it.state == Sched.STATE_LEARNING && it.due == day }

    fun newWords(unit: Int): List<Word> = units[unit].orEmpty().filter { stateOf(it.id) == Sched.STATE_NEW }

    fun nextLessonToLearn(): Int = unitNumbers.firstOrNull { newWords(it).isNotEmpty() } ?: lastUnit

    fun learnedToday(): Int = stats[today()]?.learned ?: 0

    fun reviewsToday(): Int = stats[today()]?.reviews ?: 0

    fun unitProgress(unit: Int): Float {
        val list = units[unit].orEmpty()
        if (list.isEmpty()) return 0f
        return list.count { stateOf(it.id) != Sched.STATE_NEW } / list.size.toFloat()
    }

    fun countByState(state: Int): Int =
        if (state == Sched.STATE_NEW) words.count { stateOf(it.id) == Sched.STATE_NEW }
        else progress.values.count { it.state == state }

    fun streak(): Int {
        var day = today()
        if ((stats[day]?.reviews ?: 0) == 0) day -= 1
        var n = 0
        while ((stats[day]?.reviews ?: 0) > 0) { n++; day-- }
        return n
    }

    fun accuracy(): Int {
        val r = stats.values.sumOf { it.reviews }
        val c = stats.values.sumOf { it.correct }
        return if (r == 0) 0 else (c * 100 / r)
    }

    fun totalMinutes(): Int = stats.values.sumOf { it.seconds } / 60

    fun wordsOfKind(kind: Int): List<Word> = words.filter { w ->
        val s = progress[w.id]
        when (kind) {
            KIND_HARD -> s != null && s.state == Sched.STATE_LEARNING && (s.lastRating == Srs.HARD || s.ease < 2.1f)
            KIND_UNKNOWN -> s != null && s.lapses > 0
            KIND_EASY -> s != null && (s.lastRating == Srs.EASY || s.lastRating == Srs.NEVER)
            KIND_IGNORED -> s != null && s.state == Sched.STATE_IGNORED
            KIND_LEARNED -> s != null && s.state == Sched.STATE_LEARNED
            KIND_LEARNING -> s != null && s.state == Sched.STATE_LEARNING
            else -> s == null || s.state == Sched.STATE_NEW
        }
    }

    /* ---------------- bookmarks & notes ---------------- */

    fun isBookmarked(id: Int) = bookmarks.containsKey(id)

    fun toggleBookmark(id: Int) {
        if (bookmarks.containsKey(id)) bookmarks.remove(id) else bookmarks[id] = System.currentTimeMillis()
        persist()
    }

    fun setNote(id: Int, text: String) {
        if (text.isBlank()) notes.remove(id) else notes[id] = text.trim()
        persist()
    }

    fun clearBookmarks() { bookmarks.clear(); persist() }
    fun clearNotes() { notes.clear(); persist() }

    /* ---------------- flashcards ---------------- */

    fun addCard(front: String, back: String, note: String): Int {
        val id = nextCardId++
        cards.add(0, Flashcard(id, front.trim(), back.trim(), note.trim(), System.currentTimeMillis()))
        persist()
        return id
    }

    fun updateCard(id: Int, front: String, back: String, note: String) {
        val i = cards.indexOfFirst { it.id == id }
        if (i >= 0) cards[i] = cards[i].copy(front = front.trim(), back = back.trim(), note = note.trim())
        persist()
    }

    fun deleteCard(id: Int) {
        cards.removeAll { it.id == id }
        cardProgress.remove(id)
        persist()
    }

    fun clearCards() { cards.clear(); cardProgress.clear(); persist() }

    fun resetCardHistory() { cardProgress.clear(); persist() }

    fun rateCard(id: Int, rating: Int) {
        cardProgress[id] = Srs.next(cardProgress[id] ?: Sched(), rating, today(), settings.maxInterval)
        record(rating != Srs.AGAIN, 0)
        persist()
    }

    fun dueCards(): List<Flashcard> {
        val t = today()
        return cards.filter { c ->
            val s = cardProgress[c.id]
            s == null || (s.state == Sched.STATE_LEARNING && s.due <= t)
        }
    }

    fun cardFromWord(w: Word): Int = addCard(w.word, "${w.fa}\n\n${w.definition}", w.example)

    /* ---------------- stories & quizzes ---------------- */

    fun markStoryRead(unit: Int) { storyRead[unit] = true; lastUnit = unit; persist() }

    fun saveQuiz(unit: Int, percent: Int, story: Boolean) {
        val map = if (story) storyQuizBest else quizBest
        if (percent > (map[unit] ?: -1)) map[unit] = percent
        persist()
    }

    fun openUnit(unit: Int) { lastUnit = unit; persist() }

    /* ---------------- reset ---------------- */

    fun resetAllProgress() {
        progress.clear(); stats.clear(); quizBest.clear(); storyQuizBest.clear(); storyRead.clear(); cardProgress.clear()
        persist()
    }

    fun search(query: String): List<Word> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return words.filter {
            it.word.contains(q, true) || it.fa.contains(q) || it.definition.contains(q, true) || it.syn.any { s -> s.contains(q, true) }
        }.sortedBy { if (it.word.startsWith(q, true)) 0 else if (it.word.contains(q, true)) 1 else 2 }
    }

    fun wordOfTheDay(): Word = words[(today() % words.size).toInt().let { if (it < 0) -it else it }]

    companion object {
        const val KIND_HARD = 0
        const val KIND_UNKNOWN = 1
        const val KIND_EASY = 2
        const val KIND_IGNORED = 3
        const val KIND_LEARNED = 4
        const val KIND_LEARNING = 5
        const val KIND_NEW = 6
    }
}
