package com.alisohrabi.vazhix.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisohrabi.vazhix.AppState
import com.alisohrabi.vazhix.data.Sched
import com.alisohrabi.vazhix.data.Word
import com.alisohrabi.vazhix.ui.Nav
import com.alisohrabi.vazhix.ui.Route
import com.alisohrabi.vazhix.ui.components.*
import com.alisohrabi.vazhix.ui.theme.LocalPalette
import com.alisohrabi.vazhix.ui.theme.VColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/* =============================== STORY =============================== */

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StoryScreen(state: AppState, nav: Nav, unit: Int) {
    val story = state.storyByUnit[unit]
    if (story == null) {
        Column(Modifier.fillMaxSize()) { GradientHeader("داستان", onBack = { nav.pop() }); EmptyState("داستانی برای این درس وجود ندارد") }
        return
    }
    val s = state.settings
    val speaker = state.speaker
    val lessonWords = state.units[unit].orEmpty()
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    var current by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var sheetWord by remember { mutableStateOf<Word?>(null) }
    val scope = rememberCoroutineScope()

    fun stopPlay() { job?.cancel(); job = null; speaker.stop(); playing = false }
    fun play(from: Int) {
        job?.cancel()
        playing = true
        job = scope.launch {
            for (i in from until story.sentences.size) {
                current = i
                speaker.speakAwait(story.sentences[i], "s-$unit-$i")
                delay(220)
            }
            playing = false
            current = -1
            state.markStoryRead(unit)
        }
    }
    DisposableEffect(Unit) { onDispose { job?.cancel(); speaker.stop() } }

    val annotated = remember(current, s.storyHighlight, primary) {
        buildAnnotatedString {
            story.sentences.forEachIndexed { i, sentence ->
                val start = length
                append(sentence)
                addStringAnnotation("s", i.toString(), start, length)
                if (i == current) addStyle(SpanStyle(background = primary.copy(alpha = 0.16f)), start, length)
                append(" ")
            }
            if (s.storyHighlight) {
                val full = toAnnotatedString().text
                Regex("[A-Za-z']+").findAll(full).forEach { m ->
                    val w = lessonWords.firstOrNull { matchesWord(m.value, it.word) }
                    if (w != null) {
                        addStyle(SpanStyle(color = primary, fontWeight = FontWeight.Bold), m.range.first, m.range.last + 1)
                        addStringAnnotation("w", w.id.toString(), m.range.first, m.range.last + 1)
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        GradientHeader(
            title = "داستان درس ${unit.fa()}", subtitle = story.titleEn, onBack = { nav.pop() },
            actions = {
                HeaderIcon(Icons.Filled.Translate, "ترجمه") { state.updateSettings { it.copy(storyTranslation = !it.storyTranslation) } }
                HeaderIcon(if (s.storyHighlight) Icons.Filled.Highlight else Icons.Filled.FormatColorReset, "برجسته‌سازی") {
                    state.updateSettings { it.copy(storyHighlight = !it.storyHighlight) }
                }
                HeaderIcon(Icons.Filled.FormatSize, "اندازه متن") {
                    state.updateSettings { it.copy(storyFont = if (it.storyFont >= 24f) 16f else it.storyFont + 2f) }
                }
            }
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text(story.titleFa, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = primary)
                    Ltr { Text(story.titleEn, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth()) }
                    Spacer(Modifier.height(12.dp))
                    Ltr {
                        @Suppress("DEPRECATION")
                        ClickableText(
                            text = annotated,
                            style = TextStyle(fontSize = s.storyFont.sp, lineHeight = (s.storyFont * 1.7f).sp, color = onSurface,
                                fontFamily = MaterialTheme.typography.bodyLarge.fontFamily),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { off ->
                                val w = annotated.getStringAnnotations("w", off, off).firstOrNull()
                                if (w != null) {
                                    val word = state.wordById[w.item.toInt()]
                                    if (word != null) { stopPlay(); sheetWord = word; speaker.speak(word.word, "w-${word.id}") }
                                } else {
                                    annotated.getStringAnnotations("s", off, off).firstOrNull()?.let { a ->
                                        val i = a.item.toInt()
                                        stopPlay(); current = i
                                        if (s.ttsStory) speaker.speak(story.sentences[i], "s-$unit-$i")
                                    }
                                }
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("روی هر جمله بزنید تا پخش شود؛ روی لغات برجستهٔ درس بزنید تا معنی‌شان را ببینید.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            AnimatedVisibility(s.storyTranslation, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                AppCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                    Column(Modifier.padding(18.dp)) {
                        Text("ترجمهٔ داستان", fontWeight = FontWeight.Bold, color = primary)
                        Spacer(Modifier.height(8.dp))
                        Text(story.fa, style = MaterialTheme.typography.bodyLarge, lineHeight = 30.sp)
                    }
                }
            }
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("لغات این درس در داستان", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Ltr {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            lessonWords.forEach { w -> WordChip(w.word, VColors.state(state.stateOf(w.id)).let { if (it == VColors.New) primary else it }) { sheetWord = w; speaker.speak(w.word, "w-${w.id}") } }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { state.markStoryRead(unit) }, Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(if (state.storyRead[unit] == true) Icons.Filled.CheckCircle else Icons.Filled.Done, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.storyRead[unit] == true) "خوانده شد" else "خواندم", fontWeight = FontWeight.Bold)
                }
                GradientButton("تمرین داستان", Icons.Filled.Edit, Modifier.weight(1f)) { stopPlay(); nav.push(Route.Quiz(unit, true)) }
            }
        }
        // ---- player bar
        Surface(tonalElevation = 3.dp, shadowElevation = 10.dp, color = MaterialTheme.colorScheme.surface) {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (playing) "در حال پخش داستان…" else "پخش کامل داستان", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (current >= 0) "جملهٔ ${(current + 1).fa()} از ${story.sentences.size.fa()}" else "${story.sentences.size.fa()} جمله",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { val p = (current - 1).coerceAtLeast(0); play(p) }) { Icon(Icons.Filled.SkipNext, "قبلی") }
                FilledIconButton(onClick = { if (playing) stopPlay() else play(if (current >= 0) current else 0) }, modifier = Modifier.size(56.dp)) {
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "پخش", modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = { val n = (current + 1).coerceAtMost(story.sentences.size - 1); play(n) }) { Icon(Icons.Filled.SkipPrevious, "بعدی") }
            }
        }
    }

    sheetWord?.let { w ->
        ModalBottomSheet(onDismissRequest = { sheetWord = null }) {
            Rtl {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 30.dp)) {
                    WordDetailContent(state, w, compact = true)
                    Spacer(Modifier.height(12.dp))
                    GradientButton("مشاهدهٔ کامل لغت", Icons.Filled.Fullscreen, Modifier.fillMaxWidth()) {
                        sheetWord = null
                        nav.push(Route.Words(lessonWords.map { it.id }, lessonWords.indexOfFirst { it.id == w.id }.coerceAtLeast(0), "درس ${unit.fa()}"))
                    }
                }
            }
        }
    }
}

/* =============================== QUIZ =============================== */

data class Question(
    val word: Word,
    val type: Int,
    val prompt: String,
    val options: List<String>,
    val answer: Int,
    val promptLtr: Boolean,
    val optionsLtr: Boolean
)

object QuizTypes {
    const val MEANING = 0
    const val REVERSE = 1
    const val DEFINITION = 2
    const val CLOZE = 3
    const val TRUE_FALSE = 4
    const val LISTEN = 5
    const val SPELLING = 6
    val names = listOf("معنی لغت", "لغت از معنی", "تعریف", "جای خالی", "درست/غلط", "شنیداری", "املا")
    val hints = listOf(
        "معنی فارسی لغت را انتخاب کنید", "معادل انگلیسی را انتخاب کنید", "این تعریف مربوط به کدام لغت است؟",
        "کدام لغت جای خالی را کامل می‌کند؟", "آیا این معنی درست است؟", "به تلفظ گوش دهید و لغت را انتخاب کنید",
        "لغت را بشنوید و املای آن را بنویسید"
    )
}

private fun buildQuestions(pool: List<Word>, all: List<Word>, types: List<Int>, count: Int): List<Question> {
    if (pool.isEmpty() || types.isEmpty()) return emptyList()
    val others = (pool + all.shuffled().take(40)).distinctBy { it.id }
    fun distractors(w: Word, key: (Word) -> String): List<String> =
        others.filter { it.id != w.id && key(it) != key(w) }.map(key).distinct().shuffled().take(3)

    val list = ArrayList<Question>()
    val words = pool.shuffled().let { if (count > 0) it.take(count) else it }
    for (w in words) {
        val t = types.random()
        val q = when (t) {
            QuizTypes.MEANING -> { val opts = (distractors(w) { it.fa } + w.fa).shuffled(); Question(w, t, w.word, opts, opts.indexOf(w.fa), true, false) }
            QuizTypes.REVERSE -> { val opts = (distractors(w) { it.word } + w.word).shuffled(); Question(w, t, w.fa, opts, opts.indexOf(w.word), false, true) }
            QuizTypes.DEFINITION -> { val opts = (distractors(w) { it.word } + w.word).shuffled(); Question(w, t, blankWord(w.definition, w.word), opts, opts.indexOf(w.word), true, true) }
            QuizTypes.CLOZE -> { val opts = (distractors(w) { it.word } + w.word).shuffled(); Question(w, t, blankWord(w.example, w.word), opts, opts.indexOf(w.word), true, true) }
            QuizTypes.TRUE_FALSE -> {
                val truth = listOf(true, false).random()
                val shown = if (truth) w.fa else distractors(w) { it.fa }.firstOrNull() ?: w.fa
                val correct = shown == w.fa
                Question(w, t, "${w.word}  =  $shown", listOf("درست", "غلط"), if (correct) 0 else 1, false, false)
            }
            QuizTypes.LISTEN -> { val opts = (distractors(w) { it.word } + w.word).shuffled(); Question(w, t, "🔊", opts, opts.indexOf(w.word), false, true) }
            else -> Question(w, QuizTypes.SPELLING, w.fa, emptyList(), -1, false, true)
        }
        list.add(q)
    }
    return list
}

private fun buildStoryQuestions(state: AppState, unit: Int): List<Question> {
    val story = state.storyByUnit[unit] ?: return emptyList()
    val lesson = state.units[unit].orEmpty()
    val used = HashSet<Int>()
    val out = ArrayList<Question>()
    for (sentence in story.sentences) {
        val tokens = Regex("[A-Za-z']+").findAll(sentence).map { it.value }.toList()
        val w = lesson.firstOrNull { lw -> lw.id !in used && tokens.any { matchesWord(it, lw.word) } } ?: continue
        used.add(w.id)
        val opts = (lesson.filter { it.id != w.id }.shuffled().take(3).map { it.word } + w.word).shuffled()
        out.add(Question(w, QuizTypes.CLOZE, blankWord(sentence, w.word), opts, opts.indexOf(w.word), true, true))
    }
    return out
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizScreen(state: AppState, nav: Nav, unit: Int, story: Boolean) {
    val pool = remember(unit) { if (unit == 0) state.words.filter { state.stateOf(it.id) != Sched.STATE_NEW } else state.units[unit].orEmpty() }
    var types by remember { mutableStateOf(listOf(0, 1, 2, 3, 4, 5)) }
    var count by remember { mutableIntStateOf(if (unit == 0) 20 else 0) }
    var questions by remember { mutableStateOf<List<Question>>(if (story) buildStoryQuestions(state, unit) else emptyList()) }
    var runId by remember { mutableIntStateOf(0) }
    val title = when {
        story -> "تمرین داستان درس ${unit.fa()}"
        unit == 0 -> "آزمون لغات آموخته"
        else -> "تمرین لغات درس ${unit.fa()}"
    }

    if (questions.isEmpty()) {
        // ---------------- setup ----------------
        Column(Modifier.fillMaxSize()) {
            GradientHeader(title, subtitle = "انتخاب نوع و تعداد سؤال", onBack = { nav.pop() })
            if (pool.size < 4) {
                EmptyState("لغات کافی وجود ندارد", "برای آزمون حداقل ۴ لغت آموخته لازم است. ابتدا چند لغت یاد بگیرید.", Icons.Filled.Extension)
                return@Column
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("نوع سؤال‌ها", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuizTypes.names.forEachIndexed { i, n ->
                                Pill(n, i in types) { types = if (i in types) (types - i).ifEmpty { listOf(i) } else types + i }
                            }
                        }
                    }
                }
                AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("تعداد سؤال", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(10 to "۱۰", 20 to "۲۰", 0 to "همه (${pool.size.fa()})").forEach { (v, l) -> Pill(l, count == v) { count = v } }
                        }
                    }
                }
                val best = if (unit > 0) state.quizBest[unit] else null
                if (best != null) InfoBanner("بهترین نمرهٔ شما در این تمرین: ${best.fa()}٪", VColors.Good)
            }
            GradientButton("شروع تمرین", Icons.Filled.PlayArrow, Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                questions = buildQuestions(pool, state.words, types, count)
                runId++
            }
        }
    } else {
        key(runId) {
            QuizRunner(state, title, questions, onExit = { nav.pop() }, onFinish = { pct -> if (unit > 0) state.saveQuiz(unit, pct, story) },
                onRetry = { wrongQs -> questions = wrongQs; runId++ },
                onNew = { questions = if (story) buildStoryQuestions(state, unit) else buildQuestions(pool, state.words, types, count); runId++ })
        }
    }
}

@Composable
private fun QuizRunner(
    state: AppState,
    title: String,
    questions: List<Question>,
    onExit: () -> Unit,
    onFinish: (Int) -> Unit,
    onRetry: (List<Question>) -> Unit,
    onNew: () -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var typed by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    val wrong = remember { mutableStateListOf<Question>() }
    var done by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val speaker = state.speaker
    val palette = LocalPalette.current

    if (done) {
        val pct = correctCount * 100 / questions.size.coerceAtLeast(1)
        LaunchedEffect(Unit) { onFinish(pct) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(24.dp))
            ProgressRing(pct / 100f, size = 150.dp, stroke = 14.dp, color = if (pct >= 70) VColors.Easy else if (pct >= 40) VColors.Hard else VColors.Again) {
                Text("${pct.fa()}٪", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(14.dp))
            Text(if (pct >= 90) "فوق‌العاده! 🏆" else if (pct >= 70) "خیلی خوب! 🎯" else if (pct >= 40) "بد نبود، باز هم تمرین کن 💪" else "نیاز به مرور بیشتر 📚",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text("${correctCount.fa()} پاسخ درست از ${questions.size.fa()} سؤال", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            if (wrong.isNotEmpty()) {
                AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("پاسخ‌های اشتباه", fontWeight = FontWeight.Bold, color = VColors.Again)
                        wrong.distinctBy { it.word.id }.forEach { q ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(q.word.word, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(q.word.fa, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                GradientButton("تمرین مجدد سؤالات اشتباه", Icons.Filled.Replay, Modifier.fillMaxWidth()) { onRetry(wrong.toList()) }
                Spacer(Modifier.height(10.dp))
            }
            OutlinedButton(onClick = onNew, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp)) { Text("شروع جدید", fontWeight = FontWeight.Bold) }
            TextButton(onClick = onExit, Modifier.fillMaxWidth()) { Text("بازگشت") }
        }
        return
    }

    val q = questions[index]
    LaunchedEffect(index) {
        selected = null; typed = ""; checked = false
        if (q.type == QuizTypes.LISTEN || q.type == QuizTypes.SPELLING) speaker.speak(q.word.word, "q-${q.word.id}")
    }

    fun check(choice: Int?) {
        if (checked) return
        val ok = if (q.type == QuizTypes.SPELLING) typed.trim().equals(q.word.word, ignoreCase = true) else choice == q.answer
        selected = choice
        checked = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (ok) correctCount++ else wrong.add(q)
        if (q.type != QuizTypes.LISTEN) speaker.speak(q.word.word, "q-${q.word.id}")
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit) { Icon(Icons.Filled.Close, "بستن") }
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("سؤال ${(index + 1).fa()} از ${questions.size.fa()}  •  ✓ ${correctCount.fa()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LinearBar(index / questions.size.toFloat(), Modifier.padding(horizontal = 20.dp), height = 6.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MiniTag(QuizTypes.names[q.type], palette.primary)
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(palette.brush).padding(22.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(QuizTypes.hints[q.type], color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    if (q.type == QuizTypes.LISTEN || q.type == QuizTypes.SPELLING) {
                        FilledIconButton(onClick = { speaker.speak(q.word.word, "q-${q.word.id}") }, modifier = Modifier.size(72.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = palette.primary)) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, "پخش", modifier = Modifier.size(36.dp))
                        }
                        if (q.type == QuizTypes.SPELLING) {
                            Spacer(Modifier.height(10.dp))
                            Text(q.prompt, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    } else {
                        val content: @Composable () -> Unit = {
                            Text(q.prompt, color = Color.White, fontSize = if (q.prompt.length > 40) 19.sp else 28.sp, fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center, lineHeight = if (q.prompt.length > 40) 30.sp else 38.sp, modifier = Modifier.fillMaxWidth())
                        }
                        if (q.promptLtr) Ltr(content) else content()
                    }
                }
            }
            if (q.type == QuizTypes.SPELLING) {
                Ltr {
                    OutlinedTextField(
                        value = typed, onValueChange = { if (!checked) typed = it }, singleLine = true,
                        placeholder = { Text("Type the word…") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                    )
                }
                if (checked) {
                    val ok = typed.trim().equals(q.word.word, true)
                    InfoBanner(if (ok) "درست است! ✓" else "پاسخ صحیح: ${q.word.word}", if (ok) VColors.Easy else VColors.Again)
                }
            } else {
                q.options.forEachIndexed { i, opt ->
                    val isAnswer = i == q.answer
                    val isSel = selected == i
                    val color = when {
                        checked && isAnswer -> VColors.Easy
                        checked && isSel -> VColors.Again
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    val bg = when {
                        checked && isAnswer -> VColors.Easy.copy(alpha = 0.12f)
                        checked && isSel -> VColors.Again.copy(alpha = 0.12f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg).border(1.5.dp, color, RoundedCornerShape(18.dp))
                            .clickable(enabled = !checked) { check(i) }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                            Text((i + 1).fa(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(opt, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                        if (checked && isAnswer) Icon(Icons.Filled.CheckCircle, null, tint = VColors.Easy)
                        if (checked && isSel && !isAnswer) Icon(Icons.Filled.Cancel, null, tint = VColors.Again)
                    }
                }
            }
            if (checked) {
                AppCard(Modifier.fillMaxWidth().animateContentSize()) {
                    Column(Modifier.padding(16.dp)) {
                        Ltr {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(q.word.word, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge, color = palette.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("/${q.word.ipa}/", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(q.word.fa, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Ltr { Text(highlightWords(q.word.example, listOf(q.word.word), palette.primary), modifier = Modifier.fillMaxWidth()) }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
            if (!checked) {
                if (q.type == QuizTypes.SPELLING) GradientButton("بررسی پاسخ", Icons.Filled.Check, Modifier.fillMaxWidth(), enabled = typed.isNotBlank()) { check(null) }
            } else {
                GradientButton(if (index + 1 >= questions.size) "مشاهدهٔ نتیجه" else "سؤال بعدی", Icons.AutoMirrored.Filled.ArrowForward, Modifier.fillMaxWidth()) {
                    if (index + 1 >= questions.size) done = true else index++
                }
            }
        }
    }
}

/* =============================== LISTEN =============================== */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListenScreen(state: AppState, nav: Nav, unit: Int) {
    val s = state.settings
    val speaker = state.speaker
    var currentUnit by remember { mutableIntStateOf(unit) }
    var idx by remember { mutableIntStateOf(0) }
    var part by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val words = state.units[currentUnit].orEmpty()
    val w = words.getOrNull(idx)
    val palette = LocalPalette.current

    fun stop() { job?.cancel(); job = null; speaker.stop(); playing = false; part = -1 }
    fun play() {
        job?.cancel()
        playing = true
        job = scope.launch {
            var u = currentUnit
            while (true) {
                val list = state.units[u].orEmpty()
                var i = idx
                while (i < list.size) {
                    idx = i
                    val word = list[i]
                    val st = state.settings
                    repeat(st.listenRepeat.coerceIn(1, 3)) {
                        if (st.listenWord) { part = 0; speaker.speakAwait(word.word, "lw-${word.id}"); delay(st.listenGapMs.toLong()) }
                        if (st.listenDefinition) { part = 1; speaker.speakAwait(word.definition, "ld-${word.id}"); delay(st.listenGapMs.toLong()) }
                        if (st.listenExample) { part = 2; speaker.speakAwait(word.example, "le-${word.id}"); delay(st.listenGapMs.toLong()) }
                        if (!st.listenWord && !st.listenDefinition && !st.listenExample) { part = 0; speaker.speakAwait(word.word, "lw-${word.id}"); delay(500) }
                    }
                    i++
                }
                idx = 0
                val st = state.settings
                if (st.listenNextLesson && u < 30) { u++; currentUnit = u }
                else if (!st.listenLoop) break
            }
            playing = false
            part = -1
        }
    }
    DisposableEffect(Unit) { onDispose { job?.cancel(); speaker.stop() } }

    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(1f, if (playing) 1.06f else 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "scale")

    Column(Modifier.fillMaxSize()) {
        GradientHeader("پخش صوتی درس ${currentUnit.fa()}", subtitle = "گوش دادن به لغات، تعریف‌ها و مثال‌ها", onBack = { stop(); nav.pop() })
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(220.dp).scale(scale).clip(CircleShape).background(palette.brush),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                            Text(w?.word ?: "", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                            if (w != null) Text("/${w.ipa}/", color = Color.White.copy(alpha = 0.85f))
                            Spacer(Modifier.height(6.dp))
                            Text(w?.fa ?: "", color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        when (part) { 0 -> "🔊 لغت"; 1 -> "💡 تعریف"; 2 -> "✍️ مثال"; else -> "آماده پخش" } + "   •   ${(idx + 1).fa()} از ${words.size.fa()}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge
                    )
                    if (w != null && part >= 1) {
                        Spacer(Modifier.height(8.dp))
                        Ltr {
                            Text(highlightWords(if (part == 1) w.definition else w.example, listOf(w.word), palette.primary),
                                textAlign = TextAlign.Center, fontSize = 17.sp, lineHeight = 26.sp, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        FilledTonalIconButton(onClick = { val was = playing; stop(); idx = (idx - 1).coerceAtLeast(0); if (was) play() }, Modifier.size(54.dp)) {
                            Icon(Icons.Filled.SkipNext, "قبلی")
                        }
                        FilledIconButton(onClick = { if (playing) stop() else play() }, Modifier.size(78.dp)) {
                            Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "پخش", Modifier.size(40.dp))
                        }
                        FilledTonalIconButton(onClick = { val was = playing; stop(); idx = (idx + 1).coerceAtMost(words.size - 1); if (was) play() }, Modifier.size(54.dp)) {
                            Icon(Icons.Filled.SkipPrevious, "بعدی")
                        }
                    }
                }
            }
            item {
                AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("تنظیمات پخش", fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill("لغت", s.listenWord) { state.updateSettings { it.copy(listenWord = !it.listenWord) } }
                            Pill("تعریف", s.listenDefinition) { state.updateSettings { it.copy(listenDefinition = !it.listenDefinition) } }
                            Pill("مثال", s.listenExample) { state.updateSettings { it.copy(listenExample = !it.listenExample) } }
                        }
                        Text("تعداد تکرار هر لغت", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..3).forEach { n -> Pill("${n.fa()} بار", s.listenRepeat == n) { state.updateSettings { it.copy(listenRepeat = n) } } }
                        }
                        Text("مکث بین بخش‌ها: ${"%.1f".format(s.listenGapMs / 1000f)} ثانیه", style = MaterialTheme.typography.labelLarge)
                        Slider(value = s.listenGapMs.toFloat(), onValueChange = { v -> state.updateSettings { it.copy(listenGapMs = v.toInt()) } }, valueRange = 200f..3000f)
                        Text("سرعت پخش: ${(s.speechRate * 100).toInt().fa()}٪", style = MaterialTheme.typography.labelLarge)
                        Slider(value = s.speechRate, onValueChange = { v -> state.updateSettings { it.copy(speechRate = v) } }, valueRange = 0.4f..1.5f)
                        SwitchLine("پخش درس بعد، در انتها", s.listenNextLesson) { v -> state.updateSettings { it.copy(listenNextLesson = v) } }
                        SwitchLine("تکرار پخش درس، بعد از اتمام", s.listenLoop) { v -> state.updateSettings { it.copy(listenLoop = v) } }
                    }
                }
            }
            item { SectionTitle("لغات درس ${currentUnit.fa()}") }
            itemsIndexed(words, key = { _, x -> x.id }) { i, x ->
                val active = i == idx
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                        .clickable { val was = playing; stop(); idx = i; if (was) play() else speaker.speak(x.word, "w-${x.id}") }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text((i + 1).fa(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(28.dp))
                    Text(x.word, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(x.fa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            item { BottomSpace() }
        }
    }
}

@Composable
fun SwitchLine(title: String, checked: Boolean, subtitle: String? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
