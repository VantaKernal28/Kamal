package com.music.bitchord.ui.theme

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val KamalObsidian = Color(0xFF090612)
val KamalSurface = Color(0xFF141022)
val KamalSurfaceElevated = Color(0xFF1E1833)
val KamalLavender = Color(0xFFA78BFA)
val KamalLavenderSoft = Color(0xFFC4B5FD)
val KamalLavenderMuted = Color(0xFF9F96B8)

private val KamalDarkColors = darkColorScheme(
    primary = KamalLavender,
    onPrimary = Color(0xFF110A24),
    primaryContainer = Color(0xFF2D204D),
    onPrimaryContainer = KamalLavenderSoft,
    secondary = KamalLavenderSoft,
    onSecondary = Color(0xFF160E2B),
    background = KamalObsidian,
    onBackground = Color.White,
    surface = KamalSurface,
    onSurface = Color.White,
    surfaceVariant = KamalSurfaceElevated,
    onSurfaceVariant = KamalLavenderMuted,
    outline = Color(0xFF342B52),
)

private val KamalTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = 0.4.sp,
    ),
)

@Composable
fun KamalTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KamalDarkColors,
        typography = KamalTypography,
        content = content,
    )
}

@Composable
fun SystemBarIcons(darkIcons: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }
        .filterIsInstance<Activity>()
        .firstOrNull()
        ?.window ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = darkIcons
            isAppearanceLightNavigationBars = darkIcons
        }
    }
}
