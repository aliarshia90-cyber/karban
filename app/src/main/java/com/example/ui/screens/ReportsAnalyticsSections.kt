package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Payments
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.calculation.SalaryCalculator
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JALALI_MONTH_NAMES
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.ChartStyleSettings
import com.example.domain.model.MonthlyPayrollRecord
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySnapshot
import com.example.domain.model.WorkSettings
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.ChartTypeSelectorRow
import com.example.ui.components.CollapsibleSectionCard
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.KarbanChartPresets
import com.example.ui.components.KarbanChartType
import com.example.ui.components.KarbanUnifiedChart
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProFeatureLockedCard
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import kotlin.math.roundToLong

private enum class SalaryReportPeriod(val labelFa: String) {
    DAILY("روزانه"),
    WEEKLY("هفتگی"),
    MONTHLY("ماهانه"),
}

private enum class ComparisonMode(val labelFa: String) {
    MONTH_OVER_MONTH("مقایسه با ماه قبل"),
    CUSTOM_RANGE("بازه تاریخ دلخواه"),
}

@Composable
fun ReportsSalarySummaryCard(
    year: Int,
    month: Int,
    periodTitle: String,
    summary: MonthlyReportSummary,
    settings: WorkSettings,
    salarySnapshots: List<SalarySnapshot>,
    monthlyPayroll: MonthlyPayrollRecord? = null,
    monthlyPayrolls: List<MonthlyPayrollRecord> = emptyList(),
    isProUnlocked: Boolean = false,
    collapsedCards: Set<String>,
    onToggleCardCollapsed: (String) -> Unit,
    onOpenSalarySettings: () -> Unit,
    onOpenPayrollTab: () -> Unit = {},
    onOpenProUpgrade: () -> Unit = {},
    onUpdateChartStyle: ((ChartStyleSettings) -> ChartStyleSettings) -> Unit = {},
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val persistedFinancialType = KarbanChartPresets.resolveChartType(
        settings.chartStyle.financialChartType,
        KarbanChartType.COMBINED_CHART,
    )
    var selectedPeriod by remember { mutableStateOf(SalaryReportPeriod.WEEKLY) }
    var selectedChartType by remember(isProUnlocked, persistedFinancialType) {
        mutableStateOf(if (isProUnlocked) persistedFinancialType else KarbanChartType.GRADIENT_BAR)
    }
    val freeTypes = remember { KarbanChartType.entries.filter { !it.requiresPro } }
    val currency = settings.salary.currencyLabel.ifBlank { "تومان" }

    val monthEarnings = remember(summary.records, salarySnapshots, settings.salary, periodTitle) {
        SalaryCalculator.summarizePeriod(
            label = periodTitle,
            records = summary.records,
            snapshots = salarySnapshots,
            fallbackSettings = settings.salary,
        )
    }

    val dailyEarnings = remember(year, month, summary.records, salarySnapshots, settings.salary) {
        SalaryCalculator.dailyEarningsForMonth(year, month, summary.records, salarySnapshots, settings.salary)
            .filter { it.normalMinutes > 0 || it.overtimeMinutes > 0 || it.hasIncompleteRecord }
    }

    val weeklyEarnings = remember(year, month, summary.records, salarySnapshots, settings.salary) {
        SalaryCalculator.weeklyEarningsForMonth(year, month, summary.records, salarySnapshots, settings.salary)
    }

    val chartPoints = remember(selectedPeriod, dailyEarnings, weeklyEarnings, monthEarnings, currency) {
        when (selectedPeriod) {
            SalaryReportPeriod.DAILY -> dailyEarnings.map { item ->
                ChartDataPoint(
                    label = "${item.date.day}",
                    primaryValue = item.normalEarnings.toFloat(),
                    secondaryValue = item.overtimeEarnings.toFloat(),
                    valueLabel = SalaryCalculator.formatCurrencyFa(item.totalEarnings, currency),
                    secondaryLabel = if (item.overtimeEarnings > 0L) {
                        "اضافه‌کاری: ${SalaryCalculator.formatCurrencyFa(item.overtimeEarnings, currency)}"
                    } else "",
                )
            }
            SalaryReportPeriod.WEEKLY -> weeklyEarnings.mapIndexed { idx, w ->
                ChartDataPoint(
                    label = "هفته ${idx + 1}",
                    primaryValue = w.normalEarnings.toFloat(),
                    secondaryValue = w.overtimeEarnings.toFloat(),
                    valueLabel = SalaryCalculator.formatCurrencyFa(w.totalEarnings, currency),
                    secondaryLabel = if (w.overtimeEarnings > 0L) {
                        "اضافه‌کاری: ${SalaryCalculator.formatCurrencyFa(w.overtimeEarnings, currency)}"
                    } else "",
                )
            }
            SalaryReportPeriod.MONTHLY -> listOf(
                ChartDataPoint(
                    label = "درآمد عادی",
                    primaryValue = monthEarnings.normalEarnings.toFloat(),
                    valueLabel = SalaryCalculator.formatCurrencyFa(monthEarnings.normalEarnings, currency),
                    colorOverride = colors.chartWork,
                ),
                ChartDataPoint(
                    label = "اضافه‌کاری",
                    primaryValue = monthEarnings.overtimeEarnings.toFloat(),
                    valueLabel = SalaryCalculator.formatCurrencyFa(monthEarnings.overtimeEarnings, currency),
                    colorOverride = colors.chartOvertime,
                ),
            )
        }
    }

    CollapsibleSectionCard(
        cardId = CardCollapseIds.REPORTS_SALARY_ESTIMATE,
        title = "برآورد حقوق و درآمد $periodTitle",
        subtitle = "رایگان • محاسبه از روی ساعت عادی، اضافه‌کاری و ثبت‌های دستی",
        collapsedSummary = if (monthEarnings.hasSalaryConfigured) {
            "جمع برآوردی: ${SalaryCalculator.formatCurrencyFa(monthEarnings.totalEarnings, currency)}"
        } else {
            "حقوق پایه هنوز تنظیم نشده است"
        },
        icon = Icons.Filled.Payments,
        trailingAction = {
            TextButton(onClick = onOpenSalarySettings) {
                Text("تنظیمات حقوق", color = colors.secondary, fontWeight = FontWeight.SemiBold)
            }
        },
        isExpanded = CardCollapseIds.REPORTS_SALARY_ESTIMATE !in collapsedCards,
        onToggle = { onToggleCardCollapsed(CardCollapseIds.REPORTS_SALARY_ESTIMATE) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reports_salary_card"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (monthlyPayroll != null) {
                val pCur = monthlyPayroll.currencyLabel.ifBlank { currency }
                Surface(
                    color = colors.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reports_payroll_integrated_box"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (monthlyPayroll.isSavedSnapshot) {
                                    "فیش ذخیره‌شده حقوق و مزایای $periodTitle"
                                } else {
                                    "خلاصه حقوق و مزایای $periodTitle"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary,
                            )
                            TextButton(
                                onClick = onOpenPayrollTab,
                                modifier = Modifier.testTag("reports_open_payroll_tab_button"),
                            ) {
                                Text("باز کردن تب حقوق", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        ReportKeyValueRow(
                            label = "جمع کل دریافتی",
                            value = SalaryCalculator.formatCurrencyFa(monthlyPayroll.grossEarnings, pCur),
                            accent = colors.primary,
                        )
                        ReportKeyValueRow(
                            label = "جمع کل کسورات",
                            value = SalaryCalculator.formatCurrencyFa(monthlyPayroll.totalDeductions, pCur),
                            accent = colors.error,
                        )
                        ReportKeyValueRow(
                            label = "خالص پرداختی",
                            value = SalaryCalculator.formatCurrencyFa(monthlyPayroll.netPay, pCur),
                            accent = colors.chartWork,
                        )
                    }
                }
            }

            if (!monthEarnings.hasSalaryConfigured) {
                Text(
                    text = "برای مشاهده برآورد حقوق ماهانه، هفتگی و روزانه، مبلغ حقوق پایه ماهانه خود را ثبت کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Button(
                    onClick = onOpenSalarySettings,
                    shape = RoundedCornerShape(appearance.buttonCorner),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                ) {
                    Text("ثبت حقوق پایه (رایگان)", fontWeight = FontWeight.Bold)
                }
            } else {
                Surface(
                    color = colors.secondaryContainer.copy(alpha = 0.48f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "جمع برآورد درآمد ماه:",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSecondaryContainer,
                            )
                            Text(
                                text = SalaryCalculator.formatCurrencyFa(monthEarnings.totalEarnings, currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary,
                            )
                        }
                        Text(
                            text = "نرخ عادی: ${SalaryCalculator.formatCurrencyFa(monthEarnings.averageRegularHourlyRate.roundToLong(), currency)}/ساعت • اضافه‌کاری: ${SalaryCalculator.formatCurrencyFa(monthEarnings.averageOvertimeHourlyRate.roundToLong(), currency)}/ساعت",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                        Text(
                            text = "تمام مبالغ برآوردی بوده و بدون در نظر گرفتن مزایا یا کسورات قانونی محاسبه شده‌اند.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondary,
                        )
                    }
                }

                ReportKeyValueRow(
                    label = "ساعات عادی (${PersianFormatters.formatDurationCompact(monthEarnings.normalMinutes)})",
                    value = SalaryCalculator.formatCurrencyFa(monthEarnings.normalEarnings, currency),
                    accent = colors.chartWork,
                )
                ReportKeyValueRow(
                    label = "اضافه‌کاری (${PersianFormatters.formatDurationCompact(monthEarnings.overtimeMinutes)})",
                    value = SalaryCalculator.formatCurrencyFa(monthEarnings.overtimeEarnings, currency),
                    accent = colors.chartOvertime,
                )
                if (monthEarnings.manualRecordsCount > 0) {
                    ReportKeyValueRow(
                        label = "تعداد ثبت‌های دستی لحاظ‌شده",
                        value = "${PersianFormatters.toPersianDigits(monthEarnings.manualRecordsCount)} مورد",
                        accent = colors.secondary,
                    )
                }
                if (monthEarnings.incompleteRecordsCount > 0) {
                    Text(
                        text = "${PersianFormatters.toPersianDigits(monthEarnings.incompleteRecordsCount)} رکورد ناقص در محاسبه برآورد درآمد لحاظ نشد.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.error,
                    )
                }

                HorizontalDivider(color = colors.outlineVariant)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SalaryReportPeriod.entries.forEach { p ->
                        val active = selectedPeriod == p
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.primary else Color.Transparent)
                                .clickable { selectedPeriod = p },
                        ) {
                            Text(
                                text = p.labelFa,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) colors.onPrimary else colors.onSurfaceVariant,
                            )
                        }
                    }
                }

                ChartTypeSelectorRow(
                    selectedType = selectedChartType,
                    availableTypes = if (isProUnlocked) KarbanChartPresets.FINANCIAL_TYPES else freeTypes,
                    isProUnlocked = isProUnlocked,
                    onSelectType = { picked ->
                        selectedChartType = picked
                        if (isProUnlocked) {
                            onUpdateChartStyle { it.copy(financialChartType = picked.name) }
                        }
                    },
                    onLockedClick = onOpenProUpgrade,
                    testTagPrefix = "reports_salary_chart_type",
                )

                KarbanUnifiedChart(
                    chartType = selectedChartType,
                    points = chartPoints,
                    primaryLegend = "درآمد عادی",
                    secondaryLegend = "اضافه‌کاری",
                    primaryColor = colors.chartWork,
                    secondaryColor = colors.chartOvertime,
                    chartStyle = settings.chartStyle,
                    isProUnlocked = isProUnlocked,
                    centerSummaryTitle = "برآورد $periodTitle",
                    centerSummaryValue = SalaryCalculator.formatCurrencyFa(monthEarnings.totalEarnings, currency),
                    emptyMessage = "در این بازه هنوز کارکرد تکمیل‌شده‌ای برای برآورد درآمد وجود ندارد.",
                    chartTitle = "نمودار مالی درآمد (${selectedPeriod.labelFa})",
                    periodLabel = periodTitle,
                    unitLabel = currency,
                    testTagPrefix = "reports_salary_chart",
                )

                if (monthlyPayrolls.size >= 2) {
                    HorizontalDivider(color = colors.outlineVariant)
                    val sortedPayrolls = remember(monthlyPayrolls) {
                        monthlyPayrolls
                            .sortedWith(compareBy<MonthlyPayrollRecord> { it.jalaliYear }.thenBy { it.jalaliMonth })
                            .takeLast(6)
                    }
                    val historyPoints = remember(sortedPayrolls, currency) {
                        sortedPayrolls.map { rec ->
                            val shortMonth = JALALI_MONTH_NAMES[(rec.jalaliMonth - 1).coerceIn(0, 11)]
                            val cur = rec.currencyLabel.ifBlank { currency }
                            ChartDataPoint(
                                label = shortMonth,
                                primaryValue = rec.grossEarnings.toFloat(),
                                secondaryValue = rec.netPay.toFloat(),
                                valueLabel = "دریافتی: ${SalaryCalculator.formatCurrencyFa(rec.grossEarnings, cur)}",
                                secondaryLabel = "خالص: ${SalaryCalculator.formatCurrencyFa(rec.netPay, cur)}",
                            )
                        }
                    }
                    KarbanUnifiedChart(
                        chartType = if (isProUnlocked) selectedChartType else KarbanChartType.GRADIENT_BAR,
                        points = historyPoints,
                        primaryLegend = "کل دریافتی فیش‌ها",
                        secondaryLegend = "خالص پرداختی",
                        primaryColor = colors.primary,
                        secondaryColor = colors.chartWork,
                        chartStyle = settings.chartStyle,
                        isProUnlocked = isProUnlocked,
                        chartTitle = "مقایسه مالی ماهانه فیش‌های ذخیره‌شده",
                        periodLabel = "${PersianFormatters.toPersianDigits(sortedPayrolls.size)} ماه ثبت‌شده",
                        unitLabel = currency,
                        testTagPrefix = "reports_monthly_payroll_trend_chart",
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsPeriodComparisonCard(
    year: Int,
    month: Int,
    periodTitle: String,
    currentSummary: MonthlyReportSummary,
    allRecords: List<AttendanceRecord>,
    settings: WorkSettings,
    salarySnapshots: List<SalarySnapshot>,
    isProUnlocked: Boolean,
    collapsedCards: Set<String>,
    onToggleCardCollapsed: (String) -> Unit,
    onOpenProUpgrade: () -> Unit,
    onUpdateChartStyle: ((ChartStyleSettings) -> ChartStyleSettings) -> Unit = {},
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val persistedComparisonType = KarbanChartPresets.resolveChartType(
        settings.chartStyle.comparisonChartType,
        KarbanChartType.RADAR,
        KarbanChartPresets.COMPARISON_TYPES,
    )
    var mode by remember { mutableStateOf(ComparisonMode.MONTH_OVER_MONTH) }
    var chartType by remember(persistedComparisonType) { mutableStateOf(persistedComparisonType) }

    val defaultRangeStart = remember(year, month) { JalaliDate(year, month, 1) }
    val defaultRangeEnd = remember(year, month) {
        JalaliDate(year, month, JalaliDate.daysInMonth(year, month))
    }
    var customStart by remember(year, month) { mutableStateOf(defaultRangeStart) }
    var customEnd by remember(year, month) { mutableStateOf(defaultRangeEnd) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    if (pickingStart) {
        JalaliDatePickerDialog(
            initialDate = customStart,
            onConfirm = { picked ->
                customStart = picked
                if (customEnd.toJulianDayNumber() < picked.toJulianDayNumber()) {
                    customEnd = picked
                }
                pickingStart = false
            },
            onDismiss = { pickingStart = false },
        )
    }

    if (pickingEnd) {
        JalaliDatePickerDialog(
            initialDate = customEnd,
            onConfirm = { picked ->
                customEnd = if (picked.toJulianDayNumber() < customStart.toJulianDayNumber()) {
                    customStart
                } else {
                    picked
                }
                pickingEnd = false
            },
            onDismiss = { pickingEnd = false },
        )
    }

    val prevDate = remember(year, month) { JalaliDate(year, month, 1).plusMonths(-1) }
    val prevTitle = "${JALALI_MONTH_NAMES[prevDate.month - 1]} ${PersianFormatters.toPersianDigits(prevDate.year)}"
    val prevRecords = remember(allRecords, prevDate.year, prevDate.month) {
        allRecords.filter { it.date.year == prevDate.year && it.date.month == prevDate.month }
    }
    val prevSummary = remember(prevRecords, prevDate.year, prevDate.month, settings) {
        WorkCalculator.summarizeMonth(
            year = prevDate.year,
            month = prevDate.month,
            records = prevRecords,
            settings = settings,
        )
    }

    val rangeStartEpoch = customStart.toJulianDayNumber()
    val rangeEndEpoch = customEnd.toJulianDayNumber()
    val customRangeRecords = remember(allRecords, rangeStartEpoch, rangeEndEpoch) {
        allRecords.filter {
            val jd = it.date.toJulianDayNumber()
            jd in rangeStartEpoch..rangeEndEpoch
        }.sortedBy { it.date.toJulianDayNumber() }
    }

    val customWorkMin = customRangeRecords.sumOf { if (it.recordType == RecordType.WORK) it.netMinutes else 0 }
    val customOtMin = customRangeRecords.sumOf { if (it.recordType == RecordType.WORK) it.overtimeMinutes else 0 }
    val customShortMin = customRangeRecords.sumOf { if (it.recordType == RecordType.WORK) it.shortageMinutes else 0 }
    val customManualCount = customRangeRecords.count { it.isManualEntry }
    val customEarnings = remember(customRangeRecords, salarySnapshots, settings.salary) {
        SalaryCalculator.summarizePeriod(
            label = "بازه سفارشی",
            records = customRangeRecords,
            snapshots = salarySnapshots,
            fallbackSettings = settings.salary,
        )
    }
    val currEarnings = remember(currentSummary.records, salarySnapshots, settings.salary, periodTitle) {
        SalaryCalculator.summarizePeriod(periodTitle, currentSummary.records, salarySnapshots, settings.salary)
    }
    val prevEarnings = remember(prevRecords, salarySnapshots, settings.salary, prevTitle) {
        SalaryCalculator.summarizePeriod(prevTitle, prevRecords, salarySnapshots, settings.salary)
    }

    CollapsibleSectionCard(
        cardId = CardCollapseIds.REPORTS_COMPARISON,
        title = "مقایسه دوره‌ها و بازه سفارشی جلالی",
        subtitle = if (isProUnlocked) "مقایسه چندسری و تحلیل بازه تاریخ انتخابی" else "مقایسه ماهانه و گزارش بازه دلخواه (Pro)",
        collapsedSummary = if (isProUnlocked) "مقایسه $periodTitle با $prevTitle" else "نیازمند نسخه حرفه‌ای",
        icon = Icons.Filled.CompareArrows,
        badgeContent = { ProBadgeChip(if (isProUnlocked) "فعال" else "Pro") },
        isExpanded = CardCollapseIds.REPORTS_COMPARISON !in collapsedCards,
        onToggle = { onToggleCardCollapsed(CardCollapseIds.REPORTS_COMPARISON) },
    ) {
        if (!isProUnlocked) {
            ProFeatureLockedCard(
                title = "مقایسه دوره‌ها و بازه سفارشی",
                description = "مقایسه عملکرد با ماه قبل، انتخاب بازه تاریخ جلالی دلخواه و نمودارهای چندسری با ارتقا به نسخه حرفه‌ای.",
                onUpgradeClick = onOpenProUpgrade,
            )
            return@CollapsibleSectionCard
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ComparisonMode.entries.forEach { m ->
                    val active = mode == m
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) colors.primary else Color.Transparent)
                            .clickable { mode = m },
                    ) {
                        Text(
                            text = m.labelFa,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) colors.onPrimary else colors.onSurfaceVariant,
                        )
                    }
                }
            }

            if (mode == ComparisonMode.MONTH_OVER_MONTH) {
                val points = remember(currentSummary, prevSummary) {
                    listOf(
                        ChartDataPoint(
                            label = "کارکرد",
                            primaryValue = currentSummary.totalWorkMinutes.toFloat(),
                            secondaryValue = prevSummary.totalWorkMinutes.toFloat(),
                            valueLabel = PersianFormatters.formatDurationCompact(currentSummary.totalWorkMinutes),
                            secondaryLabel = "$prevTitle: ${PersianFormatters.formatDurationCompact(prevSummary.totalWorkMinutes)}",
                        ),
                        ChartDataPoint(
                            label = "اضافه‌کاری",
                            primaryValue = currentSummary.totalOvertimeMinutes.toFloat(),
                            secondaryValue = prevSummary.totalOvertimeMinutes.toFloat(),
                            valueLabel = PersianFormatters.formatDurationCompact(currentSummary.totalOvertimeMinutes),
                            secondaryLabel = "$prevTitle: ${PersianFormatters.formatDurationCompact(prevSummary.totalOvertimeMinutes)}",
                        ),
                        ChartDataPoint(
                            label = "کسری",
                            primaryValue = currentSummary.totalShortageMinutes.toFloat(),
                            secondaryValue = prevSummary.totalShortageMinutes.toFloat(),
                            valueLabel = PersianFormatters.formatDurationCompact(currentSummary.totalShortageMinutes),
                            secondaryLabel = "$prevTitle: ${PersianFormatters.formatDurationCompact(prevSummary.totalShortageMinutes)}",
                            colorOverride = colors.chartShortage,
                        ),
                        ChartDataPoint(
                            label = "تاخیر",
                            primaryValue = currentSummary.totalLatenessMinutes.toFloat(),
                            secondaryValue = prevSummary.totalLatenessMinutes.toFloat(),
                            valueLabel = PersianFormatters.formatDurationCompact(currentSummary.totalLatenessMinutes),
                            secondaryLabel = "$prevTitle: ${PersianFormatters.formatDurationCompact(prevSummary.totalLatenessMinutes)}",
                            colorOverride = colors.chartLateness,
                        ),
                    )
                }

                ChartTypeSelectorRow(
                    selectedType = chartType,
                    availableTypes = KarbanChartPresets.COMPARISON_TYPES,
                    isProUnlocked = true,
                    onSelectType = { picked ->
                        chartType = picked
                        onUpdateChartStyle { it.copy(comparisonChartType = picked.name) }
                    },
                    onLockedClick = onOpenProUpgrade,
                    testTagPrefix = "comparison_chart_type",
                )

                KarbanUnifiedChart(
                    chartType = chartType,
                    points = points,
                    primaryLegend = periodTitle,
                    secondaryLegend = prevTitle,
                    primaryColor = colors.chartWork,
                    secondaryColor = colors.chartMission,
                    chartStyle = settings.chartStyle,
                    isProUnlocked = true,
                    chartTitle = "مقایسه عملکرد $periodTitle با $prevTitle",
                    periodLabel = "$periodTitle در برابر $prevTitle",
                    unitLabel = "ساعت و دقیقه",
                    testTagPrefix = "reports_comparison_chart",
                )

                val workDiff = currentSummary.totalWorkMinutes - prevSummary.totalWorkMinutes
                val otDiff = currentSummary.totalOvertimeMinutes - prevSummary.totalOvertimeMinutes
                val currency = settings.salary.currencyLabel.ifBlank { "تومان" }
                ReportKeyValueRow(
                    label = "اختلاف کارکرد نسبت به $prevTitle",
                    value = "${if (workDiff >= 0) "+" else "−"}${PersianFormatters.formatDurationCompact(kotlin.math.abs(workDiff))}",
                    accent = if (workDiff >= 0) colors.chartWork else colors.chartShortage,
                )
                ReportKeyValueRow(
                    label = "اختلاف اضافه‌کاری نسبت به $prevTitle",
                    value = "${if (otDiff >= 0) "+" else "−"}${PersianFormatters.formatDurationCompact(kotlin.math.abs(otDiff))}",
                    accent = colors.chartOvertime,
                )
                if (currEarnings.hasSalaryConfigured || prevEarnings.hasSalaryConfigured) {
                    val earnDiff = currEarnings.totalEarnings - prevEarnings.totalEarnings
                    ReportKeyValueRow(
                        label = "اختلاف برآورد درآمد",
                        value = SalaryCalculator.formatCurrencyFa(earnDiff, currency),
                        accent = colors.secondary,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { pickingStart = true },
                        shape = RoundedCornerShape(appearance.buttonCorner),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("از: ${customStart.format(settings.dateFormat)}", color = colors.primary, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { pickingEnd = true },
                        shape = RoundedCornerShape(appearance.buttonCorner),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تا: ${customEnd.format(settings.dateFormat)}", color = colors.primary, maxLines = 1)
                    }
                }

                val currency = settings.salary.currencyLabel.ifBlank { "تومان" }
                ReportKeyValueRow(
                    label = "مجموع کارکرد در بازه (${PersianFormatters.toPersianDigits(customRangeRecords.size)} ثبت)",
                    value = PersianFormatters.formatDurationWords(customWorkMin),
                    accent = colors.chartWork,
                )
                ReportKeyValueRow(
                    label = "اضافه‌کاری / کسری بازه",
                    value = "+${PersianFormatters.formatDurationCompact(customOtMin)} / −${PersianFormatters.formatDurationCompact(customShortMin)}",
                    accent = colors.chartOvertime,
                )
                ReportKeyValueRow(
                    label = "ثبت‌های دستی در بازه",
                    value = "${PersianFormatters.toPersianDigits(customManualCount)} مورد",
                    accent = colors.secondary,
                )
                if (customEarnings.hasSalaryConfigured) {
                    ReportKeyValueRow(
                        label = "برآورد درآمد بازه انتخابی",
                        value = SalaryCalculator.formatCurrencyFa(customEarnings.totalEarnings, currency),
                        accent = colors.primary,
                    )
                }

                val rangePoints = remember(customWorkMin, customOtMin, customShortMin) {
                    listOf(
                        ChartDataPoint(
                            label = "کارکرد",
                            primaryValue = customWorkMin.toFloat(),
                            valueLabel = PersianFormatters.formatDurationCompact(customWorkMin),
                            colorOverride = colors.chartWork,
                        ),
                        ChartDataPoint(
                            label = "اضافه",
                            primaryValue = customOtMin.toFloat(),
                            valueLabel = PersianFormatters.formatDurationCompact(customOtMin),
                            colorOverride = colors.chartOvertime,
                        ),
                        ChartDataPoint(
                            label = "کسری",
                            primaryValue = customShortMin.toFloat(),
                            valueLabel = PersianFormatters.formatDurationCompact(customShortMin),
                            colorOverride = colors.chartShortage,
                        ),
                    )
                }
                KarbanUnifiedChart(
                    chartType = KarbanChartType.HORIZONTAL_BAR,
                    points = rangePoints,
                    primaryLegend = "خلاصه بازه انتخابی",
                    primaryColor = colors.chartWork,
                    secondaryColor = colors.chartOvertime,
                    chartStyle = settings.chartStyle,
                    isProUnlocked = true,
                    emptyMessage = "در بازه انتخاب‌شده ترددی ثبت نشده است.",
                    testTagPrefix = "custom_range_chart",
                )
            }
        }
    }
}
