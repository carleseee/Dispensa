package com.carlese.dispensa.app.ui.theme

import android.app.Activity
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carlese.dispensa.app.R

enum class AppThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Accent palettes available in Dispensa. Each entry carries the Material 3 tonal values needed
 * for both light and dark schemes, plus a swatch used by the appearance picker.
 */
enum class AppAccentColor(
    @StringRes val labelRes: Int,
    val swatch: Color,
    val checkOnSwatch: Color,
    val primaryLight: Color,
    val onPrimaryLight: Color,
    val containerLight: Color,
    val onContainerLight: Color,
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val containerDark: Color,
    val onContainerDark: Color
) {
    TEAL(
        labelRes = R.string.settings_accent_teal,
        swatch = Color(0xFF0D9488),
        checkOnSwatch = Color.White,
        primaryLight = Color(0xFF0D9488),
        onPrimaryLight = Color.White,
        containerLight = Color(0xFFCCFBF1),
        onContainerLight = Color(0xFF042F2E),
        primaryDark = Color(0xFF5EEAD4),
        onPrimaryDark = Color(0xFF042F2E),
        containerDark = Color(0xFF115E59),
        onContainerDark = Color(0xFFCCFBF1)
    ),
    BLUE(
        labelRes = R.string.settings_accent_blue,
        swatch = Color(0xFF0EA5E9),
        checkOnSwatch = Color.White,
        primaryLight = Color(0xFF0284C7),
        onPrimaryLight = Color.White,
        containerLight = Color(0xFFCBE5FF),
        onContainerLight = Color(0xFF091E32),
        primaryDark = Color(0xFF38BDF8),
        onPrimaryDark = Color(0xFF082F49),
        containerDark = Color(0xFF075985),
        onContainerDark = Color(0xFFE0F2FE)
    ),
    YELLOW(
        labelRes = R.string.settings_accent_yellow,
        swatch = Color(0xFFFACC15),
        checkOnSwatch = Color(0xFF0F172A),
        primaryLight = Color(0xFFEAB308),
        onPrimaryLight = Color(0xFF0F172A),
        containerLight = Color(0xFFFEF9C3),
        onContainerLight = Color(0xFF713F12),
        primaryDark = Color(0xFFFDE047),
        onPrimaryDark = Color(0xFF0F172A),
        containerDark = Color(0xFF854D0E),
        onContainerDark = Color(0xFFFEF9C3)
    ),
    ORANGE(
        labelRes = R.string.settings_accent_orange,
        swatch = Color(0xFFEA580C),
        checkOnSwatch = Color.White,
        primaryLight = Color(0xFFEA580C),
        onPrimaryLight = Color.White,
        containerLight = Color(0xFFFFEDD5),
        onContainerLight = Color(0xFF7C2D12),
        primaryDark = Color(0xFFFDBA74),
        onPrimaryDark = Color(0xFF431407),
        containerDark = Color(0xFF9A3412),
        onContainerDark = Color(0xFFFFEDD5)
    ),
    RED(
        labelRes = R.string.settings_accent_red,
        swatch = Color(0xFFDC2626),
        checkOnSwatch = Color.White,
        primaryLight = Color(0xFFDC2626),
        onPrimaryLight = Color.White,
        containerLight = Color(0xFFFEE2E2),
        onContainerLight = Color(0xFF7F1D1D),
        primaryDark = Color(0xFFFCA5A5),
        onPrimaryDark = Color(0xFF450A0A),
        containerDark = Color(0xFF991B1B),
        onContainerDark = Color(0xFFFEE2E2)
    ),
    PURPLE(
        labelRes = R.string.settings_accent_purple,
        swatch = Color(0xFF7C3AED),
        checkOnSwatch = Color.White,
        primaryLight = Color(0xFF7C3AED),
        onPrimaryLight = Color.White,
        containerLight = Color(0xFFF3E8FF),
        onContainerLight = Color(0xFF4C1D95),
        primaryDark = Color(0xFFD8B4FE),
        onPrimaryDark = Color(0xFF2E1065),
        containerDark = Color(0xFF6B21A8),
        onContainerDark = Color(0xFFF3E8FF)
    ),
    BLACK(
        labelRes = R.string.settings_accent_black,
        swatch = Color(0xFF18181B),
        checkOnSwatch = Color.White,
        primaryLight = Color(0xFF18181B),
        onPrimaryLight = Color.White,
        containerLight = Color(0xFFE4E4E7),
        onContainerLight = Color(0xFF18181B),
        primaryDark = Color(0xFFF4F4F5),
        onPrimaryDark = Color(0xFF18181B),
        containerDark = Color(0xFF27272A),
        onContainerDark = Color(0xFFF4F4F5)
    )
}

/** Accent used by detail controls while primary actions stay ink/white. */
val LocalDispensaAccent = staticCompositionLocalOf { Color.Unspecified }
val LocalOnDispensaAccent = staticCompositionLocalOf { Color.Unspecified }

val DispensaShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val DispensaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 42.sp,
        lineHeight = 46.sp,
        letterSpacing = (-1.8).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-1.4).sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-1.1).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.45).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = (-0.05).sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.15.sp
    )
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DispensaTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    accentColor: AppAccentColor = AppAccentColor.BLUE,
    amoledPureBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    val baseScheme = if (useDark) darkColorScheme(
            primary = OpenInkDark,
            onPrimary = OpenCanvasDark,
            primaryContainer = accentColor.containerDark,
            onPrimaryContainer = accentColor.onContainerDark,
            secondary = OpenMutedDark,
            onSecondary = OpenCanvasDark,
            secondaryContainer = accentColor.containerDark,
            onSecondaryContainer = accentColor.onContainerDark,
            tertiary = DarkSaffronTertiary,
            onTertiary = Color(0xFF3E2900),
            tertiaryContainer = DarkSaffronContainer,
            onTertiaryContainer = SaffronContainer,
            background = OpenCanvasDark,
            onBackground = OpenInkDark,
            surface = OpenSurfaceDark,
            onSurface = OpenInkDark,
            surfaceVariant = OpenSurfaceContainerDark,
            onSurfaceVariant = OpenMutedDark,
            surfaceContainerLowest = Color(0xFF0A0A0C),
            surfaceContainerLow = OpenSurfaceDark,
            surfaceContainer = OpenSurfaceContainerDark,
            surfaceContainerHigh = OpenSurfaceContainerHighDark,
            surfaceContainerHighest = Color(0xFF2D2D32),
            outline = OpenOutlineDark,
            outlineVariant = OpenOutlineDark,
            surfaceTint = Color.Transparent,
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
    ) else lightColorScheme(
            primary = OpenInkLight,
            onPrimary = OpenSurfaceLight,
            primaryContainer = accentColor.containerLight,
            onPrimaryContainer = accentColor.onContainerLight,
            secondary = OpenMutedLight,
            onSecondary = OpenSurfaceLight,
            secondaryContainer = accentColor.containerLight,
            onSecondaryContainer = accentColor.onContainerLight,
            tertiary = SaffronTertiary,
            onTertiary = Color.White,
            tertiaryContainer = SaffronContainer,
            onTertiaryContainer = OnSaffronContainer,
            background = OpenCanvasLight,
            onBackground = OpenInkLight,
            surface = OpenSurfaceLight,
            onSurface = OpenInkLight,
            surfaceVariant = OpenSurfaceContainerLight,
            onSurfaceVariant = OpenMutedLight,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color.White,
            surfaceContainer = OpenSurfaceContainerLight,
            surfaceContainerHigh = OpenSurfaceContainerHighLight,
            surfaceContainerHighest = Color(0xFFE0E0D9),
            outline = OpenOutlineLight,
            outlineVariant = OpenOutlineLight,
            surfaceTint = Color.Transparent,
            error = ExpiredCrimson,
            onError = Color.White,
            errorContainer = ExpiredCrimsonContainer,
            onErrorContainer = Color(0xFF410002)
    )

    val colorScheme = remember(baseScheme, useDark, amoledPureBlack) {
        if (useDark && amoledPureBlack) {
            baseScheme.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceVariant = Color(0xFF121215),
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color(0xFF080809),
                surfaceContainer = Color(0xFF101012),
                surfaceContainerHigh = Color(0xFF17171A),
                surfaceContainerHighest = Color(0xFF1E1E22)
            )
        } else {
            baseScheme
        }
    }

    val motionScheme = remember { MotionScheme.expressive() }
    val accent = if (useDark) accentColor.primaryDark else accentColor.primaryLight
    val onAccent = if (useDark) accentColor.onPrimaryDark else accentColor.onPrimaryLight

    CompositionLocalProvider(
        LocalDispensaAccent provides accent,
        LocalOnDispensaAccent provides onAccent
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            shapes = DispensaShapes,
            typography = DispensaTypography,
            content = content
        )
    }
}
