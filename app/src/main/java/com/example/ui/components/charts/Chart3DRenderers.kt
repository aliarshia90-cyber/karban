package com.example.ui.components.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.PersianFormatters
import com.example.ui.components.ChartDataPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun lightenColor(color: Color, fraction: Float): Color =
    lerp(color, Color.White, fraction.coerceIn(0f, 1f))

internal fun darkenColor(color: Color, fraction: Float): Color =
    lerp(color, Color(0xFF040A14), fraction.coerceIn(0f, 1f))

@Composable
internal fun Bar3DChartCanvas(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    showSecondary: Boolean,
    showGridLines: Boolean,
    chartHeight: Dp,
    animProgress: Float,
    surfaceOnColor: Color,
    mutedColor: Color,
    gridColor: Color,
    isDarkCanvas: Boolean,
) {
    val maxVal = maxOf(
        1f,
        points.maxOfOrNull {
            it.primaryValue + if (showSecondary) it.secondaryValue else 0f
        } ?: 1f,
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight + 28.dp)
                .pointerInput(points) {
                    detectTapGestures { tap ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val padX = 14.dp.toPx()
                            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                            val relX = (tap.x - padX).coerceIn(0f, usableW - 0.1f)
                            val idx = ((relX / usableW) * points.size)
                                .toInt()
                                .coerceIn(0, points.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                },
        ) {
            val count = points.size.coerceAtLeast(1)
            val padStart = 12.dp.toPx()
            val padEnd = 18.dp.toPx()
            val topPad = 18.dp.toPx()
            val bottomPad = 14.dp.toPx()
            val chartW = (size.width - padStart - padEnd).coerceAtLeast(1f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val baseY = size.height - bottomPad
            val slotW = chartW / count
            val barW = (slotW * 0.56f).coerceIn(8.dp.toPx(), 32.dp.toPx())
            val depthX = (barW * 0.36f).coerceIn(4.dp.toPx(), 13.dp.toPx())
            val depthY = (depthX * 0.62f).coerceIn(3.dp.toPx(), 9.dp.toPx())

            // Perspective 3D floor platform
            val floorPath = Path().apply {
                moveTo(padStart - 4.dp.toPx(), baseY)
                lineTo(padStart + depthX, baseY - depthY)
                lineTo(size.width - padEnd + depthX, baseY - depthY)
                lineTo(size.width - padEnd, baseY)
                close()
            }
            drawPath(
                path = floorPath,
                color = if (isDarkCanvas) {
                    Color.White.copy(alpha = 0.05f)
                } else {
                    Color(0xFF0F2744).copy(alpha = 0.06f)
                },
            )

            // Horizontal 3D backplane gridlines
            if (showGridLines) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                for (step in 0..3) {
                    val ratio = step / 3f
                    val y = topPad + chartH * ratio
                    drawLine(
                        color = gridColor.copy(alpha = 0.45f),
                        start = Offset(padStart + depthX, y - depthY),
                        end = Offset(size.width - padEnd + depthX, y - depthY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (step == 3) null else dash,
                    )
                }
            }

            // Draw 3D bars back-to-front (right-to-left or left-to-right based on depthX > 0:
            // since right face extends +depthX, drawing left-to-right ensures nearer/right bars don't clip depth)
            points.forEachIndexed { idx, pt ->
                val centerX = padStart + slotW * idx + slotW / 2f
                val left = centerX - barW / 2f
                val right = left + barW
                val selected = idx == selectedIndex
                val baseColor = pt.colorOverride ?: primaryColor

                val primaryH = ((pt.primaryValue / maxVal) * (chartH - depthY) * animProgress)
                    .coerceAtLeast(if (pt.primaryValue > 0f) 4.dp.toPx() else 0f)
                val secVal = if (showSecondary) pt.secondaryValue else 0f
                val secondaryH = ((secVal / maxVal) * (chartH - depthY) * animProgress)
                    .coerceAtLeast(if (secVal > 0f) 4.dp.toPx() else 0f)
                val totalH = primaryH + secondaryH

                // Soft elliptical floor shadow under column
                if (totalH > 0f) {
                    drawOval(
                        color = Color.Black.copy(alpha = if (isDarkCanvas) 0.34f else 0.14f),
                        topLeft = Offset(left - 2.dp.toPx(), baseY - 2.dp.toPx()),
                        size = Size(barW + depthX + 3.dp.toPx(), 6.dp.toPx()),
                    )
                }

                // Selected column vertical ambient glow
                if (selected && totalH > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                baseColor.copy(alpha = 0.02f),
                                baseColor.copy(alpha = if (isDarkCanvas) 0.20f else 0.14f),
                            ),
                            startY = topPad,
                            endY = baseY,
                        ),
                        topLeft = Offset(left - 3.dp.toPx(), topPad),
                        size = Size(barW + depthX + 6.dp.toPx(), chartH),
                    )
                }

                if (primaryH > 0f) {
                    draw3DPrismBlock(
                        left = left,
                        right = right,
                        bottom = baseY,
                        top = baseY - primaryH,
                        depthX = depthX,
                        depthY = depthY,
                        baseColor = if (selected) lightenColor(baseColor, 0.08f) else baseColor,
                        drawTopCap = secondaryH <= 0f,
                        highlightOutline = selected,
                    )
                }

                if (secondaryH > 0f) {
                    val secBottom = baseY - primaryH
                    draw3DPrismBlock(
                        left = left,
                        right = right,
                        bottom = secBottom,
                        top = secBottom - secondaryH,
                        depthX = depthX,
                        depthY = depthY,
                        baseColor = if (selected) lightenColor(secondaryColor, 0.08f) else secondaryColor,
                        drawTopCap = true,
                        highlightOutline = selected,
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

private fun DrawScope.draw3DPrismBlock(
    left: Float,
    right: Float,
    bottom: Float,
    top: Float,
    depthX: Float,
    depthY: Float,
    baseColor: Color,
    drawTopCap: Boolean,
    highlightOutline: Boolean,
) {
    val frontLight = lightenColor(baseColor, 0.12f)
    val frontDark = darkenColor(baseColor, 0.18f)
    val sideTop = darkenColor(baseColor, 0.24f)
    val sideBottom = darkenColor(baseColor, 0.42f)
    val capColor = lightenColor(baseColor, 0.28f)

    // Front face
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(frontLight, baseColor, frontDark),
            startY = top,
            endY = bottom,
        ),
        topLeft = Offset(left, top),
        size = Size(right - left, (bottom - top).coerceAtLeast(1f)),
    )

    // Right 3D extruded depth face
    val rightFace = Path().apply {
        moveTo(right, top)
        lineTo(right + depthX, top - depthY)
        lineTo(right + depthX, bottom - depthY)
        lineTo(right, bottom)
        close()
    }
    drawPath(
        path = rightFace,
        brush = Brush.verticalGradient(
            colors = listOf(sideTop, sideBottom),
            startY = top - depthY,
            endY = bottom,
        ),
    )

    // Top parallelogram specular cap
    if (drawTopCap) {
        val topFace = Path().apply {
            moveTo(left, top)
            lineTo(left + depthX, top - depthY)
            lineTo(right + depthX, top - depthY)
            lineTo(right, top)
            close()
        }
        drawPath(
            path = topFace,
            brush = Brush.linearGradient(
                colors = listOf(lightenColor(capColor, 0.14f), capColor),
                start = Offset(left, top - depthY),
                end = Offset(right + depthX, top),
            ),
        )
        // Specular front edge rim
        drawLine(
            color = Color.White.copy(alpha = if (highlightOutline) 0.85f else 0.45f),
            start = Offset(left, top),
            end = Offset(right, top),
            strokeWidth = if (highlightOutline) 1.6.dp.toPx() else 0.9.dp.toPx(),
        )
    }

    if (highlightOutline) {
        drawRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(left, top),
            size = Size(right - left, (bottom - top).coerceAtLeast(1f)),
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}

private data class Slice3DGeometry(
    val index: Int,
    val point: ChartDataPoint,
    val startDeg: Float,
    val sweepDeg: Float,
    val color: Color,
    val sharePercent: Int,
)

@Composable
internal fun PieOrDonut3DChartView(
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
    glassInnerBg: Color,
    isDarkCanvas: Boolean,
) {
    val nonZero = points.mapIndexedNotNull { idx, pt ->
        if (pt.primaryValue > 0f) idx to pt else null
    }
    val total = nonZero.sumOf { it.second.primaryValue.toDouble() }.toFloat().coerceAtLeast(1f)
    var runningAngle = -90f
    val slices = nonZero.map { (origIdx, pt) ->
        val sweep = (pt.primaryValue / total) * 360f * animProgress
        val pct = ((pt.primaryValue / total) * 100f).roundToInt()
        val slice = Slice3DGeometry(
            index = origIdx,
            point = pt,
            startDeg = runningAngle,
            sweepDeg = sweep,
            color = pt.colorOverride ?: palette[origIdx % palette.size],
            sharePercent = pct,
        )
        runningAngle += sweep
        slice
    }
    val activeSlice = slices.firstOrNull { it.index == selectedIndex } ?: slices.firstOrNull()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .pointerInput(slices) {
                        detectTapGestures { tap ->
                            val cx = size.width / 2f
                            val cy = size.height * 0.46f
                            val rx = (min(size.width, size.height) * 0.42f).coerceAtLeast(1f)
                            val ry = rx * 0.62f
                            val nx = (tap.x - cx) / rx
                            val ny = (tap.y - cy) / ry
                            val dist = hypot(nx, ny)
                            val innerThreshold = if (isDonut) 0.42f else 0f
                            if (dist in innerThreshold..1.18f && slices.isNotEmpty()) {
                                var deg = Math.toDegrees(atan2(ny.toDouble(), nx.toDouble())).toFloat()
                                if (deg < -90f) deg += 360f
                                val hit = slices.firstOrNull { s ->
                                    deg >= s.startDeg && deg <= s.startDeg + s.sweepDeg
                                }
                                if (hit != null) onSelectIndex(hit.index)
                            }
                        }
                    },
            ) {
                val cx = size.width / 2f
                val cy = size.height * 0.44f
                val rx = min(size.width * 0.42f, size.height * 0.56f).coerceAtLeast(36.dp.toPx())
                val ry = rx * 0.62f
                val innerRx = if (isDonut) rx * 0.54f else 0f
                val innerRy = if (isDonut) ry * 0.54f else 0f
                val depthPx = 20.dp.toPx()

                // Ambient cast shadow beneath 3D pie/donut
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (isDarkCanvas) 0.46f else 0.18f),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy + depthPx + 10.dp.toPx()),
                        radius = rx * 1.12f,
                    ),
                    topLeft = Offset(cx - rx * 1.06f, cy - ry + depthPx + 6.dp.toPx()),
                    size = Size(rx * 2.12f, ry * 2.04f),
                )

                // Step 1 (if donut): draw inner back wall (angles 180..360° are visible inside the hole!)
                if (isDonut) {
                    slices.forEach { s ->
                        val explode = if (s.index == selectedIndex) 7.dp.toPx() else 0f
                        val midRad = Math.toRadians((s.startDeg + s.sweepDeg / 2f).toDouble())
                        val ox = cx + cos(midRad).toFloat() * explode
                        val oy = cy + sin(midRad).toFloat() * explode * 0.62f
                        drawVisibleArcExtrusionWall(
                            cx = ox,
                            cy = oy,
                            rx = innerRx,
                            ry = innerRy,
                            depthPx = depthPx,
                            startDeg = s.startDeg,
                            sweepDeg = s.sweepDeg,
                            visibleMinDeg = 180f,
                            visibleMaxDeg = 360f,
                            wallColor = darkenColor(s.color, 0.36f),
                        )
                    }
                }

                // Step 2: draw outer front extrusion walls (angles 0..180° face the viewer!)
                slices.forEach { s ->
                    val explode = if (s.index == selectedIndex) 7.dp.toPx() else 0f
                    val midRad = Math.toRadians((s.startDeg + s.sweepDeg / 2f).toDouble())
                    val ox = cx + cos(midRad).toFloat() * explode
                    val oy = cy + sin(midRad).toFloat() * explode * 0.62f
                    drawVisibleArcExtrusionWall(
                        cx = ox,
                        cy = oy,
                        rx = rx,
                        ry = ry,
                        depthPx = depthPx,
                        startDeg = s.startDeg,
                        sweepDeg = s.sweepDeg,
                        visibleMinDeg = 0f,
                        visibleMaxDeg = 180f,
                        wallColor = darkenColor(s.color, 0.28f),
                    )
                }

                // Step 3: draw top elliptical faces with luminous sheen
                slices.forEach { s ->
                    val selected = s.index == selectedIndex
                    val explode = if (selected) 7.dp.toPx() else 0f
                    val midRad = Math.toRadians((s.startDeg + s.sweepDeg / 2f).toDouble())
                    val ox = cx + cos(midRad).toFloat() * explode
                    val oy = cy + sin(midRad).toFloat() * explode * 0.62f
                    val facePath = buildEllipticalRingSlicePath(
                        cx = ox,
                        cy = oy,
                        outerRx = rx,
                        outerRy = ry,
                        innerRx = innerRx,
                        innerRy = innerRy,
                        startDeg = s.startDeg,
                        sweepDeg = s.sweepDeg,
                    )
                    val topLight = lightenColor(s.color, if (selected) 0.24f else 0.14f)
                    val topBase = if (selected) lightenColor(s.color, 0.06f) else s.color
                    drawPath(
                        path = facePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(topLight, topBase, darkenColor(s.color, 0.12f)),
                            startY = oy - ry,
                            endY = oy + ry,
                        ),
                    )
                    drawPath(
                        path = facePath,
                        color = Color.White.copy(alpha = if (selected) 0.72f else 0.28f),
                        style = Stroke(width = if (selected) 1.5.dp.toPx() else 0.8.dp.toPx()),
                    )
                }
            }

            if (isDonut && activeSlice != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(bottom = 18.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(glassInnerBg.copy(alpha = if (isDarkCanvas) 0.86f else 0.90f))
                        .border(
                            width = 1.dp,
                            color = activeSlice.color.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = PersianFormatters.toPersianDigits(
                                activeSlice.point.label.ifBlank { centerTitle },
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = activeSlice.point.valueLabel.ifBlank { centerValue },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = activeSlice.color,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "${PersianFormatters.toPersianDigits(activeSlice.sharePercent)}٪ سهم",
                            style = MaterialTheme.typography.labelSmall,
                            color = surfaceOnColor.copy(alpha = 0.82f),
                        )
                    }
                }
            }
        }

        // Interactive Persian Breakdown Legend
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            slices.forEach { s ->
                val selected = s.index == selectedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (selected) s.color.copy(alpha = if (isDarkCanvas) 0.20f else 0.12f)
                            else Color.Transparent,
                        )
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) s.color.copy(alpha = 0.42f) else Color.Transparent,
                            shape = RoundedCornerShape(11.dp),
                        )
                        .clickable { onSelectIndex(s.index) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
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
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(s.color),
                        )
                        Text(
                            text = PersianFormatters.toPersianDigits(s.point.label),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = surfaceOnColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${s.point.valueLabel} (${PersianFormatters.toPersianDigits(s.sharePercent)}٪)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = s.color,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawVisibleArcExtrusionWall(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    depthPx: Float,
    startDeg: Float,
    sweepDeg: Float,
    visibleMinDeg: Float,
    visibleMaxDeg: Float,
    wallColor: Color,
) {
    if (sweepDeg <= 0.5f || rx <= 1f || ry <= 1f) return
    val segments = listOf(0f, 360f, -360f)
    segments.forEach { shift ->
        val a0 = startDeg + shift
        val a1 = a0 + sweepDeg
        val clampedStart = maxOf(a0, visibleMinDeg)
        val clampedEnd = minOf(a1, visibleMaxDeg)
        if (clampedEnd - clampedStart > 0.5f) {
            val steps = ((clampedEnd - clampedStart) / 6f).roundToInt().coerceIn(4, 36)
            val wallPath = Path()
            for (i in 0..steps) {
                val deg = clampedStart + (clampedEnd - clampedStart) * (i / steps.toFloat())
                val rad = Math.toRadians(deg.toDouble())
                val x = cx + cos(rad).toFloat() * rx
                val y = cy + sin(rad).toFloat() * ry
                if (i == 0) wallPath.moveTo(x, y) else wallPath.lineTo(x, y)
            }
            for (i in steps downTo 0) {
                val deg = clampedStart + (clampedEnd - clampedStart) * (i / steps.toFloat())
                val rad = Math.toRadians(deg.toDouble())
                val x = cx + cos(rad).toFloat() * rx
                val y = cy + sin(rad).toFloat() * ry + depthPx
                wallPath.lineTo(x, y)
            }
            wallPath.close()
            drawPath(
                path = wallPath,
                brush = Brush.verticalGradient(
                    colors = listOf(wallColor, darkenColor(wallColor, 0.30f)),
                    startY = cy - ry,
                    endY = cy + ry + depthPx,
                ),
            )
        }
    }
}

private fun buildEllipticalRingSlicePath(
    cx: Float,
    cy: Float,
    outerRx: Float,
    outerRy: Float,
    innerRx: Float,
    innerRy: Float,
    startDeg: Float,
    sweepDeg: Float,
): Path {
    val path = Path()
    val steps = (sweepDeg / 5f).roundToInt().coerceIn(6, 72)
    for (i in 0..steps) {
        val deg = startDeg + sweepDeg * (i / steps.toFloat())
        val rad = Math.toRadians(deg.toDouble())
        val x = cx + cos(rad).toFloat() * outerRx
        val y = cy + sin(rad).toFloat() * outerRy
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    if (innerRx > 1f && innerRy > 1f) {
        for (i in steps downTo 0) {
            val deg = startDeg + sweepDeg * (i / steps.toFloat())
            val rad = Math.toRadians(deg.toDouble())
            val x = cx + cos(rad).toFloat() * innerRx
            val y = cy + sin(rad).toFloat() * innerRy
            path.lineTo(x, y)
        }
    } else {
        path.lineTo(cx, cy)
    }
    path.close()
    return path
}

/**
 * Isometric 3D Surface / Terrain Mesh Chart.
 * Projects real multi-day / multi-period primary & secondary metrics onto a shaded 3D ribbon terrain.
 */
@Composable
internal fun Surface3DChartCanvas(
    points: List<ChartDataPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    showGridLines: Boolean,
    chartHeight: Dp,
    animProgress: Float,
    mutedColor: Color,
    gridColor: Color,
    isDarkCanvas: Boolean,
) {
    val displayPoints = if (points.size >= 2) {
        points
    } else if (points.size == 1) {
        listOf(points[0], points[0])
    } else {
        emptyList()
    }
    val hasSecondary = displayPoints.any { it.secondaryValue > 0f }
    val maxVal = maxOf(
        1f,
        displayPoints.maxOfOrNull { maxOf(it.primaryValue, it.secondaryValue) } ?: 1f,
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight + 36.dp)
                .pointerInput(points) {
                    detectTapGestures { tap ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val pad = 18.dp.toPx()
                            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                            val rel = ((tap.x - pad) / usableW).coerceIn(0f, 1f)
                            val idx = (rel * points.lastIndex).roundToInt().coerceIn(0, points.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                },
        ) {
            if (displayPoints.size < 2) return@Canvas
            val padLeft = 14.dp.toPx()
            val padRight = 32.dp.toPx()
            val topPad = 18.dp.toPx()
            val bottomPad = 16.dp.toPx()
            val depthShiftX = 24.dp.toPx()
            val depthShiftY = 22.dp.toPx()
            val usableW = (size.width - padLeft - padRight).coerceAtLeast(1f)
            val usableH = (size.height - topPad - bottomPad - depthShiftY).coerceAtLeast(1f)
            val frontBaseY = size.height - bottomPad
            val stepX = usableW / (displayPoints.size - 1).coerceAtLeast(1)

            // Isometric 3D base grid floor
            val floorPath = Path().apply {
                moveTo(padLeft, frontBaseY)
                lineTo(padLeft + depthShiftX, frontBaseY - depthShiftY)
                lineTo(padLeft + usableW + depthShiftX, frontBaseY - depthShiftY)
                lineTo(padLeft + usableW, frontBaseY)
                close()
            }
            drawPath(
                path = floorPath,
                color = if (isDarkCanvas) {
                    Color.White.copy(alpha = 0.05f)
                } else {
                    Color(0xFF0F2744).copy(alpha = 0.05f)
                },
            )
            if (showGridLines) {
                for (row in 0..3) {
                    val t = row / 3f
                    val dx = depthShiftX * t
                    val dy = depthShiftY * t
                    drawLine(
                        color = gridColor.copy(alpha = 0.35f),
                        start = Offset(padLeft + dx, frontBaseY - dy),
                        end = Offset(padLeft + usableW + dx, frontBaseY - dy),
                        strokeWidth = 0.9.dp.toPx(),
                    )
                }
            }

            // Build 3 depth rows: Back (secondary or 55% harmonic), Mid (weighted blend), Front (primary)
            val frontRow = displayPoints.mapIndexed { i, pt ->
                val x = padLeft + i * stepX
                val h = (pt.primaryValue / maxVal) * usableH * animProgress
                Offset(x, frontBaseY - h)
            }
            val backRow = displayPoints.mapIndexed { i, pt ->
                val x = padLeft + i * stepX + depthShiftX
                val backVal = if (hasSecondary) pt.secondaryValue else pt.primaryValue * 0.58f
                val h = (backVal / maxVal) * usableH * animProgress
                Offset(x, frontBaseY - depthShiftY - h)
            }
            val midRow = displayPoints.indices.map { i ->
                val x = padLeft + i * stepX + depthShiftX * 0.5f
                val midVal = if (hasSecondary) {
                    (displayPoints[i].primaryValue * 0.62f + displayPoints[i].secondaryValue * 0.38f)
                } else {
                    displayPoints[i].primaryValue * 0.84f
                }
                val h = (midVal / maxVal) * usableH * animProgress
                Offset(x, frontBaseY - depthShiftY * 0.5f - h)
            }

            // Draw shaded 3D mesh quads back-to-front (back→mid, then mid→front)
            for (i in 0 until displayPoints.lastIndex) {
                val avgBackIntensity = (
                    (displayPoints[i].primaryValue + displayPoints[i + 1].primaryValue) / (2f * maxVal)
                    ).coerceIn(0f, 1f)
                val backQuad = Path().apply {
                    moveTo(backRow[i].x, backRow[i].y)
                    lineTo(backRow[i + 1].x, backRow[i + 1].y)
                    lineTo(midRow[i + 1].x, midRow[i + 1].y)
                    lineTo(midRow[i].x, midRow[i].y)
                    close()
                }
                val backFacetColor = lerp(
                    darkenColor(secondaryColor, 0.16f),
                    lightenColor(secondaryColor, 0.20f),
                    avgBackIntensity,
                )
                drawPath(path = backQuad, color = backFacetColor.copy(alpha = 0.72f))
                drawPath(
                    path = backQuad,
                    color = Color.White.copy(alpha = 0.22f),
                    style = Stroke(width = 0.8.dp.toPx()),
                )

                val frontQuad = Path().apply {
                    moveTo(midRow[i].x, midRow[i].y)
                    lineTo(midRow[i + 1].x, midRow[i + 1].y)
                    lineTo(frontRow[i + 1].x, frontRow[i + 1].y)
                    lineTo(frontRow[i].x, frontRow[i].y)
                    close()
                }
                val frontFacetColor = lerp(
                    primaryColor,
                    lightenColor(primaryColor, 0.26f),
                    avgBackIntensity,
                )
                drawPath(path = frontQuad, color = frontFacetColor.copy(alpha = 0.84f))
                drawPath(
                    path = frontQuad,
                    color = Color.White.copy(alpha = 0.30f),
                    style = Stroke(width = 0.9.dp.toPx()),
                )
            }

            // Front translucent drop skirt under the primary surface ridge
            val frontSkirt = Path().apply {
                moveTo(frontRow.first().x, frontBaseY)
                frontRow.forEach { lineTo(it.x, it.y) }
                lineTo(frontRow.last().x, frontBaseY)
                close()
            }
            drawPath(
                path = frontSkirt,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.34f),
                        primaryColor.copy(alpha = 0.05f),
                    ),
                    startY = topPad,
                    endY = frontBaseY,
                ),
            )

            // Glowing ridge contour lines
            val frontRidge = Path().apply {
                frontRow.forEachIndexed { idx, p ->
                    if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
            }
            drawPath(
                path = frontRidge,
                color = lightenColor(primaryColor, 0.30f),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Selected slice highlight beacon
            val safeIdx = selectedIndex.coerceIn(0, frontRow.lastIndex)
            val selFront = frontRow[safeIdx]
            val selBack = backRow[safeIdx]
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = selBack,
                end = selFront,
                strokeWidth = 2.dp.toPx(),
            )
            drawLine(
                color = primaryColor.copy(alpha = 0.55f),
                start = Offset(selFront.x, frontBaseY),
                end = selFront,
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f),
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.28f),
                radius = 9.dp.toPx(),
                center = selFront,
            )
            drawCircle(
                color = Color.White,
                radius = 4.5.dp.toPx(),
                center = selFront,
            )
            drawCircle(
                color = primaryColor,
                radius = 3.dp.toPx(),
                center = selFront,
            )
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
internal fun ChartAxisLabelsCompactRow(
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
