package com.alisohrabi.vazhix.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.alisohrabi.vazhix.AppState
import com.alisohrabi.vazhix.ui.Nav
import com.alisohrabi.vazhix.ui.components.*
import com.alisohrabi.vazhix.ui.theme.LocalPalette
import com.alisohrabi.vazhix.ui.theme.Palettes
import com.alisohrabi.vazhix.ui.theme.VColors
import kotlinx.coroutines.launch
import java.time.LocalDate

/* =============================== SETTINGS =============================== */

@Composable
private fun Group(title: String, icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    SectionTitle(title)
    AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { content() }
    }
}

@Composable
private fun ValueRow(title: String, value: String, subtitle: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onClick() }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun DangerRow(title: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onClick() }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.DeleteOutline, null, tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.width(10.dp))
        Text(title, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
    }
}

private val frontModes = listOf(0 to "لغت + تلفظ نوشتاری", 1 to "فقط لغت", 2 to "معنی فارسی (یادآوری لغت انگلیسی)", 3 to "تعریف انگلیسی (حدس لغت)", 4 to "جملهٔ مثال با جای خالی")
private val intervals = listOf(30 to "۱ ماه", 60 to "۲ ماه", 90 to "۳ ماه", 180 to "۶ ماه", 365 to "۱ سال", 3650 to "هیچ‌وقت")
private val orientations = listOf(0 to "پیش‌فرض دستگاه", 1 to "عمودی", 2 to "افقی")
private val translators = listOf(0 to "مترجم Google", 1 to "دیکشنری آنلاین Cambridge", 2 to "کپی کردن لغت (مترجم‌های دیگر)")

@Composable
fun SettingsScreen(state: AppState, nav: Nav) {
    val s = state.settings
    val context = LocalContext.current
    var dialog by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(state.exportBackup().toByteArray(Charsets.UTF_8)) }
                true
            } catch (e: Exception) { false }
            Toast.makeText(context, if (ok) "فایل پشتیبان با موفقیت ساخته شد" else "پشتیبان‌گیری با خطا مواجه شد", Toast.LENGTH_LONG).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = try { context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } } catch (e: Exception) { null }
            val ok = text != null && state.importBackup(text)
            Toast.makeText(context, if (ok) "اطلاعات پشتیبان با موفقیت بازیابی شد" else "فایل پشتیبان معتبر نمی‌باشد!", Toast.LENGTH_LONG).show()
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) state.updateSettings { it.copy(reminderEnabled = true) }
        else Toast.makeText(context, "برای یادآوری، اجازهٔ اعلان لازم است", Toast.LENGTH_LONG).show()
    }

    fun enableReminder(on: Boolean) {
        if (!on) { state.updateSettings { it.copy(reminderEnabled = false) }; return }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else state.updateSettings { it.copy(reminderEnabled = true) }
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item { GradientHeader("تنظیمات", subtitle = "واژیکس را به سلیقهٔ خودت تنظیم کن", onBack = { nav.pop() }) }

        item {
            Group("ظاهر برنامه", Icons.Filled.Palette) {
                Text("حالت نمایش", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                Segmented(listOf("پیش‌فرض دستگاه", "روز", "شب"), s.themeMode, { v -> state.updateSettings { it.copy(themeMode = v) } })
                Spacer(Modifier.height(14.dp))
                Text("رنگ‌بندی", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Palettes.forEachIndexed { i, p ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).clickable { state.updateSettings { it.copy(palette = i) } }) {
                            Box(
                                Modifier.size(44.dp).clip(CircleShape).background(p.brush)
                                    .border(if (s.palette == i) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape),
                                contentAlignment = Alignment.Center
                            ) { if (s.palette == i) Icon(Icons.Filled.Check, null, tint = Color.White) }
                            Text(p.name, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("اندازهٔ متن: ${(s.fontScale * 100).toInt().fa()}٪", style = MaterialTheme.typography.bodyLarge)
                Slider(s.fontScale, { v -> state.updateSettings { it.copy(fontScale = v) } }, valueRange = 0.85f..1.3f, steps = 8)
            }
        }

        item {
            Group("یادگیری و مرور", Icons.Filled.School) {
                Text("هدف روزانه (لغت جدید)", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20, 30).forEach { g -> Pill(g.fa(), s.dailyGoal == g) { state.updateSettings { it.copy(dailyGoal = g) } } }
                }
                ValueRow("نمایش قبل از دیدن پاسخ", frontModes.first { it.first == s.frontMode }.second, "چه قسمتی از لغت روی کارت دیده شود") { dialog = "front" }
                Text("تعداد دکمه‌های ارزیابی", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (2..5).forEach { n -> Pill(n.fa(), s.buttonCount == n) { state.updateSettings { it.copy(buttonCount = n) } } }
                }
                SwitchLine("نمایش روز تکرار روی دکمه‌ها", s.showIntervals, "زمان مرور بعدی زیر هر دکمه نمایش داده شود") { v -> state.updateSettings { it.copy(showIntervals = v) } }
                ValueRow("بیشترین فاصلهٔ تکرار", intervals.firstOrNull { it.first == s.maxInterval }?.second ?: "${s.maxInterval.fa()} روز",
                    "لغاتی که فاصلهٔ تکرارشان بیشتر شود، «یاد گرفته شده» ثبت می‌شوند") { dialog = "interval" }
                SwitchLine("نمایش دوبارهٔ لغاتی که بلد نبودید", s.repeatUnknown, "در پایان همان جلسه دوباره پرسیده شوند") { v -> state.updateSettings { it.copy(repeatUnknown = v) } }
                SwitchLine("مرور لغات سخت در انتها", s.hardAtEnd) { v -> state.updateSettings { it.copy(hardAtEnd = v) } }
            }
        }

        item {
            Group("بخش‌های نمایش داده‌شدهٔ لغت", Icons.Filled.ViewAgenda) {
                SwitchLine("فونتیک (آوانگاری)", s.showIpa) { v -> state.updateSettings { it.copy(showIpa = v) } }
                SwitchLine("تعریف انگلیسی", s.showDefinition) { v -> state.updateSettings { it.copy(showDefinition = v) } }
                SwitchLine("جملهٔ مثال", s.showExample) { v -> state.updateSettings { it.copy(showExample = v) } }
                SwitchLine("ترجمهٔ فارسی تعریف و مثال", s.showTranslations) { v -> state.updateSettings { it.copy(showTranslations = v) } }
                SwitchLine("مترادف و متضاد", s.showSynAnt) { v -> state.updateSettings { it.copy(showSynAnt = v) } }
            }
        }

        item {
            Group("تلفظ", Icons.Filled.RecordVoiceOver) {
                Text("سرعت پخش: ${(s.speechRate * 100).toInt().fa()}٪", style = MaterialTheme.typography.bodyLarge)
                Slider(s.speechRate, { v -> state.updateSettings { it.copy(speechRate = v) } }, valueRange = 0.4f..1.5f, steps = 10)
                Text("لهجه", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                Segmented(listOf("آمریکایی 🇺🇸", "بریتانیایی 🇬🇧"), if (s.accentUk) 1 else 0, { v -> state.updateSettings { it.copy(accentUk = v == 1) } })
                Spacer(Modifier.height(6.dp))
                SwitchLine("پخش خودکار تلفظ با باز شدن کارت", s.autoPlayOnOpen) { v -> state.updateSettings { it.copy(autoPlayOnOpen = v) } }
                SwitchLine("پخش تلفظ با زدن «نمایش پاسخ»", s.autoPlayOnReveal) { v -> state.updateSettings { it.copy(autoPlayOnReveal = v) } }
                SwitchLine("پخش آهسته در تکرار", s.slowOnRepeat, "اگر تلفظ را دوباره پخش کنید، آهسته‌تر خوانده می‌شود") { v -> state.updateSettings { it.copy(slowOnRepeat = v) } }
                SwitchLine("تلفظ ماشینی لغات", s.ttsWord) { v -> state.updateSettings { it.copy(ttsWord = v) } }
                SwitchLine("تلفظ ماشینی تعریف‌ها", s.ttsDefinition) { v -> state.updateSettings { it.copy(ttsDefinition = v) } }
                SwitchLine("تلفظ ماشینی مثال‌ها", s.ttsExample) { v -> state.updateSettings { it.copy(ttsExample = v) } }
                SwitchLine("تلفظ ماشینی داستان‌ها", s.ttsStory) { v -> state.updateSettings { it.copy(ttsStory = v) } }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { state.speaker.speak("Hello! Welcome to Vazhix, your four thousand essential words.", "test") },
                        Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Icon(Icons.AutoMirrored.Filled.VolumeUp, null); Spacer(Modifier.width(6.dp)); Text("آزمایش صدا") }
                    OutlinedButton(onClick = {
                        try { context.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        catch (e: ActivityNotFoundException) {
                            try { context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (ignored: Exception) {}
                        }
                    }, Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("تنظیمات موتور صدا") }
                }
                Spacer(Modifier.height(6.dp))
            }
        }

        item {
            Group("داستان‌ها", Icons.Filled.ImportContacts) {
                SwitchLine("برجسته نمودن لغات درس در متن داستان", s.storyHighlight) { v -> state.updateSettings { it.copy(storyHighlight = v) } }
                SwitchLine("نمایش ترجمهٔ داستان", s.storyTranslation) { v -> state.updateSettings { it.copy(storyTranslation = v) } }
                Text("اندازهٔ متن داستان: ${s.storyFont.toInt().fa()}", style = MaterialTheme.typography.bodyLarge)
                Slider(s.storyFont, { v -> state.updateSettings { it.copy(storyFont = v) } }, valueRange = 14f..28f)
            }
        }

        item {
            Group("یادآوری و صفحه نمایش", Icons.Filled.NotificationsActive) {
                SwitchLine("یادآوری روزانهٔ مرور لغات", s.reminderEnabled, "هر روز در ساعت انتخابی اعلان دریافت می‌کنید") { v -> enableReminder(v) }
                ValueRow("زمان یادآوری", "%02d:%02d".format(s.reminderHour, s.reminderMinute).map { c -> if (c in '0'..'9') '۰' + (c - '0') else c }.joinToString("")) {
                    TimePickerDialog(context, { _, h, m -> state.updateSettings { it.copy(reminderHour = h, reminderMinute = m) } }, s.reminderHour, s.reminderMinute, true).show()
                }
                SwitchLine("روشن نگه داشتن صفحه هنگام مطالعه", s.keepScreenOn, "در یادگیری، داستان و پخش صوتی") { v -> state.updateSettings { it.copy(keepScreenOn = v) } }
                ValueRow("حالت نمایش صفحه", orientations.first { it.first == s.orientation }.second, "جلوگیری از چرخش ناخواسته") { dialog = "orientation" }
                ValueRow("نرم‌افزار مترجم", translators.first { it.first == s.translator }.second) { dialog = "translator" }
            }
        }

        item {
            Group("پشتیبان‌گیری و بازیابی", Icons.Filled.CloudUpload) {
                Text("از پیشرفت، لغات نشان‌شده، یادداشت‌ها، فلش‌کارت‌ها و تنظیمات یک فایل پشتیبان بسازید تا پس از نصب مجدد بازیابی کنید.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GradientButton("تهیهٔ پشتیبان", Icons.Filled.Backup, Modifier.weight(1f)) { exportLauncher.launch("vazhix-backup-${LocalDate.now()}.json") }
                    OutlinedButton(onClick = { confirm = "import" }, Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(18.dp)) {
                        Icon(Icons.Filled.Restore, null); Spacer(Modifier.width(6.dp)); Text("بازیابی")
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        item {
            Group("حذف اطلاعات", Icons.Filled.DeleteForever) {
                DangerRow("صفر کردن پیشرفت و آمار یادگیری") { confirm = "progress" }
                DangerRow("حذف تاریخچهٔ مرور فلش‌کارت‌ها") { confirm = "cardHistory" }
                DangerRow("حذف تمامی فلش‌کارت‌ها") { confirm = "cards" }
                DangerRow("حذف لغات نشان‌شده") { confirm = "bookmarks" }
                DangerRow("حذف یادداشت‌ها") { confirm = "notes" }
            }
        }
        item {
            Column(Modifier.padding(16.dp)) {
                TextButton(onClick = { state.updateSettings { it.copy(onboarded = false) } }, Modifier.fillMaxWidth()) { Text("نمایش دوبارهٔ معرفی برنامه") }
            }
        }
        item { BottomSpace() }
    }

    when (dialog) {
        "front" -> ChoiceDialog("نمایش قبل از دیدن پاسخ", frontModes, s.frontMode, { v -> state.updateSettings { it.copy(frontMode = v) } }, { dialog = "" })
        "interval" -> ChoiceDialog("بیشترین فاصلهٔ تکرار", intervals, s.maxInterval, { v -> state.updateSettings { it.copy(maxInterval = v) } }, { dialog = "" })
        "orientation" -> ChoiceDialog("حالت نمایش صفحه", orientations, s.orientation, { v -> state.updateSettings { it.copy(orientation = v) } }, { dialog = "" })
        "translator" -> ChoiceDialog("نرم‌افزار مترجم", translators, s.translator, { v -> state.updateSettings { it.copy(translator = v) } }, { dialog = "" })
    }
    val dismiss = { confirm = "" }
    when (confirm) {
        "import" -> ConfirmDialog("بازیابی اطلاعات", "اطلاعات فعلی با محتوای فایل پشتیبان جایگزین می‌شود. ادامه می‌دهید؟", "انتخاب فایل",
            onConfirm = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) }, onDismiss = dismiss)
        "progress" -> ConfirmDialog("صفر کردن پیشرفت", "در صورت تأیید، میزان پیشرفت و آمار شما صفر می‌شود. لغات نشان‌شده، یادداشت‌ها و کارت‌ها باقی می‌مانند.", "صفر کن", true,
            onConfirm = { state.resetAllProgress() }, onDismiss = dismiss)
        "cardHistory" -> ConfirmDialog("حذف تاریخچهٔ مرور کارت‌ها", "فقط تاریخچهٔ مرور حذف می‌شود و متن فلش‌کارت‌ها محفوظ می‌ماند.", "حذف", true,
            onConfirm = { state.resetCardHistory() }, onDismiss = dismiss)
        "cards" -> ConfirmDialog("حذف فلش‌کارت‌ها", "آیا از حذف تمامی فلش‌کارت‌های ساخته‌شده مطمئن هستید؟", "حذف", true,
            onConfirm = { state.clearCards() }, onDismiss = dismiss)
        "bookmarks" -> ConfirmDialog("حذف نشان‌شده‌ها", "آیا از حذف تمامی لغات نشان‌شده مطمئن هستید؟", "حذف", true,
            onConfirm = { state.clearBookmarks() }, onDismiss = dismiss)
        "notes" -> ConfirmDialog("حذف یادداشت‌ها", "همهٔ یادداشت‌ها حذف شوند؟", "حذف", true,
            onConfirm = { state.clearNotes() }, onDismiss = dismiss)
    }
}

/* =============================== ABOUT =============================== */

@Composable
fun AboutScreen(nav: Nav) {
    val palette = LocalPalette.current
    LazyColumn(Modifier.fillMaxSize()) {
        item { GradientHeader("دربارهٔ واژیکس", onBack = { nav.pop() }) }
        item {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(110.dp).clip(RoundedCornerShape(34.dp)).background(palette.brush), contentAlignment = Alignment.Center) {
                    Text("V", color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(12.dp))
                Text("واژیکس | Vazhix", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text("نسخهٔ ۲.۰.۰", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Text("پیشرفته‌ترین روش یادگیری ۴۰۰۰ واژهٔ ضروری انگلیسی؛ با سیستم لایتنر هوشمند، تلفظ، داستان، تمرین و آمار کامل — کاملاً آفلاین و رایگان.",
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            SectionTitle("امکانات")
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "۶۰۰ لغت کتاب اول در ۳۰ درس، با معنی، فونتیک، تعریف، مثال، ترجمه، مترادف و متضاد",
                        "سیستم لایتنر هوشمند با ۲ تا ۵ دکمهٔ ارزیابی و نمایش روز تکرار",
                        "کارت‌های چرخان با ۵ حالت نمایش قبل از پاسخ",
                        "۳۰ داستان با پخش جمله‌به‌جمله، ترجمه و برجسته‌سازی لغات",
                        "۷ نوع تمرین: معنی، لغت از معنی، تعریف، جای خالی، درست/غلط، شنیداری و املا",
                        "تمرین داستان، تکرار سؤالات اشتباه و ثبت بهترین نمره",
                        "پخش صوتی بدون دست درس‌ها با تنظیم تکرار و مکث",
                        "فلش‌کارت شخصی، لغات نشان‌شده و یادداشت",
                        "آمار، نمودار پیشرفت، روزهای پیاپی و پیش‌بینی مرور",
                        "یادآوری روزانه، پشتیبان‌گیری و بازیابی، ۵ رنگ‌بندی و حالت شب"
                    ).forEach { f ->
                        Row {
                            Text("✦ ", color = palette.primary, fontWeight = FontWeight.Bold)
                            Text(f, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        item {
            SectionTitle("تغییرات نسخهٔ جدید")
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("نسخهٔ ۲.۰ — بازطراحی کامل", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("طراحی کاملاً جدید و مدرن، نام و برند جدید، داستان‌ها و تمرین‌ها، سیستم مرور هوشمند، آمار و نمودار، فلش‌کارت شخصی، پخش صوتی درس‌ها، یادآوری روزانه و پشتیبان‌گیری.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionTitle("منابع و حقوق")
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("فهرست لغات بر اساس کتاب 4000 Essential English Words (Paul Nation) است. تعریف‌ها، مثال‌ها، ترجمه‌ها و داستان‌ها به‌صورت اختصاصی برای واژیکس نوشته شده‌اند.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text("فونت وزیرمتن اثر صابر راستی‌کردار با مجوز SIL Open Font License.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { BottomSpace() }
    }
}

/* =============================== GUIDE =============================== */

@Composable
fun GuideScreen(nav: Nav) {
    val faq = listOf(
        "روش یادگیری در واژیکس چیست؟" to "هر روز از صفحهٔ خانه «ادامهٔ یادگیری» را بزنید. لغت را ببینید، سعی کنید معنی‌اش را به خاطر بیاورید، سپس «نمایش پاسخ» را بزنید و بر اساس میزان یادآوری خود یکی از دکمه‌های ارزیابی را انتخاب کنید.",
        "سیستم لایتنر هوشمند چگونه کار می‌کند؟" to "هر لغت بعد از ارزیابی، در فاصله‌ای مشخص دوباره برای مرور آماده می‌شود. هر چه بهتر به خاطر بیاورید، فاصله بیشتر می‌شود تا لغت به حافظهٔ بلندمدت منتقل شود. لغات سخت زودتر تکرار می‌شوند.",
        "دکمه‌های ارزیابی یعنی چه؟" to "«بلد نبودم»: اصلاً به یاد نیاوردید. «سخت»: با زحمت به یاد آوردید. «خوب»: به یاد آوردید. «آسان»: خیلی راحت بود. «کاملاً بلدم»: دیگر نیازی به تکرار ندارد. تعداد دکمه‌ها از تنظیمات قابل تغییر است.",
        "مرور روزانه را کجا انجام دهم؟" to "از تب «مرور» یا کارت نارنجی صفحهٔ خانه. لغات آماده هر روز آنجا جمع می‌شوند. ابتدا مرورها را انجام دهید، سپس لغات جدید یاد بگیرید.",
        "داستان و تمرین چه کمکی می‌کنند؟" to "هر درس یک داستان کوتاه شامل همهٔ لغات همان درس دارد. با خواندن و شنیدن داستان، کاربرد لغات را در متن یاد می‌گیرید. سپس با تمرین‌های لغات و داستان، یادگیری خود را محک بزنید.",
        "تلفظ پخش نمی‌شود، چه کنم؟" to "واژیکس از موتور تبدیل متن به گفتار گوشی استفاده می‌کند. «Speech Services by Google» را از گوگل‌پلی نصب یا به‌روز کنید و در تنظیمات گوشی آن را موتور پیش‌فرض قرار دهید و دادهٔ صوتی انگلیسی را دانلود کنید.",
        "چطور از اطلاعاتم پشتیبان بگیرم؟" to "در تنظیمات، بخش «پشتیبان‌گیری و بازیابی»، فایل پشتیبان بسازید و آن را در جای امنی نگه دارید. پس از نصب مجدد، با «بازیابی» همه چیز برمی‌گردد."
    )
    LazyColumn(Modifier.fillMaxSize()) {
        item { GradientHeader("راهنمای برنامه", subtitle = "روش یادگیری و سؤالات متداول", onBack = { nav.pop() }) }
        item { Spacer(Modifier.height(8.dp)) }
        faq.forEach { (q, a) ->
            item {
                var open by remember { mutableStateOf(false) }
                val rot by animateFloatAsState(if (open) 180f else 0f, label = "rot")
                AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp), onClick = { open = !open }) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(q, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            Icon(Icons.Filled.ExpandMore, null, Modifier.rotate(rot))
                        }
                        AnimatedVisibility(open) {
                            Text(a, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 24.sp)
                        }
                    }
                }
            }
        }
        item { BottomSpace() }
    }
}

/* =============================== ONBOARDING =============================== */

private data class IntroPage(val icon: ImageVector, val title: String, val text: String, val colors: List<Color>)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(state: AppState, onDone: (Int) -> Unit) {
    val pages = listOf(
        IntroPage(Icons.Filled.Stars, "به واژیکس خوش آمدی", "می‌دانستی با یادگیری ۴۰۰۰ واژهٔ ضروری انگلیسی می‌توانی حدود ۹۰٪ متن‌های عمومی انگلیسی را بفهمی؟ بیا با هم شروع کنیم!",
            listOf(Color(0xFF7C3AED), Color(0xFF6366F1), Color(0xFF06B6D4))),
        IntroPage(Icons.Filled.School, "یادگیری هوشمند", "سیستم لایتنر هوشمند، هر لغت را درست در زمانی که در حال فراموش کردنش هستی دوباره نشانت می‌دهد تا برای همیشه در ذهنت بماند.",
            listOf(Color(0xFFE11D48), Color(0xFFF43F5E), Color(0xFFF59E0B))),
        IntroPage(Icons.Filled.Headphones, "داستان، تمرین و تلفظ", "برای هر درس داستان، تمرین‌های متنوع، تلفظ لغت و جمله‌ها و پخش صوتی بدون دست آماده است.",
            listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF84CC16))),
        IntroPage(Icons.Filled.Flag, "هدف روزانه‌ات چیست؟", "هر روز چند لغت جدید یاد بگیری؟ بعداً هم از تنظیمات قابل تغییر است.",
            listOf(Color(0xFF1E3A8A), Color(0xFF0284C7), Color(0xFF14B8A6)))
    )
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    var goal by remember { mutableIntStateOf(10) }
    val page = pager.currentPage
    val bg = Brush.linearGradient(pages[page].colors)

    Box(Modifier.fillMaxSize().background(bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(12.dp)) {
                Text("واژیکس", color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(8.dp))
                if (page < pages.size - 1) TextButton(onClick = { onDone(goal) }) { Text("رد کردن", color = Color.White) }
            }
            HorizontalPager(pager, Modifier.weight(1f)) { i ->
                val p = pages[i]
                Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.size(190.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(130.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                            Icon(p.icon, null, tint = Color.White, modifier = Modifier.size(70.dp))
                        }
                    }
                    Spacer(Modifier.height(34.dp))
                    Text(p.title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(p.text, color = Color.White.copy(alpha = 0.92f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge, lineHeight = 28.sp)
                    if (i == pages.size - 1) {
                        Spacer(Modifier.height(24.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(5, 10, 15, 20).forEach { g ->
                                val sel = goal == g
                                Box(
                                    Modifier.size(60.dp).clip(RoundedCornerShape(18.dp)).background(if (sel) Color.White else Color.White.copy(alpha = 0.2f))
                                        .clickable { goal = g },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(g.fa(), color = if (sel) pages[i].colors[1] else Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                                        Text("لغت", color = if (sel) pages[i].colors[1] else Color.White, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pages.indices.forEach { i ->
                        Box(Modifier.height(8.dp).width(if (i == page) 26.dp else 8.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (i == page) Color.White else Color.White.copy(alpha = 0.4f)))
                    }
                }
                Box(
                    Modifier.height(54.dp).clip(RoundedCornerShape(18.dp)).background(Color.White)
                        .clickable { if (page < pages.size - 1) scope.launch { pager.animateScrollToPage(page + 1) } else onDone(goal) }
                        .padding(horizontal = 26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (page < pages.size - 1) "بعدی" else "شروع یادگیری 🚀", color = pages[page].colors[1], fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
