package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.ChartColorPalette
import com.example.domain.model.ChartStyleSettings
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors

@Composable
fun ProBadgeChip(label: String = "نسخه حرفه‌ای") {
    val colors = LocalKarbanColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.proGoldContainer)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.WorkspacePremium,
            contentDescription = null,
            tint = colors.proGold,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            color = colors.proGold,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun OneTimeProPreviewBanner(
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    Surface(
        color = colors.proGoldContainer,
        shape = RoundedCornerShape(appearance.cardCorner),
        border = BorderStroke(1.dp, colors.proGold.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("one_time_pro_preview_banner"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.proGold.copy(alpha = 0.16f)),
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = colors.proGold,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "پیش‌نمایش یک‌بارمصرف نسخه حرفه‌ای فعال است",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Text(
                    text = "این دسترسی موقت و صرفاً برای آزمایش امکانات در اولین اجرا است (خرید دائمی محسوب نمی‌شود) و پس از بستن برنامه قفل می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = onUpgradeClick,
                modifier = Modifier.testTag("preview_banner_upgrade_button"),
            ) {
                Text(
                    text = "خرید دائمی",
                    color = colors.proGold,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun ProCategoryLockScreenCard(
    title: String,
    description: String,
    highlights: List<String>,
    onUpgradeClick: () -> Unit,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(appearance.cardCorner),
        border = BorderStroke(1.dp, colors.proGold.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("pro_category_lock_card"),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.proGoldContainer),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "نیازمند نسخه حرفه‌ای",
                    tint = colors.proGold,
                    modifier = Modifier.size(28.dp),
                )
            }
            ProBadgeChip(label = "قابلیت اختصاصی نسخه حرفه‌ای")
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (highlights.isNotEmpty()) {
                Surface(
                    color = colors.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        highlights.forEach { item ->
                            Text(
                                text = "• $item",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }
            Button(
                onClick = onUpgradeClick,
                shape = RoundedCornerShape(appearance.buttonCorner),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.proGold,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pro_category_unlock_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("ارتقا و فعال‌سازی نسخه حرفه‌ای", fontWeight = FontWeight.Bold)
            }
            if (onBackClick != null) {
                OutlinedButton(
                    onClick = onBackClick,
                    shape = RoundedCornerShape(appearance.buttonCorner),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp),
                ) {
                    Text("بازگشت به دسته‌بندی تنظیمات", color = colors.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ProFeatureLockedCard(
    title: String,
    description: String,
    onUpgradeClick: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(appearance.cardCorner),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onUpgradeClick)
            .testTag("pro_locked_card"),
    ) {
        Row(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.proGoldContainer),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = colors.proGold,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    ProBadgeChip("Pro")
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }

            Button(
                onClick = onUpgradeClick,
                shape = RoundedCornerShape(appearance.buttonCorner),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.proGold,
                    contentColor = Color.White,
                ),
                modifier = Modifier.testTag("pro_locked_upgrade_button"),
            ) {
                Text("ارتقا", fontWeight = FontWeight.Bold)
            }
        }
    }
}

data class ChartBarEntry(
    val label: String,
    val primaryMinutes: Int,
    val secondaryMinutes: Int = 0,
)

@Composable
fun WorkTrendBarChart(
    entries: List<ChartBarEntry>,
    primaryColor: Color,
    secondaryColor: Color,
    primaryLegend: String,
    secondaryLegend: String,
    chartStyle: ChartStyleSettings = ChartStyleSettings(),
    isProUnlocked: Boolean = false,
) {
    val colors = LocalKarbanColors.current
    val effectiveStyle = if (isProUnlocked) chartStyle else ChartStyleSettings()

    val (resolvedPrimary, resolvedSecondary) = when (effectiveStyle.colorPalette) {
        ChartColorPalette.THEME_DEFAULT -> primaryColor to secondaryColor
        ChartColorPalette.OCEAN_TEAL -> Color(0xFF0D9488) to Color(0xFF0284C7)
        ChartColorPalette.EMERALD_AMBER -> Color(0xFF059669) to Color(0xFFD97706)
        ChartColorPalette.VIOLET_ROSE -> Color(0xFF7C3AED) to Color(0xFFE11D48)
    }

    val chartHeightDp = effectiveStyle.heightMode.heightDp
    val barCorner = effectiveStyle.barStyle.cornerDp.dp

    val maxVal = maxOf(
        60,
        entries.maxOfOrNull {
            it.primaryMinutes + if (effectiveStyle.showOvertimeOverlay) it.secondaryMinutes else 0
        } ?: 60,
    ).toFloat()

    val showEvery = when {
        entries.size > 20 -> 5
        entries.size > 10 -> 2
        else -> 1
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (effectiveStyle.showLegend) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendItem(color = resolvedPrimary, label = primaryLegend)
                if (effectiveStyle.showOvertimeOverlay) {
                    LegendItem(color = resolvedSecondary, label = secondaryLegend)
                }
            }
        }

        if (entries.isEmpty()) {
            Text(
                text = "داده‌ای برای رسم نمودار در این بازه وجود ندارد.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeightDp.dp),
            ) {
                if (effectiveStyle.showGridLines) {
                    Column(
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        repeat(3) {
                            HorizontalDivider(
                                color = colors.outlineVariant.copy(alpha = 0.65f),
                                thickness = 1.dp,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    entries.forEach { entry ->
                        val pFrac = (entry.primaryMinutes / maxVal).coerceIn(0f, 1f)
                        val sFrac = if (effectiveStyle.showOvertimeOverlay) {
                            (entry.secondaryMinutes / maxVal).coerceIn(0f, 1f - pFrac)
                        } else {
                            0f
                        }
                        Box(
                            contentAlignment = Alignment.BottomCenter,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(barCorner))
                                .background(colors.surfaceVariant.copy(alpha = 0.68f)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                if (sFrac > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((chartHeightDp * sFrac).dp)
                                            .background(resolvedSecondary),
                                    )
                                }
                                if (pFrac > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((chartHeightDp * pFrac).dp)
                                            .background(resolvedPrimary),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                entries.forEachIndexed { idx, entry ->
                    if (idx % showEvery == 0 || idx == entries.lastIndex) {
                        Text(
                            text = PersianFormatters.toPersianDigits(entry.label),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    val colors = LocalKarbanColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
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
