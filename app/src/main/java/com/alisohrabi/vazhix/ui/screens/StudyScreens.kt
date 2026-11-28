package com.alisohrabi.vazhix.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisohrabi.vazhix.AppState
import com.alisohrabi.vazhix.core.Srs
import com.alisohrabi.vazhix.data.Sched
import com.alisohrabi.vazhix.data.Word
import com.alisohrabi.vazhix.ui.Nav
import com.alisohrabi.vazhix.ui.Route
import com.alisohrabi.vazhix.ui.StudyMode
import com.alisohrabi.vazhix.ui.components.*
import com.alisohrabi.vazhix.ui.theme.LocalPalette
import com.alisohrabi.vazhix.ui.theme.VColors
import kotlinx.coroutines.launch

/* ----------------------------- helpers ----------------------------- */

fun copyText(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Vazhix", text))
    Toast.makeText(context, "«$text» کپی شد", Toast.LENGTH_SHORT).show()
}

fun shareText(context: Context, text: String) {
    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(i, "اشتراک‌گذاری").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "مرورگری پیدا نشد", Toast.LENGTH_SHORT).show()
    }
}

fun openTranslator(context: Context, text: String, mode: Int) {
    when (mode) {
        1 -> openUrl(context, "https://dictionary.cambridge.org/dictionary/english/" + Uri.encode(text.lowercase()))
        2 -> copyText(context, text)
        else -> {
            val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                .setPackage("com.google.android.apps.translate").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                openUrl(context, "https://translate.google.com/?sl=en&tl=fa&text=" + Uri.encode(text))
            }
        }
    }
}

fun shareWord(context: Context, w: Word) {
    shareText(context, "📘 ${w.word}  /${w.ipa}/\n🇮🇷 ${w.fa}\n\n💡 ${w.definition}\n✍️ ${w.example}\n\n— از اپ واژیکس | ۴۰۰۰ واژهٔ ضروری")
}

/* ----------------------------- flip card ----------------------------- */

@Composable
fun FlipCard(
    revealed: Boolean,
    onFlip: () -> Unit,
    modifier: Modifier = Modifier,
    front: @Composable BoxScope.() -> Unit,
    back: @Composable BoxScope.() -> Unit
) {
    val rotation by animateFloatAsState(if (revealed) 180f else 0f, tween(480), label = "flip")
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier
            .graphicsLayer { rotationY = rotation; cameraDistance = 14f * density }
            .clip(shape)
            .then(
                if (rotation <= 90f) Modifier.background(palette.brush)
                else Modifier.background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            )
            .clickable(enabled = !revealed) { onFlip() }
    ) {
        if (rotation <= 90f) {
            front()
        } else {
            Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) { back() }
        }
    }
}

/* ----------------------------- study session ----------------------------- */

@Composable
fun StudyScreen(state: AppState, nav: Nav, mode: Int, ids: List<Int>, title: String) {
    val settings = state.settings
    val isCards = mode == StudyMode.CARDS
    val queue = remember { mutableStateListOf<Int>().apply { addAll(ids) } }
    val seen = remember { mutableStateMapOf<Int, Boolean>() }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    val counts = remember { mutableStateMapOf<Int, Int>() }
    val wrong = remember { mutableStateListOf<Int>() }
    val start = remember { System.currentTimeMillis() }
    val haptic = LocalHapticFeedback.current
    val speaker = state.speaker

    DisposableEffect(Unit) {
        onDispose { state.addStudySeconds(((System.currentTimeMillis() - start) / 1000).toInt()) }
    }

    if (queue.isEmpty()) {
        Column(Modifier.fillMaxSize()) {
            GradientHeader(title, onBack = { nav.pop() })
            EmptyState("موردی برای مطالعه نیست", "همهٔ موارد این بخش انجام شده است.", Icons.Filled.CheckCircle)
        }
        return
    }

    if (finished) {
        SessionSummary(state, nav, mode, counts, wrong.toList(), ((System.currentTimeMillis() - start) / 1000).toInt(), queue.size)
        return
    }

    val key = queue[index.coerceIn(0, queue.size - 1)]
    val word = if (!isCards) state.wordById[key] else null
    val card = if (isCards) state.cards.firstOrNull { it.id == key } else null

    LaunchedEffect(index) {
        revealed = false
        if (word != null && settings.autoPlayOnOpen && settings.ttsWord && settings.frontMode <= 1) {
            speaker.speak(word.word, "w-${word.id}")
        }
    }
    LaunchedEffect(revealed) {
        if (revealed && word != null && settings.autoPlayOnReveal && settings.ttsWord && !(settings.autoPlayOnOpen && settings.frontMode <= 1)) {
            speaker.speak(word.word, "w-${word.id}")
        }
    }

    fun rate(r: Int) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val again = seen[key] == true
        if (isCards) {
            if (!again) state.rateCard(key, r)
        } else {
            state.rateWord(key, r, cram = mode == StudyMode.CRAM || again)
        }
        seen[key] = true
        counts[r] = (counts[r] ?: 0) + 1
        if (r == Srs.AGAIN) {
            if (!wrong.contains(key)) wrong.add(key)
            if (settings.repeatUnknown) queue.add(key)
        }
        if (index + 1 >= queue.size) finished = true else index += 1
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // ---- top bar
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { nav.pop() }) { Icon(Icons.Filled.Close, "بستن") }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${(index + 1).fa()} از ${queue.size.fa()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (word != null) {
                IconButton(onClick = { state.toggleBookmark(word.id) }) {
                    Icon(if (state.isBookmarked(word.id)) Icons.Filled.Star else Icons.Filled.StarBorder, "نشان کردن",
                        tint = if (state.isBookmarked(word.id)) VColors.Gold else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { speaker.speak(word.word, "w-${word.id}") }) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, "تلفظ", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        LinearBar(index / queue.size.toFloat(), Modifier.padding(horizontal = 20.dp), height = 6.dp)
        Spacer(Modifier.height(12.dp))

        // ---- card
        FlipCard(
            revealed = revealed,
            onFlip = { revealed = true },
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            front = {
                Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    if (word != null) WordFront(state, word) else if (card != null) {
                        Text(card.front, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("آیا معنی‌اش را می‌دانی؟ روی کارت بزن", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            },
            back = {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                    if (word != null) WordDetailContent(state, word, compact = true)
                    else if (card != null) {
                        Text(card.front, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text(card.back, style = MaterialTheme.typography.titleMedium)
                        if (card.note.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(card.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        )

        // ---- bottom controls
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
            if (!revealed) {
                GradientButton("نمایش پاسخ", Icons.Filled.Visibility, Modifier.fillMaxWidth()) { revealed = true }
            } else {
                val sched = if (isCards) (state.cardProgress[key] ?: Sched()) else state.sched(key)
                val showIntervals = settings.showIntervals && mode != StudyMode.CRAM && seen[key] != true
                Text("چقدر خوب به خاطر آوردی؟", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Srs.buttons(settings.buttonCount).forEach { r ->
                        RatingButton(
                            r, if (showIntervals) daysLabel(Srs.preview(sched, r, settings.maxInterval)) else null, Modifier.weight(1f)
                        ) { rate(r) }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordFront(state: AppState, word: Word) {
    val s = state.settings
    when (s.frontMode) {
        2 -> {
            Text("معادل انگلیسی این واژه؟", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(12.dp))
            Text(word.fa, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, lineHeight = 44.sp)
        }
        3 -> {
            Text("کدام واژه؟", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(12.dp))
            Ltr { Text(blankWord(word.definition, word.word), color = Color.White, fontSize = 22.sp, textAlign = TextAlign.Center, lineHeight = 32.sp, modifier = Modifier.fillMaxWidth()) }
        }
        4 -> {
            Text("جای خالی را کامل کن", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(12.dp))
            Ltr { Text(blankWord(word.example, word.word), color = Color.White, fontSize = 22.sp, textAlign = TextAlign.Center, lineHeight = 32.sp, modifier = Modifier.fillMaxWidth()) }
        }
        else -> {
            Text("درس ${word.unit.fa()}", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(10.dp))
            Ltr {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(word.word, color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { state.speaker.speak(word.word, "w-${word.id}") }.padding(horizontal = 12.dp))
                    if (s.frontMode == 0 && s.showIpa) Text("/${word.ipa}/", color = Color.White.copy(alpha = 0.9f), fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
private fun RatingButton(rating: Int, sub: String?, modifier: Modifier, onClick: () -> Unit) {
    val c = VColors.rating(rating)
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(c.copy(alpha = 0.14f)).border(1.dp, c.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clickable { onClick() }.padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(Srs.label(rating), color = c, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        if (sub != null) Text(sub, color = c.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun SessionSummary(state: AppState, nav: Nav, mode: Int, counts: Map<Int, Int>, wrong: List<Int>, seconds: Int, total: Int) {
    val reviewed = counts.values.sum()
    val correct = reviewed - (counts[Srs.AGAIN] ?: 0)
    val pct = if (reviewed == 0) 0 else correct * 100 / reviewed
    val palette = LocalPalette.current
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(30.dp))
        AnimatedVisibility(show, enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 3 }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ProgressRing(pct / 100f, size = 150.dp, stroke = 14.dp, color = palette.primary) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${pct.fa()}٪", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = palette.primary)
                        Text("دقت", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(if (pct >= 80) "عالی بود! 🎉" else if (pct >= 50) "خوب پیش رفتی! 💪" else "ادامه بده، تکرار کلید یادگیری است 🌱",
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text("${reviewed.fa()} مرور • ${(seconds / 60).fa()} دقیقه و ${(seconds % 60).fa()} ثانیه",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(20.dp))
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Srs.AGAIN, Srs.HARD, Srs.GOOD, Srs.EASY, Srs.NEVER).forEach { r ->
                    val n = counts[r] ?: 0
                    if (n > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(VColors.rating(r)))
                            Spacer(Modifier.width(8.dp))
                            Text(Srs.label(r), Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            Text(n.fa(), fontWeight = FontWeight.ExtraBold, color = VColors.rating(r))
                        }
                        LinearBar(n / reviewed.coerceAtLeast(1).toFloat(), color = VColors.rating(r), height = 6.dp)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        if (wrong.isNotEmpty() && mode != StudyMode.CARDS) {
            GradientButton("تمرین مجدد لغاتی که بلد نبودید (${wrong.size.fa()})", Icons.Filled.Replay, Modifier.fillMaxWidth()) {
                nav.replace(Route.Study(StudyMode.CRAM, wrong, "تمرین لغات سخت"))
            }
            Spacer(Modifier.height(10.dp))
        }
        if (mode == StudyMode.LEARN) {
            OutlinedButton(onClick = { nav.pop(); startLearning(state, nav, state.nextLessonToLearn()) },
                Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp)) { Text("یادگیری لغات بیشتر", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(10.dp))
        }
        TextButton(onClick = { nav.pop() }, Modifier.fillMaxWidth()) { Text("پایان و بازگشت", fontWeight = FontWeight.Bold) }
    }
}

/* ----------------------------- word detail ----------------------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDetailContent(state: AppState, word: Word, compact: Boolean = false) {
    val s = state.settings
    val speaker = state.speaker
    val palette = LocalPalette.current
    val wId = "w-${word.id}"
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // hero
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(palette.brush).padding(20.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Ltr {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(word.word, color = Color.White, fontSize = if (compact) 34.sp else 40.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { speaker.speak(word.word, wId) }.padding(horizontal = 10.dp))
                        if (s.showIpa) Text("/${word.ipa}/", color = Color.White.copy(alpha = 0.9f), fontSize = 18.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(word.fa, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 32.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroChip(if (speaker.speakingId == wId) Icons.Filled.GraphicEq else Icons.AutoMirrored.Filled.VolumeUp, "تلفظ") { speaker.speak(word.word, wId) }
                    HeroChip(Icons.Filled.SlowMotionVideo, "آهسته") { speaker.speak(word.word, wId, slow = true) }
                }
            }
        }
        if (s.showDefinition) {
            SentenceCard("Definition • تعریف", Icons.Filled.Lightbulb, Color(0xFF0EA5E9), word.definition, if (s.showTranslations) word.defFa else null,
                word.word, speaker.speakingId == "d-${word.id}") { if (s.ttsDefinition) speaker.speak(word.definition, "d-${word.id}") }
        }
        if (s.showExample) {
            SentenceCard("Example • مثال", Icons.Filled.FormatQuote, Color(0xFF10B981), word.example, if (s.showTranslations) word.exFa else null,
                word.word, speaker.speakingId == "e-${word.id}") { if (s.ttsExample) speaker.speak(word.example, "e-${word.id}") }
        }
        if (s.showSynAnt && (word.syn.isNotEmpty() || word.ant.isNotEmpty())) {
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("مترادف و متضاد", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Ltr {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            word.syn.forEach { w -> WordChip("≈ $w", VColors.Easy) { speaker.speak(w, "syn-$w") } }
                            word.ant.forEach { w -> WordChip("≠ $w", VColors.Again) { speaker.speak(w, "ant-$w") } }
                        }
                    }
                }
            }
        }
        val note = state.notes[word.id]
        if (!note.isNullOrBlank()) {
            AppCard(Modifier.fillMaxWidth(), color = VColors.Gold.copy(alpha = 0.10f), border = VColors.Gold.copy(alpha = 0.4f)) {
                Column(Modifier.padding(16.dp)) {
                    Text("📝 یادداشت من", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(note, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun HeroChip(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.22f)).clickable { onClick() }.padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun WordChip(text: String, color: Color, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.12f)).clickable { onClick() }.padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(text, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SentenceCard(title: String, icon: ImageVector, accent: Color, en: String, fa: String?, word: String, speaking: Boolean, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), onClick = onClick, border = if (speaking) accent else null) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon, accent, 34.dp)
                Spacer(Modifier.width(10.dp))
                Text(title, Modifier.weight(1f), color = accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Icon(if (speaking) Icons.Filled.GraphicEq else Icons.AutoMirrored.Filled.VolumeUp, "پخش", tint = accent)
            }
            Spacer(Modifier.height(10.dp))
            Ltr {
                Text(highlightWords(en, listOf(word), accent), fontSize = 18.sp, lineHeight = 28.sp, modifier = Modifier.fillMaxWidth())
            }
            if (!fa.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(fa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 24.sp)
            }
        }
    }
}

/* ----------------------------- word pager ----------------------------- */

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WordPagerScreen(state: AppState, nav: Nav, ids: List<Int>, start: Int, title: String) {
    val words = remember(ids) { ids.mapNotNull { state.wordById[it] } }
    if (words.isEmpty()) {
        Column(Modifier.fillMaxSize()) {
            GradientHeader(title, onBack = { nav.pop() })
            EmptyState("لغتی برای نمایش نیست")
        }
        return
    }
    val pager = rememberPagerState(initialPage = start.coerceIn(0, words.size - 1)) { words.size }
    val scope = rememberCoroutineScope()
    val page = pager.currentPage.coerceIn(0, words.size - 1)
    val current = words[page]
    val context = LocalContext.current

    LaunchedEffect(page) {
        state.openUnit(words[page].unit)
        if (state.settings.autoPlayOnOpen && state.settings.ttsWord) state.speaker.speak(words[page].word, "w-${words[page].id}")
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${(page + 1).fa()} از ${words.size.fa()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { shareWord(context, current) }) { Icon(Icons.Filled.Share, "اشتراک‌گذاری") }
            IconButton(onClick = { state.toggleBookmark(current.id) }) {
                Icon(if (state.isBookmarked(current.id)) Icons.Filled.Star else Icons.Filled.StarBorder, "نشان کردن",
                    tint = if (state.isBookmarked(current.id)) VColors.Gold else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LinearBar((page + 1f) / words.size, Modifier.padding(horizontal = 20.dp), height = 4.dp)
        Ltr {
            HorizontalPager(state = pager, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 14.dp), pageSpacing = 10.dp) { i ->
                Rtl {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
                        WordDetailContent(state, words[i])
                        Spacer(Modifier.height(12.dp))
                        WordStatusCard(state, words[i])
                        Spacer(Modifier.height(12.dp))
                        WordActions(state, nav, words[i])
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { scope.launch { pager.animateScrollToPage(page - 1) } }, enabled = page > 0,
                    modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null); Text("قبلی")
                }
                Button(onClick = { scope.launch { pager.animateScrollToPage(page + 1) } }, enabled = page < words.size - 1,
                    modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(16.dp)) {
                    Text("بعدی"); Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
            }
        }
    }
}

@Composable
private fun WordStatusCard(state: AppState, word: Word) {
    val s = state.sched(word.id)
    val today = state.today()
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StateDot(s.state, 12.dp)
                Spacer(Modifier.width(8.dp))
                Text("وضعیت: ${stateLabel(s.state)}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (s.state == Sched.STATE_LEARNING) {
                    val d = (s.due - today).toInt()
                    MiniTag(if (d <= 0) "آمادهٔ مرور" else "مرور بعدی: ${daysLabel(d)}", if (d <= 0) VColors.Hard else VColors.Good)
                }
            }
            if (s.reps > 0) {
                Spacer(Modifier.height(10.dp))
                Row {
                    MiniStat("تعداد مرور", s.reps.fa(), Modifier.weight(1f))
                    MiniStat("درست", s.correct.fa(), Modifier.weight(1f))
                    MiniStat("اشتباه", s.wrong.fa(), Modifier.weight(1f))
                    MiniStat("فاصله", daysLabel(s.interval), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordActions(state: AppState, nav: Nav, word: Word) {
    val context = LocalContext.current
    var noteDialog by remember { mutableStateOf(false) }
    var resetDialog by remember { mutableStateOf(false) }
    val st = state.stateOf(word.id)
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("امکانات لغت", fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionChip(Icons.Filled.Edit, if (state.notes[word.id].isNullOrBlank()) "افزودن یادداشت" else "ویرایش یادداشت") { noteDialog = true }
                ActionChip(Icons.Filled.Style, "ساخت فلش‌کارت") { state.cardFromWord(word); Toast.makeText(context, "به فلش‌کارت‌ها اضافه شد", Toast.LENGTH_SHORT).show() }
                ActionChip(Icons.Filled.Translate, "مترجم") { openTranslator(context, word.word, 0) }
                ActionChip(Icons.Filled.Language, "دیکشنری آنلاین") { openTranslator(context, word.word, 1) }
                ActionChip(Icons.Filled.ContentCopy, "کپی") { copyText(context, word.word) }
                ActionChip(Icons.Filled.Share, "اشتراک") { shareWord(context, word) }
                ActionChip(Icons.Filled.School, "مطالعه کارتی") { nav.push(Route.Study(StudyMode.CRAM, listOf(word.id), word.word)) }
                if (st == Sched.STATE_IGNORED) {
                    ActionChip(Icons.Filled.Restore, "بازگرداندن به چرخه") { state.restoreWord(word.id) }
                } else {
                    ActionChip(Icons.Filled.DoneAll, "بلدم، دیگر نشان نده") { state.ignoreWord(word.id) }
                }
                if (st != Sched.STATE_NEW) ActionChip(Icons.Filled.Refresh, "بازنشانی پیشرفت") { resetDialog = true }
            }
        }
    }
    if (noteDialog) {
        TextInputDialog("یادداشت برای «${word.word}»", state.notes[word.id] ?: "", "یادداشت، نکته یا جملهٔ خودتان…",
            onSave = { state.setNote(word.id, it) }, onDismiss = { noteDialog = false })
    }
    if (resetDialog) {
        ConfirmDialog("بازنشانی پیشرفت", "این لغت از چرخهٔ تکرار حذف و دوباره «جدید» می‌شود.", "بازنشانی", true,
            onConfirm = { state.resetWord(word.id) }, onDismiss = { resetDialog = false })
    }
}

@Composable
fun ActionChip(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).clickable { onClick() }.padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
    }
}
