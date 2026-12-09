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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.calculation.SalaryCalculator
import com.example.domain.jalali.IranianHolidaysCatalog
import com.example.domain.jalali.JALALI_MONTH_NAMES
import com.example.domain.jalali.JALALI_WEEKDAY_SHORT_NAMES
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySnapshot
import com.example.ui.components.AttendanceRecordCard
import com.example.ui.components.CollapsibleSectionCard
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.MiniMetricChip
import com.example.ui.components.getRecordAccentColor
import com.example.ui.state.CalendarUiState
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import com.example.ui.theme.SemanticColors
import kotlin.math.ceil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    uiState: CalendarUiState,
    collapsedCards: Set<String>,
    salarySnapshots: List<SalarySnapshot> = emptyList(),
    onToggleCardCollapsed: (String) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoToday: () -> Unit,
    onSelectDate: (JalaliDate) -> Unit,
    onToggleCustomHoliday: (JalaliDate) -> Unit,
    onAddAttendanceForDate: (JalaliDate) -> Unit,
    onAddManualForDate: (JalaliDate) -> Unit = { onAddAttendanceForDate(it) },
    onAddLeaveForDate: (JalaliDate) -> Unit,
    onEditRecord: (AttendanceRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    var pendingDelete by remember { mutableStateOf<AttendanceRecord?>(null) }

    val recordsByDate = remember(uiState.monthRecords) {
        uiState.monthRecords.groupBy { it.date.key }
    }

    val daysCount = JalaliDate.daysInMonth(uiState.year, uiState.month)
    val firstDayOfWeek = JalaliDate(uiState.year, uiState.month, 1).persianDayOfWeek()
    val rows = ceil((firstDayOfWeek + daysCount) / 7.0).toInt()

    val monthHolidaysMap = remember(uiState.year, uiState.month, uiState.customHolidays, daysCount) {
        (1..daysCount).associateWith { dayNum ->
            val d = JalaliDate(uiState.year, uiState.month, dayNum)
            val customTitle = uiState.customHolidays[d.key]?.title
            IranianHolidaysCatalog.evaluateDay(d, customTitle)
        }
    }

    val selectedDayRecords = recordsByDate[uiState.selectedDate.key].orEmpty()
    val selectedDayWorkNet = selectedDayRecords
        .filter { it.recordType == RecordType.WORK }
        .sumOf { maxOf(0, it.netMinutes) }
    val selectedDayOvertime = selectedDayRecords
        .filter { it.recordType == RecordType.WORK }
        .sumOf { maxOf(0, it.overtimeMinutes) }
    val selectedDayShortage = selectedDayRecords
        .filter { it.recordType == RecordType.WORK }
        .sumOf { maxOf(0, it.shortageMinutes) }
    val selectedDayManualCount = selectedDayRecords.count { it.isManualEntry }
    val selectedDayEarnings = remember(uiState.selectedDate, selectedDayRecords, salarySnapshots, uiState.settings.salary) {
        SalaryCalculator.calculateDayEarnings(
            date = uiState.selectedDate,
            dayRecords = selectedDayRecords,
            snapshots = salarySnapshots,
            fallbackSettings = uiState.settings.salary,
        )
    }

    val selectedCustomHoliday = uiState.customHolidays[uiState.selectedDate.key]
    val selectedHolidayStatus = remember(uiState.selectedDate, selectedCustomHoliday) {
        IranianHolidaysCatalog.evaluateDay(uiState.selectedDate, selectedCustomHoliday?.title)
    }

    val isSelectedNonWorking = uiState.settings.isNonWorkingDay(
        uiState.selectedDate,
        selectedHolidayStatus.isHolidayOverall,
    )
    val reqMins = uiState.settings.requiredMinutesForDay(
        uiState.selectedDate,
        selectedHolidayStatus.isHolidayOverall,
    )

    val statusText = when {
        selectedHolidayStatus.isOfficialHoliday -> "تعطیل رسمی تقویم ایران"
        selectedCustomHoliday != null -> "تعطیل ثبت‌شده (${selectedCustomHoliday.title})"
        selectedHolidayStatus.isFriday -> "جمعه (تعطیل پایان هفته)"
        isSelectedNonWorking -> "روز تعطیل پایان هفته"
        else -> "روز کاری عادی • ساعت موظف: ${PersianFormatters.formatDurationWords(reqMins)}"
    }

    val deleteCandidate = pendingDelete
    if (deleteCandidate != null) {
        ConfirmActionDialog(
            title = "حذف رکورد",
            message = "آیا از حذف این مورد در تاریخ ${deleteCandidate.date.format(uiState.settings.dateFormat)} مطمئن هستید؟",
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
        // Month Switcher & Jalali Grid Card (Independently Collapsible)
        item {
            val monthHeaderTitle = "${JALALI_MONTH_NAMES[uiState.month - 1]} ${PersianFormatters.toPersianDigits(uiState.year)}"
            CollapsibleSectionCard(
                cardId = CardCollapseIds.CALENDAR_GRID,
                title = "تقویم $monthHeaderTitle",
                subtitle = "${PersianFormatters.toPersianDigits(uiState.monthRecords.size)} رکورد در این ماه",
                collapsedSummary = "نمای ماهانه $monthHeaderTitle (برای باز کردن ضربه بزنید)",
                icon = Icons.Filled.CalendarMonth,
                isExpanded = CardCollapseIds.CALENDAR_GRID !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.CALENDAR_GRID) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onPrevMonth,
                            modifier = Modifier.testTag("calendar_prev_month"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                contentDescription = "ماه قبل",
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${JALALI_MONTH_NAMES[uiState.month - 1]} ${PersianFormatters.toPersianDigits(uiState.year)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                            TextButton(onClick = onGoToday) {
                                Text(
                                    text = "بازگشت به امروز",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.primary,
                                )
                            }
                        }
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier.testTag("calendar_next_month"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                contentDescription = "ماه بعد",
                            )
                        }
                    }

                    // Weekday Headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        JALALI_WEEKDAY_SHORT_NAMES.forEachIndexed { idx, label ->
                            val isWeekendHeader = idx == 6 || idx in uiState.settings.weekendDays
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isWeekendHeader) SemanticColors.Holiday else colors.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Calendar Grid
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (row in 0 until rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                for (col in 0 until 7) {
                                    val cellIndex = row * 7 + col
                                    val dayNum = cellIndex - firstDayOfWeek + 1
                                    if (dayNum !in 1..daysCount) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    } else {
                                        val date = JalaliDate(uiState.year, uiState.month, dayNum)
                                        val dayRecords = recordsByDate[date.key].orEmpty()
                                        val hasManual = dayRecords.any { it.isManualEntry }
                                        val holidayStatus = monthHolidaysMap[dayNum]
                                            ?: IranianHolidaysCatalog.evaluateDay(date, null)
                                        val isConfiguredNonWorking = uiState.settings.isNonWorkingDay(
                                            date,
                                            holidayStatus.isHolidayOverall,
                                        )
                                        val isSelected = date == uiState.selectedDate
                                        val isToday = date == uiState.today
                                        val isHolidayVisual =
                                            holidayStatus.isFriday || holidayStatus.isHolidayOverall || isConfiguredNonWorking
                                        val hasOccasionOnly = !isHolidayVisual && holidayStatus.occasions.isNotEmpty()

                                        val bgColor = when {
                                            isSelected -> colors.primary
                                            dayRecords.any { it.recordType == RecordType.WORK } ->
                                                SemanticColors.Work.copy(alpha = 0.14f)
                                            dayRecords.any { it.recordType.countsAsAbsenceDay } ->
                                                SemanticColors.Absence.copy(alpha = 0.14f)
                                            dayRecords.any { it.recordType.isLeaveType } ->
                                                SemanticColors.Leave.copy(alpha = 0.14f)
                                            dayRecords.any { it.recordType == RecordType.BUSINESS_TRIP } ->
                                                SemanticColors.Mission.copy(alpha = 0.14f)
                                            holidayStatus.isOfficialHoliday || holidayStatus.isCustomHoliday ->
                                                SemanticColors.Holiday.copy(alpha = 0.15f)
                                            holidayStatus.isFriday || isConfiguredNonWorking ->
                                                SemanticColors.Holiday.copy(alpha = 0.08f)
                                            hasOccasionOnly ->
                                                SemanticColors.Shortage.copy(alpha = 0.09f)
                                            else -> Color.Transparent
                                        }

                                        val textColor = when {
                                            isSelected -> colors.onPrimary
                                            isHolidayVisual -> SemanticColors.Holiday
                                            else -> colors.onSurface
                                        }

                                        val cellCorner = maxOf(8.dp, appearance.buttonCorner - 2.dp)
                                        val borderMod = when {
                                            isToday && !isSelected -> Modifier.border(
                                                1.5.dp,
                                                colors.secondary,
                                                RoundedCornerShape(cellCorner),
                                            )
                                            (holidayStatus.isOfficialHoliday || holidayStatus.isCustomHoliday) && !isSelected ->
                                                Modifier.border(
                                                    1.dp,
                                                    SemanticColors.Holiday.copy(alpha = 0.4f),
                                                    RoundedCornerShape(cellCorner),
                                                )
                                            else -> Modifier
                                        }

                                        val distinctTypes = dayRecords.map { it.recordType }.distinct().take(2)

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(0.95f)
                                                .clip(RoundedCornerShape(cellCorner))
                                                .background(bgColor)
                                                .then(borderMod)
                                                .clickable { onSelectDate(date) }
                                                .padding(vertical = 3.dp),
                                        ) {
                                            Text(
                                                text = PersianFormatters.toPersianDigits(dayNum),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isSelected || isToday || holidayStatus.isOfficialHoliday) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Medium
                                                },
                                                color = textColor,
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.height(6.dp),
                                            ) {
                                                distinctTypes.forEach { rt ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSelected) Color.White else getRecordAccentColor(rt)
                                                            ),
                                                    )
                                                }
                                                if (hasManual) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(RoundedCornerShape(1.dp))
                                                            .background(
                                                                if (isSelected) Color.White else colors.secondary
                                                            ),
                                                    )
                                                }
                                                if (holidayStatus.occasions.isNotEmpty() && distinctTypes.size < 2 && !hasManual) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                when {
                                                                    isSelected -> Color.White
                                                                    holidayStatus.isOfficialHoliday -> SemanticColors.Holiday
                                                                    else -> SemanticColors.Shortage
                                                                }
                                                            ),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Legend Row
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CalendarLegendItem("حضور", SemanticColors.Work)
                        CalendarLegendItem("ثبت دستی", colors.secondary)
                        CalendarLegendItem("مرخصی", SemanticColors.Leave)
                        CalendarLegendItem("غیبت", SemanticColors.Absence)
                        CalendarLegendItem("ماموریت", SemanticColors.Mission)
                        CalendarLegendItem("جمعه / تعطیل رسمی", SemanticColors.Holiday)
                        CalendarLegendItem("مناسبت", SemanticColors.Shortage)
                    }
                }
            }
        }

        // Selected Date Panel & Day Records (Independently Collapsible)
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.CALENDAR_SELECTED_DAY,
                title = uiState.selectedDate.format(uiState.settings.dateFormat),
                subtitle = statusText,
                collapsedSummary = "${PersianFormatters.toPersianDigits(selectedDayRecords.size)} ثبت در این تاریخ",
                icon = Icons.Filled.EventAvailable,
                isExpanded = CardCollapseIds.CALENDAR_SELECTED_DAY !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.CALENDAR_SELECTED_DAY) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.selectedDate.format(uiState.settings.dateFormat),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelectedNonWorking || selectedHolidayStatus.isFriday) {
                                    SemanticColors.Holiday
                                } else {
                                    colors.onSurfaceVariant
                                },
                            )
                        }

                        OutlinedButton(
                            onClick = { onToggleCustomHoliday(uiState.selectedDate) },
                            shape = RoundedCornerShape(appearance.buttonCorner),
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.testTag("calendar_toggle_custom_holiday"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EventAvailable,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = if (selectedCustomHoliday != null) "لغو تعطیلی" else "ثبت تعطیلی",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primary,
                            )
                        }
                    }

                    if (selectedDayRecords.isNotEmpty()) {
                        Surface(
                            color = colors.surfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    MiniMetricChip(
                                        label = "کارکرد: ${PersianFormatters.formatDurationCompact(selectedDayWorkNet)}",
                                        color = SemanticColors.Work,
                                    )
                                    if (selectedDayOvertime > 0) {
                                        MiniMetricChip(
                                            label = "اضافه: ${PersianFormatters.formatDurationCompact(selectedDayOvertime)}",
                                            color = SemanticColors.Overtime,
                                        )
                                    }
                                    if (selectedDayShortage > 0) {
                                        MiniMetricChip(
                                            label = "کسری: ${PersianFormatters.formatDurationCompact(selectedDayShortage)}",
                                            color = SemanticColors.Shortage,
                                        )
                                    }
                                    if (selectedDayManualCount > 0) {
                                        MiniMetricChip(
                                            label = "ثبت دستی: ${PersianFormatters.toPersianDigits(selectedDayManualCount)}",
                                            color = colors.secondary,
                                        )
                                    }
                                }
                                if (selectedDayEarnings.hasSalaryConfigured && selectedDayEarnings.totalEarnings > 0L) {
                                    Text(
                                        text = "برآورد درآمد این روز (تخمینی): ${SalaryCalculator.formatCurrencyFa(selectedDayEarnings.totalEarnings, uiState.settings.salary.currencyLabel)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.primary,
                                    )
                                }
                            }
                        }
                    }

                    if (selectedHolidayStatus.occasions.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selectedHolidayStatus.isOfficialHoliday) {
                                        SemanticColors.Holiday.copy(alpha = 0.09f)
                                    } else {
                                        colors.surfaceVariant
                                    }
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = if (selectedHolidayStatus.isOfficialHoliday) {
                                        SemanticColors.Holiday
                                    } else {
                                        SemanticColors.Shortage
                                    },
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "مناسبت‌های این روز",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                )
                            }
                            selectedHolidayStatus.occasions.forEach { occ ->
                                Column {
                                    Text(
                                        text = "• ${occ.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (occ.isPublicHoliday) SemanticColors.Holiday else colors.onSurface,
                                    )
                                    Text(
                                        text = occ.category.labelFa +
                                            if (occ.isLunarCalendarDerived) " — تطبیق تقویم قمری" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onAddAttendanceForDate(uiState.selectedDate) },
                            shape = RoundedCornerShape(appearance.buttonCorner),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("calendar_add_attendance_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("ثبت حضور", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onAddManualForDate(uiState.selectedDate) },
                            shape = RoundedCornerShape(appearance.buttonCorner),
                            border = BorderStroke(1.dp, colors.secondary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("calendar_add_manual_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EditNote,
                                contentDescription = null,
                                tint = colors.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("ثبت دستی", color = colors.secondary, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = { onAddLeaveForDate(uiState.selectedDate) },
                            shape = RoundedCornerShape(appearance.buttonCorner),
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("calendar_add_leave_button"),
                        ) {
                            Text("مرخصی / غیبت / ماموریت", color = colors.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (selectedDayRecords.isEmpty()) {
                        Surface(
                            color = colors.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "برای این تاریخ رکوردی ثبت نشده است.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            selectedDayRecords.forEach { record ->
                                AttendanceRecordCard(
                                    record = record,
                                    dateFormat = uiState.settings.dateFormat,
                                    showDateHeader = false,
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
private fun CalendarLegendItem(label: String, color: Color) {
    val colors = LocalKarbanColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
    }
}
