package com.example.ui.components.charts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.ChartHeightMode
import com.example.domain.model.ChartStyleSettings
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.KarbanChartType
import com.example.ui.components.KarbanThemedCardSurface
import com.example.ui.components.KarbanUnifiedChart
import com.example.ui.theme.LocalKarbanColors

@Composable
internal fun ChartZoomDialog(
    chartTitle: String,
    periodLabel: String,
    unitLabel: String,
    chartType: KarbanChartType,
    points: List<ChartDataPoint>,
    primaryLegend: String,
    secondaryLegend: String,
    primaryColor: Color,
    secondaryColor: Color,
    chartStyle: ChartStyleSettings,
    isProUnlocked: Boolean,
    progressTargetValue: Float?,
    centerSummaryTitle: String,
    centerSummaryValue: String,
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val expandedStyle = chartStyle.copy(heightMode = ChartHeightMode.TALL)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
        ) {
            KarbanThemedCardSurface(
                shapeCorner = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .testTag("chart_zoom_dialog"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = chartTitle.ifBlank { "نمای بزرگ‌نمایی نمودار" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (chartType.is3D) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colors.secondary.copy(alpha = 0.16f))
                                            .border(0.75.dp, colors.secondary.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "۳بعدی",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.secondary,
                                        )
                                    }
                                }
                            }
                            val meta = listOf(chartType.titleFa, periodLabel, unitLabel)
                                .filter { it.isNotBlank() }
                                .joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("chart_zoom_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "بستن بزرگ‌نمایی نمودار",
                                tint = colors.onSurface,
                            )
                        }
                    }

                    HorizontalDivider(color = colors.outlineVariant)

                    KarbanUnifiedChart(
                        chartType = chartType,
                        points = points,
                        primaryLegend = primaryLegend,
                        secondaryLegend = secondaryLegend,
                        primaryColor = primaryColor,
                        secondaryColor = secondaryColor,
                        chartStyle = expandedStyle,
                        isProUnlocked = isProUnlocked,
                        progressTargetValue = progressTargetValue,
                        centerSummaryTitle = centerSummaryTitle,
                        centerSummaryValue = centerSummaryValue,
                        chartTitle = "",
                        periodLabel = periodLabel,
                        unitLabel = unitLabel,
                        allowZoom = false,
                        testTagPrefix = "zoomed_chart",
                    )
                }
            }
        }
    }
}
