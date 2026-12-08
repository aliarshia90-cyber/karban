package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.IranianHolidaysCatalog
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomHoliday
import com.example.domain.model.RecordType
import com.example.domain.model.WorkSettings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.PersianTimePickerDialog
import com.example.ui.components.getRecordAccentColor
import com.example.ui.components.getRecordIcon
import com.example.ui.theme.LocalKarbanColors
import com.example.ui.theme.SemanticColors

private val LEAVE_AND_OTHER_TYPES = listOf(
    RecordType.ANNUAL_LEAVE,
    RecordType.MEDICAL_LEAVE,
    RecordType.HOURLY_LEAVE,
    RecordType.AUTHORIZED_ABSENCE,
    RecordType.UNAUTHORIZED_ABSENCE,
    RecordType.BUSINESS_TRIP,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordEditorScreen(
    existingRecord: AttendanceRecord?,
    initialDate: JalaliDate,
    initialIsLeaveMode: Boolean,
    settings: WorkSettings,
    customHolidays: Map<String, CustomHoliday>,
    onSave: (AttendanceRecord) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val colors = LocalKarbanColors.current

    var selectedDate by remember { mutableStateOf(existingRecord?.date ?: initialDate) }
    var selectedType by remember {
        mutableStateOf(
            existingRecord?.recordType
                ?: if (initialIsLeaveMode) RecordType.ANNUAL_LEAVE else RecordType.WORK
        )
    }
    var arrivalMinutes by remember { mutableIntStateOf(existingRecord?.arrivalMinutes ?: (8 * 60)) }
    var departureMinutes by remember {
        mutableIntStateOf(existingRecord?.departureMinutes ?: (16 * 60 + 30))
    }
    var breakMinutesText by remember {
        mutableStateOf((existingRecord?.breakMinutes ?: 30).toString())
    }
    var isOvernight by remember { mutableStateOf(existingRecord?.isOvernight ?: false) }
    var leaveHoursText by remember {
        mutableStateOf(((existingRecord?.leaveMinutes ?: 120) / 60).toString())
    }
    var leaveMinsText by remember {
        mutableStateOf(((existingRecord?.leaveMinutes ?: 120) % 60).toString())
    }
    var isManualOverride by remember { mutableStateOf(existingRecord?.isManualOverride ?: false) }
    var manualNetText by remember { mutableStateOf((existingRecord?.netMinutes ?: 480).toString()) }
    var manualOvertimeText by remember {
        mutableStateOf((existingRecord?.overtimeMinutes ?: 0).toString())
    }
    var manualShortageText by remember {
        mutableStateOf((existingRecord?.shortageMinutes ?: 0).toString())
    }
    var notes by remember { mutableStateOf(existingRecord?.notes ?: "") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showArrivalPicker by remember { mutableStateOf(false) }
    var showDeparturePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val holidayStatus = remember(selectedDate, customHolidays) {
        IranianHolidaysCatalog.evaluateDay(selectedDate, customHolidays[selectedDate.key]?.title)
    }

    val breakMinutes = PersianFormatters.toLatinDigits(breakMinutesText).trim().toIntOrNull() ?: -1

    val calc = remember(
        selectedDate,
        arrivalMinutes,
        departureMinutes,
        breakMinutes,
        isOvernight,
        holidayStatus.isHolidayOverall,
        settings,
    ) {
        WorkCalculator.calculateWorkMetrics(
            date = selectedDate,
            arrivalMinutes = arrivalMinutes,
            departureMinutes = departureMinutes,
            breakMinutes = breakMinutes,
            isOvernight = isOvernight,
            isCustomHoliday = holidayStatus.isHolidayOverall,
            settings = settings,
        )
    }

    LaunchedEffect(calc.netMinutes, calc.overtimeMinutes, calc.shortageMinutes, calc.isValid, isManualOverride) {
        if (!isManualOverride && calc.isValid) {
            manualNetText = calc.netMinutes.toString()
            manualOvertimeText = calc.overtimeMinutes.toString()
            manualShortageText = calc.shortageMinutes.toString()
        }
    }

    val isWorkTab = selectedType == RecordType.WORK
    val leaveH = PersianFormatters.toLatinDigits(leaveHoursText).trim().toIntOrNull() ?: 0
    val leaveM = PersianFormatters.toLatinDigits(leaveMinsText).trim().toIntOrNull() ?: 0
    val hourlyLeaveTotalMins = leaveH * 60 + leaveM

    fun parseNonNeg(valStr: String): Int? {
        val trimmed = PersianFormatters.toLatinDigits(valStr).trim()
        if (trimmed.isEmpty() || !trimmed.all { it in '0'..'9' }) return null
        return trimmed.toIntOrNull()
    }

    val canSave = when (selectedType) {
        RecordType.WORK -> if (isManualOverride) {
            parseNonNeg(manualNetText) != null &&
                parseNonNeg(manualOvertimeText) != null &&
                parseNonNeg(manualShortageText) != null &&
                breakMinutes >= 0
        } else {
            calc.isValid
        }
        RecordType.HOURLY_LEAVE -> hourlyLeaveTotalMins in 1..1440
        else -> true
    }

    fun handleSave() {
        val now = System.currentTimeMillis()
        if (selectedType == RecordType.WORK) {
            val finalNet = if (isManualOverride) (parseNonNeg(manualNetText) ?: calc.netMinutes) else calc.netMinutes
            val finalOt = if (isManualOverride) (parseNonNeg(manualOvertimeText) ?: calc.overtimeMinutes) else calc.overtimeMinutes
            val finalSh = if (isManualOverride) (parseNonNeg(manualShortageText) ?: calc.shortageMinutes) else calc.shortageMinutes

            onSave(
                AttendanceRecord(
                    id = existingRecord?.id ?: 0L,
                    date = selectedDate,
                    recordType = RecordType.WORK,
                    arrivalMinutes = arrivalMinutes,
                    departureMinutes = departureMinutes,
                    breakMinutes = maxOf(0, breakMinutes),
                    isOvernight = isOvernight,
                    leaveMinutes = 0,
                    netMinutes = maxOf(0, finalNet),
                    overtimeMinutes = maxOf(0, finalOt),
                    shortageMinutes = maxOf(0, finalSh),
                    isManualOverride = isManualOverride,
                    notes = notes.trim(),
                    isDemoData = existingRecord?.isDemoData ?: false,
                    createdAt = existingRecord?.createdAt ?: now,
                    updatedAt = now,
                )
            )
        } else {
            onSave(
                AttendanceRecord(
                    id = existingRecord?.id ?: 0L,
                    date = selectedDate,
                    recordType = selectedType,
                    arrivalMinutes = null,
                    departureMinutes = null,
                    breakMinutes = 0,
                    isOvernight = false,
                    leaveMinutes = if (selectedType == RecordType.HOURLY_LEAVE) hourlyLeaveTotalMins else 0,
                    netMinutes = 0,
                    overtimeMinutes = 0,
                    shortageMinutes = 0,
                    isManualOverride = false,
                    notes = notes.trim(),
                    isDemoData = existingRecord?.isDemoData ?: false,
                    createdAt = existingRecord?.createdAt ?: now,
                    updatedAt = now,
                )
            )
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDate = selectedDate,
            onConfirm = { d ->
                selectedDate = d
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
    if (showArrivalPicker) {
        PersianTimePickerDialog(
            title = "ساعت ورود",
            initialMinutes = arrivalMinutes,
            onConfirm = { m ->
                arrivalMinutes = m
                showArrivalPicker = false
            },
            onDismiss = { showArrivalPicker = false },
        )
    }
    if (showDeparturePicker) {
        PersianTimePickerDialog(
            title = "ساعت خروج",
            initialMinutes = departureMinutes,
            onConfirm = { m ->
                departureMinutes = m
                showDeparturePicker = false
            },
            onDismiss = { showDeparturePicker = false },
        )
    }
    if (showDeleteConfirm && existingRecord != null) {
        ConfirmActionDialog(
            title = "حذف رکورد",
            message = "آیا از حذف این رکورد مطمئن هستید؟",
            onConfirm = {
                showDeleteConfirm = false
                onDelete(existingRecord.id)
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.onSurface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                },
                title = {
                    Text(
                        text = if (existingRecord == null) "ثبت جدید" else "ویرایش رکورد",
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    if (existingRecord != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("editor_top_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "حذف رکورد",
                                tint = colors.error,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Jalali Date Selector
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                        .testTag("editor_date_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = null,
                                tint = colors.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = "تاریخ شمسی",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                                Text(
                                    text = selectedDate.format(settings.dateFormat),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                )
                            }
                        }
                        Text(
                            text = "تغییر تاریخ",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.secondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // Segmented Work vs Leave/Absence/Mission
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isWorkTab) colors.primary else Color.Transparent)
                            .clickable { selectedType = RecordType.WORK }
                            .testTag("editor_tab_work"),
                    ) {
                        Text(
                            text = "حضور کاری",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isWorkTab) colors.onPrimary else colors.onSurfaceVariant,
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!isWorkTab) colors.primary else Color.Transparent)
                            .clickable {
                                if (selectedType == RecordType.WORK) {
                                    selectedType = RecordType.ANNUAL_LEAVE
                                }
                            }
                            .testTag("editor_tab_leave"),
                    ) {
                        Text(
                            text = "مرخصی / غیبت / ماموریت",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!isWorkTab) colors.onPrimary else colors.onSurfaceVariant,
                        )
                    }
                }

                if (isWorkTab) {
                    // Time Pickers & Break
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    color = colors.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showArrivalPicker = true }
                                        .testTag("editor_arrival_picker"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(
                                                text = "ساعت ورود",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                            Text(
                                                text = PersianFormatters.formatTimeOfDay(arrivalMinutes),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSurface,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = colors.secondary,
                                        )
                                    }
                                }

                                Surface(
                                    color = colors.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showDeparturePicker = true }
                                        .testTag("editor_departure_picker"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(
                                                text = "ساعت خروج",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                            Text(
                                                text = PersianFormatters.formatTimeOfDay(departureMinutes),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSurface,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = colors.secondary,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NightsStay,
                                        contentDescription = null,
                                        tint = colors.secondary,
                                    )
                                    Column {
                                        Text(
                                            text = "شیفت شبانه (عبور از نیمه‌شب)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface,
                                        )
                                        Text(
                                            text = "ساعت خروج مربوط به بامداد روز بعد است",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                                Switch(
                                    checked = isOvernight,
                                    onCheckedChange = { isOvernight = it },
                                    modifier = Modifier.testTag("editor_overnight_switch"),
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "مدت استراحت (دقیقه)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(0, 15, 30, 45, 60).forEach { preset ->
                                        val active = breakMinutes == preset
                                        Surface(
                                            color = if (active) colors.primaryContainer else colors.surfaceVariant,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (active) colors.primary else Color.Transparent,
                                            ),
                                            modifier = Modifier
                                                .height(40.dp)
                                                .clickable { breakMinutesText = preset.toString() },
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                            ) {
                                                Text(
                                                    text = "${PersianFormatters.toPersianDigits(preset)} دق",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (active) colors.onPrimaryContainer else colors.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = breakMinutesText,
                                    onValueChange = { breakMinutesText = it.take(3) },
                                    label = { Text("مدت استراحت به دقیقه") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    // Live Calculation Preview
                    Surface(
                        color = if (calc.isValid) colors.surface else colors.errorContainer,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (!calc.isValid) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.Error, contentDescription = null, tint = colors.error)
                                    Text(
                                        text = calc.errorMessage ?: "مقادیر نامعتبر",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onErrorContainer,
                                    )
                                }
                            } else {
                                Text(
                                    text = "محاسبه خودکار ساعات کاری",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                )
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    CalcStatCell(
                                        "موظف روز",
                                        PersianFormatters.formatDurationCompact(calc.requiredMinutes),
                                        colors.primary,
                                        Modifier.weight(1f),
                                    )
                                    CalcStatCell(
                                        "کارکرد خالص",
                                        PersianFormatters.formatDurationCompact(calc.netMinutes),
                                        SemanticColors.Work,
                                        Modifier.weight(1f),
                                    )
                                    CalcStatCell(
                                        "اضافه‌کاری",
                                        PersianFormatters.formatDurationCompact(calc.overtimeMinutes),
                                        SemanticColors.Overtime,
                                        Modifier.weight(1f),
                                    )
                                    CalcStatCell(
                                        "کسری کار",
                                        PersianFormatters.formatDurationCompact(calc.shortageMinutes),
                                        SemanticColors.Shortage,
                                        Modifier.weight(1f),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.EditNote,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text("اصلاح دستی مقادیر (به دقیقه)", style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(
                                    checked = isManualOverride,
                                    onCheckedChange = { isManualOverride = it },
                                    modifier = Modifier.testTag("editor_manual_override_switch"),
                                )
                            }

                            if (isManualOverride) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedTextField(
                                        value = manualNetText,
                                        onValueChange = { manualNetText = it.take(4) },
                                        label = { Text("کارکرد (دق)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = manualOvertimeText,
                                        onValueChange = { manualOvertimeText = it.take(4) },
                                        label = { Text("اضافه (دق)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = manualShortageText,
                                        onValueChange = { manualShortageText = it.take(4) },
                                        label = { Text("کسری (دق)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "انتخاب نوع مرخصی، غیبت یا ماموریت",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LEAVE_AND_OTHER_TYPES.forEach { rt ->
                                    val active = selectedType == rt
                                    val accent = getRecordAccentColor(rt)
                                    Surface(
                                        color = if (active) accent.copy(alpha = 0.14f) else colors.surfaceVariant,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, if (active) accent else Color.Transparent),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .clickable { selectedType = rt },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                        ) {
                                            Icon(
                                                imageVector = getRecordIcon(rt),
                                                contentDescription = null,
                                                tint = if (active) accent else colors.onSurface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = rt.titleFa,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (active) accent else colors.onSurface,
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedType == RecordType.HOURLY_LEAVE) {
                                Text("مدت مرخصی ساعتی", style = MaterialTheme.typography.titleSmall)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedTextField(
                                        value = leaveHoursText,
                                        onValueChange = { leaveHoursText = it.take(2) },
                                        label = { Text("ساعت") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = leaveMinsText,
                                        onValueChange = { leaveMinsText = it.take(2) },
                                        label = { Text("دقیقه") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (hourlyLeaveTotalMins <= 0) {
                                    Text(
                                        text = "مدت مرخصی ساعتی باید بیشتر از ۰ دقیقه باشد.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.error,
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceVariant)
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = "یادآوری: مرخصی‌ها، غیبت‌ها و ماموریت‌ها به صورت مجزا گزارش‌گیری می‌شوند و در جمع ساعات کارکرد واقعی محاسبه نمی‌گردند.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Daily Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت روزانه (اختیاری)") },
                    placeholder = { Text("توضیحات تکمیلی درباره کارکرد، مرخصی یا ماموریت...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = ::handleSave,
                    enabled = canSave,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("editor_save_button"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (existingRecord == null) "ذخیره رکورد" else "ثبت تغییرات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (existingRecord != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("editor_delete_button"),
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("حذف این رکورد", color = colors.error, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun CalcStatCell(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKarbanColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}
