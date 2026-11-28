package com.alisohrabi.vazhix.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density

data class Palette(
    val name: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val gradient: List<Color>
) {
    val brush: Brush get() = Brush.linearGradient(gradient)
}

val Palettes = listOf(
    Palette("شفق", Color(0xFF6D5DF6), Color(0xFF06B6D4), Color(0xFFEC4899), listOf(Color(0xFF7C3AED), Color(0xFF6366F1), Color(0xFF06B6D4))),
    Palette("غروب", Color(0xFFF43F5E), Color(0xFFF59E0B), Color(0xFF8B5CF6), listOf(Color(0xFFE11D48), Color(0xFFF43F5E), Color(0xFFF59E0B))),
    Palette("اقیانوس", Color(0xFF0284C7), Color(0xFF14B8A6), Color(0xFF6366F1), listOf(Color(0xFF1E3A8A), Color(0xFF0284C7), Color(0xFF14B8A6))),
    Palette("زمرد", Color(0xFF059669), Color(0xFF84CC16), Color(0xFF0EA5E9), listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF84CC16))),
    Palette("کهکشان", Color(0xFF8B5CF6), Color(0xFFD946EF), Color(0xFF22D3EE), listOf(Color(0xFF1E1B4B), Color(0xFF5B21B6), Color(0xFFC026D3)))
)

object VColors {
    val Again = Color(0xFFEF4444)
    val Hard = Color(0xFFF59E0B)
    val Good = Color(0xFF3B82F6)
    val Easy = Color(0xFF10B981)
    val Never = Color(0xFF8B5CF6)
    val New = Color(0xFF94A3B8)
    val Learning = Color(0xFFF59E0B)
    val Learned = Color(0xFF10B981)
    val Ignored = Color(0xFF8B5CF6)
    val Gold = Color(0xFFFBBF24)
    val Flame = Color(0xFFFB923C)

    fun rating(r: Int): Color = when (r) {
        0 -> Again; 1 -> Hard; 2 -> Good; 3 -> Easy; else -> Never
    }

    fun state(s: Int): Color = when (s) {
        1 -> Learning; 2 -> Learned; 3 -> Ignored; else -> New
    }
}

val LocalPalette = staticCompositionLocalOf { Palettes[0] }
val LocalIsDark = staticCompositionLocalOf { false }

private fun scheme(p: Palette, dark: Boolean): ColorScheme {
    return if (dark) {
        val bg = Color(0xFF0B0D17)
        val surface = Color(0xFF151827)
        darkColorScheme(
            primary = p.primary.copy(alpha = 1f).let { Color(it.red * 0.85f + 0.15f, it.green * 0.85f + 0.15f, it.blue * 0.85f + 0.15f) },
            onPrimary = Color.White,
            primaryContainer = p.primary.copy(alpha = 0.28f).compositeOver(surface),
            onPrimaryContainer = Color(0xFFEDE9FE),
            secondary = p.secondary,
            onSecondary = Color.White,
            secondaryContainer = p.secondary.copy(alpha = 0.22f).compositeOver(surface),
            onSecondaryContainer = Color(0xFFE0F2FE),
            tertiary = p.tertiary,
            onTertiary = Color.White,
            tertiaryContainer = p.tertiary.copy(alpha = 0.22f).compositeOver(surface),
            onTertiaryContainer = Color(0xFFFCE7F3),
            background = bg,
            onBackground = Color(0xFFF1F5F9),
            surface = surface,
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF1F2336),
            onSurfaceVariant = Color(0xFF9CA3AF),
            surfaceContainer = Color(0xFF181B2B),
            surfaceContainerHigh = Color(0xFF1E2133),
            surfaceContainerHighest = Color(0xFF252940),
            surfaceContainerLow = Color(0xFF12141F),
            outline = Color(0xFF3B4058),
            outlineVariant = Color(0xFF2A2E44),
            error = Color(0xFFF87171)
        )
    } else {
        val surface = Color.White
        lightColorScheme(
            primary = p.primary,
            onPrimary = Color.White,
            primaryContainer = p.primary.copy(alpha = 0.12f).compositeOver(surface),
            onPrimaryContainer = Color(0xFF1E1B4B),
            secondary = p.secondary,
            onSecondary = Color.White,
            secondaryContainer = p.secondary.copy(alpha = 0.12f).compositeOver(surface),
            onSecondaryContainer = Color(0xFF083344),
            tertiary = p.tertiary,
            onTertiary = Color.White,
            tertiaryContainer = p.tertiary.copy(alpha = 0.12f).compositeOver(surface),
            onTertiaryContainer = Color(0xFF500724),
            background = Color(0xFFF4F5FB),
            onBackground = Color(0xFF0F172A),
            surface = surface,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFEEF0F8),
            onSurfaceVariant = Color(0xFF64748B),
            surfaceContainer = Color(0xFFF1F3FA),
            surfaceContainerHigh = Color(0xFFEBEEF7),
            surfaceContainerHighest = Color(0xFFE4E8F3),
            surfaceContainerLow = Color(0xFFF8F9FD),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),
            error = Color(0xFFDC2626)
        )
    }
}

object AppFonts {
    @Volatile
    private var cached: FontFamily? = null
    @Volatile
    private var checked = false

    private fun exists(context: Context, path: String): Boolean = try {
        context.assets.open(path).use { it.available() > 20_000 }
    } catch (e: Exception) {
        false
    }

    /** Vazirmatn is downloaded by the GitHub workflow; falls back to the system font if missing. */
    @OptIn(ExperimentalTextApi::class)
    fun family(context: Context): FontFamily? {
        if (checked) return cached
        val am = context.assets
        val fonts = ArrayList<Font>()
        val map = listOf(
            "fonts/Vazirmatn-Regular.ttf" to FontWeight.Normal,
            "fonts/Vazirmatn-Medium.ttf" to FontWeight.Medium,
            "fonts/Vazirmatn-Bold.ttf" to FontWeight.Bold,
            "fonts/Vazirmatn-ExtraBold.ttf" to FontWeight.ExtraBold
        )
        for ((path, weight) in map) {
            if (exists(context, path)) fonts.add(Font(path = path, assetManager = am, weight = weight))
        }
        cached = if (fonts.any { it.weight == FontWeight.Normal }) {
            // make SemiBold/Black resolve to the closest real file
            FontFamily(fonts)
        } else null
        checked = true
        return cached
    }
}

private fun TextStyle.withFamily(f: FontFamily?): TextStyle = if (f == null) this else copy(fontFamily = f)

private fun typography(f: FontFamily?): Typography {
    val b = Typography()
    return Typography(
        displayLarge = b.displayLarge.withFamily(f),
        displayMedium = b.displayMedium.withFamily(f),
        displaySmall = b.displaySmall.withFamily(f),
        headlineLarge = b.headlineLarge.withFamily(f),
        headlineMedium = b.headlineMedium.withFamily(f),
        headlineSmall = b.headlineSmall.withFamily(f),
        titleLarge = b.titleLarge.withFamily(f),
        titleMedium = b.titleMedium.withFamily(f),
        titleSmall = b.titleSmall.withFamily(f),
        bodyLarge = b.bodyLarge.withFamily(f),
        bodyMedium = b.bodyMedium.withFamily(f),
        bodySmall = b.bodySmall.withFamily(f),
        labelLarge = b.labelLarge.withFamily(f),
        labelMedium = b.labelMedium.withFamily(f),
        labelSmall = b.labelSmall.withFamily(f)
    )
}

@Composable
fun VazhixTheme(themeMode: Int, paletteIndex: Int, fontScale: Float, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val palette = Palettes[paletteIndex.coerceIn(0, Palettes.size - 1)]
    val context = LocalContext.current
    val family = remember { AppFonts.family(context) }
    val typo = remember(family) { typography(family) }
    val density = LocalDensity.current
    val scaled = Density(density.density, density.fontScale * fontScale.coerceIn(0.8f, 1.4f))
    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalIsDark provides dark,
        LocalDensity provides scaled
    ) {
        MaterialTheme(colorScheme = scheme(palette, dark), typography = typo, content = content)
    }
}
