package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.ChartColorPalette
import com.example.domain.model.ChartStyleSettings
import com.example.domain.model.ChartThemeMode
import com.example.ui.components.charts.Bar3DChartCanvas
import com.example.ui.components.charts.ChartZoomDialog
import com.example.ui.components.charts.CircularProgressModernView
import com.example.ui.components.charts.CombinedBarLineChartCanvas
import com.example.ui.components.charts.GradientBarModernCanvas
import com.example.ui.components.charts.HorizontalBarModernView
import com.example.ui.components.charts.MultiSegmentDonutOrPieView
import com.example.ui.components.charts.MultiSeriesModernCanvas
import com.example.ui.components.charts.PieOrDonut3DChartView
import com.example.ui.components.charts.RadarChartView
import com.example.ui.components.charts.RadialRingsModernView
import com.example.ui.components.charts.SmoothLineOrAreaModernCanvas
import com.example.ui.components.charts.Surface3DChartCanvas
import com.example.ui.theme.LocalKarbanColors

enum class KarbanChartType(
    val titleFa: String,
    val requiresPro: Boolean = false,
    val is3D: Boolean = false,
) {
    // Modern 2D (Free core)
    GRADIENT_BAR("میله‌ای", false, false),
    SMOOTH_LINE("خطی نرم", false, false),
    FILLED_AREA("ناحیه‌ای", false, false),
    CIRCULAR_PROGRESS("پیشرفت", false, false),
    COMPACT_DONUT("حلقه‌ای چندبخشی", false, false),

    // Pro 3D Charts
    BAR_3D("میله‌ای سه‌بعدی", true, true),
    PIE_3D("دایره‌ای سه‌بعدی", true, true),
    DONUT_3D("حلقه‌ای سه‌بعدی", true, true),
    SURFACE_3D("سطحی سه‌بعدی", true, true),

    // Pro Modern 2D Charts
    HORIZONTAL_BAR("میله‌ای افقی", true, false),
    PIE("دایره‌ای", true, false),
    RADAR("راداری", true, false),
    RADIAL_RINGS("حلقه‌ای شاخص", true, false),
    MULTI_SERIES_COMPARISON("مقایسه‌ای چندسری", true, false),
    COMBINED_CHART("ترکیبی", true, false),
}

object KarbanChartPresets {
    val WORK_TREND_TYPES: List<KarbanChartType> = listOf(
        KarbanChartType.BAR_3D,
        KarbanChartType.COMBINED_CHART,
        KarbanChartType.SURFACE_3D,
        KarbanChartType.SMOOTH_LINE,
        KarbanChartType.FILLED_AREA,
        KarbanChartType.GRADIENT_BAR,
        KarbanChartType.MULTI_SERIES_COMPARISON,
    )

    val BREAKDOWN_TYPES: List<KarbanChartType> = listOf(
        KarbanChartType.DONUT_3D,
        KarbanChartType.PIE_3D,
        KarbanChartType.COMPACT_DONUT,
        KarbanChartType.HORIZONTAL_BAR,
        KarbanChartType.RADAR,
        KarbanChartType.RADIAL_RINGS,
        KarbanChartType.PIE,
    )

    val FINANCIAL_TYPES: List<KarbanChartType> = listOf(
        KarbanChartType.COMBINED_CHART,
        KarbanChartType.BAR_3D,
        KarbanChartType.DONUT_3D,
        KarbanChartType.PIE_3D,
        KarbanChartType.FILLED_AREA,
        KarbanChartType.HORIZONTAL_BAR,
        KarbanChartType.GRADIENT_BAR,
    )

    val COMPARISON_TYPES: List<KarbanChartType> = listOf(
        KarbanChartType.RADAR,
        KarbanChartType.BAR_3D,
        KarbanChartType.COMBINED_CHART,
        KarbanChartType.MULTI_SERIES_COMPARISON,
        KarbanChartType.SURFACE_3D,
        KarbanChartType.HORIZONTAL_BAR,
    )

    fun resolveChartType(
        serializedName: String?,
        fallback: KarbanChartType,
        allowed: List<KarbanChartType>? = null,
    ): KarbanChartType {
        val parsed = KarbanChartType.entries.firstOrNull {
            it.name.equals(serializedName?.trim(), ignoreCase = true)
        } ?: fallback
        return if (allowed != null && parsed !in allowed) fallback else parsed
    }

    fun fallback2DType(type: KarbanChartType): KarbanChartType = when (type) {
        KarbanChartType.BAR_3D -> KarbanChartType.GRADIENT_BAR
        KarbanChartType.PIE_3D -> KarbanChartType.PIE
        KarbanChartType.DONUT_3D -> KarbanChartType.COMPACT_DONUT
        KarbanChartType.SURFACE_3D -> KarbanChartType.FILLED_AREA
        else -> type
    }
}

data class ChartDataPoint(
    val label: String,
    val primaryValue: Float,
    val secondaryValue: Float = 0f,
    val valueLabel: String,
    val secondaryLabel: String = "",
    val colorOverride: Color? = null,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChartTypeSelectorRow(
    selectedType: KarbanChartType,
    availableTypes: List<KarbanChartType>,
    isProUnlocked: Boolean,
    onSelectType: (KarbanChartType) -> Unit,
    onLockedClick: () -> Unit,
    testTagPrefix: String = "chart_type",
) {
    val colors = LocalKarbanColors.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        availableTypes.forEach { type ->
            val locked = type.requiresPro && !isProUnlocked
            val selected = selectedType == type && !locked
            val shape = RoundedCornerShape(11.dp)
            Surface(
                color = if (selected) {
                    colors.primary.copy(alpha = if (colors.isDarkSurface) 0.24f else 0.14f)
                } else {
                    colors.surfaceVariant.copy(alpha = if (colors.isDarkSurface) 0.55f else 0.72f)
                },
                shape = shape,
                border = BorderStroke(
                    width = if (selected) 1.2.dp else 0.75.dp,
                    color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.65f),
                ),
                modifier = Modifier
                    .clip(shape)
                    .clickable {
                        if (locked) onLockedClick() else onSelectType(type)
                    }
                    .testTag("${testTagPrefix}_${type.name.lowercase()}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    if (locked) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "نیازمند نسخه حرفه‌ای",
                            tint = colors.proGold,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Text(
                        text = type.titleFa,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) colors.primary else colors.onSurface,
                    )
                    if (type.is3D) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (selected) colors.secondary.copy(alpha = 0.24f)
                                    else colors.secondary.copy(alpha = 0.13f),
                                )
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "3D",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.secondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KarbanUnifiedChart(
    chartType: KarbanChartType,
    points: List<ChartDataPoint>,
    primaryLegend: String,
    secondaryLegend: String = "",
    primaryColor: Color,
    secondaryColor: Color,
    chartStyle: ChartStyleSettings = ChartStyleSettings(),
    isProUnlocked: Boolean = false,
    progressTargetValue: Float? = null,
    centerSummaryTitle: String = "",
    centerSummaryValue: String = "",
    emptyMessage: String = "هنوز داده‌ای در این بازه ثبت نشده است؛ با ثبت ترددها، نمودار تعاملی این بخش نمایش داده می‌شود.",
    testTagPrefix: String = "unified_chart",
    chartTitle: String = "",
    periodLabel: String = "",
    unitLabel: String = "",
    allowZoom: Boolean = true,
) {
    val colors = LocalKarbanColors.current
    val context = LocalContext.current
    val isLowRamDevice = remember(context) {
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.isLowRamDevice == true
        }.getOrDefault(false)
    }

    val effectiveStyle = if (isProUnlocked) chartStyle else ChartStyleSettings()
    val proCheckedType = if (chartType.requiresPro && !isProUnlocked) {
        KarbanChartType.GRADIENT_BAR
    } else {
        chartType
    }
    val use3DFallback = proCheckedType.is3D && (!effectiveStyle.enable3DEffects || isLowRamDevice)
    val effectiveType = if (use3DFallback) {
        KarbanChartPresets.fallback2DType(proCheckedType)
    } else {
        proCheckedType
    }

    // Resolve chart canvas light/dark mode independently if chosen in Pro settings
    val isDarkCanvas = when (effectiveStyle.chartThemeMode) {
        ChartThemeMode.THEME_MATCH -> colors.isDarkSurface
        ChartThemeMode.DARK -> true
        ChartThemeMode.LIGHT -> false
    }
    val canvasSurfaceTop = when {
        effectiveStyle.chartThemeMode == ChartThemeMode.THEME_MATCH ->
            if (colors.isDarkSurface) Color(0xFF0E1D34).copy(alpha = 0.56f) else Color.White.copy(alpha = 0.62f)
        isDarkCanvas -> Color(0xFF0B182C).copy(alpha = 0.94f)
        else -> Color(0xFFFAFDFF).copy(alpha = 0.96f)
    }
    val canvasSurfaceBottom = when {
        effectiveStyle.chartThemeMode == ChartThemeMode.THEME_MATCH ->
            if (colors.isDarkSurface) Color(0xFF091426).copy(alpha = 0.42f) else Color(0xFFF1F7FD).copy(alpha = 0.46f)
        isDarkCanvas -> Color(0xFF071120).copy(alpha = 0.94f)
        else -> Color(0xFFEFF6FD).copy(alpha = 0.94f)
    }
    val canvasOnSurface = if (isDarkCanvas) Color(0xFFF1F6FC) else Color(0xFF0E1B2E)
    val canvasMuted = if (isDarkCanvas) Color(0xFFB3C5DB) else Color(0xFF475B73)
    val canvasGrid = if (isDarkCanvas) Color(0xFF64748B) else Color(0xFF94A3B8)
    val canvasBorder = if (isDarkCanvas) {
        Color(0xFF7DD3FC).copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.85f)
    }
    val canvasTrack = if (isDarkCanvas) Color(0xFF1E324D) else Color(0xFFE2ECF6)

    val (resolvedPrimary, resolvedSecondary) = when (effectiveStyle.colorPalette) {
        ChartColorPalette.THEME_DEFAULT -> primaryColor to secondaryColor
        ChartColorPalette.OCEAN_TEAL -> Color(0xFF0D9488) to Color(0xFF0284C7)
        ChartColorPalette.EMERALD_AMBER -> Color(0xFF059669) to Color(0xFFD97706)
        ChartColorPalette.VIOLET_ROSE -> Color(0xFF7C3AED) to Color(0xFFE11D48)
    }

    val slicePalette = remember(resolvedPrimary, resolvedSecondary, colors) {
        listOf(
            resolvedPrimary,
            resolvedSecondary,
            colors.chartMission,
            colors.chartLeave,
            colors.chartLateness,
            colors.chartShortage,
        )
    }

    val hasAnyData = points.any { it.primaryValue > 0f || it.secondaryValue > 0f }
    val totalPrimary = points.sumOf { it.primaryValue.toDouble() }.toFloat()

    var selectedIndex by remember(points) {
        mutableIntStateOf(
            points.indexOfLast { it.primaryValue > 0f || it.secondaryValue > 0f }
                .takeIf { it >= 0 } ?: 0,
        )
    }
    var showZoomDialog by remember { mutableStateOf(false) }

    var animTarget by remember(points, effectiveType) { mutableStateOf(0f) }
    LaunchedEffect(points, effectiveType) {
        animTarget = 1f
    }
    val animProgress by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = tween(durationMillis = 560),
        label = "chart_reveal",
    )

    val chartHeight = effectiveStyle.heightMode.heightDp.dp
    val showZoomButton = allowZoom && hasAnyData && points.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_root"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Header strip: title, period, measurement unit, 3D/lightweight badge, zoom button
        if (chartTitle.isNotBlank() || periodLabel.isNotBlank() || unitLabel.isNotBlank() || showZoomButton) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (chartTitle.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = chartTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (effectiveType.is3D) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.secondary.copy(alpha = 0.16f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = "۳بعدی",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.secondary,
                                    )
                                }
                            } else if (use3DFallback) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.surfaceVariant)
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = "حالت سبک دوبعدی",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    val metaText = listOf(periodLabel, unitLabel)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    if (metaText.isNotBlank()) {
                        Text(
                            text = PersianFormatters.toPersianDigits(metaText),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (showZoomButton) {
                    IconButton(
                        onClick = { showZoomDialog = true },
                        modifier = Modifier.testTag("${testTagPrefix}_zoom_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInFull,
                            contentDescription = "بزرگ‌نمایی نمودار",
                            tint = colors.primary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        if (points.isEmpty() || !hasAnyData) {
            Surface(
                color = karbanCardColor(colors.surfaceVariant.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                border = karbanThemedBorder(colors.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_empty"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(resolvedPrimary.copy(alpha = 0.14f)),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            tint = resolvedPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        } else {
            // Glass Chart Stage Frame (adapts cleanly to chosen ChartThemeMode)
            val stageShape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(stageShape)
                    .background(Brush.verticalGradient(listOf(canvasSurfaceTop, canvasSurfaceBottom)))
                    .border(1.dp, canvasBorder, stageShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val usesInlineBreakdownLegend = effectiveType in setOf(
                    KarbanChartType.PIE,
                    KarbanChartType.PIE_3D,
                    KarbanChartType.COMPACT_DONUT,
                    KarbanChartType.DONUT_3D,
                    KarbanChartType.RADIAL_RINGS,
                )

                if (effectiveStyle.showLegend && !usesInlineBreakdownLegend) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SuiteLegendDot(
                                color = resolvedPrimary,
                                label = primaryLegend,
                                textColor = canvasMuted,
                            )
                            val showSecLegend = secondaryLegend.isNotBlank() && (
                                effectiveStyle.showOvertimeOverlay ||
                                    effectiveType == KarbanChartType.MULTI_SERIES_COMPARISON ||
                                    effectiveType == KarbanChartType.COMBINED_CHART ||
                                    effectiveType == KarbanChartType.SURFACE_3D ||
                                    effectiveType == KarbanChartType.RADAR
                                )
                            if (showSecLegend) {
                                SuiteLegendDot(
                                    color = resolvedSecondary,
                                    label = secondaryLegend,
                                    textColor = canvasMuted,
                                )
                            }
                        }
                        if (centerSummaryValue.isNotBlank()) {
                            Text(
                                text = centerSummaryValue,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = resolvedPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Tapped-point Floating Glass Inspector
                val selectedPoint = points.getOrNull(selectedIndex)
                AnimatedVisibility(
                    visible = selectedPoint != null &&
                        effectiveType != KarbanChartType.CIRCULAR_PROGRESS &&
                        !usesInlineBreakdownLegend,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    selectedPoint?.let { pt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    resolvedPrimary.copy(alpha = if (isDarkCanvas) 0.16f else 0.10f),
                                )
                                .border(
                                    width = 0.8.dp,
                                    color = resolvedPrimary.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(11.dp),
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = PersianFormatters.toPersianDigits(pt.label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = canvasOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = pt.valueLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = pt.colorOverride ?: resolvedPrimary,
                                )
                                if (pt.secondaryLabel.isNotBlank()) {
                                    Text(
                                        text = pt.secondaryLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = resolvedSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Animated Chart Type Canvas Dispatch
                AnimatedContent(
                    targetState = effectiveType,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                    label = "chart_type_switch",
                ) { activeType ->
                    when (activeType) {
                        KarbanChartType.BAR_3D -> Bar3DChartCanvas(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            primaryColor = resolvedPrimary,
                            secondaryColor = resolvedSecondary,
                            showSecondary = effectiveStyle.showOvertimeOverlay,
                            showGridLines = effectiveStyle.showGridLines,
                            chartHeight = chartHeight,
                            animProgress = animProgress,
                            surfaceOnColor = canvasOnSurface,
                            mutedColor = canvasMuted,
                            gridColor = canvasGrid,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.PIE_3D -> PieOrDonut3DChartView(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            palette = slicePalette,
                            isDonut = false,
                            centerTitle = centerSummaryTitle,
                            centerValue = centerSummaryValue,
                            animProgress = animProgress,
                            surfaceOnColor = canvasOnSurface,
                            mutedColor = canvasMuted,
                            glassInnerBg = canvasSurfaceTop,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.DONUT_3D -> PieOrDonut3DChartView(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            palette = slicePalette,
                            isDonut = true,
                            centerTitle = centerSummaryTitle,
                            centerValue = centerSummaryValue,
                            animProgress = animProgress,
                            surfaceOnColor = canvasOnSurface,
                            mutedColor = canvasMuted,
                            glassInnerBg = canvasSurfaceTop,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.SURFACE_3D -> Surface3DChartCanvas(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            primaryColor = resolvedPrimary,
                            secondaryColor = resolvedSecondary,
                            showGridLines = effectiveStyle.showGridLines,
                            chartHeight = chartHeight,
                            animProgress = animProgress,
                            mutedColor = canvasMuted,
                            gridColor = canvasGrid,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.RADAR -> RadarChartView(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            primaryColor = resolvedPrimary,
                            secondaryColor = resolvedSecondary,
                            showSecondary = effectiveStyle.showOvertimeOverlay,
                            animProgress = animProgress,
                            surfaceOnColor = canvasOnSurface,
                            mutedColor = canvasMuted,
                            gridColor = canvasGrid,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.COMBINED_CHART -> CombinedBarLineChartCanvas(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            primaryColor = resolvedPrimary,
                            secondaryColor = resolvedSecondary,
                            barStyle = effectiveStyle.barStyle,
                            showGridLines = effectiveStyle.showGridLines,
                            chartHeight = chartHeight,
                            animProgress = animProgress,
                            mutedColor = canvasMuted,
                            gridColor = canvasGrid,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.GRADIENT_BAR -> GradientBarModernCanvas(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            primaryColor = resolvedPrimary,
                            secondaryColor = resolvedSecondary,
                            barStyle = effectiveStyle.barStyle,
                            showSecondary = effectiveStyle.showOvertimeOverlay,
                            showGridLines = effectiveStyle.showGridLines,
                            chartHeight = chartHeight,
                            animProgress = animProgress,
                            mutedColor = canvasMuted,
                            gridColor = canvasGrid,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.SMOOTH_LINE -> SmoothLineOrAreaModernCanvas(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            primaryColor = resolvedPrimary,
                            secondaryColor = resolvedSecondary,
                            filledArea = false,
                            showSecondary = effectiveStyle.showOvertimeOverlay,
                            showGridLines = effectiveStyle.showGridLines,
                            chartHeight = chartHeight,
                            animProgress = animProgress,
                            mutedColor = canvasMuted,
                            gridColor = canvasGrid,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.FILLED_AREA -> SmoothLineOrAreaModernCanvas(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            primaryColor = resolvedPrimary,
                            secondaryColor = resolvedSecondary,
                            filledArea = true,
                            showSecondary = effectiveStyle.showOvertimeOverlay,
                            showGridLines = effectiveStyle.showGridLines,
                            chartHeight = chartHeight,
                            animProgress = animProgress,
                            mutedColor = canvasMuted,
                            gridColor = canvasGrid,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.CIRCULAR_PROGRESS -> CircularProgressModernView(
                            totalPrimary = totalPrimary,
                            targetValue = (progressTargetValue ?: maxOf(1f, totalPrimary)).coerceAtLeast(1f),
                            primaryColor = resolvedPrimary,
                            secondaryColor = resolvedSecondary,
                            centerTitle = centerSummaryTitle,
                            centerValue = centerSummaryValue,
                            animProgress = animProgress,
                            surfaceOnColor = canvasOnSurface,
                            mutedColor = canvasMuted,
                            trackColor = canvasTrack,
                        )

                        KarbanChartType.COMPACT_DONUT -> MultiSegmentDonutOrPieView(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            palette = slicePalette,
                            isDonut = true,
                            centerTitle = centerSummaryTitle,
                            centerValue = centerSummaryValue,
                            animProgress = animProgress,
                            surfaceOnColor = canvasOnSurface,
                            mutedColor = canvasMuted,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.PIE -> MultiSegmentDonutOrPieView(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            palette = slicePalette,
                            isDonut = false,
                            centerTitle = centerSummaryTitle,
                            centerValue = centerSummaryValue,
                            animProgress = animProgress,
                            surfaceOnColor = canvasOnSurface,
                            mutedColor = canvasMuted,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.HORIZONTAL_BAR -> HorizontalBarModernView(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            primaryColor = resolvedPrimary,
                            secondaryColor = resolvedSecondary,
                            animProgress = animProgress,
                            surfaceOnColor = canvasOnSurface,
                            trackColor = canvasTrack,
                            isDarkCanvas = isDarkCanvas,
                        )

                        KarbanChartType.RADIAL_RINGS -> RadialRingsModernView(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            palette = slicePalette,
                            animProgress = animProgress,
                            surfaceOnColor = canvasOnSurface,
                            trackColor = canvasTrack,
                        )

                        KarbanChartType.MULTI_SERIES_COMPARISON -> MultiSeriesModernCanvas(
                            points = points,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            primaryColor = resolvedPrimary,
                            secondaryColor = resolvedSecondary,
                            barStyle = effectiveStyle.barStyle,
                            showGridLines = effectiveStyle.showGridLines,
                            chartHeight = chartHeight,
                            animProgress = animProgress,
                            mutedColor = canvasMuted,
                            gridColor = canvasGrid,
                            isDarkCanvas = isDarkCanvas,
                        )
                    }
                }
            }
        }
    }

    if (showZoomDialog) {
        ChartZoomDialog(
            chartTitle = chartTitle.ifBlank { primaryLegend },
            periodLabel = periodLabel,
            unitLabel = unitLabel,
            chartType = proCheckedType,
            points = points,
            primaryLegend = primaryLegend,
            secondaryLegend = secondaryLegend,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            chartStyle = effectiveStyle,
            isProUnlocked = isProUnlocked,
            progressTargetValue = progressTargetValue,
            centerSummaryTitle = centerSummaryTitle,
            centerSummaryValue = centerSummaryValue,
            onDismiss = { showZoomDialog = false },
        )
    }
}

@Composable
private fun SuiteLegendDot(
    color: Color,
    label: String,
    textColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = textColor,
        )
    }
}
