package com.carlese.dispensa.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Chiaro"),
    DARK("Scuro")
}

/**
 * Accent palettes available in Dispensa. Each entry carries the Material 3 tonal values needed
 * for both light and dark schemes, plus a swatch used by the appearance picker.
 */
enum class AppAccentColor(
    val label: String,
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
        label = "Verde acqua",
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
        label = "Blu",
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
        label = "Giallo",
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
        label = "Arancione",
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
        label = "Rosso",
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
        label = "Viola",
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
        label = "Nero",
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

val DispensaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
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

    val baseScheme = if (useDark) darkColorScheme(
            primary = accentColor.primaryDark,
            onPrimary = accentColor.onPrimaryDark,
            primaryContainer = accentColor.containerDark,
            onPrimaryContainer = accentColor.onContainerDark,
            secondary = DarkTerracottaSecondary,
            onSecondary = Color(0xFF4B1505),
            secondaryContainer = DarkTerracottaContainer,
            onSecondaryContainer = TerracottaContainer,
            tertiary = DarkSaffronTertiary,
            onTertiary = Color(0xFF3E2900),
            tertiaryContainer = DarkSaffronContainer,
            onTertiaryContainer = SaffronContainer,
            background = DarkBackground,
            onBackground = DarkOnSurface,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            surfaceContainerLowest = Color(0xFF0B1120),
            surfaceContainerLow = Color(0xFF111827),
            surfaceContainer = Color(0xFF1E293B),
            surfaceContainerHigh = Color(0xFF273449),
            outline = Color(0xFF273449),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
    ) else lightColorScheme(
            primary = accentColor.primaryLight,
            onPrimary = accentColor.onPrimaryLight,
            primaryContainer = accentColor.containerLight,
            onPrimaryContainer = accentColor.onContainerLight,
            secondary = TerracottaSecondary,
            onSecondary = Color.White,
            secondaryContainer = TerracottaContainer,
            onSecondaryContainer = OnTerracottaContainer,
            tertiary = SaffronTertiary,
            onTertiary = Color.White,
            tertiaryContainer = SaffronContainer,
            onTertiaryContainer = OnSaffronContainer,
            background = CreamBackground,
            onBackground = InkOnBackground,
            surface = WarmSurface,
            onSurface = InkOnBackground,
            surfaceVariant = LinenSurfaceVariant,
            onSurfaceVariant = MutedOnSurfaceVariant,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color.White,
            surfaceContainer = Color(0xFFF1F5F9),
            surfaceContainerHigh = Color(0xFFE2E8F0),
            surfaceContainerHighest = Color(0xFFE2E8F0),
            outline = WarmOutline,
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
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color(0xFF0A0A0A),
                surfaceContainer = Color(0xFF111111),
                surfaceContainerHigh = Color(0xFF181818)
            )
        } else {
            baseScheme
        }
    }

    val motionScheme = remember { MotionScheme.expressive() }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = motionScheme,
        shapes = DispensaShapes,
        content = content
    )
}
