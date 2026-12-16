package com.example.ui.components.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.ChartBarStyle
import com.example.ui.components.ChartDataPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Modern Radar / Spider Chart for comparing 3-8 metrics (with optional secondary comparison series).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RadarChartView(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    showSecondary: Boolean,
    animProgress: Float,
    surfaceOnColor: Color,
    mutedColor: Color,
    gridColor: Color,
    isDarkCanvas: Boolean,
) {
    val axes = points.take(8)
    if (axes.size < 3) {
        HorizontalBarModernView(
            points = points,
            selectedIndex = selectedIndex,
            onSelectIndex = onSelectIndex,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            animProgress = animProgress,
            surfaceOnColor = surfaceOnColor,
            trackColor = gridColor.copy(alpha = 0.25f),
            isDarkCanvas = isDarkCanvas,
        )
        return
    }

    val hasSecondary = showSecondary && axes.any { it.secondaryValue > 0f }
    val maxVal = maxOf(
        1f,
        axes.maxOfOrNull { maxOf(it.primaryValue, if (hasSecondary) it.secondaryValue else 0f) } ?: 1f,
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(
            modifier = Modifier
                .size(210.dp)
                .pointerInput(axes) {
                    detectTapGestures { tap ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val angleRad = atan2(tap.y - cy, tap.x - cx)
                        var normalized = ((angleRad + PI / 2.0) / (2.0 * PI)).toFloat()
                        if (normalized < 0f) normalized += 1f
                        val idx = (normalized * axes.size).roundToInt() % axes.size
                        onSelectIndex(idx.coerceIn(0, axes.lastIndex))
                    }
                },
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = (min(size.width, size.height) * 0.41f).coerceAtLeast(24.dp.toPx())
            val axisCount = axes.size

            // Concentric radar web rings
            for (ring in 1..4) {
                val r = radius * (ring / 4f)
                val ringPath = Path()
                for (i in 0 until axisCount) {
                    val angle = -PI / 2.0 + (2.0 * PI * i / axisCount)
                    val x = cx + cos(angle).toFloat() * r
                    val y = cy + sin(angle).toFloat() * r
                    if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
                }
                ringPath.close()
                drawPath(
                    path = ringPath,
                    color = gridColor.copy(alpha = if (ring == 4) 0.55f else 0.30f),
                    style = Stroke(width = if (ring == 4) 1.2.dp.toPx() else 0.9.dp.toPx()),
                )
            }

            // Radial spokes
            for (i in 0 until axisCount) {
                val angle = -PI / 2.0 + (2.0 * PI * i / axisCount)
                val ex = cx + cos(angle).toFloat() * radius
                val ey = cy + sin(angle).toFloat() * radius
                drawLine(
                    color = gridColor.copy(alpha = if (i == selectedIndex) 0.8f else 0.35f),
                    start = Offset(cx, cy),
                    end = Offset(ex, ey),
                    strokeWidth = if (i == selectedIndex) 1.5.dp.toPx() else 0.9.dp.toPx(),
                )
            }

            // Secondary polygon (if comparing two series)
            if (hasSecondary) {
                val secPath = Path()
                val secVertices = axes.mapIndexed { i, pt ->
                    val ratio = ((pt.secondaryValue / maxVal) * animProgress).coerceIn(0.06f, 1f)
                    val angle = -PI / 2.0 + (2.0 * PI * i / axisCount)
                    Offset(
                        cx + cos(angle).toFloat() * radius * ratio,
                        cy + sin(angle).toFloat() * radius * ratio,
                    )
                }
                secVertices.forEachIndexed { idx, v ->
                    if (idx == 0) secPath.moveTo(v.x, v.y) else secPath.lineTo(v.x, v.y)
                }
                secPath.close()
                drawPath(path = secPath, color = secondaryColor.copy(alpha = 0.22f))
                drawPath(
                    path = secPath,
                    color = secondaryColor,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                        join = StrokeJoin.Round,
                    ),
                )
            }

            // Primary radar polygon
            val priVertices = axes.mapIndexed { i, pt ->
                val ratio = ((pt.primaryValue / maxVal) * animProgress).coerceIn(0.08f, 1f)
                val angle = -PI / 2.0 + (2.0 * PI * i / axisCount)
                Offset(
                    cx + cos(angle).toFloat() * radius * ratio,
                    cy + sin(angle).toFloat() * radius * ratio,
                )
            }
            val priPath = Path()
            priVertices.forEachIndexed { idx, v ->
                if (idx == 0) priPath.moveTo(v.x, v.y) else priPath.lineTo(v.x, v.y)
            }
            priPath.close()
            drawPath(
                path = priPath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.42f),
                        primaryColor.copy(alpha = 0.14f),
                    ),
                    center = Offset(cx, cy),
                    radius = radius,
                ),
            )
            drawPath(
                path = priPath,
                color = primaryColor,
                style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Round),
            )

            // Vertices
            priVertices.forEachIndexed { idx, v ->
                val selected = idx == selectedIndex
                val dotColor = axes[idx].colorOverride ?: primaryColor
                if (selected) {
                    drawCircle(color = dotColor.copy(alpha = 0.28f), radius = 9.dp.toPx(), center = v)
                }
                drawCircle(
                    color = if (isDarkCanvas) Color(0xFF0A1628) else Color.White,
                    radius = if (selected) 5.5.dp.toPx() else 4.dp.toPx(),
                    center = v,
                )
                drawCircle(
                    color = dotColor,
                    radius = if (selected) 3.8.dp.toPx() else 2.6.dp.toPx(),
                    center = v,
                )
            }
        }

        // Interactive axis selector pills with Persian labels and exact values
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            axes.forEachIndexed { idx, pt ->
                val selected = idx == selectedIndex
                val accent = pt.colorOverride ?: primaryColor
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) accent.copy(alpha = if (isDarkCanvas) 0.24f else 0.14f)
                            else gridColor.copy(alpha = 0.12f),
                        )
                        .border(
                            width = if (selected) 1.dp else 0.6.dp,
                            color = if (selected) accent.copy(alpha = 0.55f) else gridColor.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable { onSelectIndex(idx) }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Text(
                        text = "${PersianFormatters.toPersianDigits(pt.label)}: ${pt.valueLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) accent else surfaceOnColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Combined Dual-Metric Chart: Gradient Bars (primary metric) + Smooth Bezier Overlay Line (secondary or trend metric).
 */
@Composable
internal fun CombinedBarLineChartCanvas(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    barStyle: ChartBarStyle,
    showGridLines: Boolean,
    chartHeight: Dp,
    animProgress: Float,
    mutedColor: Color,
    gridColor: Color,
    isDarkCanvas: Boolean,
) {
    val hasSecondary = points.any { it.secondaryValue > 0f }
    val maxBar = maxOf(1f, points.maxOfOrNull { it.primaryValue } ?: 1f)
    val maxLine = if (hasSecondary) {
        maxOf(1f, points.maxOfOrNull { it.secondaryValue } ?: 1f)
    } else {
        maxBar
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight + 24.dp)
                .pointerInput(points) {
                    detectTapGestures { tap ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val idx = ((tap.x / size.width) * points.size)
                                .toInt()
                                .coerceIn(0, points.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                },
        ) {
            val count = points.size.coerceAtLeast(1)
            val topPad = 14.dp.toPx()
            val bottomPad = 10.dp.toPx()
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val baseY = size.height - bottomPad
            val slotW = size.width / count
            val barW = (slotW * 0.48f).coerceIn(8.dp.toPx(), 28.dp.toPx())
            val corner = barStyle.cornerDp.dp.toPx()

            if (showGridLines) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                for (i in 0..3) {
                    val y = topPad + chartH * (i / 3f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.42f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (i == 3) null else dash,
                    )
                }
            }

            // 1) Primary gradient bars
            points.forEachIndexed { idx, pt ->
                val cx = slotW * idx + slotW / 2f
                val left = cx - barW / 2f
                val selected = idx == selectedIndex
                val col = pt.colorOverride ?: primaryColor
                val h = ((pt.primaryValue / maxBar) * chartH * animProgress)
                    .coerceAtLeast(if (pt.primaryValue > 0f) 4.dp.toPx() else 0f)

                if (selected) {
                    drawRoundRect(
                        color = col.copy(alpha = if (isDarkCanvas) 0.14f else 0.08f),
                        topLeft = Offset(left - 4.dp.toPx(), topPad),
                        size = Size(barW + 8.dp.toPx(), chartH),
                        cornerRadius = CornerRadius(corner + 4.dp.toPx()),
                    )
                }
                if (h > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lightenColor(col, if (selected) 0.14f else 0.05f),
                                col.copy(alpha = if (selected) 0.92f else 0.68f),
                            ),
                            startY = baseY - h,
                            endY = baseY,
                        ),
                        topLeft = Offset(left, baseY - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(corner),
                    )
                }
            }

            // 2) Overlay smooth Bezier line (secondary metric, or smoothed trend line of primary)
            val lineOffsets = points.mapIndexed { idx, pt ->
                val cx = slotW * idx + slotW / 2f
                val v = if (hasSecondary) pt.secondaryValue else pt.primaryValue
                val h = (v / maxLine) * chartH * 0.92f * animProgress
                Offset(cx, baseY - h)
            }
            if (lineOffsets.size >= 2) {
                val smoothPath = buildSmoothCubicPath(lineOffsets)
                // Soft glow behind line
                drawPath(
                    path = smoothPath,
                    color = secondaryColor.copy(alpha = 0.26f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                )
                drawPath(
                    path = smoothPath,
                    color = secondaryColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            lineOffsets.forEachIndexed { idx, off ->
                val selected = idx == selectedIndex
                drawCircle(
                    color = if (isDarkCanvas) Color(0xFF0A1628) else Color.White,
                    radius = if (selected) 5.5.dp.toPx() else 3.8.dp.toPx(),
                    center = off,
                )
                drawCircle(
                    color = secondaryColor,
                    radius = if (selected) 3.8.dp.toPx() else 2.5.dp.toPx(),
                    center = off,
                )
            }
        }

        ChartAxisLabelsCompactRow(
            points = points,
            selectedIndex = selectedIndex,
            activeColor = primaryColor,
            defaultColor = mutedColor,
        )
    }
}

internal fun buildSmoothCubicPath(offsets: List<Offset>): Path {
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

@Composable
internal fun GradientBarModernCanvas(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    barStyle: ChartBarStyle,
    showSecondary: Boolean,
    showGridLines: Boolean,
    chartHeight: Dp,
    animProgress: Float,
    mutedColor: Color,
    gridColor: Color,
    isDarkCanvas: Boolean,
) {
    val maxVal = maxOf(
        1f,
        points.maxOfOrNull { it.primaryValue + if (showSecondary) it.secondaryValue else 0f } ?: 1f,
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight + 16.dp)
                .pointerInput(points) {
                    detectTapGestures { tap ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val idx = ((tap.x / size.width) * points.size)
                                .toInt()
                                .coerceIn(0, points.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                },
        ) {
            val count = points.size.coerceAtLeast(1)
            val topPad = 10.dp.toPx()
            val bottomPad = 6.dp.toPx()
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val baseY = size.height - bottomPad
            val slotW = size.width / count
            val barW = (slotW * 0.56f).coerceIn(8.dp.toPx(), 30.dp.toPx())
            val corner = barStyle.cornerDp.dp.toPx()

            if (showGridLines) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                for (i in 0..3) {
                    val y = topPad + chartH * (i / 3f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.40f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (i == 3) null else dash,
                    )
                }
            }

            points.forEachIndexed { idx, pt ->
                val cx = slotW * idx + slotW / 2f
                val left = cx - barW / 2f
                val selected = idx == selectedIndex
                val col = pt.colorOverride ?: primaryColor
                val priH = ((pt.primaryValue / maxVal) * chartH * animProgress)
                    .coerceAtLeast(if (pt.primaryValue > 0f) 4.dp.toPx() else 0f)
                val secH = if (showSecondary) {
                    ((pt.secondaryValue / maxVal) * chartH * animProgress)
                        .coerceAtLeast(if (pt.secondaryValue > 0f) 3.dp.toPx() else 0f)
                } else {
                    0f
                }

                if (selected) {
                    drawRoundRect(
                        color = col.copy(alpha = if (isDarkCanvas) 0.16f else 0.09f),
                        topLeft = Offset(left - 4.dp.toPx(), topPad),
                        size = Size(barW + 8.dp.toPx(), chartH),
                        cornerRadius = CornerRadius(corner + 4.dp.toPx()),
                    )
                }
                if (priH > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(lightenColor(col, 0.14f), col),
                            startY = baseY - priH,
                            endY = baseY,
                        ),
                        topLeft = Offset(left, baseY - priH),
                        size = Size(barW, priH),
                        cornerRadius = CornerRadius(corner),
                    )
                }
                if (secH > 0f) {
                    val secTop = (baseY - priH - secH - 2.dp.toPx()).coerceAtLeast(topPad)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(lightenColor(secondaryColor, 0.16f), secondaryColor),
                            startY = secTop,
                            endY = secTop + secH,
                        ),
                        topLeft = Offset(left, secTop),
                        size = Size(barW, secH),
                        cornerRadius = CornerRadius(corner),
                    )
                }
            }
        }
        ChartAxisLabelsCompactRow(
            points = points,
            selectedIndex = selectedIndex,
            activeColor = primaryColor,
            defaultColor = mutedColor,
        )
    }
}

@Composable
internal fun SmoothLineOrAreaModernCanvas(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    filledArea: Boolean,
    showSecondary: Boolean,
    showGridLines: Boolean,
    chartHeight: Dp,
    animProgress: Float,
    mutedColor: Color,
    gridColor: Color,
    isDarkCanvas: Boolean,
) {
    val maxVal = maxOf(
        1f,
        points.maxOfOrNull { maxOf(it.primaryValue, if (showSecondary) it.secondaryValue else 0f) } ?: 1f,
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight + 18.dp)
                .pointerInput(points) {
                    detectTapGestures { tap ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val pad = 12.dp.toPx()
                            val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                            val rel = ((tap.x - pad) / usable).coerceIn(0f, 1f)
                            val idx = (rel * points.lastIndex).roundToInt().coerceIn(0, points.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                },
        ) {
            if (points.isEmpty()) return@Canvas
            val padX = 12.dp.toPx()
            val topPad = 14.dp.toPx()
            val bottomPad = 10.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val baseY = size.height - bottomPad

            if (showGridLines) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                for (i in 0..3) {
                    val y = topPad + usableH * (i / 3f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.40f),
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (i == 3) null else dash,
                    )
                }
            }

            val stepX = if (points.size > 1) usableW / (points.size - 1) else 0f
            val priOffsets = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) size.width / 2f else padX + idx * stepX
                val y = baseY - (pt.primaryValue / maxVal) * usableH * animProgress
                Offset(x, y)
            }

            if (priOffsets.size >= 2) {
                val curve = buildSmoothCubicPath(priOffsets)
                if (filledArea) {
                    val area = Path().apply {
                        addPath(curve)
                        lineTo(priOffsets.last().x, baseY)
                        lineTo(priOffsets.first().x, baseY)
                        close()
                    }
                    drawPath(
                        path = area,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = if (isDarkCanvas) 0.42f else 0.32f),
                                primaryColor.copy(alpha = 0.02f),
                            ),
                            startY = topPad,
                            endY = baseY,
                        ),
                    )
                }
                drawPath(
                    path = curve,
                    color = primaryColor.copy(alpha = 0.22f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                )
                drawPath(
                    path = curve,
                    color = primaryColor,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            if (showSecondary && points.any { it.secondaryValue > 0f } && points.size >= 2) {
                val secOffsets = points.mapIndexed { idx, pt ->
                    val x = padX + idx * stepX
                    val y = baseY - (pt.secondaryValue / maxVal) * usableH * animProgress
                    Offset(x, y)
                }
                val secCurve = buildSmoothCubicPath(secOffsets)
                drawPath(
                    path = secCurve,
                    color = secondaryColor,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
                    ),
                )
            }

            val safeIdx = selectedIndex.coerceIn(0, priOffsets.lastIndex)
            val activePt = priOffsets[safeIdx]
            drawLine(
                color = primaryColor.copy(alpha = 0.35f),
                start = Offset(activePt.x, topPad),
                end = Offset(activePt.x, baseY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f),
            )
            priOffsets.forEachIndexed { idx, off ->
                val selected = idx == safeIdx
                if (selected) {
                    drawCircle(color = primaryColor.copy(alpha = 0.26f), radius = 9.dp.toPx(), center = off)
                }
                drawCircle(
                    color = if (isDarkCanvas) Color(0xFF0A1628) else Color.White,
                    radius = if (selected) 5.5.dp.toPx() else 3.4.dp.toPx(),
                    center = off,
                )
                drawCircle(
                    color = primaryColor,
                    radius = if (selected) 3.8.dp.toPx() else 2.2.dp.toPx(),
                    center = off,
                )
            }
        }
        ChartAxisLabelsCompactRow(
            points = points,
            selectedIndex = selectedIndex,
            activeColor = primaryColor,
            defaultColor = mutedColor,
        )
    }
}

@Composable
internal fun MultiSegmentDonutOrPieView(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    palette: List<Color>,
    isDonut: Boolean,
    centerTitle: String,
    centerValue: String,
    animProgress: Float,
    surfaceOnColor: Color,
    mutedColor: Color,
    isDarkCanvas: Boolean,
) {
    val nonZero = points.mapIndexedNotNull { idx, pt ->
        if (pt.primaryValue > 0f) idx to pt else null
    }
    val total = nonZero.sumOf { it.second.primaryValue.toDouble() }.toFloat().coerceAtLeast(1f)
    val slices = mutableListOf<Triple<Int, ChartDataPoint, Pair<Float, Float>>>()
    var startAngle = -90f
    nonZero.forEach { (origIdx, pt) ->
        val sweep = (pt.primaryValue / total) * 360f * animProgress
        slices.add(Triple(origIdx, pt, startAngle to sweep))
        startAngle += sweep
    }
    val active = slices.firstOrNull { it.first == selectedIndex } ?: slices.firstOrNull()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(192.dp)) {
            Canvas(
                modifier = Modifier
                    .size(188.dp)
                    .pointerInput(slices) {
                        detectTapGestures { tap ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dist = hypot(tap.x - cx, tap.y - cy)
                            val radius = min(size.width, size.height) / 2f
                            if (dist <= radius && (!isDonut || dist >= radius * 0.42f)) {
                                var deg = Math.toDegrees(atan2((tap.y - cy).toDouble(), (tap.x - cx).toDouble())).toFloat()
                                if (deg < -90f) deg += 360f
                                val hit = slices.firstOrNull { (_, _, angles) ->
                                    deg >= angles.first && deg <= angles.first + angles.second
                                }
                                if (hit != null) onSelectIndex(hit.first)
                            }
                        }
                    },
            ) {
                val strokeW = if (isDonut) 24.dp.toPx() else 0f
                val inset = if (isDonut) strokeW / 2f + 10.dp.toPx() else 12.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val gapDeg = if (isDonut && slices.size > 1) 3.5f else 0f

                slices.forEach { (origIdx, pt, angles) ->
                    val col = pt.colorOverride ?: palette[origIdx % palette.size]
                    val selected = origIdx == selectedIndex
                    val effSweep = (angles.second - gapDeg).coerceAtLeast(1f)
                    if (isDonut) {
                        drawArc(
                            color = col,
                            startAngle = angles.first + gapDeg / 2f,
                            sweepAngle = effSweep,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(
                                width = if (selected) strokeW + 4.dp.toPx() else strokeW,
                                cap = StrokeCap.Round,
                            ),
                        )
                    } else {
                        val pop = if (selected) 7.dp.toPx() else 0f
                        val midRad = Math.toRadians((angles.first + angles.second / 2f).toDouble())
                        val offset = Offset(
                            inset + cos(midRad).toFloat() * pop,
                            inset + sin(midRad).toFloat() * pop,
                        )
                        drawArc(
                            brush = Brush.radialGradient(
                                colors = listOf(lightenColor(col, 0.16f), col),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.minDimension / 2f,
                            ),
                            startAngle = angles.first,
                            sweepAngle = angles.second,
                            useCenter = true,
                            topLeft = offset,
                            size = arcSize,
                        )
                    }
                }
            }
            if (isDonut && active != null) {
                val pct = ((active.second.primaryValue / total) * 100f).roundToInt()
                val col = active.second.colorOverride ?: palette[active.first % palette.size]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp),
                ) {
                    Text(
                        text = PersianFormatters.toPersianDigits(
                            active.second.label.ifBlank { centerTitle },
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = active.second.valueLabel.ifBlank { centerValue },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = col,
                        maxLines = 1,
                    )
                    Text(
                        text = "${PersianFormatters.toPersianDigits(pct)}٪",
                        style = MaterialTheme.typography.labelSmall,
                        color = surfaceOnColor.copy(alpha = 0.78f),
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            slices.forEach { (origIdx, pt, _) ->
                val col = pt.colorOverride ?: palette[origIdx % palette.size]
                val pct = ((pt.primaryValue / total) * 100f).roundToInt()
                val selected = origIdx == selectedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) col.copy(alpha = if (isDarkCanvas) 0.20f else 0.11f)
                            else Color.Transparent,
                        )
                        .clickable { onSelectIndex(origIdx) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(col))
                        Text(
                            text = PersianFormatters.toPersianDigits(pt.label),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = surfaceOnColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${pt.valueLabel} (${PersianFormatters.toPersianDigits(pct)}٪)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = col,
                    )
                }
            }
        }
    }
}

@Composable
internal fun HorizontalBarModernView(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    animProgress: Float,
    surfaceOnColor: Color,
    trackColor: Color,
    isDarkCanvas: Boolean,
) {
    val maxVal = maxOf(1f, points.maxOfOrNull { it.primaryValue } ?: 1f)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        points.forEachIndexed { idx, pt ->
            val fraction = ((pt.primaryValue / maxVal) * animProgress).coerceIn(0f, 1f)
            val barColor = pt.colorOverride ?: if (idx % 2 == 0) primaryColor else secondaryColor
            val selected = idx == selectedIndex
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) barColor.copy(alpha = if (isDarkCanvas) 0.20f else 0.11f)
                        else Color.Transparent,
                    )
                    .clickable { onSelectIndex(idx) }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = PersianFormatters.toPersianDigits(pt.label),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = surfaceOnColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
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
                        .height(11.dp)
                        .clip(CircleShape)
                        .background(trackColor),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(11.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(barColor, lightenColor(barColor, 0.22f)),
                                ),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun MultiSeriesModernCanvas(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    barStyle: ChartBarStyle,
    showGridLines: Boolean,
    chartHeight: Dp,
    animProgress: Float,
    mutedColor: Color,
    gridColor: Color,
    isDarkCanvas: Boolean,
) {
    val maxVal = maxOf(
        1f,
        points.maxOfOrNull { maxOf(it.primaryValue, it.secondaryValue) } ?: 1f,
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight + 18.dp)
                .pointerInput(points) {
                    detectTapGestures { tap ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val idx = ((tap.x / size.width) * points.size)
                                .toInt()
                                .coerceIn(0, points.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                },
        ) {
            val count = points.size.coerceAtLeast(1)
            val topPad = 10.dp.toPx()
            val bottomPad = 6.dp.toPx()
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val baseY = size.height - bottomPad
            val slotW = size.width / count
            val barW = (slotW * 0.28f).coerceIn(5.dp.toPx(), 16.dp.toPx())
            val gap = 3.dp.toPx()
            val corner = barStyle.cornerDp.dp.toPx()

            if (showGridLines) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                for (i in 0..3) {
                    val y = topPad + chartH * (i / 3f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.40f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (i == 3) null else dash,
                    )
                }
            }

            points.forEachIndexed { idx, pt ->
                val cx = slotW * idx + slotW / 2f
                val selected = idx == selectedIndex
                val h1 = ((pt.primaryValue / maxVal) * chartH * animProgress)
                    .coerceAtLeast(if (pt.primaryValue > 0f) 4.dp.toPx() else 0f)
                val h2 = ((pt.secondaryValue / maxVal) * chartH * animProgress)
                    .coerceAtLeast(if (pt.secondaryValue > 0f) 4.dp.toPx() else 0f)

                if (selected) {
                    drawRoundRect(
                        color = primaryColor.copy(alpha = if (isDarkCanvas) 0.16f else 0.08f),
                        topLeft = Offset(cx - barW - gap - 3.dp.toPx(), topPad),
                        size = Size((barW + gap) * 2f + 6.dp.toPx(), chartH),
                        cornerRadius = CornerRadius(corner + 4.dp.toPx()),
                    )
                }
                if (h1 > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(lightenColor(primaryColor, 0.14f), primaryColor),
                            startY = baseY - h1,
                            endY = baseY,
                        ),
                        topLeft = Offset(cx - barW - gap / 2f, baseY - h1),
                        size = Size(barW, h1),
                        cornerRadius = CornerRadius(corner),
                    )
                }
                if (h2 > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(lightenColor(secondaryColor, 0.14f), secondaryColor),
                            startY = baseY - h2,
                            endY = baseY,
                        ),
                        topLeft = Offset(cx + gap / 2f, baseY - h2),
                        size = Size(barW, h2),
                        cornerRadius = CornerRadius(corner),
                    )
                }
            }
        }
        ChartAxisLabelsCompactRow(
            points = points,
            selectedIndex = selectedIndex,
            activeColor = primaryColor,
            defaultColor = mutedColor,
        )
    }
}

@Composable
internal fun CircularProgressModernView(
    totalPrimary: Float,
    targetValue: Float,
    primaryColor: Color,
    secondaryColor: Color,
    centerTitle: String,
    centerValue: String,
    animProgress: Float,
    surfaceOnColor: Color,
    mutedColor: Color,
    trackColor: Color,
) {
    val pct = ((totalPrimary / targetValue.coerceAtLeast(1f)) * 100f).coerceIn(0f, 150f)
    val sweep = ((pct / 100f).coerceIn(0f, 1f) * 360f * animProgress)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(176.dp)) {
            Canvas(modifier = Modifier.size(170.dp)) {
                val strokeW = 16.dp.toPx()
                val inset = strokeW / 2f + 4.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(primaryColor, secondaryColor, lightenColor(primaryColor, 0.18f)),
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${PersianFormatters.toPersianDigits(pct.roundToInt())}٪",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = primaryColor,
                )
                if (centerTitle.isNotBlank()) {
                    Text(
                        text = centerTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedColor,
                    )
                }
                if (centerValue.isNotBlank()) {
                    Text(
                        text = centerValue,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = surfaceOnColor,
                    )
                }
            }
        }
    }
}

@Composable
internal fun RadialRingsModernView(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    palette: List<Color>,
    animProgress: Float,
    surfaceOnColor: Color,
    trackColor: Color,
) {
    val ringPoints = points.take(5)
    val maxVal = maxOf(1f, ringPoints.maxOfOrNull { it.primaryValue } ?: 1f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Canvas(modifier = Modifier.size(182.dp)) {
            val strokeW = 11.dp.toPx()
            val ringGap = 5.dp.toPx()
            ringPoints.forEachIndexed { idx, pt ->
                val inset = (idx * (strokeW + ringGap)) + strokeW / 2f
                if (inset * 2 < size.minDimension - strokeW) {
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)
                    val ringColor = pt.colorOverride ?: palette[idx % palette.size]
                    drawArc(
                        color = trackColor,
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
                                width = if (idx == selectedIndex) strokeW + 2.5.dp.toPx() else strokeW,
                                cap = StrokeCap.Round,
                            ),
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            ringPoints.forEachIndexed { idx, pt ->
                val ringColor = pt.colorOverride ?: palette[idx % palette.size]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectIndex(idx) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(ringColor))
                        Text(
                            text = PersianFormatters.toPersianDigits(pt.label),
                            style = MaterialTheme.typography.bodySmall,
                            color = surfaceOnColor,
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
