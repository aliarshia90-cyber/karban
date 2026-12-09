package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.calculation.SalaryCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.SalarySettings
import com.example.domain.model.SalarySnapshot
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.KarbanThemedCardSurface
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SalarySettingsSectionCard(
    salarySettings: SalarySettings,
    salarySnapshots: List<SalarySnapshot>,
    today: JalaliDate,
    dateFormat: JalaliDateFormat,
    onSaveSalarySettings: (SalarySettings, JalaliDate, String) -> Unit,
    onDeleteSnapshot: (Long) -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current

    var baseSalaryText by remember(salarySettings.monthlyBaseSalary) {
        mutableStateOf(
            if (salarySettings.monthlyBaseSalary > 0L) salarySettings.monthlyBaseSalary.toString() else "",
        )
    }
    var standardHoursText by remember(salarySettings.standardMonthlyHours) {
        mutableStateOf(salarySettings.standardMonthlyHours.toString())
    }
    var multiplierText by remember(salarySettings.overtimeMultiplier) {
        mutableStateOf(salarySettings.overtimeMultiplier.toString())
    }
    var currencyLabel by remember(salarySettings.currencyLabel) {
        mutableStateOf(salarySettings.currencyLabel.ifBlank { "تومان" })
    }
    var effectiveDate by remember(today.year, today.month) {
        mutableStateOf(JalaliDate(today.year, today.month, 1))
    }
    var noteText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var snapshotToDelete by remember { mutableStateOf<SalarySnapshot?>(null) }

    LaunchedEffect(salarySettings) {
        if (salarySettings.monthlyBaseSalary > 0L && baseSalaryText.isBlank()) {
            baseSalaryText = salarySettings.monthlyBaseSalary.toString()
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDate = effectiveDate,
            onConfirm = { picked ->
                effectiveDate = picked
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }

    snapshotToDelete?.let { target ->
        ConfirmActionDialog(
            title = "حذف سابقه حقوق دوره",
            message = "آیا از حذف تاریخچه حقوق از تاریخ «${target.effectiveFromDateKey}» مطمئن هستید؟ محاسبه برآوردی آن بازه ممکن است تغییر کند.",
            confirmText = "حذف سابقه",
            onConfirm = {
                onDeleteSnapshot(target.id)
                snapshotToDelete = null
            },
            onDismiss = { snapshotToDelete = null },
        )
    }

    val normalizedSalaryStr = PersianFormatters.toLatinDigits(baseSalaryText).replace(",", "").replace("٬", "").trim()
    val parsedBase = normalizedSalaryStr.toLongOrNull()
    val normalizedHoursStr = PersianFormatters.toEnglishDigits(standardHoursText).trim()
    val parsedHours = normalizedHoursStr.toIntOrNull()
    val normalizedMultStr = PersianFormatters.toEnglishDigits(multiplierText).replace("٫", ".").replace(",", ".").trim()
    val parsedMult = normalizedMultStr.toDoubleOrNull()

    val previewRegularRate = if (parsedBase != null && parsedBase > 0L && parsedHours != null && parsedHours in 1..744) {
        SalaryCalculator.regularHourlyRate(parsedBase, parsedHours)
    } else {
        0.0
    }
    val previewOvertimeRate = if (previewRegularRate > 0.0 && parsedMult != null && !parsedMult.isNaN() && parsedMult >= 1.0) {
        SalaryCalculator.overtimeHourlyRate(previewRegularRate, parsedMult)
    } else {
        0.0
    }

    KarbanThemedCardSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_settings_card"),
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Payments,
                    contentDescription = null,
                    tint = colors.secondary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "حقوق پایه و برآورد درآمد (رایگان)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                    modifier = Modifier.weight(1f),
                )
            }

            Surface(
                color = colors.secondaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "مقادیر نمایش‌داده‌شده برآورد تقریبی بر پایه حقوق پایه (بدون مزایا و پاداش) هستند. با ثبت تاریخ اجرا، دوره‌های قبلی بدون تغییر باقی می‌مانند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp),
                )
            }

            OutlinedTextField(
                value = baseSalaryText,
                onValueChange = { input ->
                    val cleaned = PersianFormatters.toEnglishDigits(input).filter { it.isDigit() }
                    baseSalaryText = cleaned.take(12)
                    validationError = null
                },
                label = { Text("حقوق پایه ماهانه (${currencyLabel.ifBlank { "تومان" }} - بدون مزایا)") },
                placeholder = { Text("مثلاً 18000000") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salary_base_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = standardHoursText,
                    onValueChange = { input ->
                        val cleaned = PersianFormatters.toEnglishDigits(input).filter { it.isDigit() }
                        standardHoursText = cleaned.take(3)
                        validationError = null
                    },
                    label = { Text("ساعات موظف ماه") },
                    placeholder = { Text("220") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("salary_hours_input"),
                )
                OutlinedTextField(
                    value = multiplierText,
                    onValueChange = { input ->
                        val cleaned = PersianFormatters.toEnglishDigits(input)
                            .replace("٫", ".")
                            .replace(",", ".")
                            .filter { it.isDigit() || it == '.' }
                        multiplierText = cleaned.take(5)
                        validationError = null
                    },
                    label = { Text("ضریب اضافه‌کاری") },
                    placeholder = { Text("1.4") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("salary_multiplier_input"),
                )
            }

            // Currency chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("تومان", "ریال").forEach { unit ->
                    val selected = currencyLabel == unit
                    Surface(
                        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { currencyLabel = unit },
                    ) {
                        Text(
                            text = "واحد: $unit",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            // Effective date selector so historical snapshots stay accurate
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "تاریخ شروع اعمال این نرخ (برای حفظ محاسبات دوره‌های قبلی):",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("salary_effective_date_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = effectiveDate.format(dateFormat),
                            color = colors.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Surface(
                        color = colors.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { effectiveDate = JalaliDate(today.year, today.month, 1) },
                    ) {
                        Text(
                            text = "اول ماه",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        )
                    }
                    Surface(
                        color = colors.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { effectiveDate = today },
                    ) {
                        Text(
                            text = "امروز",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it.take(80) },
                label = { Text("توضیح دوره (اختیاری، مثلاً افزایش حقوق ۱۴۰۴)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // Live hourly rate preview
            Surface(
                color = colors.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salary_rate_preview_box"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "پیش‌نمایش برآورد نرخ ساعتی:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                    Text(
                        text = "• نرخ هر ساعت عادی (تخمینی): ${
                            if (previewRegularRate > 0.0) {
                                SalaryCalculator.formatCurrencyFa(previewRegularRate.roundToLong(), currencyLabel)
                            } else {
                                "ثبت نشده"
                            }
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "• نرخ هر ساعت اضافه‌کاری (تخمینی): ${
                            if (previewOvertimeRate > 0.0) {
                                SalaryCalculator.formatCurrencyFa(previewOvertimeRate.roundToLong(), currencyLabel)
                            } else {
                                "ثبت نشده"
                            }
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            validationError?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("salary_validation_error"),
                )
            }

            Button(
                onClick = {
                    val base = if (normalizedSalaryStr.isEmpty()) 0L else parsedBase
                    val hours = parsedHours
                    val mult = parsedMult
                    when {
                        base == null -> validationError = "مبلغ حقوق پایه معتبر نیست."
                        hours == null -> validationError = "ساعات موظف ماهانه باید عددی صحیح باشد."
                        mult == null -> validationError = "ضریب اضافه‌کاری معتبر نیست (مثلاً ۱.۴)."
                        else -> {
                            val check = SalaryCalculator.validateInputs(base, hours, mult)
                            if (!check.isValid) {
                                validationError = check.errorMessage
                            } else {
                                validationError = null
                                onSaveSalarySettings(
                                    SalarySettings(
                                        monthlyBaseSalary = base,
                                        standardMonthlyHours = hours,
                                        overtimeMultiplier = mult,
                                        currencyLabel = currencyLabel.ifBlank { "تومان" },
                                    ),
                                    effectiveDate,
                                    noteText.trim(),
                                )
                                noteText = ""
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(appearance.buttonCorner),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("salary_save_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("ذخیره تنظیمات حقوق و ثبت در تاریخچه", fontWeight = FontWeight.Bold)
            }

            if (salarySnapshots.isNotEmpty()) {
                HorizontalDivider(color = colors.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "تاریخچه نرخ حقوق دوره‌ها (${PersianFormatters.toPersianDigits(salarySnapshots.size)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("salary_snapshots_list"),
                ) {
                    salarySnapshots
                        .sortedWith(
                            compareByDescending<SalarySnapshot> { it.effectiveEpochDay }
                                .thenByDescending { it.createdAt },
                        )
                        .forEach { snap ->
                            val regRate = SalaryCalculator.regularHourlyRate(
                                snap.monthlyBaseSalary,
                                snap.standardMonthlyHours,
                            ).roundToLong()
                            val otRate = SalaryCalculator.overtimeHourlyRate(
                                SalaryCalculator.regularHourlyRate(snap.monthlyBaseSalary, snap.standardMonthlyHours),
                                snap.overtimeMultiplier,
                            ).roundToLong()

                            Surface(
                                color = colors.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "از تاریخ ${PersianFormatters.toPersianDigits(snap.effectiveFromDateKey)} • ${
                                                SalaryCalculator.formatCurrencyFa(snap.monthlyBaseSalary, currencyLabel)
                                            }",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSurface,
                                        )
                                        Text(
                                            text = "موظف ${PersianFormatters.toPersianDigits(snap.standardMonthlyHours)} ساعت • ضریب ${
                                                PersianFormatters.toPersianDigits(snap.overtimeMultiplier.toString())
                                            } | عادی ${SalaryCalculator.formatCurrencyFa(regRate, currencyLabel)} • اضافه‌کار ${
                                                SalaryCalculator.formatCurrencyFa(otRate, currencyLabel)
                                            }",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                        if (snap.note.isNotBlank()) {
                                            Text(
                                                text = snap.note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.secondary,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { snapshotToDelete = snap },
                                        modifier = Modifier.testTag("delete_salary_snapshot_${snap.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "حذف سابقه حقوق",
                                            tint = colors.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                }
            }
        }
    }
}
