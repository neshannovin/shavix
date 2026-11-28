package com.alisohrabi.vazhix.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisohrabi.vazhix.AppState
import com.alisohrabi.vazhix.data.Sched
import com.alisohrabi.vazhix.ui.Nav
import com.alisohrabi.vazhix.ui.Route
import com.alisohrabi.vazhix.ui.StudyMode
import com.alisohrabi.vazhix.ui.components.*
import com.alisohrabi.vazhix.ui.theme.LocalPalette
import com.alisohrabi.vazhix.ui.theme.VColors
import java.time.LocalTime

@Composable
fun BottomSpace() {
    Spacer(Modifier.height(24.dp).navigationBarsPadding())
}

@Composable
fun TtsProblemBanner(state: AppState) {
    val problem = state.speaker.problem ?: return
    val context = LocalContext.current
    InfoBanner(problem, VColors.Hard, "نصب دادهٔ صوتی") {
        try {
            context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "برنامهٔ نصب دادهٔ صوتی پیدا نشد", Toast.LENGTH_LONG).show()
        }
    }
}

fun startLearning(state: AppState, nav: Nav, unit: Int) {
    val goal = state.settings.dailyGoal
    val remaining = (goal - state.learnedToday()).coerceAtLeast(5)
    val ids = state.newWords(unit).take(remaining).map { it.id }
    if (ids.isEmpty()) {
        nav.push(Route.Study(StudyMode.CRAM, state.units[unit].orEmpty().map { it.id }, "مرور درس ${unit.fa()}"))
    } else {
        state.openUnit(unit)
        nav.push(Route.Study(StudyMode.LEARN, ids, "یادگیری درس ${unit.fa()}"))
    }
}

/* =========================== HOME =========================== */

@Composable
fun HomeScreen(state: AppState, nav: Nav) {
    val settings = state.settings
    val palette = LocalPalette.current
    val due = state.dueCount()
    val learnedToday = state.learnedToday()
    val goal = settings.dailyGoal
    val nextUnit = state.nextLessonToLearn()
    val lastUnit = state.lastUnit
    val totalStarted = state.words.size - state.countByState(Sched.STATE_NEW)

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            val hour = remember { LocalTime.now().hour }
            val greeting = when {
                hour < 5 -> "شب بخیر"
                hour < 12 -> "صبح بخیر"
                hour < 17 -> "ظهر بخیر"
                hour < 20 -> "عصر بخیر"
                else -> "شب بخیر"
            }
            GradientHeader(
                title = "واژیکس",
                subtitle = "$greeting 👋  ۴۰۰۰ واژهٔ ضروری انگلیسی",
                actions = {
                    HeaderIcon(Icons.Filled.Search, "جستجو") { nav.push(Route.Search) }
                    HeaderIcon(Icons.Filled.Settings, "تنظیمات") { nav.push(Route.Settings) }
                }
            ) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeaderStat("🔥", state.streak().fa(), "روز پیاپی", Modifier.weight(1f))
                    HeaderStat("⚡", state.reviewsToday().fa(), "مرور امروز", Modifier.weight(1f))
                    HeaderStat("⭐", totalStarted.fa(), "لغت آموخته", Modifier.weight(1f))
                }
            }
        }
        item { TtsProblemBanner(state) }

        // ---- daily goal
        item {
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(learnedToday / goal.toFloat(), size = 86.dp, stroke = 9.dp, color = palette.primary) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(learnedToday.fa(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text("از ${goal.fa()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("هدف امروز", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (learnedToday >= goal) "آفرین! هدف امروز کامل شد 🎉" else "${(goal - learnedToday).fa()} لغت جدید تا رسیدن به هدف",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        GradientButton("ادامهٔ یادگیری • درس ${nextUnit.fa()}", Icons.Filled.PlayArrow, Modifier.fillMaxWidth()) {
                            startLearning(state, nav, nextUnit)
                        }
                    }
                }
            }
        }

        // ---- review
        item {
            GradientCard(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                brush = Brush.linearGradient(listOf(Color(0xFFF97316), Color(0xFFEC4899))),
                onClick = { if (due > 0) nav.push(Route.Study(StudyMode.REVIEW, state.dueWords().map { it.id }, "مرور امروز")) else nav.tab(Route.Review) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("مرور امروز", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (due > 0) "${due.fa()} لغت آماده مرور است" else "مروری باقی نمانده؛ عالی پیش می‌روی!",
                            color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                        Text(if (due > 0) due.fa() else "✓", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                if (due > 0) {
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                        Text("شروع مرور", color = Color(0xFFEA580C), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // ---- quick actions
        item { SectionTitle("دسترسی سریع") }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(Icons.Filled.ImportContacts, "داستان درس ${lastUnit.fa()}", state.storyByUnit[lastUnit]?.titleFa ?: "", Color(0xFF8B5CF6), Modifier.weight(1f)) { nav.push(Route.StoryRoute(lastUnit)) }
                    QuickTile(Icons.Filled.Extension, "تمرین لغات", "درس ${lastUnit.fa()}", Color(0xFF0EA5E9), Modifier.weight(1f)) { nav.push(Route.Quiz(lastUnit, false)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(Icons.Filled.Headphones, "پخش صوتی", "گوش دادن بدون دست", Color(0xFF10B981), Modifier.weight(1f)) { nav.push(Route.Listen(lastUnit)) }
                    QuickTile(Icons.Filled.Star, "لغات نشان‌شده", "${state.bookmarks.size.fa()} لغت", VColors.Gold, Modifier.weight(1f)) { nav.push(Route.Bookmarks) }
                }
            }
        }

        // ---- word of the day
        item {
            val w = state.wordOfTheDay()
            SectionTitle("واژهٔ روز")
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), onClick = { nav.push(Route.Words(listOf(w.id), 0, "واژهٔ روز")) }) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Ltr {
                            Column(Modifier.fillMaxWidth()) {
                                Text(w.word, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = palette.primary)
                                Text("/${w.ipa}/", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(w.fa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Ltr {
                            Text(w.example, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    FilledTonalIconButton(onClick = { state.speaker.speak(w.word, "w-${w.id}") }, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, "تلفظ")
                    }
                }
            }
        }

        // ---- overall progress
        item {
            SectionTitle("پیشرفت کلی", action = "آمار کامل", onAction = { nav.push(Route.Stats) })
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(totalStarted.fa(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = palette.primary)
                        Text(" از ${state.words.size.fa()} لغت", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearBar(totalStarted / state.words.size.toFloat(), height = 10.dp)
                    Spacer(Modifier.height(14.dp))
                    Row {
                        LegendItem(VColors.New, "جدید", state.countByState(Sched.STATE_NEW), Modifier.weight(1f))
                        LegendItem(VColors.Learning, "در حال یادگیری", state.countByState(Sched.STATE_LEARNING), Modifier.weight(1f))
                        LegendItem(VColors.Learned, "یادگرفته", state.countByState(Sched.STATE_LEARNED) + state.countByState(Sched.STATE_IGNORED), Modifier.weight(1f))
                    }
                }
            }
        }

        // ---- books
        item {
            SectionTitle("کتاب‌ها")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items((1..6).toList()) { b -> BookCard(b, if (b == 1) totalStarted / 600f else 0f) { if (b == 1) nav.tab(Route.Lessons) } }
            }
        }
        item { BottomSpace() }
    }
}

@Composable
private fun HeaderStat(emoji: String, value: String, label: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.16f)).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("$emoji $value", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Text(label, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun QuickTile(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    AppCard(modifier, onClick = onClick) {
        Column(Modifier.padding(14.dp)) {
            IconBadge(icon, color)
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun LegendItem(color: Color, label: String, count: Int, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Column {
            Text(count.fa(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun BookCard(book: Int, progress: Float, onClick: () -> Unit) {
    val names = listOf("اول", "دوم", "سوم", "چهارم", "پنجم", "ششم")
    val active = book == 1
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.width(140.dp).height(170.dp).clip(shape)
            .background(if (active) LocalPalette.current.brush else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant)))
            .clickable(enabled = active) { onClick() }.padding(14.dp)
    ) {
        Icon(if (active) Icons.Filled.ImportContacts else Icons.Filled.Lock, null, tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text("کتاب ${names[book - 1]}", color = if (active) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
        Text(if (active) "۳۰ درس • ۶۰۰ لغت" else "به‌زودی", color = if (active) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        if (active) {
            Spacer(Modifier.height(8.dp))
            LinearBar(progress, color = Color.White, track = Color.White.copy(alpha = 0.25f), height = 6.dp)
        }
    }
}

/* =========================== LESSONS =========================== */

@Composable
fun LessonsScreen(state: AppState, nav: Nav) {
    Column(Modifier.fillMaxSize()) {
        GradientHeader(title = "درس‌ها", subtitle = "کتاب اول • ۳۰ درس • ۶۰۰ لغت", actions = {
            HeaderIcon(Icons.Filled.Search, "جستجو") { nav.push(Route.Search) }
        }) {
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items((1..6).toList()) { b ->
                    val sel = b == 1
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(if (sel) Color.White else Color.White.copy(alpha = 0.18f))
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(if (sel) "کتاب ${b.fa()}" else "کتاب ${b.fa()} 🔒", color = if (sel) LocalPalette.current.primary else Color.White,
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(160.dp),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.unitNumbers) { unit -> LessonCard(state, unit) { state.openUnit(unit); nav.push(Route.Lesson(unit)) } }
        }
    }
}

@Composable
private fun LessonCard(state: AppState, unit: Int, onClick: () -> Unit) {
    val p = state.unitProgress(unit)
    val story = state.storyByUnit[unit]
    val due = state.dueWords(unit).size
    AppCard(onClick = onClick) {
        Box(Modifier.fillMaxWidth().height(92.dp).background(LocalPalette.current.brush).padding(12.dp)) {
            Column(Modifier.align(Alignment.TopStart)) {
                Text("درس ${unit.fa()}", color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                Text("Unit $unit", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
            }
            ProgressRing(p, Modifier.align(Alignment.BottomEnd), size = 46.dp, stroke = 5.dp, color = Color.White, track = Color.White.copy(alpha = 0.25f)) {
                Text("${(p * 100).toInt().fa()}٪", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.padding(12.dp)) {
            Text(story?.titleFa ?: "", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Ltr {
                Text(state.units[unit].orEmpty().take(3).joinToString(" · ") { it.word }, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (state.storyRead[unit] == true) MiniTag("📖", VColors.Never)
                state.quizBest[unit]?.let { MiniTag("${it.fa()}٪", VColors.Good) }
                if (due > 0) MiniTag("${due.fa()} مرور", VColors.Hard)
            }
        }
    }
}

@Composable
fun MiniTag(text: String, color: Color) {
    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.14f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
        Text(text, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

/* =========================== LESSON =========================== */

@Composable
fun LessonScreen(state: AppState, nav: Nav, unit: Int) {
    val words = state.units[unit].orEmpty()
    val ids = remember(unit) { words.map { it.id } }
    val story = state.storyByUnit[unit]
    val newCount = state.newWords(unit).size
    val due = state.dueWords(unit)
    val progress = state.unitProgress(unit)
    var confirmReset by remember { mutableStateOf(false) }
    val title = "درس ${unit.fa()}"

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            GradientHeader(title = title, subtitle = story?.let { "${it.titleFa} • ${it.titleEn}" }, onBack = { nav.pop() }) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(progress, size = 70.dp, stroke = 7.dp, color = Color.White, track = Color.White.copy(alpha = 0.25f)) {
                        Text("${(progress * 100).toInt().fa()}٪", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${(words.size - newCount).fa()} از ${words.size.fa()} لغت شروع شده", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            "تمرین: ${state.quizBest[unit]?.let { "${it.fa()}٪" } ?: "—"}   •   داستان: ${if (state.storyRead[unit] == true) "خوانده شد ✓" else "خوانده نشده"}",
                            color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
        item { TtsProblemBanner(state) }
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientButton(
                    if (newCount > 0) "یادگیری لغات جدید (${newCount.fa()})" else "مرور فلش‌کارتی همهٔ لغات",
                    Icons.Filled.School, Modifier.fillMaxWidth()
                ) { startLearning(state, nav, unit) }
                if (due.isNotEmpty()) {
                    OutlinedButton(onClick = { nav.push(Route.Study(StudyMode.REVIEW, due.map { it.id }, "مرور $title")) },
                        modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Filled.Replay, null); Spacer(Modifier.width(8.dp)); Text("مرور لغات آماده (${due.size.fa()})", fontWeight = FontWeight.Bold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTile(Icons.Filled.ImportContacts, "داستان", Color(0xFF8B5CF6), Modifier.weight(1f)) { nav.push(Route.StoryRoute(unit)) }
                    ActionTile(Icons.Filled.Extension, "تمرین لغات", Color(0xFF0EA5E9), Modifier.weight(1f)) { nav.push(Route.Quiz(unit, false)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTile(Icons.Filled.Edit, "تمرین داستان", Color(0xFFEC4899), Modifier.weight(1f)) { nav.push(Route.Quiz(unit, true)) }
                    ActionTile(Icons.Filled.Headphones, "پخش صوتی", Color(0xFF10B981), Modifier.weight(1f)) { nav.push(Route.Listen(unit)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTile(Icons.Filled.Style, "مرور کارتی", Color(0xFFF59E0B), Modifier.weight(1f)) { nav.push(Route.Study(StudyMode.CRAM, ids, "مرور $title")) }
                    ActionTile(Icons.Filled.ViewCarousel, "ورق زدن لغات", Color(0xFF6366F1), Modifier.weight(1f)) { nav.push(Route.Words(ids, 0, title)) }
                }
            }
        }
        item { SectionTitle("لغات درس", action = "بازنشانی درس", onAction = { confirmReset = true }) }
        itemsIndexed(words, key = { _, w -> w.id }) { i, w ->
            WordRow(
                word = w, badge = (i + 1).fa(), state = state.stateOf(w.id), bookmarked = state.isBookmarked(w.id),
                speaking = state.speaker.speakingId == "w-${w.id}",
                onSpeak = { state.speaker.speak(w.word, "w-${w.id}") },
                onBookmark = { state.toggleBookmark(w.id) },
                onClick = { nav.push(Route.Words(ids, i, title)) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                extra = stateLabel(state.stateOf(w.id))
            )
        }
        item { BottomSpace() }
    }
    if (confirmReset) {
        ConfirmDialog("بازنشانی درس", "پیشرفت لغات، نمره تمرین‌ها و وضعیت داستان این درس صفر می‌شود. ادامه می‌دهید؟", "بازنشانی", true,
            onConfirm = { state.resetUnit(unit) }, onDismiss = { confirmReset = false })
    }
}

@Composable
fun ActionTile(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    AppCard(modifier, onClick = onClick, corner = 20.dp) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, color, 38.dp)
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
