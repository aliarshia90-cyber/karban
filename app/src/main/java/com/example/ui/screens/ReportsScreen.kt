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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.export.totalAbsenceDays
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JALALI_MONTH_NAMES
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.ChartStyleSettings
import com.example.domain.model.MonthlyPayrollRecord
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySnapshot
import com.example.ui.components.AttendanceRecordCard
import com.example.ui.components.ChartBarEntry
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.ChartTypeSelectorRow
import com.example.ui.components.CollapsibleSectionCard
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.KarbanChartPresets
import com.example.ui.components.KarbanChartType
import com.example.ui.components.KarbanUnifiedChart
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProFeatureLockedCard
import com.example.ui.components.WorkTrendBarChart
import com.example.ui.state.ReportsUiState
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors

private enum class ReportFilter(val labelFa: String) {
    ALL("همه"),
    WORK("حضور"),
    LEAVE("مرخصی"),
    ABSENCE("غیبت"),
    MISSION("ماموریت"),
}

private enum class ReportPeriodView(val labelFa: String) {
    MONTHLY("ماهانه"),
    WEEKLY("هفتگی"),
    DAILY("روزانه"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    uiState: ReportsUiState,
    isProUnlocked: Boolean,
    collapsedCards: Set<String>,
    allRecords: List<AttendanceRecord> = emptyList(),
    salarySnapshots: List<SalarySnapshot> = emptyList(),
    monthlyPayrolls: List<MonthlyPayrollRecord> = emptyList(),
    onToggleCardCollapsed: (String) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoCurrentMonth: () -> Unit,
    onExportCsv: (MonthlyReportSummary) -> Unit,
    onExportPdf: (MonthlyReportSummary, String) -> Unit,
    onExportExcel: (MonthlyReportSummary, String) -> Unit,
    onRequestImportFile: () -> Unit,
    onOpenSalarySettings: () -> Unit = {},
    onOpenPayrollTab: () -> Unit = {},
    onOpenProUpgrade: () -> Unit,
    onUpdateChartStyle: ((ChartStyleSettings) -> ChartStyleSettings) -> Unit = {},
    onEditRecord: (AttendanceRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    var activeFilter by remember { mutableStateOf(ReportFilter.ALL) }
    var periodView by remember { mutableStateOf(ReportPeriodView.MONTHLY) }
    val persistedTrendType = KarbanChartPresets.resolveChartType(
        uiState.settings.chartStyle.workTrendChartType,
        KarbanChartType.BAR_3D,
    )
    val persistedBreakdownType = KarbanChartPresets.resolveChartType(
        uiState.settings.chartStyle.breakdownChartType,
        KarbanChartType.DONUT_3D,
    )
    var proChartType by remember(periodView, persistedTrendType, persistedBreakdownType) {
        mutableStateOf(
            if (periodView == ReportPeriodView.MONTHLY) persistedBreakdownType else persistedTrendType,
        )
    }
    var pendingDelete by remember { mutableStateOf<AttendanceRecord?>(null) }

    val summary = uiState.summary
    val periodTitle = "${JALALI_MONTH_NAMES[uiState.month - 1]} ${PersianFormatters.toPersianDigits(uiState.year)}"
    val matchingSavedPayroll = remember(monthlyPayrolls, uiState.year, uiState.month) {
        monthlyPayrolls.firstOrNull { it.jalaliYear == uiState.year && it.jalaliMonth == uiState.month }
    }

    val filteredRecords = remember(summary.records, activeFilter) {
        when (activeFilter) {
            ReportFilter.ALL -> summary.records
            ReportFilter.WORK -> summary.records.filter { it.recordType == RecordType.WORK }
            ReportFilter.LEAVE -> summary.records.filter { it.recordType.isLeaveType }
            ReportFilter.ABSENCE -> summary.records.filter { it.recordType.countsAsAbsenceDay }
            ReportFilter.MISSION -> summary.records.filter { it.recordType == RecordType.BUSINESS_TRIP }
        }
    }

    val weeklyStats = remember(summary.records, uiState.year, uiState.month, uiState.settings) {
        WorkCalculator.summarizeWeeklyForMonth(uiState.year, uiState.month, summary.records, uiState.settings)
    }

    val dailyTrend = remember(summary.records, uiState.year, uiState.month, uiState.settings) {
        WorkCalculator.dailyTrendForMonth(uiState.year, uiState.month, summary.records, uiState.settings)
    }

    val totalBar = maxOf(1, summary.totalWorkMinutes + summary.totalOvertimeMinutes + summary.totalShortageMinutes).toFloat()
    val hasBarValues = summary.totalWorkMinutes + summary.totalOvertimeMinutes + summary.totalShortageMinutes > 0
    val workFrac = summary.totalWorkMinutes / totalBar
    val otFrac = summary.totalOvertimeMinutes / totalBar
    val shFrac = summary.totalShortageMinutes / totalBar

    val deleteCandidate = pendingDelete
    if (deleteCandidate != null) {
        ConfirmActionDialog(
            title = "حذف رکورد",
            message = "آیا از حذف ثبت تاریخ ${deleteCandidate.date.format(uiState.settings.dateFormat)} مطمئن هستید؟",
            onConfirm = {
                onDeleteRecord(deleteCandidate.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    val itemSpacing = if (appearance.compactCards) 10.dp else 14.dp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
    ) {
        // Month Switcher + Exports & Import (Independently Collapsible)
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.REPORTS_ACTIONS,
                title = "گزارش $periodTitle",
                subtitle = "انتخاب ماه، خروجی CSV / PDF / اکسل و ورود فایل",
                collapsedSummary = "خروجی‌های گزارش $periodTitle",
                icon = Icons.Filled.CalendarMonth,
                isExpanded = CardCollapseIds.REPORTS_ACTIONS !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.REPORTS_ACTIONS) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onPrevMonth,
                            modifier = Modifier.testTag("reports_prev_month"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "ماه قبل")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "گزارش $periodTitle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                            TextButton(onClick = onGoCurrentMonth) {
                                Text("ماه جاری", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                            }
                        }
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier.testTag("reports_next_month"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "ماه بعد")
                        }
                    }

                    Button(
                        onClick = { onExportCsv(summary) },
                        shape = RoundedCornerShape(appearance.buttonCorner),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reports_export_csv_button"),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("خروجی گزارش ماهانه (CSV)", fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onExportPdf(summary, periodTitle) },
                            shape = RoundedCornerShape(appearance.buttonCorner),
                            border = BorderStroke(1.dp, colors.outline),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reports_export_pdf_button"),
                        ) {
                            Icon(
                                imageVector = if (isProUnlocked) Icons.Filled.Description else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isProUnlocked) colors.primary else colors.proGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("PDF", color = colors.onSurface, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { onExportExcel(summary, periodTitle) },
                            shape = RoundedCornerShape(appearance.buttonCorner),
                            border = BorderStroke(1.dp, colors.outline),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reports_export_excel_button"),
                        ) {
                            Icon(
                                imageVector = if (isProUnlocked) Icons.Filled.TableChart else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isProUnlocked) colors.primary else colors.proGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("اکسل", color = colors.onSurface, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = onRequestImportFile,
                            shape = RoundedCornerShape(appearance.buttonCorner),
                            border = BorderStroke(1.dp, colors.outline),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reports_import_file_button"),
                        ) {
                            Icon(
                                imageVector = if (isProUnlocked) Icons.Filled.UploadFile else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isProUnlocked) colors.primary else colors.proGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("وارد کردن", color = colors.onSurface, maxLines = 1)
                        }
                    }

                    if (!isProUnlocked) {
                        Text(
                            text = "خروجی PDF فارسی، فایل اکسل و وارد کردن گزارش‌ها با فعال‌سازی نسخه حرفه‌ای باز می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.proGold,
                        )
                    }
                }
            }
        }

        // FREE Salary & Estimated Earnings Report Card
        item {
            ReportsSalarySummaryCard(
                year = uiState.year,
                month = uiState.month,
                periodTitle = periodTitle,
                summary = summary,
                settings = uiState.settings,
                salarySnapshots = salarySnapshots,
                monthlyPayroll = matchingSavedPayroll,
                monthlyPayrolls = monthlyPayrolls,
                isProUnlocked = isProUnlocked,
                collapsedCards = collapsedCards,
                onToggleCardCollapsed = onToggleCardCollapsed,
                onOpenSalarySettings = onOpenSalarySettings,
                onOpenPayrollTab = onOpenPayrollTab,
                onOpenProUpgrade = onOpenProUpgrade,
                onUpdateChartStyle = onUpdateChartStyle,
            )
        }

        // PRO Period Comparison & Custom Jalali Date Range Card
        item {
            ReportsPeriodComparisonCard(
                year = uiState.year,
                month = uiState.month,
                periodTitle = periodTitle,
                currentSummary = summary,
                allRecords = allRecords.ifEmpty { summary.records },
                settings = uiState.settings,
                salarySnapshots = salarySnapshots,
                isProUnlocked = isProUnlocked,
                collapsedCards = collapsedCards,
                onToggleCardCollapsed = onToggleCardCollapsed,
                onOpenProUpgrade = onOpenProUpgrade,
                onUpdateChartStyle = onUpdateChartStyle,
            )
        }

        // Pro Analytics Card (Independently Collapsible)
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.REPORTS_ANALYTICS,
                title = "آمار و نمودار تحلیلی (هفتگی و ماهانه)",
                subtitle = "تحلیل روند کارکرد، اضافه‌کاری، کسری و تاخیر",
                collapsedSummary = if (isProUnlocked) "نمودار ${periodView.labelFa} $periodTitle" else "نیازمند نسخه حرفه‌ای",
                icon = Icons.Filled.BarChart,
                badgeContent = { ProBadgeChip(if (isProUnlocked) "فعال" else "Pro") },
                isExpanded = CardCollapseIds.REPORTS_ANALYTICS !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.REPORTS_ANALYTICS) },
            ) {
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
                        ReportPeriodView.entries.forEach { pv ->
                            val active = periodView == pv
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) colors.primary else Color.Transparent)
                                    .clickable { periodView = pv },
                            ) {
                                Text(
                                    text = pv.labelFa,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) colors.onPrimary else colors.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (!isProUnlocked) {
                        ProFeatureLockedCard(
                            title = when (periodView) {
                                ReportPeriodView.MONTHLY -> "نمودار مقایسه‌ای کارکرد، اضافه‌کاری، کسری و تاخیر ماهانه"
                                ReportPeriodView.WEEKLY -> "نمودار و تفکیک هفتگی حضور، کارکرد و اضافه‌کاری"
                                ReportPeriodView.DAILY -> "نمودار روند روزانه ساعات کاری در طول ماه"
                            },
                            description = "برای مشاهده نمودارهای هفتگی و ماهانه، خروجی PDF فارسی، اکسل و بازیابی فایل‌ها به نسخه حرفه‌ای ارتقا دهید.",
                            onUpgradeClick = onOpenProUpgrade,
                        )
                    } else {
                        ChartTypeSelectorRow(
                            selectedType = proChartType,
                            availableTypes = KarbanChartType.entries,
                            isProUnlocked = true,
                            onSelectType = { picked ->
                                proChartType = picked
                                if (periodView == ReportPeriodView.MONTHLY) {
                                    onUpdateChartStyle { it.copy(breakdownChartType = picked.name) }
                                } else {
                                    onUpdateChartStyle { it.copy(workTrendChartType = picked.name) }
                                }
                            },
                            onLockedClick = onOpenProUpgrade,
                            testTagPrefix = "reports_pro_chart_type",
                        )

                        when (periodView) {
                            ReportPeriodView.DAILY -> {
                                KarbanUnifiedChart(
                                    chartType = proChartType,
                                    points = dailyTrend.map { pt ->
                                        ChartDataPoint(
                                            label = pt.day.toString(),
                                            primaryValue = pt.workMinutes.toFloat(),
                                            secondaryValue = pt.overtimeMinutes.toFloat(),
                                            valueLabel = PersianFormatters.formatDurationCompact(pt.workMinutes),
                                            secondaryLabel = if (pt.overtimeMinutes > 0) "+${PersianFormatters.formatDurationCompact(pt.overtimeMinutes)}" else "",
                                        )
                                    },
                                    primaryLegend = "کارکرد روزانه",
                                    secondaryLegend = "اضافه‌کاری",
                                    primaryColor = colors.chartWork,
                                    secondaryColor = colors.chartOvertime,
                                    chartStyle = uiState.settings.chartStyle,
                                    isProUnlocked = true,
                                    chartTitle = "روند روزانه کارکرد و اضافه‌کاری",
                                    periodLabel = periodTitle,
                                    unitLabel = "ساعت و دقیقه",
                                    testTagPrefix = "reports_pro_daily_chart",
                                )
                            }
                            ReportPeriodView.WEEKLY -> {
                                KarbanUnifiedChart(
                                    chartType = proChartType,
                                    points = weeklyStats.mapIndexed { i, w ->
                                        ChartDataPoint(
                                            label = "هفته ${i + 1}",
                                            primaryValue = w.totalWorkMinutes.toFloat(),
                                            secondaryValue = w.totalOvertimeMinutes.toFloat(),
                                            valueLabel = PersianFormatters.formatDurationCompact(w.totalWorkMinutes),
                                            secondaryLabel = if (w.totalOvertimeMinutes > 0) "+${PersianFormatters.formatDurationCompact(w.totalOvertimeMinutes)}" else "",
                                        )
                                    },
                                    primaryLegend = "کارکرد هفتگی",
                                    secondaryLegend = "اضافه‌کاری",
                                    primaryColor = colors.chartWork,
                                    secondaryColor = colors.chartOvertime,
                                    chartStyle = uiState.settings.chartStyle,
                                    isProUnlocked = true,
                                    chartTitle = "تحلیل هفتگی حضور و اضافه‌کاری",
                                    periodLabel = periodTitle,
                                    unitLabel = "ساعت و دقیقه",
                                    testTagPrefix = "reports_pro_weekly_chart",
                                )
                                HorizontalDivider(color = colors.outlineVariant)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    weeklyStats.forEach { week ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.surfaceVariant)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = week.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.onSurface,
                                                )
                                                Text(
                                                    text = "حضور: ${PersianFormatters.toPersianDigits(week.attendanceDays)} روز • تاخیر: ${PersianFormatters.formatDurationCompact(week.totalLatenessMinutes)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = PersianFormatters.formatDurationCompact(week.totalWorkMinutes),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.chartWork,
                                                )
                                                if (week.totalOvertimeMinutes > 0) {
                                                    Text(
                                                        text = "+${PersianFormatters.formatDurationCompact(week.totalOvertimeMinutes)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.chartOvertime,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            ReportPeriodView.MONTHLY -> {
                                KarbanUnifiedChart(
                                    chartType = proChartType,
                                    points = listOf(
                                        ChartDataPoint("کارکرد", summary.totalWorkMinutes.toFloat(), 0f, PersianFormatters.formatDurationCompact(summary.totalWorkMinutes), colorOverride = colors.chartWork),
                                        ChartDataPoint("اضافه", summary.totalOvertimeMinutes.toFloat(), 0f, PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes), colorOverride = colors.chartOvertime),
                                        ChartDataPoint("کسری", summary.totalShortageMinutes.toFloat(), 0f, PersianFormatters.formatDurationCompact(summary.totalShortageMinutes), colorOverride = colors.chartShortage),
                                        ChartDataPoint("تاخیر", summary.totalLatenessMinutes.toFloat(), 0f, PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes), colorOverride = colors.chartLateness),
                                    ),
                                    primaryLegend = "مقایسه ساعت‌های ماه",
                                    secondaryLegend = "اضافه‌کاری",
                                    primaryColor = colors.chartWork,
                                    secondaryColor = colors.chartOvertime,
                                    chartStyle = uiState.settings.chartStyle,
                                    isProUnlocked = true,
                                    centerSummaryTitle = "مجموع ماه",
                                    centerSummaryValue = PersianFormatters.formatDurationCompact(summary.totalWorkMinutes),
                                    chartTitle = "تفکیک و مقایسه شاخص‌های ماه",
                                    periodLabel = periodTitle,
                                    unitLabel = "ساعت و دقیقه",
                                    testTagPrefix = "reports_pro_monthly_chart",
                                )
                            }
                        }
                    }
                }
            }
        }

        // Monthly Aggregate Stats (Independently Collapsible)
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.REPORTS_AGGREGATE,
                title = "آمار تجمیعی ماه",
                subtitle = "${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز حضور • ${PersianFormatters.formatDurationCompact(summary.totalWorkMinutes)} کارکرد",
                collapsedSummary = "کارکرد ${PersianFormatters.formatDurationCompact(summary.totalWorkMinutes)} • اضافه ${PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes)}",
                icon = Icons.Filled.Summarize,
                isExpanded = CardCollapseIds.REPORTS_AGGREGATE !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.REPORTS_AGGREGATE) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                    Row(modifier = Modifier.fillMaxWidth()) {
                        AggregateStatCell(
                            label = "مجموع کارکرد",
                            value = PersianFormatters.formatDurationCompact(summary.totalWorkMinutes),
                            accent = colors.chartWork,
                            modifier = Modifier.weight(1f),
                        )
                        AggregateStatCell(
                            label = "اضافه‌کاری",
                            value = PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes),
                            accent = colors.chartOvertime,
                            modifier = Modifier.weight(1f),
                        )
                        AggregateStatCell(
                            label = "کسری کار",
                            value = PersianFormatters.formatDurationCompact(summary.totalShortageMinutes),
                            accent = colors.chartShortage,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant),
                    ) {
                        if (hasBarValues) {
                            if (workFrac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(workFrac)
                                        .fillMaxHeight()
                                        .background(colors.chartWork),
                                )
                            }
                            if (otFrac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(otFrac)
                                        .fillMaxHeight()
                                        .background(colors.chartOvertime),
                                )
                            }
                            if (shFrac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(shFrac)
                                        .fillMaxHeight()
                                        .background(colors.chartShortage),
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReportKeyValueRow(
                            "مجموع تاخیر ورود",
                            PersianFormatters.formatDurationWords(summary.totalLatenessMinutes),
                            colors.chartLateness,
                        )
                        ReportKeyValueRow(
                            "روزهای حضور کاری",
                            "${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز",
                            colors.chartWork,
                        )
                        ReportKeyValueRow(
                            "روزهای غیبت (موجه / غیرموجه)",
                            "${PersianFormatters.toPersianDigits(summary.totalAbsenceDays())} روز (${PersianFormatters.toPersianDigits(summary.authorizedAbsenceDays)} / ${PersianFormatters.toPersianDigits(summary.unauthorizedAbsenceDays)})",
                            colors.chartAbsence,
                        )
                        ReportKeyValueRow(
                            "مرخصی استحقاقی",
                            "${PersianFormatters.toPersianDigits(summary.annualLeaveDays)} روز",
                            colors.chartLeave,
                        )
                        ReportKeyValueRow(
                            "مرخصی استعلاجی",
                            "${PersianFormatters.toPersianDigits(summary.medicalLeaveDays)} روز",
                            colors.chartLeave,
                        )
                        ReportKeyValueRow(
                            "مجموع مرخصی ساعتی",
                            PersianFormatters.formatDurationWords(summary.hourlyLeaveMinutes),
                            colors.chartLeave,
                        )
                        ReportKeyValueRow(
                            "ماموریت کاری",
                            "${PersianFormatters.toPersianDigits(summary.businessTripDays)} روز",
                            colors.chartMission,
                        )
                    }

                    HorizontalDivider(color = colors.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "نمودار مقایسه ساعات $periodTitle",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                        )
                        WorkTrendBarChart(
                            entries = listOf(
                                ChartBarEntry("کارکرد", summary.totalWorkMinutes),
                                ChartBarEntry("اضافه", summary.totalOvertimeMinutes),
                                ChartBarEntry("کسری", summary.totalShortageMinutes),
                                ChartBarEntry("تاخیر", summary.totalLatenessMinutes),
                            ),
                            primaryColor = colors.chartWork,
                            secondaryColor = colors.chartOvertime,
                            primaryLegend = "ساعت‌های ثبت‌شده ماه",
                            secondaryLegend = "اضافه‌کاری",
                            isProUnlocked = false,
                            testTagPrefix = "reports_free_chart",
                        )
                    }
                }
            }
        }

        // Filter Chips & Filtered Records (Independently Collapsible)
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.REPORTS_RECORDS,
                title = "جزئیات ثبت‌های روزانه",
                subtitle = "${PersianFormatters.toPersianDigits(filteredRecords.size)} مورد نمایش‌داده‌شده",
                collapsedSummary = "${PersianFormatters.toPersianDigits(summary.records.size)} ثبت در $periodTitle",
                icon = Icons.Filled.ListAlt,
                isExpanded = CardCollapseIds.REPORTS_RECORDS !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.REPORTS_RECORDS) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReportFilter.entries.forEach { opt ->
                            val active = activeFilter == opt
                            Surface(
                                color = if (active) colors.primaryContainer else colors.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) colors.primary else colors.outlineVariant,
                                ),
                                modifier = Modifier
                                    .height(40.dp)
                                    .clickable { activeFilter = opt },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                ) {
                                    Text(
                                        text = opt.labelFa,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) colors.onPrimaryContainer else colors.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    if (filteredRecords.isEmpty()) {
                        Surface(
                            color = colors.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "در این ماه رکوردی مطابق فیلتر انتخاب‌شده وجود ندارد.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            filteredRecords.forEach { record ->
                                AttendanceRecordCard(
                                    record = record,
                                    dateFormat = uiState.settings.dateFormat,
                                    onEdit = { onEditRecord(record) },
                                    onDeleteRequest = { pendingDelete = record },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AggregateStatCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKarbanColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}

@Composable
internal fun ReportKeyValueRow(
    label: String,
    value: String,
    accent: Color,
) {
    val colors = LocalKarbanColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}
