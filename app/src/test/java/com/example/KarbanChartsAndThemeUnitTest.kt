package com.example

import com.example.domain.model.AppFontOption
import com.example.domain.model.AppThemeOption
import com.example.domain.model.ChartStyleSettings
import com.example.domain.model.ChartThemeMode
import com.example.domain.model.WorkSettings
import com.example.ui.components.KarbanChartPresets
import com.example.ui.components.KarbanChartType
import com.example.ui.theme.KarbanAppearanceConfig
import com.example.ui.theme.KarbanThemeVisualStyle
import com.example.ui.theme.VazirmatnFontFamily
import com.example.ui.theme.buildKarbanTypography
import com.example.ui.theme.resolveKarbanTokens
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KarbanChartsAndThemeUnitTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun defaultThemeProvidesLuxuryGlassmorphismInBothLightAndDark() {
        val defaultAppearance = KarbanAppearanceConfig()
        assertEquals(KarbanThemeVisualStyle.GLASS, defaultAppearance.visualStyle)
        assertTrue(defaultAppearance.useGlassBackdrop)
        assertEquals(AppFontOption.MODERN, defaultAppearance.resolvedFont)

        val lightTokens = resolveKarbanTokens(AppThemeOption.CLASSIC_NAVY_TURQUOISE, isDark = false)
        val darkTokens = resolveKarbanTokens(AppThemeOption.CLASSIC_NAVY_TURQUOISE, isDark = true)
        assertFalse(lightTokens.isDarkSurface)
        assertTrue(darkTokens.isDarkSurface)
        assertTrue(lightTokens.glassSurfaceTop.alpha in 0.7f..0.95f)
        assertTrue(darkTokens.glassSurfaceTop.alpha in 0.6f..0.9f)
    }

    @Test
    fun typographyUsesVazirmatnWithTabularNumbersHierarchy() {
        val typo = buildKarbanTypography(VazirmatnFontFamily, 1.0f)
        assertEquals("tnum", typo.displaySmall.fontFeatureSettings)
        assertEquals("tnum", typo.titleLarge.fontFeatureSettings)
        assertEquals("tnum", typo.labelLarge.fontFeatureSettings)
        assertTrue(typo.displaySmall.fontSize.value > typo.titleLarge.fontSize.value)
        assertTrue(typo.titleLarge.fontSize.value > typo.bodyMedium.fontSize.value)
    }

    @Test
    fun all3DAndModern2DChartTypesResolveAndFallbackGracefully() {
        val all3DTypes = KarbanChartType.entries.filter { it.is3D }
        assertEquals(
            setOf(
                KarbanChartType.BAR_3D,
                KarbanChartType.PIE_3D,
                KarbanChartType.DONUT_3D,
                KarbanChartType.SURFACE_3D,
            ),
            all3DTypes.toSet(),
        )
        assertTrue(all3DTypes.all { it.requiresPro })

        // Every 3D type falls back to a distinct non-3D 2D equivalent for lightweight / low-RAM mode
        all3DTypes.forEach { chart3D ->
            val fallback = KarbanChartPresets.fallback2DType(chart3D)
            assertFalse(fallback.is3D)
        }

        // Radar & Combined are Pro modern 2D types
        assertTrue(KarbanChartType.RADAR.requiresPro && !KarbanChartType.RADAR.is3D)
        assertTrue(KarbanChartType.COMBINED_CHART.requiresPro && !KarbanChartType.COMBINED_CHART.is3D)

        // Unknown serialized names gracefully fall back
        assertEquals(
            KarbanChartType.BAR_3D,
            KarbanChartPresets.resolveChartType("UNKNOWN_FUTURE_CHART", KarbanChartType.BAR_3D),
        )
    }

    @Test
    fun chartStyleSettingsRoundTripsAndPreservesLegacyJsonCompatibility() {
        val custom = ChartStyleSettings(
            workTrendChartType = KarbanChartType.SURFACE_3D.name,
            breakdownChartType = KarbanChartType.PIE_3D.name,
            financialChartType = KarbanChartType.COMBINED_CHART.name,
            comparisonChartType = KarbanChartType.RADAR.name,
            enable3DEffects = false,
            chartThemeMode = ChartThemeMode.DARK,
        )
        val encoded = json.encodeToString(WorkSettings(chartStyle = custom))
        val decoded = json.decodeFromString<WorkSettings>(encoded)
        assertEquals(custom, decoded.chartStyle)

        // Legacy backup JSON without new chartStyle fields still decodes cleanly
        val legacyJson = """{"dailyRequiredMinutes":480,"expectedStartMinutes":510}"""
        val legacyDecoded = json.decodeFromString<WorkSettings>(legacyJson)
        assertEquals("BAR_3D", legacyDecoded.chartStyle.workTrendChartType)
        assertEquals("DONUT_3D", legacyDecoded.chartStyle.breakdownChartType)
        assertEquals("COMBINED_CHART", legacyDecoded.chartStyle.financialChartType)
        assertEquals("RADAR", legacyDecoded.chartStyle.comparisonChartType)
        assertTrue(legacyDecoded.chartStyle.enable3DEffects)
        assertEquals(ChartThemeMode.THEME_MATCH, legacyDecoded.chartStyle.chartThemeMode)
    }
}
