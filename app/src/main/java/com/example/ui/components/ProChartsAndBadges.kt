package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.update.RemoteUpdateInfo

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
        color = karbanCardColor(colors.proGoldContainer),
        shape = RoundedCornerShape(appearance.cardCorner),
        border = karbanThemedBorder(colors.proGold.copy(alpha = 0.45f)),
        shadowElevation = appearance.cardShadowElevation,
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
                    text = "پیش‌نمایش یک‌بارمصرف نسخه پرو فعال است",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Text(
                    text = "تمام امکانات پرو در اولین ورود موقتاً باز هستند. پس از بستن برنامه، نسخه رایگان با امکانات کامل روزمره فعال می‌شود.",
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
fun InAppUpdateBanner(
    updateInfo: RemoteUpdateInfo,
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val versionFa = PersianFormatters.toPersianDigits(updateInfo.latestVersionName)

    Surface(
        color = karbanCardColor(colors.secondaryContainer),
        shape = RoundedCornerShape(appearance.cardCorner),
        border = karbanThemedBorder(colors.secondary.copy(alpha = 0.45f)),
        shadowElevation = appearance.cardShadowElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("in_app_update_banner"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.secondary.copy(alpha = 0.16f)),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "به‌روزرسانی جدید کاربان رسید (نسخه $versionFa)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSecondaryContainer,
                    )
                    if (updateInfo.changelogFa.isNotBlank()) {
                        Text(
                            text = updateInfo.changelogFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSecondaryContainer.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!updateInfo.forceUpdate) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("update_banner_dismiss_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن اعلان به‌روزرسانی",
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = onUpdateClick,
                    shape = RoundedCornerShape(appearance.buttonCorner),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.secondary,
                        contentColor = colors.onSecondary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("update_banner_action_button"),
                ) {
                    Text(
                        text = "به‌روزرسانی در بازار",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun BazaarRatingDialog(
    onSubmitInBazaar: (selectedStars: Int, suppressForever: Boolean) -> Unit,
    onDismissLater: (suppressForever: Boolean) -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    var selectedStars by remember { mutableIntStateOf(5) }
    var suppressForever by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { onDismissLater(suppressForever) },
        containerColor = colors.surface,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurfaceVariant,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("bazaar_rating_dialog"),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.proGoldContainer),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = colors.proGold,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Text(
                    text = "از کاربان راضی هستید؟",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "اگر کاربان در ثبت و پیگیری ساعات کاری برایتان مفید بوده است، با ثبت امتیاز در کافه‌بازار به رشد و بهبود آن کمک کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    (1..5).forEach { star ->
                        val active = star <= selectedStars
                        val scale by animateFloatAsState(
                            targetValue = if (active) 1.12f else 0.94f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "rating_star_$star",
                        )
                        IconButton(
                            onClick = { selectedStars = star },
                            modifier = Modifier
                                .size(46.dp)
                                .scale(scale)
                                .testTag("rating_star_$star"),
                        ) {
                            Icon(
                                imageVector = if (active) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "${PersianFormatters.toPersianDigits(star)} ستاره",
                                tint = if (active) colors.proGold else colors.outline,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { suppressForever = !suppressForever }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("rating_never_show_row"),
                ) {
                    Checkbox(
                        checked = suppressForever,
                        onCheckedChange = { suppressForever = it },
                        modifier = Modifier.testTag("rating_never_show_checkbox"),
                    )
                    Text(
                        text = "دیگر این درخواست نمایش داده نشود",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitInBazaar(selectedStars, suppressForever) },
                shape = RoundedCornerShape(appearance.buttonCorner),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                ),
                modifier = Modifier
                    .heightIn(min = 46.dp)
                    .testTag("rating_submit_bazaar_button"),
            ) {
                Text("ثبت امتیاز در بازار", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onDismissLater(suppressForever) },
                modifier = Modifier
                    .heightIn(min = 46.dp)
                    .testTag("rating_later_button"),
            ) {
                Text("بعداً", color = colors.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
            }
        },
    )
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
        color = karbanCardColor(colors.surface),
        shape = RoundedCornerShape(appearance.cardCorner),
        border = karbanThemedBorder(colors.proGold.copy(alpha = 0.45f)),
        shadowElevation = appearance.cardShadowElevation,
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
        color = karbanCardColor(colors.surface),
        shape = RoundedCornerShape(appearance.cardCorner),
        border = karbanThemedBorder(colors.outlineVariant),
        shadowElevation = appearance.cardShadowElevation,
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
    testTagPrefix: String = "chart",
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

    val hasAnyData = entries.any { it.primaryMinutes > 0 || it.secondaryMinutes > 0 }
    val totalPrimary = entries.sumOf { it.primaryMinutes }
    val totalSecondary = entries.sumOf { it.secondaryMinutes }
    val nonZeroEntries = entries.count { it.primaryMinutes > 0 || it.secondaryMinutes > 0 }
    val avgPrimary = if (nonZeroEntries > 0) totalPrimary / nonZeroEntries else 0

    var selectedIndex by remember(entries) {
        mutableIntStateOf(
            entries.indexOfLast { it.primaryMinutes > 0 || it.secondaryMinutes > 0 }
                .takeIf { it >= 0 } ?: 0
        )
    }

    var chartRevealed by remember { mutableStateOf(false) }
    LaunchedEffect(entries) {
        chartRevealed = true
    }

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
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_container"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (effectiveStyle.showLegend) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendItem(color = resolvedPrimary, label = primaryLegend)
                    if (effectiveStyle.showOvertimeOverlay && (totalSecondary > 0 || isProUnlocked)) {
                        LegendItem(color = resolvedSecondary, label = secondaryLegend)
                    }
                }
                if (hasAnyData) {
                    Text(
                        text = "جمع: ${PersianFormatters.formatDurationCompact(totalPrimary)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = resolvedPrimary,
                    )
                }
            }
        }

        if (entries.isEmpty() || !hasAnyData) {
            Surface(
                color = colors.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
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
                        text = "هنوز داده‌ای در این بازه ثبت نشده است؛ با ثبت ترددها، نمودار تعاملی این بخش نمایش داده می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        } else {
            val selectedEntry = entries.getOrNull(selectedIndex)
            AnimatedVisibility(
                visible = selectedEntry != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                selectedEntry?.let { sel ->
                    Surface(
                        color = colors.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, resolvedPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = PersianFormatters.toPersianDigits(sel.label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                            Text(
                                text = buildString {
                                    append(PersianFormatters.formatDurationWords(sel.primaryMinutes))
                                    if (effectiveStyle.showOvertimeOverlay && sel.secondaryMinutes > 0) {
                                        append(" • +")
                                        append(PersianFormatters.formatDurationCompact(sel.secondaryMinutes))
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = resolvedPrimary,
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeightDp.dp),
            ) {
                if (effectiveStyle.showGridLines) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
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
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    entries.forEachIndexed { idx, entry ->
                        val pFracTarget = if (chartRevealed) {
                            (entry.primaryMinutes / maxVal).coerceIn(0f, 1f)
                        } else 0f
                        val sFracTarget = if (chartRevealed && effectiveStyle.showOvertimeOverlay) {
                            (entry.secondaryMinutes / maxVal).coerceIn(0f, 1f - pFracTarget)
                        } else 0f

                        val pFrac by animateFloatAsState(
                            targetValue = pFracTarget,
                            animationSpec = tween(durationMillis = 480),
                            label = "bar_p_$idx",
                        )
                        val sFrac by animateFloatAsState(
                            targetValue = sFracTarget,
                            animationSpec = tween(durationMillis = 520),
                            label = "bar_s_$idx",
                        )

                        val isSelected = idx == selectedIndex

                        Box(
                            contentAlignment = Alignment.BottomCenter,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(barCorner))
                                .background(
                                    if (isSelected) {
                                        resolvedPrimary.copy(alpha = 0.14f)
                                    } else {
                                        colors.surfaceVariant.copy(alpha = 0.55f)
                                    }
                                )
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            1.dp,
                                            resolvedPrimary.copy(alpha = 0.65f),
                                            RoundedCornerShape(barCorner),
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedIndex = idx }
                                .testTag("${testTagPrefix}_bar_$idx"),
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
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        resolvedSecondary,
                                                        resolvedSecondary.copy(alpha = 0.78f),
                                                    )
                                                )
                                            ),
                                    )
                                }
                                if (pFrac > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((chartHeightDp * pFrac).dp)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        resolvedPrimary,
                                                        resolvedPrimary.copy(alpha = 0.76f),
                                                    )
                                                )
                                            ),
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
                            fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (idx == selectedIndex) resolvedPrimary else colors.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "میانگین فعال: ${PersianFormatters.formatDurationCompact(avgPrimary)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
                if (effectiveStyle.showOvertimeOverlay && totalSecondary > 0) {
                    Text(
                        text = "$secondaryLegend: ${PersianFormatters.formatDurationCompact(totalSecondary)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = resolvedSecondary,
                        fontWeight = FontWeight.SemiBold,
                    )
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
