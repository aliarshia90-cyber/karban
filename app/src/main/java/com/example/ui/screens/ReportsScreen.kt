package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.RecordType
import com.example.ui.ReportsUiState
import com.example.ui.components.AttendanceRecordCard
import com.example.ui.components.ChartBarEntry
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProFeatureLockedCard
import com.example.ui.components.WorkTrendBarChart
import com.example.ui.theme.karbanAppearance
import com.example.ui.theme.karbanColors

private enum class ReportFilter(val label: String) {
    ALL("همه"),
    WORK("حضور"),
    LEAVE("مرخصی"),
    ABSENCE("غیبت"),
    MISSION("ماموریت")
}

private enum class ReportPeriodView(val label: String) {
    MONTHLY("ماهانه"),
    WEEKLY("هفتگی"),
    DAILY("روزانه")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    uiState: ReportsUiState,
    isProUnlocked: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoCurrentMonth: () -> Unit,
    onExportCsv: (MonthlyReportSummary) -> Unit,
    onExportPdf: (MonthlyReportSummary, String) -> Unit,
    onExportExcel: (MonthlyReportSummary, String) -> Unit,
    onRequestImportFile: () -> Unit,
    onOpenProUpgrade: () -> Unit,
    onEditRecord: (AttendanceRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(ReportFilter.ALL) }
    var periodView by remember { mutableStateOf(ReportPeriodView.MONTHLY) }
    var pendingDelete by remember { mutableStateOf<AttendanceRecord?>(null) }

    pendingDelete?.let { target ->
        ConfirmActionDialog(
            title = "حذف رکورد",
            message = "آیا از حذف ثبت تاریخ ${target.date.format(uiState.settings.dateFormat)} مطمئن هستید؟",
            onConfirm = {
                onDeleteRecord(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    val colors = MaterialTheme.karbanColors
    val appearance = MaterialTheme.karbanAppearance
    val summary = uiState.summary
    val periodTitle = "${JalaliDate.MONTH_NAMES[uiState.month - 1]} ${PersianFormatters.toPersianDigits(uiState.year)}"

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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reports_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(if (appearance.compactCards) 10.dp else 14.dp)
    ) {
        // Month Switcher + Exports & Import
        item {
            Card(
                shape = RoundedCornerShape(appearance.cardCornerDp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(appearance.cardPaddingDp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPrevMonth,
                            modifier = Modifier.testTag("reports_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "ماه قبل"
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "گزارش $periodTitle",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = onGoCurrentMonth,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("ماه جاری", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier.testTag("reports_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "ماه بعد"
                            )
                        }
                    }

                    // Free CSV Export
                    Button(
                        onClick = { onExportCsv(summary) },
                        shape = RoundedCornerShape(appearance.buttonCornerDp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("خروجی گزارش ماهانه (CSV)")
                    }

                    // Pro Export & Import Row (visible to Free users with lock prompt; functional for Pro)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onExportPdf(summary, periodTitle) },
                            shape = RoundedCornerShape(appearance.buttonCornerDp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("export_pdf_button")
                        ) {
                            Icon(
                                imageVector = if (isProUnlocked) Icons.Outlined.PictureAsPdf else Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = if (isProUnlocked) MaterialTheme.colorScheme.primary else colors.proGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onExportExcel(summary, periodTitle) },
                            shape = RoundedCornerShape(appearance.buttonCornerDp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("export_excel_button")
                        ) {
                            Icon(
                                imageVector = if (isProUnlocked) Icons.Outlined.TableChart else Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = if (isProUnlocked) MaterialTheme.colorScheme.primary else colors.proGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("اکسل", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRequestImportFile,
                            shape = RoundedCornerShape(appearance.buttonCornerDp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("import_report_button")
                        ) {
                            Icon(
                                imageVector = if (isProUnlocked) Icons.Outlined.UploadFile else Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = if (isProUnlocked) MaterialTheme.colorScheme.primary else colors.proGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("وارد کردن", maxLines = 1)
                        }
                    }

                    if (!isProUnlocked) {
                        Text(
                            text = "خروجی PDF فارسی، فایل اکسل و وارد کردن گزارش‌ها با فعال‌سازی نسخه حرفه‌ای باز می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.proGold
                        )
                    }
                }
            }
        }

        // Pro Segmented Daily / Weekly / Monthly Selector & Charts
        item {
            Card(
                shape = RoundedCornerShape(appearance.cardCornerDp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(appearance.cardPaddingDp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "آمار و نمودار تحلیلی (هفتگی و ماهانه)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        ProBadgeChip(label = if (isProUnlocked) "فعال" else "Pro")
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ReportPeriodView.entries.forEachIndexed { idx, pv ->
                            SegmentedButton(
                                selected = periodView == pv,
                                onClick = { periodView = pv },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = ReportPeriodView.entries.size
                                ),
                                modifier = Modifier.testTag("report_period_${pv.name}")
                            ) {
                                Text(pv.label)
                            }
                        }
                    }

                    if (!isProUnlocked) {
                        val previewTitle = when (periodView) {
                            ReportPeriodView.MONTHLY -> "نمودار مقایسه‌ای کارکرد، اضافه‌کاری، کسری و تاخیر ماهانه"
                            ReportPeriodView.WEEKLY -> "نمودار و تفکیک هفتگی حضور، کارکرد و اضافه‌کاری"
                            ReportPeriodView.DAILY -> "نمودار روند روزانه ساعات کاری در طول ماه"
                        }
                        ProFeatureLockedCard(
                            title = previewTitle,
                            description = "برای مشاهده نمودارهای هفتگی و ماهانه، خروجی PDF فارسی، اکسل و بازیابی فایل‌ها به نسخه حرفه‌ای ارتقا دهید.",
                            onUpgradeClick = onOpenProUpgrade,
                            modifier = Modifier.testTag("reports_pro_locked_card")
                        )
                    } else {
                        when (periodView) {
                            ReportPeriodView.DAILY -> {
                                val entries = dailyTrend.map { pt ->
                                    ChartBarEntry(
                                        label = pt.day.toString(),
                                        primaryMinutes = pt.workMinutes,
                                        secondaryMinutes = pt.overtimeMinutes
                                    )
                                }
                                WorkTrendBarChart(
                                    entries = entries,
                                    primaryColor = colors.chartWork,
                                    secondaryColor = colors.chartOvertime,
                                    primaryLegend = "کارکرد روزانه",
                                    secondaryLegend = "اضافه‌کاری"
                                )
                            }
                            ReportPeriodView.WEEKLY -> {
                                val entries = weeklyStats.mapIndexed { i, w ->
                                    ChartBarEntry(
                                        label = "هفته ${i + 1}",
                                        primaryMinutes = w.totalWorkMinutes,
                                        secondaryMinutes = w.totalOvertimeMinutes
                                    )
                                }
                                WorkTrendBarChart(
                                    entries = entries,
                                    primaryColor = colors.chartWork,
                                    secondaryColor = colors.chartOvertime,
                                    primaryLegend = "کارکرد هفتگی",
                                    secondaryLegend = "اضافه‌کاری"
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                weeklyStats.forEach { week ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = week.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "حضور: ${PersianFormatters.toPersianDigits(week.attendanceDays)} روز • تاخیر: ${PersianFormatters.formatDurationCompact(week.totalLatenessMinutes)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = PersianFormatters.formatDurationCompact(week.totalWorkMinutes),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.chartWork
                                                )
                                                if (week.totalOvertimeMinutes > 0) {
                                                    Text(
                                                        text = "+${PersianFormatters.formatDurationCompact(week.totalOvertimeMinutes)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.chartOvertime
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            ReportPeriodView.MONTHLY -> {
                                val entries = listOf(
                                    ChartBarEntry("کارکرد", summary.totalWorkMinutes),
                                    ChartBarEntry("اضافه", summary.totalOvertimeMinutes),
                                    ChartBarEntry("کسری", summary.totalShortageMinutes),
                                    ChartBarEntry("تاخیر", summary.totalLatenessMinutes)
                                )
                                WorkTrendBarChart(
                                    entries = entries,
                                    primaryColor = colors.chartWork,
                                    secondaryColor = colors.chartOvertime,
                                    primaryLegend = "مقایسه ساعت‌های ماه",
                                    secondaryLegend = "اضافه‌کاری"
                                )
                            }
                        }
                    }
                }
            }
        }

        // Monthly Hours & Visual Proportion Bar (Available to Free & Pro)
        item {
            Card(
                shape = RoundedCornerShape(appearance.cardCornerDp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(appearance.cardPaddingDp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "آمار تجمیعی ماه",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryStatTile(
                            label = "مجموع کارکرد",
                            value = PersianFormatters.formatDurationCompact(summary.totalWorkMinutes),
                            color = colors.chartWork
                        )
                        SummaryStatTile(
                            label = "اضافه‌کاری",
                            value = PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes),
                            color = colors.chartOvertime
                        )
                        SummaryStatTile(
                            label = "کسری کار",
                            value = PersianFormatters.formatDurationCompact(summary.totalShortageMinutes),
                            color = colors.chartShortage
                        )
                    }

                    // Visual Canvas proportion bar
                    val totalBar = (summary.totalWorkMinutes + summary.totalOvertimeMinutes + summary.totalShortageMinutes)
                        .coerceAtLeast(1)
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                    ) {
                        drawRoundRect(
                            color = trackColor,
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        val w = size.width
                        val h = size.height
                        if (summary.totalWorkMinutes + summary.totalOvertimeMinutes + summary.totalShortageMinutes > 0) {
                            val workW = (summary.totalWorkMinutes.toFloat() / totalBar) * w
                            val otW = (summary.totalOvertimeMinutes.toFloat() / totalBar) * w
                            val shW = (summary.totalShortageMinutes.toFloat() / totalBar) * w
                            var x = 0f
                            if (workW > 0f) {
                                drawRect(color = colors.chartWork, topLeft = Offset(x, 0f), size = Size(workW, h))
                                x += workW
                            }
                            if (otW > 0f) {
                                drawRect(color = colors.chartOvertime, topLeft = Offset(x, 0f), size = Size(otW, h))
                                x += otW
                            }
                            if (shW > 0f) {
                                drawRect(color = colors.chartShortage, topLeft = Offset(x, 0f), size = Size(shW, h))
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    ReportKeyValueRow(
                        label = "مجموع تاخیر ورود",
                        value = PersianFormatters.formatDurationWords(summary.totalLatenessMinutes),
                        accent = colors.chartLateness
                    )
                    ReportKeyValueRow(
                        label = "روزهای حضور کاری",
                        value = "${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز",
                        accent = colors.chartWork
                    )
                    ReportKeyValueRow(
                        label = "روزهای غیبت (موجه / غیرموجه)",
                        value = "${PersianFormatters.toPersianDigits(summary.totalAbsenceDays)} روز (${PersianFormatters.toPersianDigits(summary.authorizedAbsenceDays)} / ${PersianFormatters.toPersianDigits(summary.unauthorizedAbsenceDays)})",
                        accent = colors.chartAbsence
                    )
                    ReportKeyValueRow(
                        label = "مرخصی استحقاقی",
                        value = "${PersianFormatters.toPersianDigits(summary.annualLeaveDays)} روز",
                        accent = colors.chartLeave
                    )
                    ReportKeyValueRow(
                        label = "مرخصی استعلاجی",
                        value = "${PersianFormatters.toPersianDigits(summary.medicalLeaveDays)} روز",
                        accent = colors.chartLeave
                    )
                    ReportKeyValueRow(
                        label = "مجموع مرخصی ساعتی",
                        value = PersianFormatters.formatDurationWords(summary.hourlyLeaveMinutes),
                        accent = colors.chartLeave
                    )
                    ReportKeyValueRow(
                        label = "ماموریت کاری",
                        value = "${PersianFormatters.toPersianDigits(summary.businessTripDays)} روز",
                        accent = colors.chartMission
                    )
                }
            }
        }

        // Daily Details Header + Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "جزئیات ثبت‌های روزانه",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReportFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("report_filter_${filter.name}")
                        )
                    }
                }
            }
        }

        if (filteredRecords.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(appearance.cardCornerDp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "در این ماه رکوردی مطابق فیلتر انتخاب‌شده وجود ندارد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredRecords, key = { it.id }) { record ->
                AttendanceRecordCard(
                    record = record,
                    dateFormat = uiState.settings.dateFormat,
                    onEdit = { onEditRecord(record) },
                    onDeleteRequest = { pendingDelete = record }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun ReportKeyValueRow(
    label: String,
    value: String,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}
