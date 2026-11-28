package com.alisohrabi.vazhix

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.alisohrabi.vazhix.core.Reminder
import com.alisohrabi.vazhix.ui.AppRoot
import com.alisohrabi.vazhix.ui.theme.VazhixTheme

/** Keeps one AppState for the whole process (survives activity re-creation). */
object AppHolder {
    @Volatile
    private var instance: AppState? = null

    fun get(context: Context): AppState = instance ?: synchronized(this) {
        instance ?: AppState(context.applicationContext).also { instance = it }
    }

    fun peek(): AppState? = instance
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        val state = AppHolder.get(this)
        Reminder.ensureChannel(this)
        if (state.settings.reminderEnabled) {
            Reminder.schedule(this, state.settings.reminderHour, state.settings.reminderMinute)
        }
        setContent {
            val s = state.settings
            VazhixTheme(themeMode = s.themeMode, paletteIndex = s.palette, fontScale = s.fontScale) {
                AppRoot(state)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (isFinishing) AppHolder.peek()?.speaker?.stop()
    }
}
