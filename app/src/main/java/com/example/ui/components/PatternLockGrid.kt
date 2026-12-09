package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalKarbanColors
import kotlin.math.hypot

@Composable
fun PatternLockGrid(
    onPatternComplete: (List<Int>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    testTagPrefix: String = "pattern_lock_grid",
    onPatternProgress: (List<Int>) -> Unit = {},
) {
    val colors = LocalKarbanColors.current
    val currentOnProgress by rememberUpdatedState(onPatternProgress)
    val currentOnComplete by rememberUpdatedState(onPatternComplete)

    var selectedNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var activePointer by remember { mutableStateOf<Offset?>(null) }
    var gridSize by remember { mutableStateOf(IntSize.Zero) }

    val lineColor = if (isError) colors.error else colors.primary
    val activeNodeColor = if (isError) colors.error else colors.primary
    val idleNodeColor = colors.outlineVariant
    val nodeBorderColor = colors.outline
    val surfaceBgColor = colors.surfaceVariant

    fun nodeCenter(index: Int, width: Float, height: Float): Offset {
        val row = index / 3
        val col = index % 3
        val padX = width * 0.16f
        val padY = height * 0.16f
        val stepX = (width - padX * 2f) / 2f
        val stepY = (height - padY * 2f) / 2f
        return Offset(padX + col * stepX, padY + row * stepY)
    }

    fun intermediateNodeBetween(a: Int, b: Int): Int? {
        val ra = a / 3
        val ca = a % 3
        val rb = b / 3
        val cb = b % 3
        if ((ra + rb) % 2 == 0 && (ca + cb) % 2 == 0) {
            val rm = (ra + rb) / 2
            val cm = (ca + cb) / 2
            val mid = rm * 3 + cm
            if (mid != a && mid != b) return mid
        }
        return null
    }

    fun hitTestNode(pos: Offset): Int? {
        val w = gridSize.width.toFloat()
        val h = gridSize.height.toFloat()
        if (w <= 0f || h <= 0f) return null
        val hitRadius = minOf(w, h) * 0.135f
        for (i in 0 until 9) {
            val c = nodeCenter(i, w, h)
            if (hypot(pos.x - c.x, pos.y - c.y) <= hitRadius) {
                return i
            }
        }
        return null
    }

    fun appendNode(current: List<Int>, nextNode: Int): List<Int> {
        if (nextNode in current) return current
        val result = current.toMutableList()
        val last = result.lastOrNull()
        if (last != null) {
            val mid = intermediateNodeBetween(last, nextNode)
            if (mid != null && mid !in result) {
                result.add(mid)
            }
        }
        result.add(nextNode)
        return result
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .widthIn(max = 264.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .onSizeChanged { gridSize = it }
                    .semantics {
                        contentDescription = "شبکه الگوی ۳ در ۳ قفل برنامه"
                    }
                    .testTag(testTagPrefix)
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                val hit = hitTestNode(startOffset)
                                val initial = if (hit != null) listOf(hit) else emptyList()
                                selectedNodes = initial
                                activePointer = startOffset
                                currentOnProgress(initial)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val pos = change.position
                                activePointer = pos
                                val hit = hitTestNode(pos)
                                if (hit != null && hit !in selectedNodes) {
                                    val updated = appendNode(selectedNodes, hit)
                                    selectedNodes = updated
                                    currentOnProgress(updated)
                                }
                            },
                            onDragEnd = {
                                val completed = selectedNodes
                                activePointer = null
                                selectedNodes = emptyList()
                                if (completed.isNotEmpty()) {
                                    currentOnComplete(completed)
                                }
                            },
                            onDragCancel = {
                                activePointer = null
                                selectedNodes = emptyList()
                            },
                        )
                    },
            ) {
                val w = size.width
                val h = size.height
                val minDim = minOf(w, h)
                val outerRadius = minDim * 0.085f
                val innerRadius = minDim * 0.032f
                val strokeWidth = minDim * 0.022f

                if (selectedNodes.isNotEmpty()) {
                    val path = Path()
                    val firstCenter = nodeCenter(selectedNodes.first(), w, h)
                    path.moveTo(firstCenter.x, firstCenter.y)
                    for (i in 1 until selectedNodes.size) {
                        val nextCenter = nodeCenter(selectedNodes[i], w, h)
                        path.lineTo(nextCenter.x, nextCenter.y)
                    }
                    activePointer?.let { ptr ->
                        path.lineTo(ptr.x, ptr.y)
                    }
                    drawPath(
                        path = path,
                        color = lineColor.copy(alpha = 0.78f),
                        style = Stroke(
                            width = strokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }

                for (i in 0 until 9) {
                    val center = nodeCenter(i, w, h)
                    val isSelected = i in selectedNodes

                    drawCircle(
                        color = if (isSelected) activeNodeColor.copy(alpha = 0.18f) else surfaceBgColor,
                        radius = outerRadius,
                        center = center,
                    )
                    drawCircle(
                        color = if (isSelected) activeNodeColor else nodeBorderColor.copy(alpha = if (enabled) 0.7f else 0.35f),
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = if (isSelected) 3.dp.toPx() else 1.5.dp.toPx()),
                    )
                    drawCircle(
                        color = if (isSelected) activeNodeColor else idleNodeColor,
                        radius = if (isSelected) innerRadius * 1.35f else innerRadius,
                        center = center,
                    )
                }
            }
        }
    }
}
