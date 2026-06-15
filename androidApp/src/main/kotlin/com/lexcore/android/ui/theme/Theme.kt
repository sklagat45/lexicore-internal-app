package com.lexcore.android.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// ─── Brand colours ────────────────────────────────────────────────────────────

object LexCoreColors {
    // Navy
    val Navy950   = Color(0xFF060D17)
    val Navy900   = Color(0xFF0B1929)
    val Navy800   = Color(0xFF1B3A5C)
    val Navy700   = Color(0xFF1F4076)
    val Navy600   = Color(0xFF254F91)
    val Navy500   = Color(0xFF3469AC)
    val Navy200   = Color(0xFFBBD0EB)
    val Navy100   = Color(0xFFDCE6F4)
    val Navy50    = Color(0xFFF0F4FA)

    // Gold
    val Gold500   = Color(0xFFC9922E)
    val Gold600   = Color(0xFFA16207)
    val Gold100   = Color(0xFFFEF9C3)
    val Gold50    = Color(0xFFFEFCE8)

    // Semantic
    val Success   = Color(0xFF1D9E75)
    val SuccessBg = Color(0xFFE1F5EE)
    val Warning   = Color(0xFFB45309)
    val WarningBg = Color(0xFFFEF3C7)
    val Error     = Color(0xFFB91C1C)
    val ErrorBg   = Color(0xFFFEF2F2)

    // Neutrals
    val Gray900   = Color(0xFF111827)
    val Gray700   = Color(0xFF374151)
    val Gray500   = Color(0xFF6B7280)
    val Gray200   = Color(0xFFE5E7EB)
    val Gray100   = Color(0xFFF3F4F6)
    val Gray50    = Color(0xFFF9FAFB)
}

// ─── Light colour scheme ──────────────────────────────────────────────────────

private val LightColorScheme = lightColorScheme(
    primary            = LexCoreColors.Navy800,
    onPrimary          = Color.White,
    primaryContainer   = LexCoreColors.Navy100,
    onPrimaryContainer = LexCoreColors.Navy900,

    secondary          = LexCoreColors.Gold500,
    onSecondary        = Color.White,
    secondaryContainer = LexCoreColors.Gold100,
    onSecondaryContainer = LexCoreColors.Gold600,

    tertiary           = LexCoreColors.Success,
    onTertiary         = Color.White,

    background         = LexCoreColors.Gray50,
    onBackground       = LexCoreColors.Gray900,

    surface            = Color.White,
    onSurface          = LexCoreColors.Gray900,
    surfaceVariant     = LexCoreColors.Navy50,
    onSurfaceVariant   = LexCoreColors.Gray700,

    error              = LexCoreColors.Error,
    onError            = Color.White,
    errorContainer     = LexCoreColors.ErrorBg,
    onErrorContainer   = LexCoreColors.Error,

    outline            = LexCoreColors.Gray200,
    outlineVariant     = LexCoreColors.Gray100,
)

// ─── Dark colour scheme ───────────────────────────────────────────────────────

private val DarkColorScheme = darkColorScheme(
    primary            = LexCoreColors.Navy200,
    onPrimary          = LexCoreColors.Navy900,
    primaryContainer   = LexCoreColors.Navy700,
    onPrimaryContainer = LexCoreColors.Navy100,

    secondary          = LexCoreColors.Gold500,
    onSecondary        = LexCoreColors.Navy900,

    background         = LexCoreColors.Navy950,
    onBackground       = LexCoreColors.Gray100,

    surface            = LexCoreColors.Navy900,
    onSurface          = LexCoreColors.Gray100,
    surfaceVariant     = Color(0xFF1A2D3D),
    onSurfaceVariant   = LexCoreColors.Navy200,

    error              = Color(0xFFFF8A8A),
    errorContainer     = Color(0xFF7F1D1D),
)

// ─── Typography ───────────────────────────────────────────────────────────────

val LexCoreTypography = Typography(
    displayLarge  = TextStyle(fontWeight = FontWeight.Bold,   fontSize = 57.sp, lineHeight = 64.sp),
    displayMedium = TextStyle(fontWeight = FontWeight.Bold,   fontSize = 45.sp, lineHeight = 52.sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium= TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge    = TextStyle(fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium   = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall    = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge     = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium    = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall     = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge    = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium   = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall    = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
)

// ─── Theme ────────────────────────────────────────────────────────────────────

@Composable
fun LexCoreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,     // Disabled — use LexCore brand palette
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else      -> LightColorScheme
    }

    // Update status bar colour
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = LexCoreTypography,
        content     = content
    )
}

// ─── Extended colours available via CompositionLocal ─────────────────────────

data class LexCoreExtendedColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val stageBadge: Map<String, Color>
)

val LocalExtendedColors = staticCompositionLocalOf {
    LexCoreExtendedColors(
        success          = LexCoreColors.Success,
        successContainer = LexCoreColors.SuccessBg,
        warning          = LexCoreColors.Warning,
        warningContainer = LexCoreColors.WarningBg,
        stageBadge = mapOf(
            "INTAKE"    to Color(0xFF6B7280),
            "ACTIVE"    to LexCoreColors.Navy600,
            "DISCOVERY" to LexCoreColors.Warning,
            "HEARING"   to Color(0xFF7C3AED),
            "JUDGMENT"  to LexCoreColors.Gold500,
            "CLOSED"    to LexCoreColors.Success
        )
    )
}
