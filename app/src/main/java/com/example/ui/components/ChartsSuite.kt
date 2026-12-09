package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.ChartColorPalette
import com.example.domain.model.ChartStyleSettings
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

enum class KarbanChartType(
    val titleFa: String,
    val requiresPro: Boolean = false,
) {
    GRADIENT_BAR("میله‌ای", false),
    SMOOTH_LINE("خطی", false),
    FILLED_AREA("ناحیه‌ای", false),
    CIRCULAR_PROGRESS("پیشرفت", false),
    COMPACT_DONUT("دایره‌ای", false),
    HORIZONTAL_BAR("میله‌ای افقی", true),
    PIE("پای", true),
    RADIAL_RINGS("حلقه‌ای", true),
    MULTI_SERIES_COMPARISON("مقایسه‌ای", true),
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
            Surface(
                color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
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
                        color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                    )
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
) {
    val colors = LocalKarbanColors.current
    val effectiveStyle = if (isProUnlocked) chartStyle else ChartStyleSettings()
    val effectiveType = if (chartType.requiresPro && !isProUnlocked) {
        KarbanChartType.GRADIENT_BAR
    } else {
        chartType
    }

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
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(points, effectiveType) {
        revealed = true
    }
    val animProgress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 520),
        label = "chart_reveal",
    )

    val chartHeightDp = effectiveStyle.heightMode.heightDp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_root"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (effectiveStyle.showLegend && effectiveType != KarbanChartType.PIE && effectiveType != KarbanChartType.COMPACT_DONUT && effectiveType != KarbanChartType.RADIAL_RINGS) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SuiteLegendDot(color = resolvedPrimary, label = primaryLegend)
                    if (secondaryLegend.isNotBlank() &&
                        (effectiveStyle.showOvertimeOverlay || effectiveType == KarbanChartType.MULTI_SERIES_COMPARISON)
                    ) {
                        SuiteLegendDot(color = resolvedSecondary, label = secondaryLegend)
                    }
                }
                if (centerSummaryValue.isNotBlank()) {
                    Text(
                        text = centerSummaryValue,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = resolvedPrimary,
                    )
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
                            .clip(CircleShape)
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
            return@Column
        }

        val activePoint = points.getOrNull(selectedIndex)
        AnimatedVisibility(
            visible = activePoint != null && effectiveType != KarbanChartType.CIRCULAR_PROGRESS,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            activePoint?.let { pt ->
                val pct = if (totalPrimary > 0f) ((pt.primaryValue / totalPrimary) * 100f).roundToInt() else 0
                Surface(
                    color = karbanCardColor(colors.surfaceVariant.copy(alpha = 0.72f)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, resolvedPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_inspector"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${PersianFormatters.toPersianDigits(pt.label)} (${PersianFormatters.toPersianDigits(pct)}٪)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = pt.valueLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = pt.colorOverride ?: resolvedPrimary,
                            )
                            if (pt.secondaryLabel.isNotBlank()) {
                                Text(
                                    text = pt.secondaryLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = resolvedSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        when (effectiveType) {
            KarbanChartType.GRADIENT_BAR -> {
                GradientBarCanvas(
                    points = points,
                    selectedIndex = selectedIndex,
                    onSelectIndex = { selectedIndex = it },
                    primaryColor = resolvedPrimary,
                    secondaryColor = resolvedSecondary,
                    chartStyle = effectiveStyle,
                    animProgress = animProgress,
                    chartHeightDp = chartHeightDp,
                    gridColor = colors.outlineVariant.copy(alpha = 0.55f),
                    trackColor = colors.surfaceVariant.copy(alpha = 0.5f),
                    labelColor = colors.onSurfaceVariant,
                )
            }

            KarbanChartType.SMOOTH_LINE, KarbanChartType.FILLED_AREA -> {
                SmoothLineOrAreaCanvas(
                    points = points,
                    selectedIndex = selectedIndex,
                    onSelectIndex = { selectedIndex = it },
                    primaryColor = resolvedPrimary,
                    secondaryColor = resolvedSecondary,
                    fillArea = effectiveType == KarbanChartType.FILLED_AREA,
                    showGridLines = effectiveStyle.showGridLines,
                    showSecondarySeries = effectiveStyle.showOvertimeOverlay && points.any { it.secondaryValue > 0f },
                    animProgress = animProgress,
                    chartHeightDp = chartHeightDp,
                    gridColor = colors.outlineVariant.copy(alpha = 0.55f),
                    pointCenterColor = colors.surface,
                    labelColor = colors.onSurfaceVariant,
                )
            }

            KarbanChartType.CIRCULAR_PROGRESS -> {
                CircularProgressView(
                    points = points,
                    totalPrimary = totalPrimary,
                    targetValue = progressTargetValue,
                    primaryColor = resolvedPrimary,
                    secondaryColor = resolvedSecondary,
                    centerTitle = centerSummaryTitle.ifBlank { primaryLegend },
                    centerValue = centerSummaryValue.ifBlank {
                        points.firstOrNull()?.valueLabel ?: ""
                    },
                    animProgress = animProgress,
                )
            }

            KarbanChartType.COMPACT_DONUT, KarbanChartType.PIE -> {
                DonutOrPieView(
                    points = points,
                    selectedIndex = selectedIndex,
                    onSelectIndex = { selectedIndex = it },
                    isDonut = effectiveType == KarbanChartType.COMPACT_DONUT,
                    palette = slicePalette,
                    animProgress = animProgress,
                    centerTitle = centerSummaryTitle.ifBlank { primaryLegend },
                    centerValue = centerSummaryValue,
                )
            }

            KarbanChartType.HORIZONTAL_BAR -> {
                HorizontalBarListView(
                    points = points,
                    selectedIndex = selectedIndex,
                    onSelectIndex = { selectedIndex = it },
                    primaryColor = resolvedPrimary,
                    secondaryColor = resolvedSecondary,
                    animProgress = animProgress,
                )
            }

            KarbanChartType.RADIAL_RINGS -> {
                RadialRingsView(
                    points = points,
                    selectedIndex = selectedIndex,
                    onSelectIndex = { selectedIndex = it },
                    palette = slicePalette,
                    animProgress = animProgress,
                )
            }

            KarbanChartType.MULTI_SERIES_COMPARISON -> {
                MultiSeriesComparisonCanvas(
                    points = points,
                    selectedIndex = selectedIndex,
                    onSelectIndex = { selectedIndex = it },
                    primaryColor = resolvedPrimary,
                    secondaryColor = resolvedSecondary,
                    chartStyle = effectiveStyle,
                    animProgress = animProgress,
                    chartHeightDp = chartHeightDp,
                    gridColor = colors.outlineVariant.copy(alpha = 0.55f),
                    labelColor = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GradientBarCanvas(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    chartStyle: ChartStyleSettings,
    animProgress: Float,
    chartHeightDp: Int,
    gridColor: Color,
    trackColor: Color,
    labelColor: Color,
) {
    val maxVal = maxOf(
        1f,
        points.maxOfOrNull {
            it.primaryValue + if (chartStyle.showOvertimeOverlay) it.secondaryValue else 0f
        } ?: 1f,
    )
    val cornerDp = chartStyle.barStyle.cornerDp.dp

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeightDp.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val idx = ((offset.x / size.width) * points.size).toInt()
                                .coerceIn(0, points.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                },
        ) {
            if (chartStyle.showGridLines) {
                for (i in 1..3) {
                    val y = size.height * (i / 4f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }

            val count = points.size.coerceAtLeast(1)
            val gap = 6.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
            val radius = CornerRadius(cornerDp.toPx(), cornerDp.toPx())

            points.forEachIndexed { idx, pt ->
                val left = idx * (barWidth + gap)
                val barColor = pt.colorOverride ?: primaryColor
                val isSelected = idx == selectedIndex

                drawRoundRect(
                    color = if (isSelected) barColor.copy(alpha = 0.16f) else trackColor,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = radius,
                )

                val pHeight = ((pt.primaryValue / maxVal) * size.height * animProgress).coerceIn(0f, size.height)
                val sHeight = if (chartStyle.showOvertimeOverlay) {
                    ((pt.secondaryValue / maxVal) * size.height * animProgress).coerceIn(0f, size.height - pHeight)
                } else 0f

                if (pHeight > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(barColor, barColor.copy(alpha = 0.72f)),
                        ),
                        topLeft = Offset(left, size.height - pHeight),
                        size = Size(barWidth, pHeight),
                        cornerRadius = radius,
                    )
                }
                if (sHeight > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(secondaryColor, secondaryColor.copy(alpha = 0.78f)),
                        ),
                        topLeft = Offset(left, size.height - pHeight - sHeight),
                        size = Size(barWidth, sHeight),
                        cornerRadius = radius,
                    )
                }
                if (isSelected) {
                    drawRoundRect(
                        color = barColor.copy(alpha = 0.75f),
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = radius,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }
        }

        ChartAxisLabelsRow(
            points = points,
            selectedIndex = selectedIndex,
            activeColor = primaryColor,
            defaultColor = labelColor,
        )
    }
}

@Composable
private fun SmoothLineOrAreaCanvas(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    fillArea: Boolean,
    showGridLines: Boolean,
    showSecondarySeries: Boolean,
    animProgress: Float,
    chartHeightDp: Int,
    gridColor: Color,
    pointCenterColor: Color,
    labelColor: Color,
) {
    val maxVal = maxOf(
        1f,
        points.maxOfOrNull { maxOf(it.primaryValue, if (showSecondarySeries) it.secondaryValue else 0f) } ?: 1f,
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeightDp.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.size == 1) {
                            onSelectIndex(0)
                        } else if (points.size > 1 && size.width > 0) {
                            val padX = 14.dp.toPx()
                            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                            val frac = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                            val idx = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                },
        ) {
            val padX = 14.dp.toPx()
            val padY = 14.dp.toPx()
            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
            val usableH = (size.height - padY * 2).coerceAtLeast(1f)

            if (showGridLines) {
                for (i in 0..3) {
                    val y = padY + usableH * (i / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }

            fun coordsFor(selector: (ChartDataPoint) -> Float): List<Offset> {
                return points.mapIndexed { idx, pt ->
                    val x = if (points.size == 1) {
                        size.width / 2f
                    } else {
                        padX + usableW * (idx.toFloat() / (points.size - 1))
                    }
                    val v = (selector(pt) / maxVal).coerceIn(0f, 1f) * animProgress
                    val y = padY + usableH * (1f - v)
                    Offset(x, y)
                }
            }

            fun buildSmoothPath(offsets: List<Offset>): Path {
                val path = Path()
                if (offsets.isEmpty()) return path
                path.moveTo(offsets.first().x, offsets.first().y)
                for (i in 0 until offsets.lastIndex) {
                    val p0 = offsets[i]
                    val p1 = offsets[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
                return path
            }

            val primaryCoords = coordsFor { it.primaryValue }
            val primaryPath = buildSmoothPath(primaryCoords)

            if (fillArea && primaryCoords.size >= 2) {
                val fillPath = Path().apply {
                    addPath(primaryPath)
                    lineTo(primaryCoords.last().x, padY + usableH)
                    lineTo(primaryCoords.first().x, padY + usableH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.38f),
                            primaryColor.copy(alpha = 0.03f),
                        ),
                        startY = padY,
                        endY = padY + usableH,
                    ),
                )
            }

            if (showSecondarySeries) {
                val secCoords = coordsFor { it.secondaryValue }
                if (secCoords.size >= 2) {
                    drawPath(
                        path = buildSmoothPath(secCoords),
                        color = secondaryColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                secCoords.forEach { offset ->
                    drawCircle(color = secondaryColor, radius = 3.5.dp.toPx(), center = offset)
                }
            }

            if (primaryCoords.size >= 2) {
                drawPath(
                    path = primaryPath,
                    color = primaryColor,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            primaryCoords.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIndex
                if (isSelected) {
                    drawLine(
                        color = primaryColor.copy(alpha = 0.35f),
                        start = Offset(pt.x, padY),
                        end = Offset(pt.x, padY + usableH),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                    drawCircle(color = primaryColor.copy(alpha = 0.24f), radius = 10.dp.toPx(), center = pt)
                }
                drawCircle(color = primaryColor, radius = if (isSelected) 5.5.dp.toPx() else 4.dp.toPx(), center = pt)
                drawCircle(color = pointCenterColor, radius = if (isSelected) 2.5.dp.toPx() else 1.8.dp.toPx(), center = pt)
            }
        }

        ChartAxisLabelsRow(
            points = points,
            selectedIndex = selectedIndex,
            activeColor = primaryColor,
            defaultColor = labelColor,
        )
    }
}

@Composable
private fun MultiSeriesComparisonCanvas(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    chartStyle: ChartStyleSettings,
    animProgress: Float,
    chartHeightDp: Int,
    gridColor: Color,
    labelColor: Color,
) {
    val maxVal = maxOf(
        1f,
        points.maxOfOrNull { maxOf(it.primaryValue, it.secondaryValue) } ?: 1f,
    )
    val cornerDp = chartStyle.barStyle.cornerDp.dp

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeightDp.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val idx = ((offset.x / size.width) * points.size).toInt()
                                .coerceIn(0, points.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                },
        ) {
            if (chartStyle.showGridLines) {
                for (i in 1..3) {
                    val y = size.height * (i / 4f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }

            val count = points.size.coerceAtLeast(1)
            val groupGap = 8.dp.toPx()
            val groupW = ((size.width - groupGap * (count - 1)) / count).coerceAtLeast(8f)
            val innerGap = 3.dp.toPx()
            val singleW = ((groupW - innerGap) / 2f).coerceAtLeast(3f)
            val radius = CornerRadius(cornerDp.toPx(), cornerDp.toPx())

            points.forEachIndexed { idx, pt ->
                val left = idx * (groupW + groupGap)
                if (idx == selectedIndex) {
                    drawRoundRect(
                        color = primaryColor.copy(alpha = 0.08f),
                        topLeft = Offset(left - 2.dp.toPx(), 0f),
                        size = Size(groupW + 4.dp.toPx(), size.height),
                        cornerRadius = radius,
                    )
                }
                val h1 = ((pt.primaryValue / maxVal) * size.height * animProgress).coerceIn(0f, size.height)
                val h2 = ((pt.secondaryValue / maxVal) * size.height * animProgress).coerceIn(0f, size.height)
                if (h1 > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(primaryColor, primaryColor.copy(alpha = 0.72f))),
                        topLeft = Offset(left, size.height - h1),
                        size = Size(singleW, h1),
                        cornerRadius = radius,
                    )
                }
                if (h2 > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(secondaryColor, secondaryColor.copy(alpha = 0.72f))),
                        topLeft = Offset(left + singleW + innerGap, size.height - h2),
                        size = Size(singleW, h2),
                        cornerRadius = radius,
                    )
                }
            }
        }

        ChartAxisLabelsRow(
            points = points,
            selectedIndex = selectedIndex,
            activeColor = primaryColor,
            defaultColor = labelColor,
        )
    }
}

@Composable
private fun CircularProgressView(
    points: List<ChartDataPoint>,
    totalPrimary: Float,
    targetValue: Float?,
    primaryColor: Color,
    secondaryColor: Color,
    centerTitle: String,
    centerValue: String,
    animProgress: Float,
) {
    val colors = LocalKarbanColors.current
    val resolvedTarget = targetValue?.takeIf { it > 0f } ?: maxOf(totalPrimary, 1f)
    val ratio = (totalPrimary / resolvedTarget).coerceIn(0f, 1.5f)
    val sweepFraction = ratio.coerceIn(0f, 1f) * animProgress
    val percentInt = (ratio * 100f).roundToInt()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(168.dp),
        ) {
            Canvas(modifier = Modifier.size(156.dp)) {
                val strokeW = 16.dp.toPx()
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                val topLeft = Offset(strokeW / 2f, strokeW / 2f)
                drawArc(
                    color = colors.surfaceVariant,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
                if (sweepFraction > 0f) {
                    drawArc(
                        brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, primaryColor)),
                        startAngle = -90f,
                        sweepAngle = 360f * sweepFraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${PersianFormatters.toPersianDigits(percentInt)}٪",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                )
                Text(
                    text = centerTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (centerValue.isNotBlank()) {
                    Text(
                        text = centerValue,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            points.take(6).forEach { pt ->
                val share = if (totalPrimary > 0f) ((pt.primaryValue / totalPrimary) * 100f).roundToInt() else 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${PersianFormatters.toPersianDigits(pt.label)} (${PersianFormatters.toPersianDigits(share)}٪)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = pt.valueLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = pt.colorOverride ?: colors.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun DonutOrPieView(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    isDonut: Boolean,
    palette: List<Color>,
    animProgress: Float,
    centerTitle: String,
    centerValue: String,
) {
    val colors = LocalKarbanColors.current
    val nonZero = points.mapIndexed { idx, pt -> idx to pt }.filter { it.second.primaryValue > 0f }
    val total = nonZero.sumOf { it.second.primaryValue.toDouble() }.toFloat().coerceAtLeast(1f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(180.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .size(168.dp)
                    .pointerInput(nonZero) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val dist = hypot(dx, dy)
                            val radius = min(size.width, size.height) / 2f
                            if (dist <= radius) {
                                var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                                if (angle < 0f) angle += 360f
                                var acc = 0f
                                for ((origIdx, pt) in nonZero) {
                                    val sweep = (pt.primaryValue / total) * 360f
                                    if (angle in acc..(acc + sweep)) {
                                        onSelectIndex(origIdx)
                                        break
                                    }
                                    acc += sweep
                                }
                            }
                        }
                    },
            ) {
                var startAngle = -90f
                val strokeW = if (isDonut) 26.dp.toPx() else size.minDimension / 2f
                val inset = strokeW / 2f
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                val topLeft = Offset(inset, inset)

                nonZero.forEachIndexed { sliceIdx, (origIdx, pt) ->
                    val sweep = (pt.primaryValue / total) * 360f * animProgress
                    val sliceColor = pt.colorOverride ?: palette[sliceIdx % palette.size]
                    val isSelected = origIdx == selectedIndex
                    if (sweep > 0f) {
                        if (isDonut) {
                            drawArc(
                                color = sliceColor,
                                startAngle = startAngle,
                                sweepAngle = maxOf(1f, sweep - 2f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = if (isSelected) strokeW + 5.dp.toPx() else strokeW),
                            )
                        } else {
                            drawArc(
                                color = sliceColor,
                                startAngle = startAngle,
                                sweepAngle = maxOf(1f, sweep),
                                useCenter = true,
                                topLeft = Offset.Zero,
                                size = size,
                            )
                            drawArc(
                                color = colors.surface,
                                startAngle = startAngle,
                                sweepAngle = maxOf(1f, sweep),
                                useCenter = true,
                                topLeft = Offset.Zero,
                                size = size,
                                style = Stroke(width = if (isSelected) 3.dp.toPx() else 1.5.dp.toPx()),
                            )
                        }
                    }
                    startAngle += (pt.primaryValue / total) * 360f * animProgress
                }
            }

            if (isDonut) {
                val activePt = points.getOrNull(selectedIndex)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 34.dp),
                ) {
                    Text(
                        text = PersianFormatters.toPersianDigits(activePt?.label ?: centerTitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = activePt?.valueLabel ?: centerValue,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            nonZero.forEachIndexed { sliceIdx, (origIdx, pt) ->
                val sliceColor = pt.colorOverride ?: palette[sliceIdx % palette.size]
                val share = ((pt.primaryValue / total) * 100f).roundToInt()
                val selected = origIdx == selectedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) sliceColor.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelectIndex(origIdx) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(sliceColor),
                        )
                        Text(
                            text = PersianFormatters.toPersianDigits(pt.label),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${pt.valueLabel} (${PersianFormatters.toPersianDigits(share)}٪)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = sliceColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalBarListView(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    animProgress: Float,
) {
    val colors = LocalKarbanColors.current
    val maxVal = maxOf(1f, points.maxOfOrNull { it.primaryValue } ?: 1f)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        points.forEachIndexed { idx, pt ->
            val fraction = ((pt.primaryValue / maxVal) * animProgress).coerceIn(0f, 1f)
            val barColor = pt.colorOverride ?: if (idx % 2 == 0) primaryColor else secondaryColor
            val selected = idx == selectedIndex
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) barColor.copy(alpha = 0.10f) else Color.Transparent)
                    .clickable { onSelectIndex(idx) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = PersianFormatters.toPersianDigits(pt.label),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = colors.onSurface,
                    )
                    Text(
                        text = pt.valueLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = barColor,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(barColor, barColor.copy(alpha = 0.72f)),
                                ),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun RadialRingsView(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    palette: List<Color>,
    animProgress: Float,
) {
    val colors = LocalKarbanColors.current
    val ringPoints = points.take(5)
    val maxVal = maxOf(1f, ringPoints.maxOfOrNull { it.primaryValue } ?: 1f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Canvas(modifier = Modifier.size(180.dp)) {
            val strokeW = 11.dp.toPx()
            val ringGap = 5.dp.toPx()
            ringPoints.forEachIndexed { idx, pt ->
                val inset = (idx * (strokeW + ringGap)) + strokeW / 2f
                if (inset * 2 < size.minDimension - strokeW) {
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)
                    val ringColor = pt.colorOverride ?: palette[idx % palette.size]
                    drawArc(
                        color = colors.surfaceVariant,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                    val sweep = ((pt.primaryValue / maxVal) * 340f * animProgress).coerceIn(0f, 340f)
                    if (sweep > 0f) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (idx == selectedIndex) strokeW + 2.dp.toPx() else strokeW,
                                cap = StrokeCap.Round,
                            ),
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ringPoints.forEachIndexed { idx, pt ->
                val ringColor = pt.colorOverride ?: palette[idx % palette.size]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectIndex(idx) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(ringColor),
                        )
                        Text(
                            text = PersianFormatters.toPersianDigits(pt.label),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurface,
                        )
                    }
                    Text(
                        text = pt.valueLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ringColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartAxisLabelsRow(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    activeColor: Color,
    defaultColor: Color,
) {
    val showEvery = when {
        points.size > 20 -> 5
        points.size > 10 -> 2
        else -> 1
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        points.forEachIndexed { idx, pt ->
            if (idx % showEvery == 0 || idx == points.lastIndex) {
                Text(
                    text = PersianFormatters.toPersianDigits(pt.label),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                    color = if (idx == selectedIndex) activeColor else defaultColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SuiteLegendDot(color: Color, label: String) {
    val colors = LocalKarbanColors.current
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
            color = colors.onSurfaceVariant,
        )
    }
}
