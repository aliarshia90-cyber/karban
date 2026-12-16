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
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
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

@OptIn(ExperimentalTextApi::class)
val VazirmatnFontFamily = FontFamily(
    Font(
        resId = R.font.vazirmatn,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.vazirmatn,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.vazirmatn,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.vazirmatn,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.vazirmatn,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(800)),
    ),
)

val MarkaziFontFamily = FontFamily(
    Font(R.font.markazi_text, FontWeight.Normal),
    Font(R.font.markazi_text, FontWeight.Medium),
    Font(R.font.markazi_text, FontWeight.SemiBold),
    Font(R.font.markazi_text, FontWeight.Bold),
    Font(R.font.markazi_text, FontWeight.ExtraBold),
)

val NotoNaskhFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Medium),
    Font(R.font.noto_naskh_arabic, FontWeight.SemiBold),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold),
    Font(R.font.noto_naskh_arabic, FontWeight.ExtraBold),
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
    val glassSurfaceTop: Color,
    val glassSurfaceBottom: Color,
    val glassBorderEnd: Color,
    val glassAmbientOrbPrimary: Color,
    val glassAmbientOrbSecondary: Color,
    val glassAmbientOrbTertiary: Color,
    val glassShadowTint: Color,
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
    val visualStyle: KarbanThemeVisualStyle = KarbanThemeVisualStyle.GLASS,
    val resolvedFont: AppFontOption = AppFontOption.MODERN,
    val fontScale: AppFontScaleOption = AppFontScaleOption.NORMAL,
    val cornerStyle: AppearanceCornerStyle = AppearanceCornerStyle.ROUNDED,
    val compactCards: Boolean = false,
    val cardCorner: Dp = 22.dp,
    val buttonCorner: Dp = 14.dp,
    val cardPadding: Dp = 16.dp,
    val cardBorderWidth: Dp = 1.15.dp,
    val cardBorderColorAlpha: Float = 0.85f,
    val cardSurfaceAlpha: Float = 0.82f,
    val cardShadowElevation: Dp = 6.dp,
    val useGlassBackdrop: Boolean = true,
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
    val SplashStart = Color(0xFF061121)
    val SplashMid = Color(0xFF0D2542)
    val SplashEnd = Color(0xFF0E4B5A)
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
    fun scaledLineHeight(sizeSp: Float, multiplier: Float = 1.48f) = (sizeSp * scaleFactor * multiplier).sp
    return Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = scaled(36f),
            lineHeight = scaledLineHeight(36f, 1.25f),
            fontFeatureSettings = "tnum",
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = scaled(32f),
            lineHeight = scaledLineHeight(32f, 1.28f),
            fontFeatureSettings = "tnum",
        ),
        displaySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = scaled(28f),
            lineHeight = scaledLineHeight(28f, 1.3f),
            fontFeatureSettings = "tnum",
        ),
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(26f),
            lineHeight = scaledLineHeight(26f, 1.32f),
            fontFeatureSettings = "tnum",
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(22f),
            lineHeight = scaledLineHeight(22f, 1.35f),
            fontFeatureSettings = "tnum",
        ),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(19f),
            lineHeight = scaledLineHeight(19f, 1.38f),
            fontFeatureSettings = "tnum",
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(17.5f),
            lineHeight = scaledLineHeight(17.5f, 1.4f),
            fontFeatureSettings = "tnum",
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(15.5f),
            lineHeight = scaledLineHeight(15.5f, 1.42f),
            fontFeatureSettings = "tnum",
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(14f),
            lineHeight = scaledLineHeight(14f, 1.42f),
            fontFeatureSettings = "tnum",
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(15f),
            lineHeight = scaledLineHeight(15f, 1.54f),
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(13.5f),
            lineHeight = scaledLineHeight(13.5f, 1.52f),
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(12f),
            lineHeight = scaledLineHeight(12f, 1.48f),
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(13.5f),
            lineHeight = scaledLineHeight(13.5f, 1.35f),
            fontFeatureSettings = "tnum",
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(12f),
            lineHeight = scaledLineHeight(12f, 1.35f),
            fontFeatureSettings = "tnum",
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = scaled(11f),
            lineHeight = scaledLineHeight(11f, 1.32f),
            fontFeatureSettings = "tnum",
        ),
    )
}

/**
 * Tabular-numeral helper style for financial amounts, KPIs, overtime, and payroll figures.
 */
@Composable
fun karbanNumericTextStyle(
    base: TextStyle = MaterialTheme.typography.titleLarge,
    weight: FontWeight = FontWeight.ExtraBold,
): TextStyle = base.copy(
    fontWeight = weight,
    fontFeatureSettings = "tnum",
)

fun resolveKarbanTokens(
    themeOption: AppThemeOption,
    isDark: Boolean,
): KarbanColorTokens = when (themeOption) {
    // Default theme: Luxury Glassmorphism — Deep Sapphire Navy & Luminous Turquoise
    AppThemeOption.CLASSIC_NAVY_TURQUOISE -> if (isDark) {
        KarbanColorTokens(
            primary = Color(0xFF2DD4BF),
            onPrimary = Color(0xFF04131A),
            primaryContainer = Color(0xFF123656),
            onPrimaryContainer = Color(0xFFE0F7FA),
            secondary = Color(0xFF38BDF8),
            onSecondary = Color(0xFF041626),
            secondaryContainer = Color(0xFF0F3D46),
            onSecondaryContainer = Color(0xFFCCFBF1),
            tertiaryContainer = Color(0xFF152946),
            onTertiaryContainer = Color(0xFFE2EEFA),
            background = Color(0xFF060E1B),
            onBackground = Color(0xFFECF3FA),
            surface = Color(0xFF0E1D33),
            onSurface = Color(0xFFF4F8FC),
            surfaceVariant = Color(0xFF152945),
            onSurfaceVariant = Color(0xFFC5D4E6),
            outline = Color(0xFF38BDF8).copy(alpha = 0.34f),
            outlineVariant = Color(0xFF2DD4BF).copy(alpha = 0.22f),
            error = Color(0xFFFB7185),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFFE4E6),
            heroGradientStart = Color(0xFF07162B),
            heroGradientMid = Color(0xFF0E3156),
            heroGradientEnd = Color(0xFF0C7B7A),
            backdropGradientStart = Color(0xFF050B16),
            backdropGradientMid = Color(0xFF0A172B),
            backdropGradientEnd = Color(0xFF071F2A),
            glassBorderHighlight = Color(0xFF7DD3FC).copy(alpha = 0.38f),
            glassSurfaceTop = Color(0xFF162C4A).copy(alpha = 0.78f),
            glassSurfaceBottom = Color(0xFF0C1A2F).copy(alpha = 0.64f),
            glassBorderEnd = Color(0xFF2DD4BF).copy(alpha = 0.14f),
            glassAmbientOrbPrimary = Color(0xFF0D9488).copy(alpha = 0.24f),
            glassAmbientOrbSecondary = Color(0xFF2563EB).copy(alpha = 0.22f),
            glassAmbientOrbTertiary = Color(0xFF38BDF8).copy(alpha = 0.14f),
            glassShadowTint = Color(0xFF020712),
            chartWork = Color(0xFF2DD4BF),
            chartOvertime = Color(0xFF38BDF8),
            chartShortage = Color(0xFFFBBF24),
            chartLateness = Color(0xFFFB7185),
            chartAbsence = Color(0xFFF87171),
            chartLeave = Color(0xFFA78BFA),
            chartMission = Color(0xFF22D3EE),
            proGold = Color(0xFFFBBF24),
            proGoldContainer = Color(0xFF451A03),
            isDarkSurface = true,
        )
    } else {
        KarbanColorTokens(
            primary = Color(0xFF0C2D52),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD8EAF9),
            onPrimaryContainer = Color(0xFF071D38),
            secondary = Color(0xFF0D9488),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFCCFBF1),
            onSecondaryContainer = Color(0xFF0F6B64),
            tertiaryContainer = Color(0xFFEAF3FB),
            onTertiaryContainer = Color(0xFF0C2D52),
            background = Color(0xFFECF3FA),
            onBackground = Color(0xFF0B1628),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0B1628),
            surfaceVariant = Color(0xFFEAF2FA),
            onSurfaceVariant = Color(0xFF364961),
            outline = Color(0xFF7FAAC8).copy(alpha = 0.45f),
            outlineVariant = Color(0xFF9AC0DA).copy(alpha = 0.42f),
            error = SemanticColors.Absence,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D),
            heroGradientStart = Color(0xFF071B36),
            heroGradientMid = Color(0xFF0E3560),
            heroGradientEnd = Color(0xFF0D8B86),
            backdropGradientStart = Color(0xFFEBF3FC),
            backdropGradientMid = Color(0xFFE5F0FA),
            backdropGradientEnd = Color(0xFFE7F6F4),
            glassBorderHighlight = Color.White.copy(alpha = 0.92f),
            glassSurfaceTop = Color.White.copy(alpha = 0.86f),
            glassSurfaceBottom = Color(0xFFF3F8FE).copy(alpha = 0.72f),
            glassBorderEnd = Color(0xFF7FAAC8).copy(alpha = 0.30f),
            glassAmbientOrbPrimary = Color(0xFF14B8A6).copy(alpha = 0.16f),
            glassAmbientOrbSecondary = Color(0xFF3B82F6).copy(alpha = 0.14f),
            glassAmbientOrbTertiary = Color(0xFF0EA5E9).copy(alpha = 0.11f),
            glassShadowTint = Color(0xFF0C2D52),
            chartWork = Color(0xFF0D9488),
            chartOvertime = Color(0xFF0284C7),
            chartShortage = Color(0xFFD97706),
            chartLateness = Color(0xFFE11D48),
            chartAbsence = Color(0xFFDC2626),
            chartLeave = Color(0xFF7C3AED),
            chartMission = Color(0xFF0369A1),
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
            glassSurfaceTop = Color(0xFF121824),
            glassSurfaceBottom = Color(0xFF121824),
            glassBorderEnd = Color(0xFF232E42),
            glassAmbientOrbPrimary = Color.Transparent,
            glassAmbientOrbSecondary = Color.Transparent,
            glassAmbientOrbTertiary = Color.Transparent,
            glassShadowTint = Color.Black,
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
            glassSurfaceTop = Color.White,
            glassSurfaceBottom = Color.White,
            glassBorderEnd = Color(0xFFE5E7EB),
            glassAmbientOrbPrimary = Color.Transparent,
            glassAmbientOrbSecondary = Color.Transparent,
            glassAmbientOrbTertiary = Color.Transparent,
            glassShadowTint = Color(0xFF0F172A),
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

    // Pro Theme: Aurora Glass — Sapphire, Electric Sky & Amethyst Violet
    AppThemeOption.MODERN_GLASS -> if (isDark) {
        KarbanColorTokens(
            primary = Color(0xFF38BDF8),
            onPrimary = Color(0xFF061529),
            primaryContainer = Color(0xFF163861),
            onPrimaryContainer = Color(0xFFE0F2FE),
            secondary = Color(0xFFA78BFA),
            onSecondary = Color(0xFF1B0F33),
            secondaryContainer = Color(0xFF311F60),
            onSecondaryContainer = Color(0xFFEDE9FE),
            tertiaryContainer = Color(0xFF122848),
            onTertiaryContainer = Color(0xFFE0F2FE),
            background = Color(0xFF070E1F),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF111F38),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF182C4C),
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color(0xFF60A5FA).copy(alpha = 0.44f),
            outlineVariant = Color(0xFFA78BFA).copy(alpha = 0.28f),
            error = Color(0xFFFB7185),
            errorContainer = Color(0xFF881337),
            onErrorContainer = Color(0xFFFFE4E6),
            heroGradientStart = Color(0xFF0D142B),
            heroGradientMid = Color(0xFF1E40AF),
            heroGradientEnd = Color(0xFF7C3AED),
            backdropGradientStart = Color(0xFF060C1B),
            backdropGradientMid = Color(0xFF0F1B3A),
            backdropGradientEnd = Color(0xFF1B123C),
            glassBorderHighlight = Color(0xFFC4B5FD).copy(alpha = 0.40f),
            glassSurfaceTop = Color(0xFF1B2B52).copy(alpha = 0.76f),
            glassSurfaceBottom = Color(0xFF101B36).copy(alpha = 0.60f),
            glassBorderEnd = Color(0xFF38BDF8).copy(alpha = 0.16f),
            glassAmbientOrbPrimary = Color(0xFF7C3AED).copy(alpha = 0.26f),
            glassAmbientOrbSecondary = Color(0xFF0284C7).copy(alpha = 0.24f),
            glassAmbientOrbTertiary = Color(0xFFC084FC).copy(alpha = 0.16f),
            glassShadowTint = Color(0xFF030712),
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
            background = Color(0xFFEAF2FE),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFEEF5FF),
            onSurfaceVariant = Color(0xFF334155),
            outline = Color(0xFF60A5FA).copy(alpha = 0.50f),
            outlineVariant = Color(0xFFA78BFA).copy(alpha = 0.42f),
            error = SemanticColors.Absence,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D),
            heroGradientStart = Color(0xFF0369A1),
            heroGradientMid = Color(0xFF1D4ED8),
            heroGradientEnd = Color(0xFF6D28D9),
            backdropGradientStart = Color(0xFFE0F2FE),
            backdropGradientMid = Color(0xFFEDE9FE),
            backdropGradientEnd = Color(0xFFE0F7FA),
            glassBorderHighlight = Color.White.copy(alpha = 0.92f),
            glassSurfaceTop = Color.White.copy(alpha = 0.84f),
            glassSurfaceBottom = Color(0xFFF5F3FF).copy(alpha = 0.68f),
            glassBorderEnd = Color(0xFF818CF8).copy(alpha = 0.30f),
            glassAmbientOrbPrimary = Color(0xFF7C3AED).copy(alpha = 0.16f),
            glassAmbientOrbSecondary = Color(0xFF0EA5E9).copy(alpha = 0.18f),
            glassAmbientOrbTertiary = Color(0xFFEC4899).copy(alpha = 0.10f),
            glassShadowTint = Color(0xFF1E3A8A),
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
                visualStyle = KarbanThemeVisualStyle.GLASS,
                resolvedFont = effectiveFontOption,
                fontScale = effectiveFontScale,
                cornerStyle = effectiveCorner,
                compactCards = effectiveCompact,
                cardCorner = maxOf(18, effectiveCorner.cardCornerDp + 2).dp,
                buttonCorner = maxOf(12, effectiveCorner.buttonCornerDp).dp,
                cardPadding = if (effectiveCompact) 13.dp else 17.dp,
                cardBorderWidth = 1.15.dp,
                cardBorderColorAlpha = if (useDark) 0.52f else 0.92f,
                cardSurfaceAlpha = if (useDark) 0.76f else 0.84f,
                cardShadowElevation = if (useDark) 6.dp else 4.dp,
                useGlassBackdrop = true,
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
                cardCorner = maxOf(20, effectiveCorner.cardCornerDp + 4).dp,
                buttonCorner = maxOf(14, effectiveCorner.buttonCornerDp + 2).dp,
                cardPadding = if (effectiveCompact) 13.dp else 18.dp,
                cardBorderWidth = 1.25.dp,
                cardBorderColorAlpha = if (useDark) 0.58f else 0.94f,
                cardSurfaceAlpha = if (useDark) 0.72f else 0.80f,
                cardShadowElevation = if (useDark) 8.dp else 5.dp,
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
