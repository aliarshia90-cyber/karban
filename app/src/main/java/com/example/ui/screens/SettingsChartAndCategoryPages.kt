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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.domain.model.ChartThemeMode
import com.example.domain.model.ProAccessStatus
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.ChartTypeSelectorRow
import com.example.ui.components.KarbanChartPresets
import com.example.ui.components.KarbanChartType
import com.example.ui.components.KarbanThemedCardSurface
import com.example.ui.components.KarbanUnifiedChart
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProCategoryLockScreenCard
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
        titleFa = if (BuildConfig.KARBAN_PERSONAL_PRO) "حساب کاربری و نسخه شخصی" else "حساب کاربری و نسخه حرفه‌ای",
        subtitleFa = if (BuildConfig.KARBAN_PERSONAL_PRO) {
            "وضعیت نسخه شخصی، امکانات فعال و معرفی برنامه"
        } else {
            "وضعیت خرید نسخه حرفه‌ای و معرفی برنامه"
        },
        icon = Icons.Filled.WorkspacePremium,
    ),
    APPEARANCE_THEMES(
        titleFa = "ظاهر، پوسته‌ها و فونت",
        subtitleFa = "۳ تم اختصاصی، فونت فارسی، اندازه متن، انحنا و فشردگی",
        icon = Icons.Filled.Palette,
    ),
    CHART_CUSTOMIZATION(
        titleFa = "نمودارهای سه‌بعدی و شخصی‌سازی",
        subtitleFa = "انتخاب نوع نمودار سه‌بعدی و دوبعدی، تم نمودار، پالت و ارتفاع",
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

private enum class ChartPreviewSection(val labelFa: String) {
    WORK_TREND("روند کارکرد"),
    BREAKDOWN("تفکیک سهم"),
    FINANCIAL("مالی و حقوق"),
    COMPARISON("مقایسه و رادار"),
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
            title = "شخصی‌سازی نمودارهای حرفه‌ای قفل است",
            description = "با فعال‌سازی نسخه حرفه‌ای می‌توانید برای هر بخش بین نمودارهای سه‌بعدی (میله‌ای، دایره‌ای، حلقه‌ای و سطحی) و نمودارهای مدرن دوبعدی (راداری، ترکیبی، خطی نرم، ناحیه‌ای و افقی) انتخاب کرده و ظاهر آن‌ها را شخصی‌سازی کنید.",
            highlights = listOf(
                "۴ نمودار سه‌بعدی تعاملی با عمق، سایه و بزرگ‌نمایی",
                "نمودار راداری، ترکیبی، خطی نرم، ناحیه‌ای گرادیانی و حلقه‌ای چندبخشی",
                "ذخیره خودکار نوع نمودار هر بخش بدون از دست رفتن اطلاعات",
                "حالت روشن، تیره یا هماهنگ با پوسته + پالت رنگ اختصاصی",
            ),
            onUpgradeClick = onOpenProUpgrade,
            onBackClick = onBack,
        )
        return
    }

    var previewSection by remember { mutableStateOf(ChartPreviewSection.WORK_TREND) }

    val workTrendType = KarbanChartPresets.resolveChartType(
        chartStyle.workTrendChartType,
        KarbanChartType.BAR_3D,
        KarbanChartPresets.WORK_TREND_TYPES,
    )
    val breakdownType = KarbanChartPresets.resolveChartType(
        chartStyle.breakdownChartType,
        KarbanChartType.DONUT_3D,
        KarbanChartPresets.BREAKDOWN_TYPES,
    )
    val financialType = KarbanChartPresets.resolveChartType(
        chartStyle.financialChartType,
        KarbanChartType.COMBINED_CHART,
        KarbanChartPresets.FINANCIAL_TYPES,
    )
    val comparisonType = KarbanChartPresets.resolveChartType(
        chartStyle.comparisonChartType,
        KarbanChartType.RADAR,
        KarbanChartPresets.COMPARISON_TYPES,
    )

    val previewChartType = when (previewSection) {
        ChartPreviewSection.WORK_TREND -> workTrendType
        ChartPreviewSection.BREAKDOWN -> breakdownType
        ChartPreviewSection.FINANCIAL -> financialType
        ChartPreviewSection.COMPARISON -> comparisonType
    }

    val previewPoints = remember(previewSection, colors) {
        when (previewSection) {
            ChartPreviewSection.WORK_TREND -> listOf(
                ChartDataPoint("هفته ۱", 2150f, 180f, "۳۵:۵۰", "+۳:۰۰"),
                ChartDataPoint("هفته ۲", 2320f, 260f, "۳۸:۴۰", "+۴:۲۰"),
                ChartDataPoint("هفته ۳", 1980f, 110f, "۳۳:۰۰", "+۱:۵۰"),
                ChartDataPoint("هفته ۴", 2440f, 320f, "۴۰:۴۰", "+۵:۲۰"),
            )
            ChartPreviewSection.BREAKDOWN -> listOf(
                ChartDataPoint("کارکرد عادی", 180f, 0f, "۱۸۰ ساعت", colorOverride = colors.chartWork),
                ChartDataPoint("اضافه‌کاری", 26f, 0f, "۲۶ ساعت", colorOverride = colors.chartOvertime),
                ChartDataPoint("کسری کار", 9f, 0f, "۹ ساعت", colorOverride = colors.chartShortage),
                ChartDataPoint("تاخیر ورود", 5f, 0f, "۵ ساعت", colorOverride = colors.chartLateness),
            )
            ChartPreviewSection.FINANCIAL -> listOf(
                ChartDataPoint("فروردین", 185f, 162f, "۱۸٫۵ م", "خالص ۱۶٫۲ م"),
                ChartDataPoint("اردیبهشت", 204f, 178f, "۲۰٫۴ م", "خالص ۱۷٫۸ م"),
                ChartDataPoint("خرداد", 196f, 171f, "۱۹٫۶ م", "خالص ۱۷٫۱ م"),
                ChartDataPoint("تیر", 221f, 194f, "۲۲٫۱ م", "خالص ۱۹٫۴ م"),
            )
            ChartPreviewSection.COMPARISON -> listOf(
                ChartDataPoint("کارکرد", 192f, 176f, "۱۹۲ ساعت", "ماه قبل ۱۷۶", colorOverride = colors.chartWork),
                ChartDataPoint("اضافه‌کار", 28f, 19f, "۲۸ ساعت", "ماه قبل ۱۹", colorOverride = colors.chartOvertime),
                ChartDataPoint("نظم ورود", 88f, 74f, "۸۸٪", "ماه قبل ۷۴٪", colorOverride = colors.chartMission),
                ChartDataPoint("بهره‌وری", 94f, 82f, "۹۴٪", "ماه قبل ۸۲٪", colorOverride = colors.chartLeave),
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsBasicCard(title = "پیش‌نمایش زنده نمودارهای حرفه‌ای") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ChartPreviewSection.entries.forEach { sec ->
                    val selected = previewSection == sec
                    Surface(
                        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { previewSection = sec }
                            .testTag("chart_preview_section_${sec.name.lowercase()}"),
                    ) {
                        Text(
                            text = sec.labelFa,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            KarbanUnifiedChart(
                chartType = previewChartType,
                points = previewPoints,
                primaryLegend = when (previewSection) {
                    ChartPreviewSection.WORK_TREND -> "کارکرد"
                    ChartPreviewSection.BREAKDOWN -> "تفکیک شاخص‌ها"
                    ChartPreviewSection.FINANCIAL -> "کل دریافتی"
                    ChartPreviewSection.COMPARISON -> "ماه جاری"
                },
                secondaryLegend = when (previewSection) {
                    ChartPreviewSection.WORK_TREND -> "اضافه‌کاری"
                    ChartPreviewSection.BREAKDOWN -> ""
                    ChartPreviewSection.FINANCIAL -> "خالص پرداختی"
                    ChartPreviewSection.COMPARISON -> "ماه قبل"
                },
                primaryColor = colors.chartWork,
                secondaryColor = colors.chartOvertime,
                chartStyle = chartStyle,
                isProUnlocked = true,
                centerSummaryTitle = previewSection.labelFa,
                centerSummaryValue = previewChartType.titleFa,
                chartTitle = "پیش‌نمایش ${previewSection.labelFa}",
                periodLabel = "نمونه نمایشی",
                unitLabel = if (previewSection == ChartPreviewSection.FINANCIAL) "میلیون تومان" else "ساعت / شاخص",
                testTagPrefix = "settings_chart_live_preview",
            )
        }

        SettingsBasicCard(title = "انتخاب نوع نمودار هر بخش (سه‌بعدی و دوبعدی)") {
            Text(
                text = "هر نوع نمودار ساختار رسم کاملاً متفاوتی دارد و انتخاب شما در مراجعات بعدی حفظ می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )

            Text(
                text = "۱. نمودار روند کارکرد و ساعات کاری",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
            ChartTypeSelectorRow(
                selectedType = workTrendType,
                availableTypes = KarbanChartPresets.WORK_TREND_TYPES,
                isProUnlocked = true,
                onSelectType = { picked ->
                    previewSection = ChartPreviewSection.WORK_TREND
                    onUpdateChartStyle { it.copy(workTrendChartType = picked.name) }
                },
                onLockedClick = onOpenProUpgrade,
                testTagPrefix = "settings_work_chart_type",
            )

            HorizontalDivider(color = colors.outlineVariant)

            Text(
                text = "۲. نمودار تفکیک و توزیع (کارکرد، اضافه‌کاری، کسری، فیش)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
            ChartTypeSelectorRow(
                selectedType = breakdownType,
                availableTypes = KarbanChartPresets.BREAKDOWN_TYPES,
                isProUnlocked = true,
                onSelectType = { picked ->
                    previewSection = ChartPreviewSection.BREAKDOWN
                    onUpdateChartStyle { it.copy(breakdownChartType = picked.name) }
                },
                onLockedClick = onOpenProUpgrade,
                testTagPrefix = "settings_breakdown_chart_type",
            )

            HorizontalDivider(color = colors.outlineVariant)

            Text(
                text = "۳. نمودار مالی، حقوق و مزایا",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
            ChartTypeSelectorRow(
                selectedType = financialType,
                availableTypes = KarbanChartPresets.FINANCIAL_TYPES,
                isProUnlocked = true,
                onSelectType = { picked ->
                    previewSection = ChartPreviewSection.FINANCIAL
                    onUpdateChartStyle { it.copy(financialChartType = picked.name) }
                },
                onLockedClick = onOpenProUpgrade,
                testTagPrefix = "settings_financial_chart_type",
            )

            HorizontalDivider(color = colors.outlineVariant)

            Text(
                text = "۴. نمودار مقایسه دوره‌ای و چندشاخصی",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
            ChartTypeSelectorRow(
                selectedType = comparisonType,
                availableTypes = KarbanChartPresets.COMPARISON_TYPES,
                isProUnlocked = true,
                onSelectType = { picked ->
                    previewSection = ChartPreviewSection.COMPARISON
                    onUpdateChartStyle { it.copy(comparisonChartType = picked.name) }
                },
                onLockedClick = onOpenProUpgrade,
                testTagPrefix = "settings_comparison_chart_type",
            )
        }

        SettingsBasicCard(title = "تم نمودار، شکل ستون‌ها و ارتفاع") {
            Text(
                text = "حالت نمایش پس‌زمینه نمودار",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChartThemeMode.entries.forEach { mode ->
                    val selected = chartStyle.chartThemeMode == mode
                    Surface(
                        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateChartStyle { it.copy(chartThemeMode = mode) } }
                            .testTag("chart_theme_mode_${mode.name.lowercase()}"),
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

            HorizontalDivider(color = colors.outlineVariant)

            SettingsSwitchRow(
                title = "رندر سه‌بعدی نمودارها (3D)",
                subtitle = "در صورت خاموش بودن یا روی دستگاه‌های با حافظه پایین، نمودارهای سه‌بعدی به‌صورت خودکار با نسخه دوبعدی سبک نمایش داده می‌شوند.",
                checked = chartStyle.enable3DEffects,
                testTag = "switch_chart_3d_effects",
                onCheckedChange = { enabled ->
                    onUpdateChartStyle { it.copy(enable3DEffects = enabled) }
                },
            )

            HorizontalDivider(color = colors.outlineVariant)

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
    if (!BuildConfig.DEBUG || BuildConfig.KARBAN_PERSONAL_PRO) return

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
                subtitle = "مستقل از خرید فروشگاه (فقط در بیلد Debug)",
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
