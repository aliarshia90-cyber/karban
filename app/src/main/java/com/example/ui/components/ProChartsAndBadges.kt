package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.PersianFormatters
import com.example.ui.theme.karbanAppearance
import com.example.ui.theme.karbanColors

@Composable
fun ProBadgeChip(
    label: String = "نسخه حرفه‌ای",
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.karbanColors
    Surface(
        color = colors.proGoldContainer,
        contentColor = colors.proGold,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WorkspacePremium,
                contentDescription = null,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ProFeatureLockedCard(
    title: String,
    description: String,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.karbanColors
    val appearance = MaterialTheme.karbanAppearance
    Card(
        shape = RoundedCornerShape(appearance.cardCornerDp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(appearance.cardCornerDp))
            .clickable(onClick = onUpgradeClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPaddingDp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colors.proGoldContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "امکان نسخه حرفه‌ای",
                    tint = colors.proGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    ProBadgeChip(label = "Pro")
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onUpgradeClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.proGold,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(appearance.buttonCornerDp)
            ) {
                Text("ارتقا", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

data class ChartBarEntry(
    val label: String,
    val primaryMinutes: Int,
    val secondaryMinutes: Int = 0
)

@Composable
fun WorkTrendBarChart(
    entries: List<ChartBarEntry>,
    primaryColor: Color,
    secondaryColor: Color,
    primaryLegend: String,
    secondaryLegend: String,
    modifier: Modifier = Modifier
) {
    val maxVal = entries.maxOfOrNull { it.primaryMinutes + it.secondaryMinutes }?.coerceAtLeast(60) ?: 60
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = primaryColor, text = primaryLegend)
            LegendDot(color = secondaryColor, text = secondaryLegend)
        }

        if (entries.isEmpty()) {
            Text(
                text = "داده‌ای برای رسم نمودار در این بازه وجود ندارد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
        ) {
            val count = entries.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.56f).coerceIn(4f, 28f)
            val maxBarH = size.height - 6f

            entries.forEachIndexed { idx, entry ->
                val x = (idx * slotW) + (slotW - barW) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barW, maxBarH),
                    cornerRadius = CornerRadius(6f, 6f)
                )

                val pRatio = (entry.primaryMinutes.toFloat() / maxVal).coerceIn(0f, 1f)
                val sRatio = (entry.secondaryMinutes.toFloat() / maxVal).coerceIn(0f, 1f)
                val pH = pRatio * maxBarH
                val sH = (sRatio * maxBarH).coerceAtMost(maxBarH - pH)

                if (pH > 0f) {
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(x, maxBarH - pH),
                        size = Size(barW, pH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
                if (sH > 0f) {
                    drawRoundRect(
                        color = secondaryColor,
                        topLeft = Offset(x, maxBarH - pH - sH),
                        size = Size(barW, sH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }

        val showEvery = when {
            entries.size > 20 -> 5
            entries.size > 10 -> 2
            else -> 1
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            entries.forEachIndexed { idx, entry ->
                if (idx % showEvery == 0 || idx == entries.lastIndex) {
                    Text(
                        text = PersianFormatters.toPersianDigits(entry.label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
