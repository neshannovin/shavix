package com.alisohrabi.vazhix.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
import java.time.LocalDate

/* =============================== REVIEW TAB =============================== */

@Composable
fun ReviewScreen(state: AppState, nav: Nav) {
    val due = state.dueWords()
    val dueCards = state.dueCards().size
    val today = state.today()
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            GradientHeader("مرور لغات", subtitle = "سیستم لایتنر هوشمند واژیکس") {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(due.size.fa(), color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
                        Text("لغت آماده مرور برای امروز", color = Color.White.copy(alpha = 0.9f))
                    }
                    Box(Modifier.size(70.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Replay, null, tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
                        .clickable(enabled = due.isNotEmpty()) { nav.push(Route.Study(StudyMode.REVIEW, due.map { it.id }, "مرور امروز")) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (due.isNotEmpty()) "شروع مرور همهٔ لغات" else "تمامی لغات امروز مرور شدند ✓", color = LocalPalette.current.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Text(
                "برای انتقال لغات به حافظهٔ بلندمدت، باید آن‌ها را در فاصله‌های زمانی مشخص دوباره مرور کنید. واژیکس این زمان‌ها را بر اساس ارزیابی شما تنظیم می‌کند.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
        if (dueCards > 0) {
            item {
                InfoBanner("${dueCards.fa()} فلش‌کارت شخصی هم آمادهٔ مرور است", VColors.Never, "مرور کارت‌ها") {
                    nav.push(Route.Study(StudyMode.CARDS, state.dueCards().map { it.id }, "مرور فلش‌کارت‌ها"))
                }
            }
        }
        item {
            SectionTitle("پیش‌بینی مرور ۷ روز آینده")
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                val days = (0..6).map { today + it }
                val values = days.mapIndexed { i, d -> if (i == 0) due.size else state.dueOn(d) }
                val labels = listOf("امروز", "فردا") + days.drop(2).map { dayName(it) }
                BarChart(values, labels, LocalPalette.current.secondary, Modifier.padding(16.dp), 120.dp)
            }
        }
        val byUnit = due.groupBy { it.unit }
        if (byUnit.isNotEmpty()) {
            item { SectionTitle("مرور به تفکیک درس") }
            items(byUnit.keys.sorted()) { u ->
                MenuRow(Icons.Filled.ImportContacts, "درس ${u.fa()}", state.storyByUnit[u]?.titleFa, trailing = "${byUnit[u]!!.size.fa()} لغت") {
                    nav.push(Route.Study(StudyMode.REVIEW, byUnit[u]!!.map { it.id }, "مرور درس ${u.fa()}"))
                }
            }
        }
        item { SectionTitle("دسته‌بندی لغات") }
        item {
            Column(Modifier.padding(horizontal = 8.dp)) {
                listOf(
                    Triple(AppState.KIND_UNKNOWN, "لغاتی که بلد نبودید", VColors.Again),
                    Triple(AppState.KIND_HARD, "لغات سخت", VColors.Hard),
                    Triple(AppState.KIND_EASY, "لغات آسان", VColors.Easy),
                    Triple(AppState.KIND_LEARNING, "در حال یادگیری", VColors.Good),
                    Triple(AppState.KIND_LEARNED, "یاد گرفته شده", VColors.Learned),
                    Triple(AppState.KIND_IGNORED, "لغاتی که مایل به تکرار نیستید", VColors.Ignored)
                ).forEach { (kind, title, color) ->
                    val n = state.wordsOfKind(kind).size
                    MenuRow(Icons.Filled.Category, title, color = color, trailing = n.fa()) { nav.push(Route.WordList(kind, title)) }
                }
            }
        }
        item {
            SectionTitle("آزمون")
            Column(Modifier.padding(horizontal = 8.dp)) {
                MenuRow(Icons.Filled.Extension, "آزمون از همهٔ لغات آموخته", "ترکیبی از انواع سؤال", Color(0xFF0EA5E9)) { nav.push(Route.Quiz(0, false)) }
                MenuRow(Icons.Filled.Style, "مرور کارتی لغات نشان‌شده", "${state.bookmarks.size.fa()} لغت", VColors.Gold) {
                    if (state.bookmarks.isNotEmpty()) nav.push(Route.Study(StudyMode.CRAM, state.bookmarks.keys.toList(), "مرور لغات نشان‌شده"))
                }
            }
        }
        item { BottomSpace() }
    }
}

fun dayName(epoch: Long): String {
    val names = listOf("دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه", "یکشنبه")
    return names[LocalDate.ofEpochDay(epoch).dayOfWeek.value - 1]
}

/* =============================== WORD LIST =============================== */

@Composable
fun WordListScreen(state: AppState, nav: Nav, kind: Int, title: String) {
    val list = state.wordsOfKind(kind)
    val ids = list.map { it.id }
    var confirm by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            GradientHeader(title, subtitle = "${list.size.fa()} لغت", onBack = { nav.pop() }, actions = {
                if (list.isNotEmpty()) HeaderIcon(Icons.Filled.Style, "مرور کارتی") { nav.push(Route.Study(StudyMode.CRAM, ids, title)) }
                if (kind == AppState.KIND_IGNORED && list.isNotEmpty()) HeaderIcon(Icons.Filled.Restore, "بازگرداندن همه") { confirm = true }
            })
        }
        if (list.isEmpty()) item { EmptyState("لیست خالی است", "هنوز لغتی در این دسته قرار نگرفته است.") }
        itemsIndexed(list, key = { _, w -> w.id }) { i, w ->
            val s = state.sched(w.id)
            WordRow(w, w.unit.fa(), s.state, state.isBookmarked(w.id), state.speaker.speakingId == "w-${w.id}",
                onSpeak = { state.speaker.speak(w.word, "w-${w.id}") }, onBookmark = { state.toggleBookmark(w.id) },
                onClick = { nav.push(Route.Words(ids, i, title)) }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                extra = if (s.reps > 0) "مرور: ${s.reps.fa()} • اشتباه: ${s.wrong.fa()}" else null)
        }
        item { BottomSpace() }
    }
    if (confirm) ConfirmDialog("بازگرداندن به چرخهٔ تکرار", "همهٔ این لغات دوباره وارد چرخهٔ مرور می‌شوند.", "بازگرداندن",
        onConfirm = { ids.forEach { state.restoreWord(it) } }, onDismiss = { confirm = false })
}

/* =============================== FLASHCARDS =============================== */

@Composable
fun CardsScreen(state: AppState, nav: Nav) {
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableIntStateOf(0) }
    val due = state.dueCards()
    val cards = state.cards.filter { query.isBlank() || it.front.contains(query, true) || it.back.contains(query, true) }.let { l ->
        when (sort) { 1 -> l.sortedBy { it.created }; 2 -> l.sortedBy { it.front.lowercase() }; else -> l.sortedByDescending { it.created } }
    }
    var confirmClear by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                GradientHeader("فلش‌کارت‌های من", subtitle = "${state.cards.size.fa()} کارت • ${due.size.fa()} آمادهٔ مرور", actions = {
                    if (state.cards.isNotEmpty()) HeaderIcon(Icons.Filled.DeleteSweep, "حذف همه") { confirmClear = true }
                }) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
                            .clickable(enabled = due.isNotEmpty()) { nav.push(Route.Study(StudyMode.CARDS, due.map { it.id }, "مرور فلش‌کارت‌ها")) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (due.isNotEmpty()) "مرور کارت‌ها (${due.size.fa()})" else "کارتی برای مرور وجود ندارد", color = LocalPalette.current.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Column(Modifier.padding(16.dp)) {
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("جستجو در کارت‌ها…") },
                        leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true, shape = RoundedCornerShape(18.dp))
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("جدیدترین", "قدیمی‌ترین", "حروف الفبا").forEachIndexed { i, l -> Pill(l, sort == i) { sort = i } }
                    }
                }
            }
            if (state.cards.isEmpty()) {
                item {
                    EmptyState("جعبهٔ فلش‌کارت‌ها خالی است", "با دکمهٔ + کارت بسازید یا از صفحهٔ هر لغت «ساخت فلش‌کارت» را بزنید.", Icons.Filled.Style)
                }
            }
            items(cards, key = { it.id }) { c ->
                val s = state.cardProgress[c.id]
                AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp), onClick = { nav.push(Route.CardEdit(c.id)) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(VColors.state(s?.state ?: 0)))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.front, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(c.back.replace("\n", " "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (s != null && s.state == Sched.STATE_LEARNING) MiniTag(daysLabel((s.due - state.today()).toInt().coerceAtLeast(0)), VColors.Good)
                    }
                }
            }
            item { Spacer(Modifier.height(90.dp)) }
        }
        FloatingActionButton(
            onClick = { nav.push(Route.CardEdit(0)) },
            modifier = Modifier.align(Alignment.BottomStart).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White, shape = RoundedCornerShape(20.dp)
        ) { Icon(Icons.Filled.Add, "کارت جدید") }
    }
    if (confirmClear) ConfirmDialog("حذف همهٔ فلش‌کارت‌ها", "آیا از حذف تمامی فلش‌کارت‌های ساخته‌شده مطمئن هستید؟", "حذف همه", true,
        onConfirm = { state.clearCards() }, onDismiss = { confirmClear = false })
}

@Composable
fun CardEditScreen(state: AppState, nav: Nav, id: Int) {
    val existing = state.cards.firstOrNull { it.id == id }
    var front by remember { mutableStateOf(existing?.front ?: "") }
    var back by remember { mutableStateOf(existing?.back ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        GradientHeader(if (existing == null) "فلش‌کارت جدید" else "ویرایش فلش‌کارت", onBack = { nav.pop() }, actions = {
            if (existing != null) HeaderIcon(Icons.Filled.Delete, "حذف") { confirmDelete = true }
        })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(front, { front = it }, Modifier.fillMaxWidth(), label = { Text("روی کارت (سؤال)") }, shape = RoundedCornerShape(18.dp))
            OutlinedTextField(back, { back = it }, Modifier.fillMaxWidth(), label = { Text("پشت کارت (پاسخ)") }, minLines = 3, shape = RoundedCornerShape(18.dp))
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("یادداشت (اختیاری)") }, minLines = 2, shape = RoundedCornerShape(18.dp))
            if (front.isNotBlank()) {
                Text("پیش‌نمایش", fontWeight = FontWeight.Bold)
                Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(26.dp)).background(LocalPalette.current.brush), contentAlignment = Alignment.Center) {
                    Text(front, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            if (existing != null && state.cardProgress[existing.id] != null) {
                TextButton(onClick = { state.cardProgress.remove(existing.id) }) { Text("حذف کارت از چرخهٔ تکرار (شروع دوباره)") }
            }
        }
        GradientButton("ذخیره", Icons.Filled.Save, Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), enabled = front.isNotBlank() && back.isNotBlank()) {
            if (existing == null) state.addCard(front, back, note) else state.updateCard(existing.id, front, back, note)
            nav.pop()
        }
    }
    if (confirmDelete && existing != null) ConfirmDialog("حذف کارت", "این فلش‌کارت حذف شود؟", "حذف", true,
        onConfirm = { state.deleteCard(existing.id); nav.pop() }, onDismiss = { confirmDelete = false })
}

/* =============================== PROFILE / MORE =============================== */

@Composable
fun MoreScreen(state: AppState, nav: Nav) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val learned = state.words.size - state.countByState(Sched.STATE_NEW)
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            GradientHeader("پروفایل من", subtitle = "واژیکس • نسخهٔ ۲.۰") {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(64.dp).clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                        Text("V", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("زبان‌آموز واژیکس", color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                        Text("${learned.fa()} لغت آموخته • 🔥 ${state.streak().fa()} روز پیاپی", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(8.dp)) {
                MenuRow(Icons.Filled.BarChart, "آمار و گزارش‌ها", "نمودار پیشرفت و عملکرد", Color(0xFF6366F1)) { nav.push(Route.Stats) }
                MenuRow(Icons.Filled.Star, "لغات نشان‌شده", "${state.bookmarks.size.fa()} لغت", VColors.Gold) { nav.push(Route.Bookmarks) }
                MenuRow(Icons.Filled.Edit, "یادداشت‌ها", "${state.notes.size.fa()} یادداشت", Color(0xFFEC4899)) { nav.push(Route.Notes) }
                MenuRow(Icons.Filled.Search, "جستجو در اپ", "لغات، معنی‌ها، کارت‌ها و یادداشت‌ها", Color(0xFF0EA5E9)) { nav.push(Route.Search) }
                MenuRow(Icons.Filled.Settings, "تنظیمات", "ظاهر، یادگیری، تلفظ، یادآوری و پشتیبان‌گیری", Color(0xFF64748B)) { nav.push(Route.Settings) }
                MenuRow(Icons.Filled.Lightbulb, "راهنمای برنامه", "روش یادگیری و سؤالات متداول", Color(0xFF10B981)) { nav.push(Route.Guide) }
                MenuRow(Icons.Filled.Info, "دربارهٔ واژیکس", "نسخه، امکانات و تغییرات", Color(0xFF8B5CF6)) { nav.push(Route.About) }
                MenuRow(Icons.Filled.Share, "معرفی به دوستان", null, Color(0xFFF97316)) {
                    shareText(context, "با «واژیکس» ۴۰۰۰ واژهٔ ضروری انگلیسی را با تلفظ، داستان، تمرین و سیستم لایتنر هوشمند یاد بگیر! 🚀")
                }
            }
        }
        item { BottomSpace() }
    }
}

/* =============================== BOOKMARKS =============================== */

@Composable
fun BookmarksScreen(state: AppState, nav: Nav) {
    var sort by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    val list = state.bookmarks.keys.mapNotNull { state.wordById[it] }.let { l ->
        when (sort) { 1 -> l.sortedBy { it.word }; 2 -> l.sortedByDescending { state.bookmarks[it.id] ?: 0L }; else -> l.sortedBy { it.id } }
    }
    val ids = list.map { it.id }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            GradientHeader("لغات نشان‌شده", subtitle = "${list.size.fa()} لغت", onBack = { nav.pop() }, actions = {
                if (list.isNotEmpty()) {
                    HeaderIcon(Icons.Filled.Style, "مرور کارتی") { nav.push(Route.Study(StudyMode.CRAM, ids, "مرور نشان‌شده‌ها")) }
                    HeaderIcon(Icons.Filled.DeleteSweep, "حذف همه") { confirm = true }
                }
            })
        }
        item {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ترتیب درس", "حروف الفبا", "زمان نشان کردن").forEachIndexed { i, l -> Pill(l, sort == i) { sort = i } }
            }
        }
        if (list.isEmpty()) item { EmptyState("لیست لغات نشان‌شده خالی است", "برای دسترسی سریع، روی ستارهٔ کنار هر لغت بزنید.", Icons.Filled.StarBorder) }
        itemsIndexed(list, key = { _, w -> w.id }) { i, w ->
            WordRow(w, w.unit.fa(), state.stateOf(w.id), true, state.speaker.speakingId == "w-${w.id}",
                onSpeak = { state.speaker.speak(w.word, "w-${w.id}") }, onBookmark = { state.toggleBookmark(w.id) },
                onClick = { nav.push(Route.Words(ids, i, "نشان‌شده‌ها")) }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        item { BottomSpace() }
    }
    if (confirm) ConfirmDialog("حذف لغات نشان‌شده", "آیا از حذف تمامی لغات نشان‌شده مطمئن هستید؟", "حذف", true,
        onConfirm = { state.clearBookmarks() }, onDismiss = { confirm = false })
}

/* =============================== NOTES =============================== */

@Composable
fun NotesScreen(state: AppState, nav: Nav) {
    val list = state.notes.entries.mapNotNull { e -> state.wordById[e.key]?.let { it to e.value } }.sortedBy { it.first.id }
    val ids = list.map { it.first.id }
    var edit by remember { mutableStateOf<Int?>(null) }
    LazyColumn(Modifier.fillMaxSize()) {
        item { GradientHeader("یادداشت‌ها", subtitle = "${list.size.fa()} یادداشت", onBack = { nav.pop() }) }
        if (list.isEmpty()) item { EmptyState("یادداشتی ندارید", "از صفحهٔ هر لغت می‌توانید یادداشت شخصی اضافه کنید.", Icons.Filled.Edit) }
        itemsIndexed(list, key = { _, p -> p.first.id }) { i, (w, note) ->
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp), onClick = { nav.push(Route.Words(ids, i, "یادداشت‌ها")) }) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(w.word, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        IconButton(onClick = { edit = w.id }) { Icon(Icons.Filled.Edit, "ویرایش") }
                    }
                    Text(w.fa, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text(note)
                }
            }
        }
        item { BottomSpace() }
    }
    edit?.let { id ->
        TextInputDialog("ویرایش یادداشت", state.notes[id] ?: "", "یادداشت…", onSave = { state.setNote(id, it) }, onDismiss = { edit = null })
    }
}

/* =============================== STATS =============================== */

@Composable
fun StatsScreen(state: AppState, nav: Nav) {
    val today = state.today()
    val palette = LocalPalette.current
    val days = (13 downTo 0).map { today - it }
    val reviews = days.map { state.stats[it]?.reviews ?: 0 }
    val learnedPerDay = days.map { state.stats[it]?.learned ?: 0 }
    val labels = days.map { LocalDate.ofEpochDay(it).dayOfMonth.fa() }
    LazyColumn(Modifier.fillMaxSize()) {
        item { GradientHeader("آمار و گزارش‌ها", subtitle = "نمایش اطلاعات آموزشی شما", onBack = { nav.pop() }) }
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(Icons.Filled.School, (state.words.size - state.countByState(Sched.STATE_NEW)).fa(), "لغت آموخته", palette.primary, Modifier.weight(1f))
                    StatTile(Icons.Filled.Whatshot, state.streak().fa(), "روز پیاپی", VColors.Flame, Modifier.weight(1f))
                    StatTile(Icons.Filled.TrackChanges, "${state.accuracy().fa()}٪", "دقت کل", VColors.Easy, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(Icons.Filled.Replay, state.stats.values.sumOf { it.reviews }.fa(), "کل مرورها", VColors.Good, Modifier.weight(1f))
                    StatTile(Icons.Filled.Timer, state.totalMinutes().fa(), "دقیقه مطالعه", VColors.Never, Modifier.weight(1f))
                    StatTile(Icons.Filled.Style, state.cards.size.fa(), "فلش‌کارت", VColors.Hard, Modifier.weight(1f))
                }
            }
        }
        item {
            SectionTitle("مرورهای ۱۴ روز اخیر")
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { BarChart(reviews, labels, palette.primary, Modifier.padding(16.dp)) }
        }
        item {
            SectionTitle("لغات جدید ۱۴ روز اخیر")
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { BarChart(learnedPerDay, labels, VColors.Easy, Modifier.padding(16.dp)) }
        }
        item {
            SectionTitle("وضعیت لغات")
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(Sched.STATE_NEW, Sched.STATE_LEARNING, Sched.STATE_LEARNED, Sched.STATE_IGNORED).forEach { st ->
                        val n = state.countByState(st)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StateDot(st, 12.dp); Spacer(Modifier.width(8.dp))
                            Text(stateLabel(st), Modifier.weight(1f)); Text(n.fa(), fontWeight = FontWeight.Bold)
                        }
                        LinearBar(n / state.words.size.toFloat(), color = VColors.state(st), height = 6.dp)
                    }
                }
            }
        }
        item {
            SectionTitle("پیشرفت درس‌ها")
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.padding(12.dp)) {
                    state.unitNumbers.chunked(5).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { u ->
                                Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable { nav.push(Route.Lesson(u)) }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    ProgressRing(state.unitProgress(u), size = 46.dp, stroke = 5.dp) {
                                        Text(u.fa(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { BottomSpace() }
    }
}

/* =============================== SEARCH =============================== */

@Composable
fun SearchScreen(state: AppState, nav: Nav) {
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { try { focus.requestFocus() } catch (ignored: Exception) {} }
    val results = remember(query) { state.search(query) }
    val cards = state.cards.filter { query.isNotBlank() && (it.front.contains(query, true) || it.back.contains(query, true)) }
    val notes = state.notes.filter { query.isNotBlank() && it.value.contains(query, true) }
    Column(Modifier.fillMaxSize()) {
        GradientHeader("جستجو در واژیکس", onBack = { nav.pop() }) {
            Spacer(Modifier.height(10.dp))
            TextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(focus), shape = RoundedCornerShape(18.dp),
                placeholder = { Text("لغت انگلیسی، معنی فارسی یا مترادف…") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "پاک کردن") } },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = Color(0xFF0F172A), unfocusedTextColor = Color(0xFF0F172A),
                    focusedPlaceholderColor = Color(0xFF94A3B8), unfocusedPlaceholderColor = Color(0xFF94A3B8),
                    focusedLeadingIconColor = Color(0xFF64748B), unfocusedLeadingIconColor = Color(0xFF64748B),
                    focusedTrailingIconColor = Color(0xFF64748B), unfocusedTrailingIconColor = Color(0xFF64748B),
                    cursorColor = LocalPalette.current.primary
                )
            )
        }
        LazyColumn(Modifier.weight(1f)) {
            if (query.isBlank()) item { EmptyState("هر چیزی را جستجو کنید", "مثلاً: brave یا «شجاع»", Icons.Filled.Search) }
            else if (results.isEmpty() && cards.isEmpty() && notes.isEmpty()) item { EmptyState("نتیجه‌ای برای جستجو یافت نشد!") }
            if (results.isNotEmpty()) {
                item { SectionTitle("لغات (${results.size.fa()})") }
                val ids = results.map { it.id }
                itemsIndexed(results.take(80), key = { _, w -> "w${w.id}" }) { i, w ->
                    WordRow(w, w.unit.fa(), state.stateOf(w.id), state.isBookmarked(w.id), state.speaker.speakingId == "w-${w.id}",
                        onSpeak = { state.speaker.speak(w.word, "w-${w.id}") }, onBookmark = { state.toggleBookmark(w.id) },
                        onClick = { nav.push(Route.Words(ids, i, "نتایج جستجو")) }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }
            }
            if (cards.isNotEmpty()) {
                item { SectionTitle("فلش‌کارت‌ها (${cards.size.fa()})") }
                items(cards, key = { "c${it.id}" }) { c ->
                    MenuRow(Icons.Filled.Style, c.front, c.back.replace("\n", " ").take(60), VColors.Never) { nav.push(Route.CardEdit(c.id)) }
                }
            }
            if (notes.isNotEmpty()) {
                item { SectionTitle("یادداشت‌ها (${notes.size.fa()})") }
                items(notes.keys.toList(), key = { "n$it" }) { id ->
                    val w = state.wordById[id]
                    if (w != null) MenuRow(Icons.Filled.Edit, w.word, notes[id]?.take(60), Color(0xFFEC4899)) { nav.push(Route.Words(listOf(id), 0, w.word)) }
                }
            }
            item { BottomSpace() }
        }
    }
}
