package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppFontOption
import com.example.domain.model.AppFontScaleOption
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.ThemeMode

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn, FontWeight.Normal),
    Font(R.font.vazirmatn, FontWeight.Medium),
    Font(R.font.vazirmatn, FontWeight.SemiBold),
    Font(R.font.vazirmatn, FontWeight.Bold),
)

val MarkaziFontFamily = FontFamily(
    Font(R.font.markazi_text, FontWeight.Normal),
    Font(R.font.markazi_text, FontWeight.Medium),
    Font(R.font.markazi_text, FontWeight.SemiBold),
    Font(R.font.markazi_text, FontWeight.Bold),
)

val NotoNaskhFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Medium),
    Font(R.font.noto_naskh_arabic, FontWeight.SemiBold),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold),
)

enum class KarbanThemeVisualStyle {
    CLASSIC,
    MINIMAL,
    GLASS,
}

@Immutable
data class KarbanColorTokens(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val heroGradientStart: Color,
    val heroGradientMid: Color,
    val heroGradientEnd: Color,
    val backdropGradientStart: Color,
    val backdropGradientMid: Color,
    val backdropGradientEnd: Color,
    val glassBorderHighlight: Color,
    val chartWork: Color,
    val chartOvertime: Color,
    val chartShortage: Color,
    val chartLateness: Color,
    val chartAbsence: Color,
    val chartLeave: Color,
    val chartMission: Color,
    val proGold: Color,
    val proGoldContainer: Color,
    val isDarkSurface: Boolean,
)

@Immutable
data class KarbanAppearanceConfig(
    val visualStyle: KarbanThemeVisualStyle = KarbanThemeVisualStyle.CLASSIC,
    val resolvedFont: AppFontOption = AppFontOption.MODERN,
    val fontScale: AppFontScaleOption = AppFontScaleOption.NORMAL,
    val cornerStyle: AppearanceCornerStyle = AppearanceCornerStyle.ROUNDED,
    val compactCards: Boolean = false,
    val cardCorner: Dp = 20.dp,
    val buttonCorner: Dp = 14.dp,
    val cardPadding: Dp = 16.dp,
    val cardBorderWidth: Dp = 1.dp,
    val cardBorderColorAlpha: Float = 1f,
    val cardSurfaceAlpha: Float = 1f,
    val cardShadowElevation: Dp = 0.dp,
    val useGlassBackdrop: Boolean = false,
    val useBorderedButtons: Boolean = false,
)

object SemanticColors {
    val Work = Color(0xFF0D9488)
    val Overtime = Color(0xFF0284C7)
    val Shortage = Color(0xFFD97706)
    val Lateness = Color(0xFFE11D48)
    val Absence = Color(0xFFDC2626)
    val Leave = Color(0xFF7C3AED)
    val Mission = Color(0xFF0369A1)
    val Holiday = Color(0xFFE11D48)
    val ProGold = Color(0xFFD97706)
    val ProGoldLight = Color(0xFFF59E0B)
    val SplashStart = Color(0xFF071426)
    val SplashMid = Color(0xFF0F2744)
    val SplashEnd = Color(0xFF163A5F)
    val SplashAccent = Color(0xFF2DD4BF)
    val SplashButton = Color(0xFF14B8A6)
}

fun resolveEffectiveFontOption(
    selectedFont: AppFontOption,
    effectiveTheme: AppThemeOption,
): AppFontOption = if (selectedFont == AppFontOption.THEME_DEFAULT) {
    effectiveTheme.recommendedFont
} else {
    selectedFont
}

fun fontFamilyForOption(option: AppFontOption): FontFamily = when (option) {
    AppFontOption.THEME_DEFAULT, AppFontOption.MODERN -> VazirmatnFontFamily
    AppFontOption.ELEGANT -> MarkaziFontFamily
    AppFontOption.FORMAL -> NotoNaskhFontFamily
}

fun buildKarbanTypography(
    fontFamily: FontFamily,
    scaleFactor: Float,
): Typography {
    fun scaled(sizeSp: Float) = (sizeSp * scaleFactor).sp
    fun scaledLineHeight(sizeSp: Float) = (sizeSp * scaleFactor * 1.45f).sp
    return Typography(
        displaySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = scaled(30f)),
        headlineMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = scaled(24f)),
        headlineSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = scaled(20f)),
        titleLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = scaled(18f)),
        titleMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = scaled(16f)),
        titleSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = scaled(14f)),
        bodyLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = scaled(15f), lineHeight = scaledLineHeight(15f)),
        bodyMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = scaled(14f), lineHeight = scaledLineHeight(14f)),
        bodySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = scaled(12f), lineHeight = scaledLineHeight(12f)),
        labelLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = scaled(14f)),
        labelMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = scaled(12f)),
        labelSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = scaled(11f)),
    )
}

fun resolveKarbanTokens(
    themeOption: AppThemeOption,
    isDark: Boolean,
): KarbanColorTokens = when (themeOption) {
    AppThemeOption.CLASSIC_NAVY_TURQUOISE -> if (isDark) {
        KarbanColorTokens(
            primary = Color(0xFF2DD4BF),
            onPrimary = Color(0xFF071426),
            primaryContainer = Color(0xFF163A5F),
            onPrimaryContainer = Color(0xFFDCE6F2),
            secondary = Color(0xFF14B8A6),
            onSecondary = Color(0xFF071426),
            secondaryContainer = Color(0xFF134E4A),
            onSecondaryContainer = Color(0xFFCCFBF1),
            tertiaryContainer = Color(0xFF1E3A5F),
            onTertiaryContainer = Color(0xFFDCE6F2),
            background = Color(0xFF08121E),
            onBackground = Color(0xFFE2E8F0),
            surface = Color(0xFF0F1E30),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF172A42),
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color(0xFF334155),
            outlineVariant = Color(0xFF1E293B),
            error = Color(0xFFF87171),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFEE2E2),
            heroGradientStart = Color(0xFF071426),
            heroGradientMid = Color(0xFF0F2744),
            heroGradientEnd = Color(0xFF0D9488),
            backdropGradientStart = Color(0xFF08121E),
            backdropGradientMid = Color(0xFF08121E),
            backdropGradientEnd = Color(0xFF08121E),
            glassBorderHighlight = Color(0xFF334155),
            chartWork = SemanticColors.Work,
            chartOvertime = SemanticColors.Overtime,
            chartShortage = SemanticColors.Shortage,
            chartLateness = SemanticColors.Lateness,
            chartAbsence = SemanticColors.Absence,
            chartLeave = SemanticColors.Leave,
            chartMission = SemanticColors.Mission,
            proGold = Color(0xFFF59E0B),
            proGoldContainer = Color(0xFF451A03),
            isDarkSurface = true,
        )
    } else {
        KarbanColorTokens(
            primary = Color(0xFF0F2744),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDCE6F2),
            onPrimaryContainer = Color(0xFF071426),
            secondary = Color(0xFF0D9488),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFCCFBF1),
            onSecondaryContainer = Color(0xFF0F766E),
            tertiaryContainer = Color(0xFFF1F5FA),
            onTertiaryContainer = Color(0xFF0F2744),
            background = Color(0xFFF4F7FB),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF334155),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),
            error = SemanticColors.Absence,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D),
            heroGradientStart = Color(0xFF071426),
            heroGradientMid = Color(0xFF0F2744),
            heroGradientEnd = Color(0xFF0D9488),
            backdropGradientStart = Color(0xFFF4F7FB),
            backdropGradientMid = Color(0xFFF4F7FB),
            backdropGradientEnd = Color(0xFFF4F7FB),
            glassBorderHighlight = Color(0xFFE2E8F0),
            chartWork = SemanticColors.Work,
            chartOvertime = SemanticColors.Overtime,
            chartShortage = SemanticColors.Shortage,
            chartLateness = SemanticColors.Lateness,
            chartAbsence = SemanticColors.Absence,
            chartLeave = SemanticColors.Leave,
            chartMission = SemanticColors.Mission,
            proGold = Color(0xFFD97706),
            proGoldContainer = Color(0xFFFEF3C7),
            isDarkSurface = false,
        )
    }

    AppThemeOption.MINIMAL_LIGHT -> if (isDark) {
        KarbanColorTokens(
            primary = Color(0xFFE2E8F0),
            onPrimary = Color(0xFF0F172A),
            primaryContainer = Color(0xFF1E293B),
            onPrimaryContainer = Color(0xFFF8FAFC),
            secondary = Color(0xFF38BDF8),
            onSecondary = Color(0xFF0F172A),
            secondaryContainer = Color(0xFF0C4A6E),
            onSecondaryContainer = Color(0xFFE0F2FE),
            tertiaryContainer = Color(0xFF182234),
            onTertiaryContainer = Color(0xFFE2E8F0),
            background = Color(0xFF0B0F17),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF121824),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF1B2434),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF334155),
            outlineVariant = Color(0xFF232E42),
            error = Color(0xFFF87171),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFEE2E2),
            heroGradientStart = Color(0xFF151E2E),
            heroGradientMid = Color(0xFF1E293B),
            heroGradientEnd = Color(0xFF0F766E),
            backdropGradientStart = Color(0xFF0B0F17),
            backdropGradientMid = Color(0xFF0B0F17),
            backdropGradientEnd = Color(0xFF0B0F17),
            glassBorderHighlight = Color(0xFF334155),
            chartWork = Color(0xFF38BDF8),
            chartOvertime = Color(0xFF34D399),
            chartShortage = Color(0xFFFBBF24),
            chartLateness = Color(0xFFFB7185),
            chartAbsence = Color(0xFFF87171),
            chartLeave = Color(0xFFA78BFA),
            chartMission = Color(0xFF2DD4BF),
            proGold = Color(0xFFF59E0B),
            proGoldContainer = Color(0xFF451A03),
            isDarkSurface = true,
        )
    } else {
        // Swiss Minimal Light: airy pure white surfaces, crisp slate ink, sharp hairlines
        KarbanColorTokens(
            primary = Color(0xFF1E293B),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE2E8F0),
            onPrimaryContainer = Color(0xFF0F172A),
            secondary = Color(0xFF0F766E),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFCCFBF1),
            onSecondaryContainer = Color(0xFF134E4A),
            tertiaryContainer = Color(0xFFF8FAFC),
            onTertiaryContainer = Color(0xFF334155),
            background = Color(0xFFFAFAFA),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF4F6F9),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE5E7EB),
            error = SemanticColors.Absence,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D),
            heroGradientStart = Color(0xFF1E293B),
            heroGradientMid = Color(0xFF334155),
            heroGradientEnd = Color(0xFF0F766E),
            backdropGradientStart = Color(0xFFFAFAFA),
            backdropGradientMid = Color(0xFFFAFAFA),
            backdropGradientEnd = Color(0xFFFAFAFA),
            glassBorderHighlight = Color(0xFFD1D5DB),
            chartWork = Color(0xFF1E293B),
            chartOvertime = Color(0xFF0F766E),
            chartShortage = Color(0xFFD97706),
            chartLateness = Color(0xFFE11D48),
            chartAbsence = Color(0xFFDC2626),
            chartLeave = Color(0xFF4F46E5),
            chartMission = Color(0xFF0284C7),
            proGold = Color(0xFFB45309),
            proGoldContainer = Color(0xFFFEF3C7),
            isDarkSurface = false,
        )
    }

    AppThemeOption.MODERN_GLASS -> if (isDark) {
        KarbanColorTokens(
            primary = Color(0xFF38BDF8),
            onPrimary = Color(0xFF071426),
            primaryContainer = Color(0xFF15385A),
            onPrimaryContainer = Color(0xFFE0F2FE),
            secondary = Color(0xFFA78BFA),
            onSecondary = Color(0xFF1B0F33),
            secondaryContainer = Color(0xFF311F60),
            onSecondaryContainer = Color(0xFFEDE9FE),
            tertiaryContainer = Color(0xFF102A43),
            onTertiaryContainer = Color(0xFFE0F2FE),
            background = Color(0xFF081020),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF112138),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF182D4B),
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color(0xFF3B82F6).copy(alpha = 0.45f),
            outlineVariant = Color(0xFF60A5FA).copy(alpha = 0.28f),
            error = Color(0xFFFB7185),
            errorContainer = Color(0xFF881337),
            onErrorContainer = Color(0xFFFFE4E6),
            heroGradientStart = Color(0xFF0F172A),
            heroGradientMid = Color(0xFF1D4ED8),
            heroGradientEnd = Color(0xFF7C3AED),
            backdropGradientStart = Color(0xFF07101F),
            backdropGradientMid = Color(0xFF0D1D38),
            backdropGradientEnd = Color(0xFF1A143B),
            glassBorderHighlight = Color(0xFF93C5FD).copy(alpha = 0.38f),
            chartWork = Color(0xFF38BDF8),
            chartOvertime = Color(0xFFA78BFA),
            chartShortage = Color(0xFFFBBF24),
            chartLateness = Color(0xFFFB7185),
            chartAbsence = Color(0xFFF87171),
            chartLeave = Color(0xFF34D399),
            chartMission = Color(0xFF22D3EE),
            proGold = Color(0xFFFBBF24),
            proGoldContainer = Color(0xFF451A03),
            isDarkSurface = true,
        )
    } else {
        KarbanColorTokens(
            primary = Color(0xFF0284C7),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD9F0FF),
            onPrimaryContainer = Color(0xFF073654),
            secondary = Color(0xFF6D28D9),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEDE9FE),
            onSecondaryContainer = Color(0xFF3B0764),
            tertiaryContainer = Color(0xFFEEF6FF),
            onTertiaryContainer = Color(0xFF0F172A),
            background = Color(0xFFEAF3FD),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFEFF6FF),
            onSurfaceVariant = Color(0xFF334155),
            outline = Color(0xFF60A5FA).copy(alpha = 0.55f),
            outlineVariant = Color(0xFF93C5FD).copy(alpha = 0.55f),
            error = SemanticColors.Absence,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D),
            heroGradientStart = Color(0xFF0369A1),
            heroGradientMid = Color(0xFF0284C7),
            heroGradientEnd = Color(0xFF6D28D9),
            backdropGradientStart = Color(0xFFE0F2FE),
            backdropGradientMid = Color(0xFFEDE9FE),
            backdropGradientEnd = Color(0xFFE0F7FA),
            glassBorderHighlight = Color.White.copy(alpha = 0.85f),
            chartWork = Color(0xFF0284C7),
            chartOvertime = Color(0xFF7C3AED),
            chartShortage = Color(0xFFD97706),
            chartLateness = Color(0xFFE11D48),
            chartAbsence = Color(0xFFDC2626),
            chartLeave = Color(0xFF0D9488),
            chartMission = Color(0xFF2563EB),
            proGold = Color(0xFFD97706),
            proGoldContainer = Color(0xFFFEF3C7),
            isDarkSurface = false,
        )
    }
}

private val DefaultTokens = resolveKarbanTokens(AppThemeOption.CLASSIC_NAVY_TURQUOISE, false)

val LocalKarbanColors = compositionLocalOf { DefaultTokens }
val LocalKarbanAppearance = compositionLocalOf { KarbanAppearanceConfig() }

@Composable
fun KarbanTheme(
    themeMode: ThemeMode,
    appThemeOption: AppThemeOption,
    cornerStyle: AppearanceCornerStyle,
    compactCards: Boolean,
    isProUnlocked: Boolean,
    fontOption: AppFontOption = AppFontOption.THEME_DEFAULT,
    fontScale: AppFontScaleOption = AppFontScaleOption.NORMAL,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val effectiveTheme = if (isProUnlocked) appThemeOption else AppThemeOption.CLASSIC_NAVY_TURQUOISE
    val effectiveCorner = if (isProUnlocked) cornerStyle else AppearanceCornerStyle.ROUNDED
    val effectiveCompact = if (isProUnlocked) compactCards else false
    val effectiveFontOption = if (isProUnlocked) {
        resolveEffectiveFontOption(fontOption, effectiveTheme)
    } else {
        AppFontOption.MODERN
    }
    val effectiveFontScale = if (isProUnlocked) fontScale else AppFontScaleOption.NORMAL

    val tokens = remember(effectiveTheme, useDark) {
        resolveKarbanTokens(effectiveTheme, useDark)
    }

    val appearance = remember(effectiveTheme, effectiveCorner, effectiveCompact, effectiveFontOption, effectiveFontScale, useDark) {
        when (effectiveTheme) {
            AppThemeOption.CLASSIC_NAVY_TURQUOISE -> KarbanAppearanceConfig(
                visualStyle = KarbanThemeVisualStyle.CLASSIC,
                resolvedFont = effectiveFontOption,
                fontScale = effectiveFontScale,
                cornerStyle = effectiveCorner,
                compactCards = effectiveCompact,
                cardCorner = effectiveCorner.cardCornerDp.dp,
                buttonCorner = effectiveCorner.buttonCornerDp.dp,
                cardPadding = if (effectiveCompact) 12.dp else 16.dp,
                cardBorderWidth = 1.dp,
                cardBorderColorAlpha = 1f,
                cardSurfaceAlpha = 1f,
                cardShadowElevation = 1.dp,
                useGlassBackdrop = false,
                useBorderedButtons = false,
            )
            AppThemeOption.MINIMAL_LIGHT -> KarbanAppearanceConfig(
                visualStyle = KarbanThemeVisualStyle.MINIMAL,
                resolvedFont = effectiveFontOption,
                fontScale = effectiveFontScale,
                cornerStyle = effectiveCorner,
                compactCards = effectiveCompact,
                cardCorner = maxOf(8, effectiveCorner.cardCornerDp - 6).dp,
                buttonCorner = maxOf(6, effectiveCorner.buttonCornerDp - 4).dp,
                cardPadding = if (effectiveCompact) 12.dp else 16.dp,
                cardBorderWidth = 1.dp,
                cardBorderColorAlpha = 0.9f,
                cardSurfaceAlpha = 1f,
                cardShadowElevation = 0.dp,
                useGlassBackdrop = false,
                useBorderedButtons = true,
            )
            AppThemeOption.MODERN_GLASS -> KarbanAppearanceConfig(
                visualStyle = KarbanThemeVisualStyle.GLASS,
                resolvedFont = effectiveFontOption,
                fontScale = effectiveFontScale,
                cornerStyle = effectiveCorner,
                compactCards = effectiveCompact,
                cardCorner = maxOf(18, effectiveCorner.cardCornerDp + 2).dp,
                buttonCorner = maxOf(14, effectiveCorner.buttonCornerDp + 2).dp,
                cardPadding = if (effectiveCompact) 13.dp else 17.dp,
                cardBorderWidth = 1.25.dp,
                cardBorderColorAlpha = if (useDark) 0.55f else 0.9f,
                cardSurfaceAlpha = if (useDark) 0.74f else 0.78f,
                cardShadowElevation = 4.dp,
                useGlassBackdrop = true,
                useBorderedButtons = false,
            )
        }
    }

    val typography = remember(effectiveFontOption, effectiveFontScale) {
        buildKarbanTypography(
            fontFamily = fontFamilyForOption(effectiveFontOption),
            scaleFactor = effectiveFontScale.scaleFactor,
        )
    }

    val colorScheme = remember(tokens) {
        if (tokens.isDarkSurface) {
            darkColorScheme(
                primary = tokens.primary,
                onPrimary = tokens.onPrimary,
                primaryContainer = tokens.primaryContainer,
                onPrimaryContainer = tokens.onPrimaryContainer,
                secondary = tokens.secondary,
                onSecondary = tokens.onSecondary,
                secondaryContainer = tokens.secondaryContainer,
                onSecondaryContainer = tokens.onSecondaryContainer,
                tertiaryContainer = tokens.tertiaryContainer,
                onTertiaryContainer = tokens.onTertiaryContainer,
                background = tokens.background,
                onBackground = tokens.onBackground,
                surface = tokens.surface,
                onSurface = tokens.onSurface,
                surfaceVariant = tokens.surfaceVariant,
                onSurfaceVariant = tokens.onSurfaceVariant,
                outline = tokens.outline,
                outlineVariant = tokens.outlineVariant,
                error = tokens.error,
                errorContainer = tokens.errorContainer,
                onErrorContainer = tokens.onErrorContainer,
            )
        } else {
            lightColorScheme(
                primary = tokens.primary,
                onPrimary = tokens.onPrimary,
                primaryContainer = tokens.primaryContainer,
                onPrimaryContainer = tokens.onPrimaryContainer,
                secondary = tokens.secondary,
                onSecondary = tokens.onSecondary,
                secondaryContainer = tokens.secondaryContainer,
                onSecondaryContainer = tokens.onSecondaryContainer,
                tertiaryContainer = tokens.tertiaryContainer,
                onTertiaryContainer = tokens.onTertiaryContainer,
                background = tokens.background,
                onBackground = tokens.onBackground,
                surface = tokens.surface,
                onSurface = tokens.onSurface,
                surfaceVariant = tokens.surfaceVariant,
                onSurfaceVariant = tokens.onSurfaceVariant,
                outline = tokens.outline,
                outlineVariant = tokens.outlineVariant,
                error = tokens.error,
                errorContainer = tokens.errorContainer,
                onErrorContainer = tokens.onErrorContainer,
            )
        }
    }

    val shapes = remember(appearance) {
        Shapes(
            small = RoundedCornerShape(appearance.buttonCorner),
            medium = RoundedCornerShape(appearance.cardCorner),
            large = RoundedCornerShape(appearance.cardCorner),
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalKarbanColors provides tokens,
        LocalKarbanAppearance provides appearance,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}
