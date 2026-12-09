package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.billing.BillingStore
import com.example.domain.model.ChartBarStyle
import com.example.domain.model.ChartColorPalette
import com.example.domain.model.ChartHeightMode
import com.example.domain.model.ChartStyleSettings
import com.example.domain.model.ProAccessStatus
import com.example.ui.components.ChartBarEntry
import com.example.ui.components.KarbanThemedCardSurface
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProCategoryLockScreenCard
import com.example.ui.components.WorkTrendBarChart
import com.example.ui.components.karbanCardColor
import com.example.ui.components.karbanThemedBorder
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors

enum class SettingsCategory(
    val titleFa: String,
    val subtitleFa: String,
    val icon: ImageVector,
    val requiresPro: Boolean = false,
) {
    ACCOUNT_PRO(
        titleFa = "حساب کاربری و نسخه حرفه‌ای",
        subtitleFa = "وضعیت خرید نسخه حرفه‌ای، پیش‌نمایش و معرفی برنامه",
        icon = Icons.Filled.WorkspacePremium,
    ),
    APPEARANCE_THEMES(
        titleFa = "ظاهر، پوسته‌ها و فونت",
        subtitleFa = "۳ تم اختصاصی، فونت فارسی، اندازه متن، انحنا و فشردگی",
        icon = Icons.Filled.Palette,
    ),
    CHART_CUSTOMIZATION(
        titleFa = "ظاهر و شخصی‌سازی نمودارها",
        subtitleFa = "سبک ستون‌ها، پالت نمودار، خطوط راهنما و ارتفاع",
        icon = Icons.Filled.BarChart,
        requiresPro = true,
    ),
    WORK_SCHEDULE(
        titleFa = "ساعات کاری، اضافه‌کاری و حقوق",
        subtitleFa = "ساعت موظف، شیفت، مرخصی، تقویم و حقوق ماهانه",
        icon = Icons.Filled.Schedule,
    ),
    SECURITY_LOCK(
        titleFa = "امنیت و قفل برنامه",
        subtitleFa = "پین امن، الگوی لمسی ۳×۳، کد بازیابی و اثر انگشت",
        icon = Icons.Filled.Lock,
        requiresPro = true,
    ),
    NOTIFICATIONS_AUDIO(
        titleFa = "اعلان‌ها، زنگ‌ها و صدا",
        subtitleFa = "یادآور ورود و خروج، زنگ‌های متعدد، اوقات شرعی و موسیقی",
        icon = Icons.Filled.NotificationsActive,
    ),
    DATA_REPORTS_IO(
        titleFa = "داده‌ها، پشتیبان‌گیری و ورود فایل",
        subtitleFa = "خروجی و بازیابی JSON، ورود گزارش اکسل/CSV و حالت آزمایشی",
        icon = Icons.Filled.ImportExport,
    ),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChartCustomizationCategoryContent(
    chartStyle: ChartStyleSettings,
    isProUnlocked: Boolean,
    onUpdateChartStyle: ((ChartStyleSettings) -> ChartStyleSettings) -> Unit,
    onResetChartStyle: () -> Unit,
    onOpenProUpgrade: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current

    if (!isProUnlocked) {
        ProCategoryLockScreenCard(
            title = "شخصی‌سازی ظاهر نمودارها قفل است",
            description = "با فعال‌سازی نسخه حرفه‌ای می‌توانید سبک ستون‌ها، پالت رنگی اختصاصی نمودارها، خطوط راهنما، راهنمای رنگ و ارتفاع نمودارها را مطابق سلیقه خود تنظیم کنید.",
            highlights = listOf(
                "۳ سبک ستون: گرد استاندارد، کپسولی نرم و تیز اداری",
                "۴ پالت رنگ اختصاصی برای خوانایی بهتر گزارش‌ها",
                "کنترل نمایش خطوط راهنما، برچسب راهنما و لایه اضافه‌کاری",
                "تنظیم ارتفاع نمودار برای مشاهده تحلیلی دقیق‌تر",
            ),
            onUpgradeClick = onOpenProUpgrade,
            onBackClick = onBack,
        )
        return
    }

    val sampleEntries = listOf(
        ChartBarEntry("هفته ۱", 2150, 140),
        ChartBarEntry("هفته ۲", 2320, 260),
        ChartBarEntry("هفته ۳", 1980, 90),
        ChartBarEntry("هفته ۴", 2400, 310),
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsBasicCard(title = "پیش‌نمایش زنده نمودار") {
            WorkTrendBarChart(
                entries = sampleEntries,
                primaryColor = colors.chartWork,
                secondaryColor = colors.chartOvertime,
                primaryLegend = "کارکرد نمونه",
                secondaryLegend = "اضافه‌کاری نمونه",
                chartStyle = chartStyle,
                isProUnlocked = true,
            )
        }

        SettingsBasicCard(title = "شکل ستون‌ها و ارتفاع") {
            Text(
                text = "سبک لبه ستون‌های نمودار",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChartBarStyle.entries.forEach { style ->
                    val selected = chartStyle.barStyle == style
                    Surface(
                        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateChartStyle { it.copy(barStyle = style) } }
                            .testTag("chart_bar_style_${style.name.lowercase()}"),
                    ) {
                        Text(
                            text = style.titleFa,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            Text(
                text = "ارتفاع نمایش نمودار",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChartHeightMode.entries.forEach { mode ->
                    val selected = chartStyle.heightMode == mode
                    Surface(
                        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateChartStyle { it.copy(heightMode = mode) } }
                            .testTag("chart_height_mode_${mode.name.lowercase()}"),
                    ) {
                        Text(
                            text = mode.titleFa,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }

        SettingsBasicCard(title = "پالت رنگ و جزئیات نمایش") {
            Text(
                text = "پالت رنگی نمودارها",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChartColorPalette.entries.forEach { palette ->
                    val selected = chartStyle.colorPalette == palette
                    Surface(
                        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateChartStyle { it.copy(colorPalette = palette) } }
                            .testTag("chart_palette_${palette.name.lowercase()}"),
                    ) {
                        Text(
                            text = palette.titleFa,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            SettingsSwitchRow(
                title = "نمایش خطوط افقی راهنما",
                subtitle = "افزودن خطوط راهنما پشت ستون‌های نمودار برای مقایسه دقیق‌تر",
                checked = chartStyle.showGridLines,
                testTag = "switch_chart_grid_lines",
                onCheckedChange = { checked ->
                    onUpdateChartStyle { it.copy(showGridLines = checked) }
                },
            )

            SettingsSwitchRow(
                title = "نمایش راهنمای رنگ نمودار (Legend)",
                subtitle = "نمایش عنوان رنگ کارکرد و اضافه‌کاری بالای نمودار",
                checked = chartStyle.showLegend,
                testTag = "switch_chart_legend",
                onCheckedChange = { checked ->
                    onUpdateChartStyle { it.copy(showLegend = checked) }
                },
            )

            SettingsSwitchRow(
                title = "نمایش لایه اضافه‌کاری روی ستون‌ها",
                subtitle = "نمایش بخش متمایز اضافه‌کاری روی مجموع کارکرد هر بازه",
                checked = chartStyle.showOvertimeOverlay,
                testTag = "switch_chart_overtime_overlay",
                onCheckedChange = { checked ->
                    onUpdateChartStyle { it.copy(showOvertimeOverlay = checked) }
                },
            )

            HorizontalDivider(color = colors.outlineVariant)

            OutlinedButton(
                onClick = onResetChartStyle,
                shape = RoundedCornerShape(appearance.buttonCorner),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
                    .testTag("reset_chart_style_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "بازگشت ظاهر نمودار به حالت پیش‌فرض",
                    color = colors.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun DebugDeveloperProSection(
    proStatus: ProAccessStatus,
    onSetDebugProOverride: (Boolean) -> Unit,
) {
    if (!BuildConfig.DEBUG) return

    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current

    Surface(
        color = karbanCardColor(colors.surfaceVariant),
        shape = RoundedCornerShape(appearance.cardCorner),
        border = karbanThemedBorder(colors.outline),
        shadowElevation = appearance.cardShadowElevation,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("debug_developer_pro_card"),
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.BugReport,
                    contentDescription = null,
                    tint = colors.secondary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "ابزار تست توسعه‌دهنده (فقط بیلد Debug)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                ProBadgeChip("DEBUG")
            }

            Text(
                text = "این بخش فقط در نسخه Debug وجود دارد و در بیلد انتشار (Release) به‌طور کامل حذف می‌شود. برای تست وضعیت قفل یا باز بودن امکانات Pro استفاده کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )

            SettingsSwitchRow(
                title = "باز کردن موقت امکانات Pro (Debug Override)",
                subtitle = "مستقل از خرید فروشگاه و پیش‌نمایش یک‌بارمصرف",
                checked = proStatus.isDebugOverrideActive,
                testTag = "switch_debug_pro_override",
                onCheckedChange = onSetDebugProOverride,
            )

            HorizontalDivider(color = colors.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val storeLabel = if (BillingStore.fromConfig() == BillingStore.CAFE_BAZAAR) "کافه‌بازار" else "Google Play"
                Text(
                    text = "وضعیت فنی دسترسی Pro:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Text(
                    text = "• خرید $storeLabel: ${if (proStatus.hasPurchasedPro) "تاییدشده" else "خیر"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = "• پیش‌نمایش اولین اجرا مصرف شده: ${if (proStatus.isPreviewConsumed) "بله" else "خیر"} | فعال در نشست: ${if (proStatus.isOneTimePreviewActive) "بله" else "خیر"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = "• override توسعه‌دهنده: ${if (proStatus.isDebugOverrideActive) "روشن" else "خاموش (پیش‌فرض)"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun SettingsBasicCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    KarbanThemedCardSurface(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
            )
            content()
        }
    }
}

@Composable
internal fun SettingsStepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = colors.secondary,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                color = colors.surfaceVariant,
                shape = CircleShape,
                modifier = Modifier.size(44.dp),
            ) {
                IconButton(onClick = onDecrement) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "کاهش $label",
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Surface(
                color = colors.surfaceVariant,
                shape = CircleShape,
                modifier = Modifier.size(44.dp),
            ) {
                IconButton(onClick = onIncrement) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "افزایش $label",
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
