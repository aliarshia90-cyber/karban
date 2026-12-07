package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.ThemeMode

@Immutable
data class KarbanExtendedColors(
    val heroGradientStart: Color,
    val heroGradientMid: Color,
    val heroGradientEnd: Color,
    val chartWork: Color,
    val chartOvertime: Color,
    val chartShortage: Color,
    val chartLateness: Color,
    val chartAbsence: Color,
    val chartLeave: Color,
    val chartMission: Color,
    val proGold: Color,
    val proGoldContainer: Color,
    val isDarkSurface: Boolean
)

@Immutable
data class KarbanAppearanceConfig(
    val cornerStyle: AppearanceCornerStyle = AppearanceCornerStyle.ROUNDED,
    val compactCards: Boolean = false,
    val cardCornerDp: Dp = 20.dp,
    val buttonCornerDp: Dp = 14.dp,
    val cardPaddingDp: Dp = 16.dp
)

val LocalKarbanColors = staticCompositionLocalOf {
    KarbanExtendedColors(
        heroGradientStart = Navy950,
        heroGradientMid = Navy900,
        heroGradientEnd = Turquoise600,
        chartWork = StatusWork,
        chartOvertime = StatusOvertime,
        chartShortage = StatusShortage,
        chartLateness = StatusLateness,
        chartAbsence = StatusAbsence,
        chartLeave = StatusLeave,
        chartMission = StatusMission,
        proGold = ProGold,
        proGoldContainer = ProGoldContainer,
        isDarkSurface = false
    )
}

val LocalKarbanAppearance = staticCompositionLocalOf { KarbanAppearanceConfig() }

val MaterialTheme.karbanColors: KarbanExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalKarbanColors.current

val MaterialTheme.karbanAppearance: KarbanAppearanceConfig
    @Composable
    @ReadOnlyComposable
    get() = LocalKarbanAppearance.current

// 1. Classic Navy-Turquoise (Free Default)
private val KarbanLightColorScheme = lightColorScheme(
    primary = Navy900,
    onPrimary = Color.White,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy950,
    secondary = Turquoise600,
    onSecondary = Color.White,
    secondaryContainer = Turquoise100,
    onSecondaryContainer = Turquoise700,
    tertiary = Navy700,
    onTertiary = Color.White,
    tertiaryContainer = Navy50,
    onTertiaryContainer = Navy900,
    background = Color(0xFFF4F7FB),
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate700,
    outline = Slate300,
    outlineVariant = Slate200,
    error = StatusAbsence,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val KarbanDarkColorScheme = darkColorScheme(
    primary = Turquoise400,
    onPrimary = Navy950,
    primaryContainer = Navy800,
    onPrimaryContainer = Navy100,
    secondary = Turquoise500,
    onSecondary = Navy950,
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Turquoise100,
    tertiary = Navy100,
    onTertiary = Navy950,
    tertiaryContainer = Color(0xFF1E3A5F),
    onTertiaryContainer = Navy100,
    background = Color(0xFF08121E),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF0F1E30),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF172A42),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

// 2. Pro Blue (آبی حرفه‌ای)
private val ProBlueLightScheme = lightColorScheme(
    primary = ProBlue700,
    onPrimary = Color.White,
    primaryContainer = ProBlue100,
    onPrimaryContainer = ProBlue950,
    secondary = ProBlue500,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF075985),
    tertiary = ProBlue900,
    onTertiary = Color.White,
    tertiaryContainer = ProBlue50,
    onTertiaryContainer = ProBlue950,
    background = Color(0xFFF2F6FD),
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Color(0xFFE8F0FC),
    onSurfaceVariant = Slate700,
    outline = Color(0xFFBFDBFE),
    outlineVariant = Color(0xFFDBEAFE),
    error = StatusAbsence,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val ProBlueDarkScheme = darkColorScheme(
    primary = ProBlue400,
    onPrimary = ProBlue950,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = ProBlue100,
    secondary = Color(0xFF38BDF8),
    onSecondary = ProBlue950,
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF93C5FD),
    onTertiary = ProBlue950,
    background = Color(0xFF071124),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF0E1C36),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF172B4D),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E3354),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

// 3. Pro Modern Dark (تیره مدرن)
private val ProModernDarkScheme = darkColorScheme(
    primary = CyanNeon400,
    onPrimary = Obsidian950,
    primaryContainer = Color(0xFF164E63),
    onPrimaryContainer = CyanNeon300,
    secondary = MintNeon400,
    onSecondary = Obsidian950,
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = AmberNeon400,
    onTertiary = Obsidian950,
    tertiaryContainer = Color(0xFF451A03),
    onTertiaryContainer = ProGoldContainer,
    background = Obsidian950,
    onBackground = Color(0xFFF1F5F9),
    surface = Obsidian900,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Obsidian800,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Obsidian700,
    outlineVariant = Color(0xFF1F2937),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF881337),
    onErrorContainer = Color(0xFFFFE4E6)
)

// 4. Pro Elegant Purple (بنفش شیک)
private val ProPurpleLightScheme = lightColorScheme(
    primary = Purple700,
    onPrimary = Color.White,
    primaryContainer = Purple100,
    onPrimaryContainer = Purple950,
    secondary = RoseAccent500,
    onSecondary = Color.White,
    secondaryContainer = RoseAccent100,
    onSecondaryContainer = Color(0xFF831843),
    tertiary = Purple900,
    onTertiary = Color.White,
    tertiaryContainer = Purple50,
    onTertiaryContainer = Purple950,
    background = Color(0xFFF8F5FF),
    onBackground = Color(0xFF1E1035),
    surface = Color.White,
    onSurface = Color(0xFF1E1035),
    surfaceVariant = Color(0xFFF1EBFE),
    onSurfaceVariant = Color(0xFF4C3A6E),
    outline = Color(0xFFD8B4FE),
    outlineVariant = Color(0xFFE9D5FF),
    error = StatusAbsence,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val ProPurpleDarkScheme = darkColorScheme(
    primary = Purple400,
    onPrimary = Purple950,
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Purple100,
    secondary = Color(0xFFF472B6),
    onSecondary = Color(0xFF500724),
    secondaryContainer = Color(0xFF831843),
    onSecondaryContainer = RoseAccent100,
    tertiary = Color(0xFFC4B5FD),
    onTertiary = Purple950,
    background = Color(0xFF120824),
    onBackground = Color(0xFFF3E8FF),
    surface = Color(0xFF1B0F33),
    onSurface = Color(0xFFFAF5FF),
    surfaceVariant = Color(0xFF28184A),
    onSurfaceVariant = Color(0xFFD8B4FE),
    outline = Color(0xFF581C87),
    outlineVariant = Color(0xFF3B1A6E),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val KarbanShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun shapesForCornerStyle(style: AppearanceCornerStyle): Shapes = when (style) {
    AppearanceCornerStyle.ROUNDED -> KarbanShapes
    AppearanceCornerStyle.SOFT_PILL -> Shapes(
        extraSmall = RoundedCornerShape(12.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(32.dp)
    )
    AppearanceCornerStyle.SHARP -> Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun animatedColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 320)
    val primary by animateColorAsState(target.primary, spec, label = "primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, spec, label = "secondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "onSecondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "secondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "onSecondaryContainer")
    val background by animateColorAsState(target.background, spec, label = "background")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "onBackground")
    val surface by animateColorAsState(target.surface, spec, label = "surface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "onSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "surfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "onSurfaceVariant")
    val outlineVariant by animateColorAsState(target.outlineVariant, spec, label = "outlineVariant")

    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outlineVariant = outlineVariant
    )
}

@Composable
fun KarbanTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appThemeOption: AppThemeOption = AppThemeOption.CLASSIC_NAVY_TURQUOISE,
    cornerStyle: AppearanceCornerStyle = AppearanceCornerStyle.ROUNDED,
    compactCards: Boolean = false,
    isProUnlocked: Boolean = false,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val systemOrUserDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Pro themes are strictly gated behind Pro entitlement; Free always stays on Classic Navy-Turquoise
    val effectiveThemeOption = if (isProUnlocked) appThemeOption else AppThemeOption.CLASSIC_NAVY_TURQUOISE
    val effectiveCornerStyle = if (isProUnlocked) cornerStyle else AppearanceCornerStyle.ROUNDED
    val effectiveCompactCards = if (isProUnlocked) compactCards else false

    val (targetScheme, isDarkSurface) = when (effectiveThemeOption) {
        AppThemeOption.CLASSIC_NAVY_TURQUOISE -> {
            (if (systemOrUserDark) KarbanDarkColorScheme else KarbanLightColorScheme) to systemOrUserDark
        }
        AppThemeOption.PRO_BLUE -> {
            val useDark = themeMode == ThemeMode.DARK
            (if (useDark) ProBlueDarkScheme else ProBlueLightScheme) to useDark
        }
        AppThemeOption.PRO_MODERN_DARK -> {
            ProModernDarkScheme to true
        }
        AppThemeOption.PRO_ELEGANT_PURPLE -> {
            val useDark = themeMode == ThemeMode.DARK
            (if (useDark) ProPurpleDarkScheme else ProPurpleLightScheme) to useDark
        }
    }

    val extendedColors = when (effectiveThemeOption) {
        AppThemeOption.CLASSIC_NAVY_TURQUOISE -> KarbanExtendedColors(
            heroGradientStart = Navy950,
            heroGradientMid = Navy900,
            heroGradientEnd = Turquoise600,
            chartWork = StatusWork,
            chartOvertime = StatusOvertime,
            chartShortage = StatusShortage,
            chartLateness = StatusLateness,
            chartAbsence = StatusAbsence,
            chartLeave = StatusLeave,
            chartMission = StatusMission,
            proGold = if (isDarkSurface) ProGoldLight else ProGold,
            proGoldContainer = if (isDarkSurface) ProGoldDarkContainer else ProGoldContainer,
            isDarkSurface = isDarkSurface
        )
        AppThemeOption.PRO_BLUE -> KarbanExtendedColors(
            heroGradientStart = ProBlue950,
            heroGradientMid = ProBlue700,
            heroGradientEnd = ProBlue500,
            chartWork = ProBlue700,
            chartOvertime = ProBlue500,
            chartShortage = Color(0xFFF59E0B),
            chartLateness = Color(0xFFE11D48),
            chartAbsence = StatusAbsence,
            chartLeave = Color(0xFF6366F1),
            chartMission = Color(0xFF0D9488),
            proGold = if (isDarkSurface) ProGoldLight else ProGold,
            proGoldContainer = if (isDarkSurface) ProGoldDarkContainer else ProGoldContainer,
            isDarkSurface = isDarkSurface
        )
        AppThemeOption.PRO_MODERN_DARK -> KarbanExtendedColors(
            heroGradientStart = Obsidian950,
            heroGradientMid = Color(0xFF132A42),
            heroGradientEnd = Color(0xFF0E7490),
            chartWork = MintNeon400,
            chartOvertime = CyanNeon400,
            chartShortage = AmberNeon400,
            chartLateness = Color(0xFFFB7185),
            chartAbsence = Color(0xFFF87171),
            chartLeave = Color(0xFFC084FC),
            chartMission = Color(0xFF38BDF8),
            proGold = ProGoldLight,
            proGoldContainer = ProGoldDarkContainer,
            isDarkSurface = true
        )
        AppThemeOption.PRO_ELEGANT_PURPLE -> KarbanExtendedColors(
            heroGradientStart = Purple950,
            heroGradientMid = Purple700,
            heroGradientEnd = RoseAccent500,
            chartWork = Purple600,
            chartOvertime = RoseAccent500,
            chartShortage = Color(0xFFD97706),
            chartLateness = Color(0xFFBE123C),
            chartAbsence = StatusAbsence,
            chartLeave = Color(0xFF0D9488),
            chartMission = Color(0xFF2563EB),
            proGold = if (isDarkSurface) ProGoldLight else ProGold,
            proGoldContainer = if (isDarkSurface) ProGoldDarkContainer else ProGoldContainer,
            isDarkSurface = isDarkSurface
        )
    }

    val appearanceConfig = KarbanAppearanceConfig(
        cornerStyle = effectiveCornerStyle,
        compactCards = effectiveCompactCards,
        cardCornerDp = effectiveCornerStyle.cardCornerDp.dp,
        buttonCornerDp = effectiveCornerStyle.buttonCornerDp.dp,
        cardPaddingDp = if (effectiveCompactCards) 12.dp else 16.dp
    )

    val colorScheme = animatedColorScheme(targetScheme)

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalKarbanColors provides extendedColors,
        LocalKarbanAppearance provides appearanceConfig
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KarbanTypography,
            shapes = shapesForCornerStyle(effectiveCornerStyle),
            content = content
        )
    }
}
