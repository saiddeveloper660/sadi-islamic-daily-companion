package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class SadiAppTheme(
    val id: String,
    val titleBangla: String,
    val primaryColorLight: Color,
    val accentColorLight: Color,
    val bgLight: Color,
    val surfaceLight: Color,
    val primaryColorDark: Color,
    val accentColorDark: Color,
    val bgDark: Color,
    val surfaceDark: Color
) {
    EMERALD(
        id = "EMERALD",
        titleBangla = "মরু-সবুজ (ক্লাসিক)",
        primaryColorLight = Emerald700,
        accentColorLight = GoldBase,
        bgLight = IvoryBackground,
        surfaceLight = CreamSurface,
        primaryColorDark = Emerald400,
        accentColorDark = GoldLight,
        bgDark = DarkBg,
        surfaceDark = DarkSurface
    ),
    MIDNIGHT_BLUE(
        id = "MIDNIGHT_BLUE",
        titleBangla = "গাঢ় রাত ও আসমানি",
        primaryColorLight = Color(0xFF1E3A8A),
        accentColorLight = Color(0xFF0284C7),
        bgLight = Color(0xFFF1F5F9),
        surfaceLight = Color(0xFFFFFFFF),
        primaryColorDark = Color(0xFF60A5FA),
        accentColorDark = Color(0xFF38BDF8),
        bgDark = Color(0xFF0B0F19),
        surfaceDark = Color(0xFF111827)
    ),
    AMBER_GOLD(
        id = "AMBER_GOLD",
        titleBangla = "সোনালী অ্যাম্বার ও উড",
        primaryColorLight = Color(0xFFB45309),
        accentColorLight = Color(0xFFD97706),
        bgLight = Color(0xFFFFFBEB),
        surfaceLight = Color(0xFFFFFDF5),
        primaryColorDark = Color(0xFFFBBF24),
        accentColorDark = Color(0xFFF59E0B),
        bgDark = Color(0xFF17120A),
        surfaceDark = Color(0xFF231B10)
    ),
    OLIVE_SAGE(
        id = "OLIVE_SAGE",
        titleBangla = "মসজিদুল আকসা অলিভ",
        primaryColorLight = Color(0xFF3A5A40),
        accentColorLight = Color(0xFFDDA15E),
        bgLight = Color(0xFFF6F7F2),
        surfaceLight = Color(0xFFFFFFFF),
        primaryColorDark = Color(0xFFA3B18A),
        accentColorDark = Color(0xFFBC6C25),
        bgDark = Color(0xFF0F1511),
        surfaceDark = Color(0xFF1A231C)
    ),
    CALM_VIOLET(
        id = "CALM_VIOLET",
        titleBangla = "শান্ত ল্যাভেন্ডার / বেগুনি",
        primaryColorLight = Color(0xFF581C87),
        accentColorLight = Color(0xFF9333EA),
        bgLight = Color(0xFFFAF5FF),
        surfaceLight = Color(0xFFFFFFFF),
        primaryColorDark = Color(0xFFC084FC),
        accentColorDark = Color(0xFFA855F7),
        bgDark = Color(0xFF13091B),
        surfaceDark = Color(0xFF1F102B)
    );

    companion object {
        fun fromId(id: String): SadiAppTheme {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: EMERALD
        }
    }
}

fun getSadiColorScheme(theme: SadiAppTheme, darkTheme: Boolean): ColorScheme {
    return if (darkTheme) {
        val darkPrimaryContainer = lerp(theme.surfaceDark, theme.primaryColorDark, 0.14f)
        val darkSecondaryContainer = lerp(theme.surfaceDark, theme.accentColorDark, 0.14f)
        val darkSurfaceVariant = lerp(theme.surfaceDark, Color.White, 0.08f)
        darkColorScheme(
            primary = theme.primaryColorDark,
            onPrimary = Color(0xFF0F172A),
            primaryContainer = darkPrimaryContainer,
            onPrimaryContainer = theme.primaryColorDark,
            secondary = theme.accentColorDark,
            onSecondary = Color(0xFF0F172A),
            secondaryContainer = darkSecondaryContainer,
            onSecondaryContainer = theme.accentColorDark,
            background = theme.bgDark,
            onBackground = Color(0xFFE2E8F0),
            surface = theme.surfaceDark,
            onSurface = Color(0xFFE2E8F0),
            surfaceVariant = darkSurfaceVariant,
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color(0xFF475569),
            outlineVariant = Color(0xFF334155),
            error = Color(0xFFF87171),
            onError = Color(0xFF5B1111),
            errorContainer = Color(0xFF991B1B),
            onErrorContainer = Color(0xFFFEE2E2)
        )
    } else {
        lightColorScheme(
            primary = theme.primaryColorLight,
            onPrimary = Color.White,
            primaryContainer = theme.bgLight,
            onPrimaryContainer = theme.primaryColorLight,
            secondary = theme.accentColorLight,
            onSecondary = Color.White,
            secondaryContainer = theme.surfaceLight,
            onSecondaryContainer = theme.primaryColorLight,
            background = theme.bgLight,
            onBackground = Color(0xFF0F172A),
            surface = theme.surfaceLight,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = theme.bgLight,
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
            error = StatusMissedLight,
            onError = Color.White,
            errorContainer = StatusMissedContainerLight,
            onErrorContainer = Color(0xFF7F1D1D)
        )
    }
}

@Composable
fun MyApplicationTheme(
    themeName: String = "EMERALD",
    darkModeOption: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (darkModeOption) {
        "LIGHT" -> false
        "DARK" -> true
        else -> systemDark
    }

    val sadiTheme = SadiAppTheme.fromId(themeName)
    val colorScheme = getSadiColorScheme(sadiTheme, isDark)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
