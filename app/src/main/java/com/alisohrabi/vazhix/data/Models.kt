package com.alisohrabi.vazhix.data

import android.content.Context
import org.json.JSONArray

data class Word(
    val id: Int,
    val unit: Int,
    val book: Int,
    val word: String,
    val ipa: String,
    val fa: String,
    val definition: String,
    val example: String,
    val defFa: String,
    val exFa: String,
    val syn: List<String>,
    val ant: List<String>
)

data class Story(
    val unit: Int,
    val titleEn: String,
    val titleFa: String,
    val en: String,
    val fa: String,
    val sentences: List<String>
)

data class Flashcard(
    val id: Int,
    val front: String,
    val back: String,
    val note: String,
    val created: Long
)

/** Spaced-repetition schedule of one item (word or flashcard). */
data class Sched(
    val state: Int = STATE_NEW,
    val interval: Int = 0,
    val ease: Float = 2.5f,
    val due: Long = 0L,
    val reps: Int = 0,
    val lapses: Int = 0,
    val lastRating: Int = -1,
    val last: Long = 0L,
    val first: Long = 0L,
    val correct: Int = 0,
    val wrong: Int = 0
) {
    companion object {
        const val STATE_NEW = 0
        const val STATE_LEARNING = 1
        const val STATE_LEARNED = 2
        const val STATE_IGNORED = 3
    }
}

data class DayStat(
    val reviews: Int = 0,
    val correct: Int = 0,
    val learned: Int = 0,
    val seconds: Int = 0
)

object Content {

    fun loadWords(context: Context): List<Word> {
        val text = context.assets.open("words.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(text)
        val list = ArrayList<Word>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                Word(
                    id = o.getInt("id"),
                    unit = o.getInt("unit"),
                    book = o.optInt("book", 1),
                    word = o.getString("word"),
                    ipa = o.getString("ipa"),
                    fa = o.getString("fa"),
                    definition = o.getString("definition"),
                    example = o.getString("example"),
                    defFa = o.optString("defFa", ""),
                    exFa = o.optString("exFa", ""),
                    syn = o.optJSONArray("syn").toStringList(),
                    ant = o.optJSONArray("ant").toStringList()
                )
            )
        }
        return list
    }

    fun loadStories(context: Context): List<Story> {
        val text = context.assets.open("stories.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(text)
        val list = ArrayList<Story>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val en = o.getString("en")
            list.add(
                Story(
                    unit = o.getInt("unit"),
                    titleEn = o.getString("titleEn"),
                    titleFa = o.getString("titleFa"),
                    en = en,
                    fa = o.getString("fa"),
                    sentences = splitSentences(en)
                )
            )
        }
        return list
    }

    /** Splits an English paragraph into sentences (keeps "Mr." etc. together). */
    fun splitSentences(text: String): List<String> {
        val raw = text.split(Regex("(?<=[.!?][\"”']?)\\s+(?=[A-Z\"“])"))
        val out = ArrayList<String>()
        for (part in raw) {
            val p = part.trim()
            if (p.isEmpty()) continue
            val prev = out.lastOrNull()
            if (prev != null && (prev.endsWith("Mr.") || prev.endsWith("Mrs.") || prev.endsWith("Dr."))) {
                out[out.size - 1] = "$prev $p"
            } else {
                out.add(p)
            }
        }
        return out
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        val l = ArrayList<String>(length())
        for (i in 0 until length()) l.add(getString(i))
        return l
    }
}
