package com.alisohrabi.vazhix.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ImportContacts
import androidx.compose.material.icons.outlined.ImportContacts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.alisohrabi.vazhix.ui.theme.LocalIsDark
import com.alisohrabi.vazhix.AppState
import com.alisohrabi.vazhix.ui.components.Rtl
import com.alisohrabi.vazhix.ui.components.fa
import com.alisohrabi.vazhix.ui.screens.*

sealed interface Route {
    data object Home : Route
    data object Lessons : Route
    data object Review : Route
    data object Cards : Route
    data object More : Route
    data class Lesson(val unit: Int) : Route
    data class Study(val mode: Int, val ids: List<Int>, val title: String) : Route
    data class Words(val ids: List<Int>, val start: Int, val title: String) : Route
    data class StoryRoute(val unit: Int) : Route
    data class Quiz(val unit: Int, val story: Boolean) : Route
    data class Listen(val unit: Int) : Route
    data class WordList(val kind: Int, val title: String) : Route
    data class CardEdit(val id: Int) : Route
    data object Bookmarks : Route
    data object Notes : Route
    data object Stats : Route
    data object Settings : Route
    data object Search : Route
    data object About : Route
    data object Guide : Route
}

object StudyMode {
    const val LEARN = 0
    const val REVIEW = 1
    const val CRAM = 2
    const val CARDS = 3
}

class Nav(private val get: () -> List<Route>, private val set: (List<Route>) -> Unit) {
    fun push(r: Route) { set(get() + r) }
    fun pop() { val s = get(); if (s.size > 1) set(s.dropLast(1)) else if (s.first() != Route.Home) set(listOf(Route.Home)) }
    fun replace(r: Route) { val s = get(); set(s.dropLast(1) + r) }
    fun tab(r: Route) { set(listOf(r)) }
}

private data class Tab(val route: Route, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab(Route.Home, "خانه", Icons.Outlined.Home, Icons.Filled.Home),
    Tab(Route.Lessons, "درس‌ها", Icons.Outlined.ImportContacts, Icons.Filled.ImportContacts),
    Tab(Route.Review, "مرور", Icons.Outlined.Replay, Icons.Filled.Replay),
    Tab(Route.Cards, "فلش‌کارت", Icons.Outlined.Style, Icons.Filled.Style),
    Tab(Route.More, "پروفایل", Icons.Outlined.Person, Icons.Filled.Person)
)

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(state: AppState) {
    val settings = state.settings
    var stack by remember { mutableStateOf<List<Route>>(listOf(Route.Home)) }
    val nav = remember { Nav({ stack }, { stack = it }) }
    val current = stack.last()
    val holder = rememberSaveableStateHolder()
    val context = LocalContext.current
    val view = LocalView.current

    BackHandler(enabled = stack.size > 1 || current != Route.Home) { nav.pop() }

    // status bar icons: light on gradient headers, dark on plain screens (light theme)
    val isDark = LocalIsDark.current
    val plainTop = settings.onboarded && (current is Route.Study || current is Route.Words || current is Route.Quiz)
    SideEffect {
        (context as? Activity)?.window?.let { w ->
            val c = WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = plainTop && !isDark
            c.isAppearanceLightNavigationBars = !isDark
        }
    }

    // screen orientation
    LaunchedEffect(settings.orientation) {
        (context as? Activity)?.requestedOrientation = when (settings.orientation) {
            1 -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            2 -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    // keep screen on while studying
    val studying = current is Route.Study || current is Route.StoryRoute || current is Route.Listen || current is Route.Words || current is Route.Quiz
    DisposableEffect(settings.keepScreenOn, studying) {
        view.keepScreenOn = settings.keepScreenOn && studying
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(current) { if (current !is Route.Listen && current !is Route.StoryRoute) state.speaker.stop() }

    Rtl {
        if (!settings.onboarded) {
            OnboardingScreen(state) { goal -> state.updateSettings { it.copy(onboarded = true, dailyGoal = goal) } }
        } else {
        val isTab = tabs.any { it.route == current }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                AnimatedVisibility(visible = isTab, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                        tabs.forEach { t ->
                            val sel = t.route == current
                            val due = if (t.route == Route.Review) state.dueCount() else 0
                            NavigationBarItem(
                                selected = sel,
                                onClick = { nav.tab(t.route) },
                                icon = {
                                    if (due > 0) {
                                        BadgedBox(badge = { Badge { Text(if (due > 99) "۹۹+" else due.fa()) } }) {
                                            Icon(if (sel) t.selectedIcon else t.icon, t.label)
                                        }
                                    } else {
                                        Icon(if (sel) t.selectedIcon else t.icon, t.label)
                                    }
                                },
                                label = { Text(t.label, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                AnimatedContent(
                    targetState = current,
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220)))
                            .togetherWith(fadeOut(tween(160)))
                    },
                    label = "nav"
                ) { route ->
                    holder.SaveableStateProvider(route.toString()) {
                        RouteContent(route, state, nav)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun RouteContent(route: Route, state: AppState, nav: Nav) {
    when (route) {
        Route.Home -> HomeScreen(state, nav)
        Route.Lessons -> LessonsScreen(state, nav)
        Route.Review -> ReviewScreen(state, nav)
        Route.Cards -> CardsScreen(state, nav)
        Route.More -> MoreScreen(state, nav)
        is Route.Lesson -> LessonScreen(state, nav, route.unit)
        is Route.Study -> StudyScreen(state, nav, route.mode, route.ids, route.title)
        is Route.Words -> WordPagerScreen(state, nav, route.ids, route.start, route.title)
        is Route.StoryRoute -> StoryScreen(state, nav, route.unit)
        is Route.Quiz -> QuizScreen(state, nav, route.unit, route.story)
        is Route.Listen -> ListenScreen(state, nav, route.unit)
        is Route.WordList -> WordListScreen(state, nav, route.kind, route.title)
        is Route.CardEdit -> CardEditScreen(state, nav, route.id)
        Route.Bookmarks -> BookmarksScreen(state, nav)
        Route.Notes -> NotesScreen(state, nav)
        Route.Stats -> StatsScreen(state, nav)
        Route.Settings -> SettingsScreen(state, nav)
        Route.Search -> SearchScreen(state, nav)
        Route.About -> AboutScreen(nav)
        Route.Guide -> GuideScreen(nav)
    }
}
