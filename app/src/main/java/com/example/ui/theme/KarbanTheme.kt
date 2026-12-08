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
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.ThemeMode

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn, FontWeight.Normal),
    Font(R.font.vazirmatn, FontWeight.Medium),
    Font(R.font.vazirmatn, FontWeight.SemiBold),
    Font(R.font.vazirmatn, FontWeight.Bold),
)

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
    val cornerStyle: AppearanceCornerStyle,
    val compactCards: Boolean,
    val cardCorner: Dp,
    val buttonCorner: Dp,
    val cardPadding: Dp,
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

fun resolveKarbanTokens(
    themeOption: AppThemeOption,
    isDark: Boolean,
): KarbanColorTokens = when (themeOption) {
    AppThemeOption.PRO_BLUE -> if (isDark) {
        KarbanColorTokens(
            primary = Color(0xFF60A5FA),
            onPrimary = Color(0xFF0A1D44),
            primaryContainer = Color(0xFF1E3A8A),
            onPrimaryContainer = Color(0xFFDBEAFE),
            secondary = Color(0xFF38BDF8),
            onSecondary = Color(0xFF0A1D44),
            secondaryContainer = Color(0xFF0C4A6E),
            onSecondaryContainer = Color(0xFFE0F2FE),
            tertiaryContainer = Color(0xFF10347A),
            onTertiaryContainer = Color(0xFFDBEAFE),
            background = Color(0xFF071124),
            onBackground = Color(0xFFE2E8F0),
            surface = Color(0xFF0E1C36),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF172B4D),
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color(0xFF334155),
            outlineVariant = Color(0xFF1E3354),
            error = Color(0xFFF87171),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFEE2E2),
            heroGradientStart = Color(0xFF0A1D44),
            heroGradientMid = Color(0xFF155EEF),
            heroGradientEnd = Color(0xFF0EA5E9),
            chartWork = Color(0xFF155EEF),
            chartOvertime = Color(0xFF0EA5E9),
            chartShortage = Color(0xFFF59E0B),
            chartLateness = Color(0xFFE11D48),
            chartAbsence = SemanticColors.Absence,
            chartLeave = Color(0xFF6366F1),
            chartMission = Color(0xFF0D9488),
            proGold = Color(0xFFF59E0B),
            proGoldContainer = Color(0xFF451A03),
            isDarkSurface = true,
        )
    } else {
        KarbanColorTokens(
            primary = Color(0xFF155EEF),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDBEAFE),
            onPrimaryContainer = Color(0xFF0A1D44),
            secondary = Color(0xFF0EA5E9),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE0F2FE),
            onSecondaryContainer = Color(0xFF075985),
            tertiaryContainer = Color(0xFFEFF6FF),
            onTertiaryContainer = Color(0xFF0A1D44),
            background = Color(0xFFF2F6FD),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE8F0FC),
            onSurfaceVariant = Color(0xFF334155),
            outline = Color(0xFFBFDBFE),
            outlineVariant = Color(0xFFDBEAFE),
            error = SemanticColors.Absence,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D),
            heroGradientStart = Color(0xFF0A1D44),
            heroGradientMid = Color(0xFF155EEF),
            heroGradientEnd = Color(0xFF0EA5E9),
            chartWork = Color(0xFF155EEF),
            chartOvertime = Color(0xFF0EA5E9),
            chartShortage = Color(0xFFF59E0B),
            chartLateness = Color(0xFFE11D48),
            chartAbsence = SemanticColors.Absence,
            chartLeave = Color(0xFF6366F1),
            chartMission = Color(0xFF0D9488),
            proGold = Color(0xFFD97706),
            proGoldContainer = Color(0xFFFEF3C7),
            isDarkSurface = false,
        )
    }

    AppThemeOption.PRO_MODERN_DARK -> KarbanColorTokens(
        primary = Color(0xFF22D3EE),
        onPrimary = Color(0xFF090D16),
        primaryContainer = Color(0xFF164E63),
        onPrimaryContainer = Color(0xFF67E8F9),
        secondary = Color(0xFF34D399),
        onSecondary = Color(0xFF090D16),
        secondaryContainer = Color(0xFF064E3B),
        onSecondaryContainer = Color(0xFFA7F3D0),
        tertiaryContainer = Color(0xFF451A03),
        onTertiaryContainer = Color(0xFFFEF3C7),
        background = Color(0xFF090D16),
        onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF111827),
        onSurface = Color(0xFFF8FAFC),
        surfaceVariant = Color(0xFF1A2234),
        onSurfaceVariant = Color(0xFFCBD5E1),
        outline = Color(0xFF243047),
        outlineVariant = Color(0xFF1F2937),
        error = Color(0xFFFB7185),
        errorContainer = Color(0xFF881337),
        onErrorContainer = Color(0xFFFFE4E6),
        heroGradientStart = Color(0xFF090D16),
        heroGradientMid = Color(0xFF132A42),
        heroGradientEnd = Color(0xFF0E7490),
        chartWork = Color(0xFF34D399),
        chartOvertime = Color(0xFF22D3EE),
        chartShortage = Color(0xFFFBBF24),
        chartLateness = Color(0xFFFB7185),
        chartAbsence = Color(0xFFF87171),
        chartLeave = Color(0xFFC084FC),
        chartMission = Color(0xFF38BDF8),
        proGold = Color(0xFFF59E0B),
        proGoldContainer = Color(0xFF451A03),
        isDarkSurface = true,
    )

    AppThemeOption.PRO_ELEGANT_PURPLE -> if (isDark) {
        KarbanColorTokens(
            primary = Color(0xFFA78BFA),
            onPrimary = Color(0xFF230F42),
            primaryContainer = Color(0xFF4C1D95),
            onPrimaryContainer = Color(0xFFEDE9FE),
            secondary = Color(0xFFF472B6),
            onSecondary = Color(0xFF500724),
            secondaryContainer = Color(0xFF831843),
            onSecondaryContainer = Color(0xFFFCE7F3),
            tertiaryContainer = Color(0xFF3B1A6E),
            onTertiaryContainer = Color(0xFFEDE9FE),
            background = Color(0xFF120824),
            onBackground = Color(0xFFF3E8FF),
            surface = Color(0xFF1B0F33),
            onSurface = Color(0xFFFAF5FF),
            surfaceVariant = Color(0xFF28184A),
            onSurfaceVariant = Color(0xFFD8B4FE),
            outline = Color(0xFF581C87),
            outlineVariant = Color(0xFF3B1A6E),
            error = Color(0xFFF87171),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFEE2E2),
            heroGradientStart = Color(0xFF230F42),
            heroGradientMid = Color(0xFF6D28D9),
            heroGradientEnd = Color(0xFFDB2777),
            chartWork = Color(0xFF7C3AED),
            chartOvertime = Color(0xFFDB2777),
            chartShortage = Color(0xFFD97706),
            chartLateness = Color(0xFFBE123C),
            chartAbsence = SemanticColors.Absence,
            chartLeave = Color(0xFF0D9488),
            chartMission = Color(0xFF2563EB),
            proGold = Color(0xFFF59E0B),
            proGoldContainer = Color(0xFF451A03),
            isDarkSurface = true,
        )
    } else {
        KarbanColorTokens(
            primary = Color(0xFF6D28D9),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFEDE9FE),
            onPrimaryContainer = Color(0xFF230F42),
            secondary = Color(0xFFDB2777),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFCE7F3),
            onSecondaryContainer = Color(0xFF831843),
            tertiaryContainer = Color(0xFFF7F4FF),
            onTertiaryContainer = Color(0xFF230F42),
            background = Color(0xFFF8F5FF),
            onBackground = Color(0xFF1E1035),
            surface = Color.White,
            onSurface = Color(0xFF1E1035),
            surfaceVariant = Color(0xFFF1EBFE),
            onSurfaceVariant = Color(0xFF4C3A6E),
            outline = Color(0xFFD8B4FE),
            outlineVariant = Color(0xFFE9D5FF),
            error = SemanticColors.Absence,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D),
            heroGradientStart = Color(0xFF230F42),
            heroGradientMid = Color(0xFF6D28D9),
            heroGradientEnd = Color(0xFFDB2777),
            chartWork = Color(0xFF7C3AED),
            chartOvertime = Color(0xFFDB2777),
            chartShortage = Color(0xFFD97706),
            chartLateness = Color(0xFFBE123C),
            chartAbsence = SemanticColors.Absence,
            chartLeave = Color(0xFF0D9488),
            chartMission = Color(0xFF2563EB),
            proGold = Color(0xFFD97706),
            proGoldContainer = Color(0xFFFEF3C7),
            isDarkSurface = false,
        )
    }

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
}

private val DefaultTokens = resolveKarbanTokens(AppThemeOption.CLASSIC_NAVY_TURQUOISE, false)

val LocalKarbanColors = compositionLocalOf { DefaultTokens }
val LocalKarbanAppearance = compositionLocalOf {
    KarbanAppearanceConfig(
        cornerStyle = AppearanceCornerStyle.ROUNDED,
        compactCards = false,
        cardCorner = 20.dp,
        buttonCorner = 14.dp,
        cardPadding = 16.dp,
    )
}

private val KarbanTypography = Typography(
    displaySmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp),
    headlineMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp),
    headlineSmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp),
)

@Composable
fun KarbanTheme(
    themeMode: ThemeMode,
    appThemeOption: AppThemeOption,
    cornerStyle: AppearanceCornerStyle,
    compactCards: Boolean,
    isProUnlocked: Boolean,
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

    val tokens = remember(effectiveTheme, useDark) {
        resolveKarbanTokens(effectiveTheme, useDark)
    }

    val appearance = remember(effectiveCorner, effectiveCompact) {
        KarbanAppearanceConfig(
            cornerStyle = effectiveCorner,
            compactCards = effectiveCompact,
            cardCorner = effectiveCorner.cardCornerDp.dp,
            buttonCorner = effectiveCorner.buttonCornerDp.dp,
            cardPadding = if (effectiveCompact) 12.dp else 16.dp,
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
            typography = KarbanTypography,
            shapes = shapes,
            content = content,
        )
    }
}
