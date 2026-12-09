package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.calculation.PayrollCalculator
import com.example.domain.calculation.SalaryCalculator
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AnnualLegalWageProfile
import com.example.domain.model.DeductionCalculationMode
import com.example.domain.model.DeductionItemType
import com.example.domain.model.DeductionPercentageBasis
import com.example.domain.model.EarningItemType
import com.example.domain.model.PayrollCalculationMode
import com.example.domain.model.PayrollDeductionLine
import com.example.domain.model.PayrollEarningLine
import com.example.domain.model.PayrollEmployeeSettings
import com.example.domain.payroll.AnnualLegalWageCatalog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.theme.LocalKarbanColors

private fun cleanDigits(raw: String): String =
    PersianFormatters.toEnglishDigits(raw).filter { it.isDigit() }

private fun cleanDecimal(raw: String): String =
    PersianFormatters.toEnglishDigits(raw)
        .replace("٫", ".")
        .replace(",", ".")
        .filter { it.isDigit() || it == '.' }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PayrollEarningEditDialog(
    line: PayrollEarningLine,
    currencyLabel: String,
    annualProfile: AnnualLegalWageProfile,
    onConfirm: (PayrollEarningLine, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    var enabled by remember(line) { mutableStateOf(line.enabled) }
    var mode by remember(line) { mutableStateOf(line.mode) }
    var isInsurable by remember(line) { mutableStateOf(line.isInsurable) }
    var amountText by remember(line) {
        val initial = if (line.manualInputAmount > 0L) line.manualInputAmount else line.amount
        mutableStateOf(if (initial > 0L) initial.toString() else "")
    }
    var hoursText by remember(line) {
        mutableStateOf(if (line.hours > 0.0) line.hours.toString() else "")
    }
    var useAttendanceOt by remember(line) { mutableStateOf(line.useAttendanceOvertime) }
    var childrenText by remember(line) { mutableStateOf(line.childrenCount.toString()) }
    var noteText by remember(line) { mutableStateOf(line.note) }
    var saveAsFixedSetting by remember(line) {
        mutableStateOf(line.mode == PayrollCalculationMode.FIXED)
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val perChildAmount = remember(annualProfile, currencyLabel) {
        AnnualLegalWageCatalog.rialToCurrency(annualProfile.childAllowancePerChildRial, currencyLabel)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = colors.surface,
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 640.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "ویرایش ${line.type.titleFa}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("فعال در حقوق این ماه", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        modifier = Modifier.testTag("earning_dialog_enabled_switch"),
                    )
                }

                Text("نوع محاسبه:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PayrollCalculationMode.entries.forEach { m ->
                        val active = mode == m
                        Surface(
                            color = if (active) colors.primaryContainer else colors.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = if (active) BorderStroke(1.dp, colors.primary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    mode = m
                                    saveAsFixedSetting = m == PayrollCalculationMode.FIXED
                                    errorMsg = null
                                }
                                .testTag("earning_mode_${m.name.lowercase()}"),
                        ) {
                            Box(
                                contentAlignment = androidx.compose.ui.Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = m.titleFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) colors.onPrimaryContainer else colors.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                if (line.type == EarningItemType.OVERTIME && mode == PayrollCalculationMode.COMPUTED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "استفاده خودکار از تردد ماه",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = useAttendanceOt,
                            onCheckedChange = { useAttendanceOt = it },
                        )
                    }
                    if (!useAttendanceOt) {
                        OutlinedTextField(
                            value = hoursText,
                            onValueChange = {
                                hoursText = cleanDecimal(it).take(6)
                                errorMsg = null
                            },
                            label = { Text("ساعات اضافه‌کاری ماهانه") },
                            placeholder = { Text("مثلاً 12.5") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("earning_dialog_hours_input"),
                        )
                    }
                } else if (line.type == EarningItemType.CHILD_ALLOWANCE && mode == PayrollCalculationMode.COMPUTED) {
                    OutlinedTextField(
                        value = childrenText,
                        onValueChange = {
                            childrenText = cleanDigits(it).take(2)
                            errorMsg = null
                        },
                        label = { Text("تعداد فرزندان مشمول") },
                        supportingText = {
                            val c = childrenText.toIntOrNull() ?: 0
                            Text("هر فرزند: ${SalaryCalculator.formatCurrencyFa(perChildAmount, currencyLabel)} • جمع: ${SalaryCalculator.formatCurrencyFa(c.toLong() * perChildAmount, currencyLabel)}")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("earning_dialog_children_input"),
                    )
                }

                val showManualAmount = mode != PayrollCalculationMode.COMPUTED ||
                    (line.type != EarningItemType.OVERTIME && line.type != EarningItemType.CHILD_ALLOWANCE &&
                        line.type != EarningItemType.WORKER_VOUCHER && line.type != EarningItemType.HOUSING_ALLOWANCE) ||
                    (line.type == EarningItemType.BONUS || line.type == EarningItemType.OTHER_EARNINGS)

                if (showManualAmount || line.isManuallyEdited) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = cleanDigits(it).take(13)
                            errorMsg = null
                        },
                        label = { Text("مبلغ ($currencyLabel)") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("earning_dialog_amount_input"),
                    )
                } else {
                    Text(
                        text = line.formulaExplanationFa.ifBlank { "محاسبه خودکار بر اساس نرخ قانونی و حضور" },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondary,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("مشمول بیمه تأمین اجتماعی", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = if (line.type.defaultInsurable) "مطابق قانون مشمول بیمه است" else "به‌صورت پیش‌فرض معاف از بیمه است",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Switch(checked = isInsurable, onCheckedChange = { isInsurable = it })
                }

                if (mode == PayrollCalculationMode.FIXED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "ذخیره برای ماه‌های آینده (تنظیمات ثابت)",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = saveAsFixedSetting, onCheckedChange = { saveAsFixedSetting = it })
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(120) },
                    label = { Text("یادداشت اختیاری") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                errorMsg?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("انصراف", color = colors.primary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val parsedAmount = if (amountText.isBlank()) 0L else amountText.toLongOrNull()
                            val amountCheck = PayrollCalculator.validateMonetaryAmount(parsedAmount)
                            if (!amountCheck.isValid) {
                                errorMsg = amountCheck.errorMessage
                                return@Button
                            }
                            val parsedHours = if (hoursText.isBlank()) 0.0 else hoursText.toDoubleOrNull()
                            val hoursCheck = PayrollCalculator.validateHours(parsedHours)
                            if (!hoursCheck.isValid) {
                                errorMsg = hoursCheck.errorMessage
                                return@Button
                            }
                            val parsedChildren = if (childrenText.isBlank()) 0 else childrenText.toIntOrNull()
                            val childCheck = PayrollCalculator.validateChildrenCount(parsedChildren)
                            if (!childCheck.isValid) {
                                errorMsg = childCheck.errorMessage
                                return@Button
                            }

                            val manualChanged = mode != PayrollCalculationMode.COMPUTED ||
                                (line.type == EarningItemType.OVERTIME && !useAttendanceOt) ||
                                line.type == EarningItemType.CHILD_ALLOWANCE ||
                                line.type == EarningItemType.GROCERY_ALLOWANCE ||
                                line.type == EarningItemType.SUPPLEMENTAL_SUBSIDY ||
                                line.type == EarningItemType.BONUS ||
                                line.type == EarningItemType.MISSION_ALLOWANCE ||
                                line.type == EarningItemType.OTHER_EARNINGS

                            val updated = line.copy(
                                enabled = enabled,
                                mode = mode,
                                manualInputAmount = parsedAmount ?: 0L,
                                amount = parsedAmount ?: 0L,
                                hours = parsedHours ?: 0.0,
                                useAttendanceOvertime = useAttendanceOt,
                                childrenCount = parsedChildren ?: 0,
                                isInsurable = isInsurable,
                                isManuallyEdited = manualChanged,
                                note = noteText.trim(),
                            )
                            onConfirm(updated, saveAsFixedSetting)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                        modifier = Modifier.testTag("earning_dialog_confirm_button"),
                    ) {
                        Text("اعمال در این ماه", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PayrollDeductionEditDialog(
    line: PayrollDeductionLine,
    currencyLabel: String,
    prorateBaseEnabled: Boolean,
    onConfirm: (PayrollDeductionLine, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    var enabled by remember(line) { mutableStateOf(line.enabled) }
    var mode by remember(line) { mutableStateOf(line.mode) }
    var amountText by remember(line) {
        val initial = if (line.manualInputAmount > 0L) line.manualInputAmount else line.amount
        mutableStateOf(if (initial > 0L) initial.toString() else "")
    }
    var pctText by remember(line) {
        mutableStateOf(if (line.percentage > 0.0) line.percentage.toString() else "")
    }
    var pctBasis by remember(line) { mutableStateOf(line.percentageBasis) }
    var useAttendanceAbs by remember(line) { mutableStateOf(line.useAttendanceAbsence) }
    var absentDaysText by remember(line) { mutableStateOf(line.absentDays.toString()) }
    var absentHoursText by remember(line) {
        mutableStateOf(if (line.absentHours > 0.0) line.absentHours.toString() else "")
    }
    var noteText by remember(line) { mutableStateOf(line.note) }
    var saveAsFixed by remember(line) { mutableStateOf(line.mode == DeductionCalculationMode.FIXED) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = colors.surface,
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 640.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "ویرایش ${line.type.titleFa}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("فعال در کسورات ماه", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                Text("نوع محاسبه:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DeductionCalculationMode.entries.chunked(3).forEach { rowModes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowModes.forEach { m ->
                                val active = mode == m
                                Surface(
                                    color = if (active) colors.primaryContainer else colors.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (active) BorderStroke(1.dp, colors.primary) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            mode = m
                                            saveAsFixed = m == DeductionCalculationMode.FIXED
                                            errorMsg = null
                                        }
                                        .testTag("deduction_mode_${m.name.lowercase()}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = m.titleFa,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (active) colors.onPrimaryContainer else colors.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (mode == DeductionCalculationMode.PERCENTAGE) {
                    OutlinedTextField(
                        value = pctText,
                        onValueChange = {
                            pctText = cleanDecimal(it).take(5)
                            errorMsg = null
                        },
                        label = { Text("درصد کسورات (۰ تا ۱۰۰)") },
                        placeholder = { Text("مثلاً 2") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deduction_dialog_percent_input"),
                    )
                    Text("مبنای درصد:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DeductionPercentageBasis.entries.forEach { b ->
                            val active = pctBasis == b
                            Surface(
                                color = if (active) colors.secondaryContainer else colors.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { pctBasis = b },
                            ) {
                                Text(
                                    text = b.titleFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                } else if (line.type == DeductionItemType.ABSENCE && mode == DeductionCalculationMode.COMPUTED) {
                    if (prorateBaseEnabled) {
                        Surface(
                            color = colors.secondaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = "محاسبه حقوق پایه بر اساس روزهای کارکرد فعال است؛ برای جلوگیری از کسر مضاعف، کسورات غیبت مجدد به‌صورت خودکار صفر در نظر گرفته می‌شود مگر حالت دستی انتخاب شود.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "استفاده از غیبت و کسری تقویم",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = useAttendanceAbs, onCheckedChange = { useAttendanceAbs = it })
                    }
                    if (!useAttendanceAbs) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = absentDaysText,
                                onValueChange = { absentDaysText = cleanDigits(it).take(2) },
                                label = { Text("روز غیبت") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = absentHoursText,
                                onValueChange = { absentHoursText = cleanDecimal(it).take(6) },
                                label = { Text("ساعت غیبت") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else if (mode != DeductionCalculationMode.COMPUTED) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = cleanDigits(it).take(13)
                            errorMsg = null
                        },
                        label = { Text("مبلغ ($currencyLabel)") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deduction_dialog_amount_input"),
                    )
                } else {
                    Text(
                        text = line.formulaExplanationFa.ifBlank { "محاسبه خودکار مطابق نرخ‌های قانونی" },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondary,
                    )
                }

                if (mode == DeductionCalculationMode.FIXED || mode == DeductionCalculationMode.PERCENTAGE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "ذخیره برای ماه‌های آینده",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = saveAsFixed, onCheckedChange = { saveAsFixed = it })
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(120) },
                    label = { Text("یادداشت اختیاری") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                errorMsg?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = colors.error)
                }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("انصراف", color = colors.primary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val parsedAmount = if (amountText.isBlank()) 0L else amountText.toLongOrNull()
                            val amountCheck = PayrollCalculator.validateMonetaryAmount(parsedAmount)
                            if (!amountCheck.isValid) {
                                errorMsg = amountCheck.errorMessage
                                return@Button
                            }
                            val parsedPct = if (pctText.isBlank()) 0.0 else pctText.toDoubleOrNull()
                            val pctCheck = PayrollCalculator.validatePercentage(parsedPct)
                            if (!pctCheck.isValid) {
                                errorMsg = pctCheck.errorMessage
                                return@Button
                            }
                            val parsedDays = (absentDaysText.toIntOrNull() ?: 0).coerceIn(0, 31)
                            val parsedHours = (absentHoursText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 744.0)
                            val manualFlag = mode != DeductionCalculationMode.COMPUTED || !useAttendanceAbs

                            onConfirm(
                                line.copy(
                                    enabled = enabled,
                                    mode = mode,
                                    manualInputAmount = parsedAmount ?: 0L,
                                    amount = parsedAmount ?: 0L,
                                    percentage = parsedPct ?: 0.0,
                                    percentageBasis = pctBasis,
                                    absentDays = parsedDays,
                                    absentHours = parsedHours,
                                    useAttendanceAbsence = useAttendanceAbs,
                                    isManuallyEdited = manualFlag,
                                    note = noteText.trim(),
                                ),
                                saveAsFixed,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                        modifier = Modifier.testTag("deduction_dialog_confirm_button"),
                    ) {
                        Text("اعمال در این ماه", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PayrollEmployeeSettingsDialog(
    settings: PayrollEmployeeSettings,
    onSave: (PayrollEmployeeSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    var employeeName by remember(settings) { mutableStateOf(settings.employeeName) }
    var currencyLabel by remember(settings) { mutableStateOf(settings.currencyLabel.ifBlank { "تومان" }) }
    var fixedBaseText by remember(settings) {
        val v = settings.fixedAmountFor(EarningItemType.BASE_SALARY)
        mutableStateOf(if (v > 0L) v.toString() else "")
    }
    var stdHoursText by remember(settings) { mutableStateOf(settings.standardMonthlyHours.toString()) }
    var otMultText by remember(settings) {
        mutableStateOf(settings.overtimeMultiplierOverride?.toString() ?: "")
    }
    var childrenText by remember(settings) { mutableStateOf(settings.eligibleChildrenCount.toString()) }
    var missionRateText by remember(settings) {
        mutableStateOf(if (settings.dailyMissionRate > 0L) settings.dailyMissionRate.toString() else "")
    }
    var hasSeniority by remember(settings) { mutableStateOf(settings.hasOneYearTenureForSeniority) }
    var isMarried by remember(settings) { mutableStateOf(settings.isMarriedForAllowance) }
    var prorateByAbsence by remember(settings) { mutableStateOf(settings.prorateBaseSalaryByPayableDays) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = colors.surface,
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 640.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("تنظیمات ثابت حقوق کارمند", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                OutlinedTextField(
                    value = employeeName,
                    onValueChange = { employeeName = it.take(60) },
                    label = { Text("نام کارمند / عنوان فیش (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("تومان", "ریال").forEach { unit ->
                        val active = currencyLabel == unit
                        Surface(
                            color = if (active) colors.primaryContainer else colors.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = if (active) BorderStroke(1.dp, colors.primary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { currencyLabel = unit },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = "واحد: $unit",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = fixedBaseText,
                    onValueChange = { fixedBaseText = cleanDigits(it).take(13); errorMsg = null },
                    label = { Text("حقوق پایه ماهانه ($currencyLabel)") },
                    supportingText = { Text("در صورت خالی بودن، از حداقل مزد قانونی سال یا سابقه حقوق استفاده می‌شود") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emp_settings_base_input"),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stdHoursText,
                        onValueChange = { stdHoursText = cleanDigits(it).take(3); errorMsg = null },
                        label = { Text("ساعات موظف") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = otMultText,
                        onValueChange = { otMultText = cleanDecimal(it).take(5); errorMsg = null },
                        label = { Text("ضریب اضافه‌کار") },
                        placeholder = { Text("قانونی") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = childrenText,
                        onValueChange = { childrenText = cleanDigits(it).take(2); errorMsg = null },
                        label = { Text("تعداد فرزند") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = missionRateText,
                        onValueChange = { missionRateText = cleanDigits(it).take(11); errorMsg = null },
                        label = { Text("نرخ روز مأموریت") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("سابقه ۱ سال به بالا (پایه سنوات)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = hasSeniority, onCheckedChange = { hasSeniority = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("مشمول حق تأهل", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = isMarried, onCheckedChange = { isMarried = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("کسر مستقیم غیبت از حقوق پایه", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "در صورت فعال‌بودن، ردیف «غیبت» در کسورات دوباره کسر نمی‌شود",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Switch(checked = prorateByAbsence, onCheckedChange = { prorateByAbsence = it })
                }

                errorMsg?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("بستن", color = colors.primary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val base = if (fixedBaseText.isBlank()) 0L else fixedBaseText.toLongOrNull()
                            val baseCheck = PayrollCalculator.validateMonetaryAmount(base)
                            if (!baseCheck.isValid) { errorMsg = baseCheck.errorMessage; return@Button }

                            val hours = stdHoursText.toIntOrNull()
                            if (hours == null || hours !in 1..744) {
                                errorMsg = "ساعات موظف باید بین ۱ تا ۷۴۴ باشد."
                                return@Button
                            }

                            val mult = if (otMultText.isBlank()) null else otMultText.toDoubleOrNull()
                            if (otMultText.isNotBlank() && (mult == null || mult < 1.0 || mult > 5.0)) {
                                errorMsg = "ضریب اضافه‌کاری باید بین ۱.۰ تا ۵.۰ باشد."
                                return@Button
                            }

                            val children = childrenText.toIntOrNull()
                            val childCheck = PayrollCalculator.validateChildrenCount(children)
                            if (!childCheck.isValid) { errorMsg = childCheck.errorMessage; return@Button }

                            val mission = if (missionRateText.isBlank()) 0L else missionRateText.toLongOrNull()
                            val missionCheck = PayrollCalculator.validateMonetaryAmount(mission)
                            if (!missionCheck.isValid) { errorMsg = missionCheck.errorMessage; return@Button }

                            val nextFixed = settings.fixedEarnings.toMutableMap()
                            if ((base ?: 0L) > 0L) {
                                nextFixed[EarningItemType.BASE_SALARY.name] = base ?: 0L
                            } else {
                                nextFixed.remove(EarningItemType.BASE_SALARY.name)
                            }

                            onSave(
                                settings.copy(
                                    employeeName = employeeName.trim(),
                                    currencyLabel = currencyLabel,
                                    standardMonthlyHours = hours,
                                    overtimeMultiplierOverride = mult,
                                    eligibleChildrenCount = children ?: 0,
                                    dailyMissionRate = mission ?: 0L,
                                    hasOneYearTenureForSeniority = hasSeniority,
                                    isMarriedForAllowance = isMarried,
                                    prorateBaseSalaryByPayableDays = prorateByAbsence,
                                    fixedEarnings = nextFixed,
                                ),
                            )
                        },
                        modifier = Modifier.testTag("emp_settings_save_button"),
                    ) {
                        Text("ذخیره تنظیمات", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnnualLegalRatesDialog(
    initialYear: Int,
    allProfiles: List<AnnualLegalWageProfile>,
    onSaveProfile: (AnnualLegalWageProfile) -> Unit,
    onResetProfile: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    var selectedYear by remember(initialYear) { mutableStateOf(initialYear) }
    var extraYears by remember { mutableStateOf(emptySet<Int>()) }
    val availableYears = remember(allProfiles, extraYears, selectedYear) {
        (allProfiles.map { it.jalaliYear } + extraYears + selectedYear).distinct().sorted()
    }
    val currentProfile = remember(selectedYear, allProfiles) {
        allProfiles.firstOrNull { it.jalaliYear == selectedYear }
            ?: AnnualLegalWageCatalog.defaultProfileForYear(selectedYear)
    }

    var dailyMinText by remember(currentProfile) { mutableStateOf(currentProfile.dailyMinWageRial.toString()) }
    var month30Text by remember(currentProfile) { mutableStateOf(currentProfile.monthlyMinWage30DaysRial.toString()) }
    var month31Text by remember(currentProfile) { mutableStateOf(currentProfile.monthlyMinWage31DaysRial.toString()) }
    var seniorityText by remember(currentProfile) { mutableStateOf(currentProfile.dailySeniorityAllowanceRial.toString()) }
    var foodVoucherText by remember(currentProfile) { mutableStateOf(currentProfile.workerFoodAllowanceRial.toString()) }
    var housingText by remember(currentProfile) { mutableStateOf(currentProfile.housingAllowanceRial.toString()) }
    var childText by remember(currentProfile) { mutableStateOf(currentProfile.childAllowancePerChildRial.toString()) }
    var marriageText by remember(currentProfile) { mutableStateOf(currentProfile.marriageAllowanceRial.toString()) }
    var ssoCapText by remember(currentProfile) { mutableStateOf(currentProfile.ssoMaxDailyWageCapRial.toString()) }
    var otMultText by remember(currentProfile) { mutableStateOf(currentProfile.overtimeMultiplier.toString()) }
    var ssoPctText by remember(currentProfile) { mutableStateOf(currentProfile.ssoEmployeePercent.toString()) }
    var manualConfirmed by remember(currentProfile) { mutableStateOf(!currentProfile.requiresManualConfirmation) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    if (showResetConfirm) {
        ConfirmActionDialog(
            title = "بازگشت به مقادیر قانونی سال ${PersianFormatters.toPersianDigits(selectedYear)}",
            message = "تمام نرخ‌های ویرایش‌شده این سال به مقادیر مصوب پیش‌فرض برگردانده می‌شوند (فیش‌های ذخیره‌شده قبلی بدون تغییر باقی می‌مانند).",
            confirmText = "بازگردانی",
            onConfirm = {
                showResetConfirm = false
                onResetProfile(selectedYear)
            },
            onDismiss = { showResetConfirm = false },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Scaffold(
            containerColor = colors.background,
            topBar = {
                Surface(color = colors.surface, shadowElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("annual_rates_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                        }
                        Icon(
                            imageVector = Icons.Filled.Gavel,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "نرخ‌ها و مبالغ قانونی سالانه",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            },
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "انتخاب سال جلالی:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            availableYears.forEach { yr ->
                                val active = yr == selectedYear
                                Surface(
                                    color = if (active) colors.primaryContainer else colors.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (active) BorderStroke(1.dp, colors.primary) else null,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedYear = yr; validationError = null }
                                        .testTag("annual_year_chip_$yr"),
                                ) {
                                    Text(
                                        text = PersianFormatters.toPersianDigits(yr),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) colors.onPrimaryContainer else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                            val nextYear = (availableYears.maxOrNull() ?: 1405) + 1
                            OutlinedButton(
                                onClick = {
                                    extraYears = extraYears + nextYear
                                    selectedYear = nextYear
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(36.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("سال ${PersianFormatters.toPersianDigits(nextYear)}", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                item {
                    val isWarning = !currentProfile.isVerified || currentProfile.requiresManualConfirmation
                    Surface(
                        color = if (isWarning) colors.error.copy(alpha = 0.1f) else colors.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isWarning) colors.error.copy(alpha = 0.4f) else colors.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("annual_legal_source_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (isWarning) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isWarning) colors.error else colors.secondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (isWarning) {
                                        "نیازمند بررسی و تایید دستی کاربر"
                                    } else {
                                        "بخشنامه رسمی تاییدشده"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isWarning) colors.error else colors.secondary,
                                )
                            }
                            Text(
                                text = "مرجع: ${currentProfile.sourceName}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = "بخشنامه ${currentProfile.circularNumber} • تاریخ صدور: ${currentProfile.circularDateFa} • اجرا: ${currentProfile.effectiveDateFa}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                            )
                            if (currentProfile.notesFa.isNotBlank()) {
                                Text(
                                    text = currentProfile.notesFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            if (isWarning) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                ) {
                                    Text("مقادیر این سال را بررسی و تایید می‌کنم", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = manualConfirmed,
                                        onCheckedChange = { manualConfirmed = it },
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(14.dp)
                                .widthIn(max = 720.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.Info, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "مقادیر ریالی دقیق (ویرایش آن فیش‌های ذخیره‌شده ماه‌های قبل را تغییر نمی‌دهد):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }

                            RialRateField("حداقل مزد روزانه (ریال)", dailyMinText) { dailyMinText = cleanDigits(it).take(12) }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RialRateField("پایه ۳۰ روزه (ریال)", month30Text, Modifier.weight(1f)) { month30Text = cleanDigits(it).take(12) }
                                RialRateField("پایه ۳۱ روزه (ریال)", month31Text, Modifier.weight(1f)) { month31Text = cleanDigits(it).take(12) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RialRateField("پایه سنوات روزانه (ریال)", seniorityText, Modifier.weight(1f)) { seniorityText = cleanDigits(it).take(10) }
                                RialRateField("بن کارگری ماهانه (ریال)", foodVoucherText, Modifier.weight(1f)) { foodVoucherText = cleanDigits(it).take(12) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RialRateField("حق مسکن ماهانه (ریال)", housingText, Modifier.weight(1f)) { housingText = cleanDigits(it).take(12) }
                                RialRateField("حق اولاد هر فرزند (ریال)", childText, Modifier.weight(1f)) { childText = cleanDigits(it).take(12) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RialRateField("حق تأهل ماهانه (ریال)", marriageText, Modifier.weight(1f)) { marriageText = cleanDigits(it).take(12) }
                                RialRateField("سقف دستمزد روزانه بیمه (ریال)", ssoCapText, Modifier.weight(1f)) { ssoCapText = cleanDigits(it).take(12) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = otMultText,
                                    onValueChange = { otMultText = cleanDecimal(it).take(5) },
                                    label = { Text("ضریب اضافه‌کاری") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = ssoPctText,
                                    onValueChange = { ssoPctText = cleanDecimal(it).take(5) },
                                    label = { Text("سهم بیمه کارگر (٪)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            validationError?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error)
                            }

                            HorizontalDivider(color = colors.outlineVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { showResetConfirm = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("annual_rates_reset_button"),
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("بازگشت به مقادیر قانونی سال", maxLines = 1)
                                }

                                Button(
                                    onClick = {
                                        val daily = dailyMinText.toLongOrNull()
                                        val m30 = month30Text.toLongOrNull()
                                        val m31 = month31Text.toLongOrNull()
                                        val sen = seniorityText.toLongOrNull()
                                        val food = foodVoucherText.toLongOrNull()
                                        val hous = housingText.toLongOrNull()
                                        val child = childText.toLongOrNull()
                                        val mar = marriageText.toLongOrNull()
                                        val cap = ssoCapText.toLongOrNull()
                                        val otM = otMultText.toDoubleOrNull()
                                        val ssoP = ssoPctText.toDoubleOrNull()

                                        if (daily == null || m30 == null || m31 == null || sen == null ||
                                            food == null || hous == null || child == null || mar == null || cap == null ||
                                            otM == null || ssoP == null
                                        ) {
                                            validationError = "تمام مقادیر عددی باید به‌صورت معتبر وارد شوند."
                                            return@Button
                                        }
                                        if (otM < 1.0 || otM > 5.0 || ssoP < 0.0 || ssoP > 100.0) {
                                            validationError = "ضریب اضافه‌کاری یا درصد بیمه خارج از بازه مجاز است."
                                            return@Button
                                        }

                                        onSaveProfile(
                                            currentProfile.copy(
                                                jalaliYear = selectedYear,
                                                isCustomized = true,
                                                requiresManualConfirmation = if (!currentProfile.isVerified) !manualConfirmed else false,
                                                dailyMinWageRial = daily,
                                                monthlyMinWage30DaysRial = m30,
                                                monthlyMinWage31DaysRial = m31,
                                                dailySeniorityAllowanceRial = sen,
                                                workerFoodAllowanceRial = food,
                                                housingAllowanceRial = hous,
                                                childAllowancePerChildRial = child,
                                                marriageAllowanceRial = mar,
                                                ssoMaxDailyWageCapRial = cap,
                                                overtimeMultiplier = otM,
                                                ssoEmployeePercent = ssoP,
                                            ),
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("annual_rates_save_button"),
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ذخیره نرخ‌ها", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun RialRateField(
    label: String,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onValueChange: (String) -> Unit,
) {
    val tomanEquivalent = remember(value) {
        val rial = value.toLongOrNull() ?: 0L
        SalaryCalculator.formatCurrencyFa(AnnualLegalWageCatalog.rialToCurrency(rial, "تومان"), "تومان")
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        supportingText = { Text("معادل: $tomanEquivalent") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
