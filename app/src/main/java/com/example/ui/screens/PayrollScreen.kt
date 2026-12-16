package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.calculation.SalaryCalculator
import com.example.domain.jalali.JALALI_MONTH_NAMES
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AnnualLegalWageProfile
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.ChartStyleSettings
import com.example.domain.model.EarningItemType
import com.example.domain.model.MonthlyPayrollRecord
import com.example.domain.model.PayrollCalculationMode
import com.example.domain.model.PayrollDeductionLine
import com.example.domain.model.PayrollEarningLine
import com.example.domain.model.PayrollEmployeeSettings
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.ChartTypeSelectorRow
import com.example.ui.components.CollapsibleSectionCard
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.KarbanChartPresets
import com.example.ui.components.KarbanChartType
import com.example.ui.components.KarbanThemedCardSurface
import com.example.ui.components.KarbanUnifiedChart
import com.example.ui.components.ProBadgeChip
import com.example.ui.state.PayrollUiState
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import com.example.ui.theme.karbanNumericTextStyle

@Composable
fun PayrollScreen(
    uiState: PayrollUiState,
    collapsedCards: Set<String>,
    onToggleCardCollapsed: (String) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoCurrentMonth: () -> Unit,
    onSelectYearMonth: (Int, Int) -> Unit,
    onUpdateEarningLine: (PayrollEarningLine, Boolean) -> Unit,
    onUpdateDeductionLine: (PayrollDeductionLine, Boolean) -> Unit,
    onRecalculateLive: () -> Unit,
    onSaveMonthlyPayroll: (String?) -> Unit,
    onDeleteSavedPayroll: (Long) -> Unit,
    onSaveEmployeeSettings: (PayrollEmployeeSettings) -> Unit,
    onSaveAnnualProfile: (AnnualLegalWageProfile) -> Unit,
    onResetAnnualProfile: (Int) -> Unit,
    isProUnlocked: Boolean = false,
    chartStyle: ChartStyleSettings = ChartStyleSettings(),
    onUpdateChartStyle: ((ChartStyleSettings) -> ChartStyleSettings) -> Unit = {},
    onOpenProUpgrade: () -> Unit = {},
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val active = uiState.activePayroll
    val currency = active.currencyLabel.ifBlank { "تومان" }
    val monthTitle = "${JALALI_MONTH_NAMES[uiState.month - 1]} ${PersianFormatters.toPersianDigits(uiState.year)}"

    var editingEarning by remember { mutableStateOf<PayrollEarningLine?>(null) }
    var editingDeduction by remember { mutableStateOf<PayrollDeductionLine?>(null) }
    var showEmployeeSettings by remember { mutableStateOf(false) }
    var showAnnualRates by remember { mutableStateOf(false) }
    var showSaveConfirm by remember { mutableStateOf(false) }
    var confirmNoteDraft by remember(uiState.year, uiState.month) { mutableStateOf(active.notes) }
    var pendingDeleteHistory by remember { mutableStateOf<MonthlyPayrollRecord?>(null) }

    editingEarning?.let { target ->
        PayrollEarningEditDialog(
            line = target,
            currencyLabel = currency,
            annualProfile = uiState.annualProfile,
            onConfirm = { updated, persistFixed ->
                onUpdateEarningLine(updated, persistFixed)
                editingEarning = null
            },
            onDismiss = { editingEarning = null },
        )
    }

    editingDeduction?.let { target ->
        PayrollDeductionEditDialog(
            line = target,
            currencyLabel = currency,
            prorateBaseEnabled = uiState.employeeSettings.prorateBaseSalaryByPayableDays,
            onConfirm = { updated, persistFixed ->
                onUpdateDeductionLine(updated, persistFixed)
                editingDeduction = null
            },
            onDismiss = { editingDeduction = null },
        )
    }

    if (showEmployeeSettings) {
        PayrollEmployeeSettingsDialog(
            settings = uiState.employeeSettings,
            onSave = { updated ->
                onSaveEmployeeSettings(updated)
                showEmployeeSettings = false
            },
            onDismiss = { showEmployeeSettings = false },
        )
    }

    if (showAnnualRates) {
        AnnualLegalRatesDialog(
            initialYear = uiState.year,
            allProfiles = uiState.allAnnualProfiles,
            onSaveProfile = onSaveAnnualProfile,
            onResetProfile = onResetAnnualProfile,
            onDismiss = { showAnnualRates = false },
        )
    }

    if (showSaveConfirm) {
        val isOverwrite = uiState.savedRecordForMonth != null
        Dialog(
            onDismissRequest = { showSaveConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(22.dp),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .widthIn(max = 480.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (isOverwrite) "به‌روزرسانی فیش $monthTitle" else "ذخیره فیش $monthTitle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (isOverwrite) {
                        Text(
                            text = "برای این ماه قبلاً یک فیش ذخیره شده است؛ با تایید، فیش جدید جایگزین رکورد همین ماه می‌شود و ماه‌های دیگر تغییر نمی‌کنند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondary,
                        )
                    }
                    Surface(
                        color = colors.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            PayrollMiniStatRow("کل دریافتی", SalaryCalculator.formatCurrencyFa(active.grossEarnings, currency), colors.primary)
                            PayrollMiniStatRow("کل کسورات", SalaryCalculator.formatCurrencyFa(active.totalDeductions, currency), colors.error)
                            PayrollMiniStatRow("خالص پرداختی", SalaryCalculator.formatCurrencyFa(active.netPay, currency), colors.chartWork)
                        }
                    }
                    OutlinedTextField(
                        value = confirmNoteDraft,
                        onValueChange = { confirmNoteDraft = it.take(180) },
                        label = { Text("یادداشت فیش این ماه (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { showSaveConfirm = false }) {
                            Text("انصراف", color = colors.primary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                showSaveConfirm = false
                                onSaveMonthlyPayroll(confirmNoteDraft)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                            modifier = Modifier.testTag("payroll_confirm_save_button"),
                        ) {
                            Text(if (isOverwrite) "به‌روزرسانی و ذخیره" else "تایید و ذخیره", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    pendingDeleteHistory?.let { rec ->
        val recTitle = "${JALALI_MONTH_NAMES[rec.jalaliMonth - 1]} ${PersianFormatters.toPersianDigits(rec.jalaliYear)}"
        ConfirmActionDialog(
            title = "حذف سابقه فیش حقوق",
            message = "آیا از حذف فیش ذخیره‌شده «$recTitle» مطمئن هستید؟",
            confirmText = "حذف فیش",
            onConfirm = {
                onDeleteSavedPayroll(rec.id)
                pendingDeleteHistory = null
            },
            onDismiss = { pendingDeleteHistory = null },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("payroll_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(if (appearance.compactCards) 10.dp else 12.dp),
    ) {
        // 1. Month Switcher + Status
        item {
            KarbanThemedCardSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onPrevMonth,
                            modifier = Modifier.testTag("payroll_prev_month"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "ماه قبل")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "فیش حقوق $monthTitle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${PersianFormatters.toPersianDigits(active.daysInMonth)} روزه",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                )
                                Surface(
                                    color = if (active.isSavedSnapshot && !uiState.hasUnsavedEdits) {
                                        colors.secondaryContainer
                                    } else {
                                        colors.primaryContainer
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = when {
                                            uiState.hasUnsavedEdits -> "تغییرات ذخیره‌نشده"
                                            active.isSavedSnapshot -> "ذخیره و تایید شده"
                                            else -> "برآورد زنده ماه"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active.isSavedSnapshot && !uiState.hasUnsavedEdits) {
                                            colors.onSecondaryContainer
                                        } else {
                                            colors.onPrimaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier.testTag("payroll_next_month"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "ماه بعد")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onGoCurrentMonth) {
                            Text("ماه جاری", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                        }
                        if (uiState.savedRecordForMonth != null || uiState.hasUnsavedEdits) {
                            TextButton(
                                onClick = onRecalculateLive,
                                modifier = Modifier.testTag("payroll_recalc_live_button"),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("به‌روزرسانی از تردد", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 2. Three Live Financial Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PayrollSummaryKpiCard(
                    title = "کل دریافتی",
                    amountText = SalaryCalculator.formatCurrencyFa(active.grossEarnings, currency),
                    accent = colors.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("payroll_summary_gross"),
                )
                PayrollSummaryKpiCard(
                    title = "کل کسورات",
                    amountText = SalaryCalculator.formatCurrencyFa(active.totalDeductions, currency),
                    accent = colors.error,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("payroll_summary_deductions"),
                )
                PayrollSummaryKpiCard(
                    title = "خالص پرداختی",
                    amountText = SalaryCalculator.formatCurrencyFa(active.netPay, currency),
                    accent = colors.chartWork,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("payroll_summary_net"),
                )
            }
        }

        // 3. Employee Settings & Annual Legal Rates Quick Access
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { showEmployeeSettings = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("payroll_employee_settings_button"),
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تنظیمات ثابت کارمند", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { showAnnualRates = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("payroll_annual_rates_button"),
                ) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("نرخ‌های قانونی سالانه", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 4. Expandable Section 1: دریافتی‌ها (Collapsed by Default)
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.PAYROLL_EARNINGS,
                title = "دریافتی‌ها",
                subtitle = "${PersianFormatters.toPersianDigits(active.earnings.count { it.enabled })} ردیف فعال از ۱۱ قلم",
                collapsedSummary = "جمع دریافتی: ${SalaryCalculator.formatCurrencyFa(active.grossEarnings, currency)}",
                icon = Icons.Filled.AddCard,
                isExpanded = CardCollapseIds.PAYROLL_EARNINGS !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.PAYROLL_EARNINGS) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    active.earnings.forEach { line ->
                        PayrollEarningRow(
                            line = line,
                            currencyLabel = currency,
                            onEdit = { editingEarning = line },
                        )
                    }
                }
            }
        }

        // 5. Expandable Section 2: کسورات (Collapsed by Default)
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.PAYROLL_DEDUCTIONS,
                title = "کسورات",
                subtitle = "${PersianFormatters.toPersianDigits(active.deductions.count { it.enabled })} ردیف فعال از ۵ قلم",
                collapsedSummary = "جمع کسورات: ${SalaryCalculator.formatCurrencyFa(active.totalDeductions, currency)}",
                icon = Icons.Filled.MoneyOff,
                isExpanded = CardCollapseIds.PAYROLL_DEDUCTIONS !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.PAYROLL_DEDUCTIONS) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    active.deductions.forEach { line ->
                        PayrollDeductionRow(
                            line = line,
                            currencyLabel = currency,
                            onEdit = { editingDeduction = line },
                        )
                    }
                }
            }
        }

        // 6. Save Current Month Button
        item {
            Button(
                onClick = {
                    confirmNoteDraft = active.notes
                    showSaveConfirm = true
                },
                shape = RoundedCornerShape(appearance.buttonCorner),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("payroll_save_month_button"),
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("ذخیره حقوق این ماه", fontWeight = FontWeight.Bold)
            }
        }

        // 7. Expandable Breakdown Summary
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.PAYROLL_BREAKDOWN,
                title = "خلاصه محاسبه و پایه بیمه",
                subtitle = "حقوق پایه، اضافه‌کاری، مزایای ثابت و متغیر",
                collapsedSummary = "پایه مشمول بیمه: ${SalaryCalculator.formatCurrencyFa(active.ssoCappedInsurableBase, currency)}",
                icon = Icons.Filled.Calculate,
                isExpanded = CardCollapseIds.PAYROLL_BREAKDOWN !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.PAYROLL_BREAKDOWN) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PayrollMiniStatRow("حقوق پایه", SalaryCalculator.formatCurrencyFa(active.baseSalaryAmount, currency), colors.onSurface)
                    PayrollMiniStatRow("اضافه‌کاری", SalaryCalculator.formatCurrencyFa(active.overtimeAmount, currency), colors.chartOvertime)
                    PayrollMiniStatRow("مزایای ثابت ماهانه", SalaryCalculator.formatCurrencyFa(active.fixedBenefitsTotal, currency), colors.primary)
                    PayrollMiniStatRow("مزایا و پرداختی متغیر", SalaryCalculator.formatCurrencyFa(active.variableBenefitsTotal, currency), colors.secondary)
                    HorizontalDivider(color = colors.outlineVariant)
                    PayrollMiniStatRow("جمع درآمد مشمول بیمه", SalaryCalculator.formatCurrencyFa(active.insurableEarningsTotal, currency), colors.onSurface)
                    PayrollMiniStatRow("سقف مشمول بیمه تأمین اجتماعی", SalaryCalculator.formatCurrencyFa(active.ssoCappedInsurableBase, currency), colors.primary)
                    Text(
                        text = active.calculationSummaryFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }

        // 8. Expandable Monthly History
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.PAYROLL_HISTORY,
                title = "تاریخچه فیش‌های حقوق ماهانه",
                subtitle = "${PersianFormatters.toPersianDigits(uiState.savedHistory.size)} فیش ذخیره‌شده",
                collapsedSummary = if (uiState.savedHistory.isEmpty()) "هنوز فیشی ذخیره نشده است" else "مشاهده ${PersianFormatters.toPersianDigits(uiState.savedHistory.size)} فیش ماهانه",
                icon = Icons.Filled.History,
                isExpanded = CardCollapseIds.PAYROLL_HISTORY !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.PAYROLL_HISTORY) },
            ) {
                if (uiState.savedHistory.isEmpty()) {
                    Text(
                        text = "هنوز فیش حقوقی برای ماه‌ها ذخیره نشده است. با دکمه «ذخیره حقوق این ماه»، فیش ماه جاری ثبت و از تغییرات بعدی ایزوله می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.savedHistory.forEach { rec ->
                            val recTitle = "${JALALI_MONTH_NAMES[rec.jalaliMonth - 1]} ${PersianFormatters.toPersianDigits(rec.jalaliYear)}"
                            val cur = rec.currencyLabel.ifBlank { currency }
                            Surface(
                                color = colors.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectYearMonth(rec.jalaliYear, rec.jalaliMonth) }
                                    .testTag("payroll_history_${rec.jalaliYear}_${rec.jalaliMonth}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = recTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "خالص: ${SalaryCalculator.formatCurrencyFa(rec.netPay, cur)} • دریافتی: ${SalaryCalculator.formatCurrencyFa(rec.grossEarnings, cur)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.chartWork,
                                        )
                                    }
                                    IconButton(onClick = { pendingDeleteHistory = rec }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف فیش", tint = colors.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 9. Real-Data Financial Visual Charts (Monthly Breakdown + Multi-Month Payroll Trend)
        item {
            PayrollVisualAnalyticsCard(
                activePayroll = active,
                savedHistory = uiState.savedHistory,
                monthTitle = monthTitle,
                currency = currency,
                isProUnlocked = isProUnlocked,
                chartStyle = chartStyle,
                onUpdateChartStyle = onUpdateChartStyle,
                onOpenProUpgrade = onOpenProUpgrade,
            )
        }
    }
}

private enum class PayrollChartTab(val labelFa: String) {
    SLIP_BREAKDOWN("ترکیب فیش ماه"),
    MONTHLY_HISTORY("مقایسه ماهانه"),
}

@Composable
private fun PayrollVisualAnalyticsCard(
    activePayroll: MonthlyPayrollRecord,
    savedHistory: List<MonthlyPayrollRecord>,
    monthTitle: String,
    currency: String,
    isProUnlocked: Boolean,
    chartStyle: ChartStyleSettings,
    onUpdateChartStyle: ((ChartStyleSettings) -> ChartStyleSettings) -> Unit,
    onOpenProUpgrade: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    var activeTab by remember { mutableStateOf(PayrollChartTab.SLIP_BREAKDOWN) }
    val freeTypes = remember { KarbanChartType.entries.filter { !it.requiresPro } }

    val persistedBreakdown = KarbanChartPresets.resolveChartType(
        chartStyle.breakdownChartType,
        KarbanChartType.DONUT_3D,
        KarbanChartPresets.BREAKDOWN_TYPES,
    )
    val persistedFinancial = KarbanChartPresets.resolveChartType(
        chartStyle.financialChartType,
        KarbanChartType.COMBINED_CHART,
        KarbanChartPresets.FINANCIAL_TYPES,
    )

    var breakdownType by remember(isProUnlocked, persistedBreakdown) {
        mutableStateOf(if (isProUnlocked) persistedBreakdown else KarbanChartType.COMPACT_DONUT)
    }
    var historyType by remember(isProUnlocked, persistedFinancial) {
        mutableStateOf(if (isProUnlocked) persistedFinancial else KarbanChartType.GRADIENT_BAR)
    }

    val slipBreakdownPoints = remember(activePayroll, currency, colors) {
        val baseAmt = activePayroll.earnings
            .filter { it.enabled && it.type == EarningItemType.BASE_SALARY }
            .sumOf { it.amount }
        val otAmt = activePayroll.earnings
            .filter { it.enabled && it.type == EarningItemType.OVERTIME }
            .sumOf { it.amount }
        val benefitsAmt = activePayroll.earnings
            .filter { it.enabled && it.type != EarningItemType.BASE_SALARY && it.type != EarningItemType.OVERTIME }
            .sumOf { it.amount }
        val deductionsAmt = activePayroll.totalDeductions

        buildList {
            if (baseAmt > 0L) {
                add(
                    ChartDataPoint(
                        label = "حقوق پایه",
                        primaryValue = baseAmt.toFloat(),
                        valueLabel = SalaryCalculator.formatCurrencyFa(baseAmt, currency),
                        colorOverride = colors.primary,
                    ),
                )
            }
            if (otAmt > 0L) {
                add(
                    ChartDataPoint(
                        label = "اضافه‌کاری",
                        primaryValue = otAmt.toFloat(),
                        valueLabel = SalaryCalculator.formatCurrencyFa(otAmt, currency),
                        colorOverride = colors.chartOvertime,
                    ),
                )
            }
            if (benefitsAmt > 0L) {
                add(
                    ChartDataPoint(
                        label = "مزایا و پاداش",
                        primaryValue = benefitsAmt.toFloat(),
                        valueLabel = SalaryCalculator.formatCurrencyFa(benefitsAmt, currency),
                        colorOverride = colors.chartWork,
                    ),
                )
            }
            if (deductionsAmt > 0L) {
                add(
                    ChartDataPoint(
                        label = "کسورات",
                        primaryValue = deductionsAmt.toFloat(),
                        valueLabel = SalaryCalculator.formatCurrencyFa(deductionsAmt, currency),
                        colorOverride = colors.error,
                    ),
                )
            }
        }
    }

    val historyPoints = remember(savedHistory, currency) {
        savedHistory
            .sortedWith(compareBy<MonthlyPayrollRecord> { it.jalaliYear }.thenBy { it.jalaliMonth })
            .takeLast(8)
            .map { rec ->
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

    KarbanThemedCardSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payroll_analytics_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تحلیل نموداری حقوق و مزایا",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "متصل به داده‌های واقعی فیش و تاریخچه ماهانه",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                if (isProUnlocked) {
                    ProBadgeChip("۳بعدی")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PayrollChartTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                        shape = RoundedCornerShape(11.dp),
                        border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { activeTab = tab }
                            .testTag("payroll_chart_tab_${tab.name.lowercase()}"),
                    ) {
                        Text(
                            text = tab.labelFa,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            if (activeTab == PayrollChartTab.SLIP_BREAKDOWN) {
                ChartTypeSelectorRow(
                    selectedType = breakdownType,
                    availableTypes = if (isProUnlocked) KarbanChartPresets.BREAKDOWN_TYPES else freeTypes,
                    isProUnlocked = isProUnlocked,
                    onSelectType = { picked ->
                        breakdownType = picked
                        if (isProUnlocked) {
                            onUpdateChartStyle { it.copy(breakdownChartType = picked.name) }
                        }
                    },
                    onLockedClick = onOpenProUpgrade,
                    testTagPrefix = "payroll_breakdown_chart_type",
                )
                KarbanUnifiedChart(
                    chartType = breakdownType,
                    points = slipBreakdownPoints,
                    primaryLegend = "اجزای حقوق $monthTitle",
                    primaryColor = colors.chartWork,
                    secondaryColor = colors.chartOvertime,
                    chartStyle = chartStyle,
                    isProUnlocked = isProUnlocked,
                    centerSummaryTitle = "خالص پرداختی",
                    centerSummaryValue = SalaryCalculator.formatCurrencyFa(activePayroll.netPay, currency),
                    chartTitle = "تفکیک حقوق، مزایا و کسورات",
                    periodLabel = monthTitle,
                    unitLabel = currency,
                    emptyMessage = "با فعال‌سازی یا ثبت اقلام دریافتی، نمودار تفکیک فیش ماه نمایش داده می‌شود.",
                    testTagPrefix = "payroll_breakdown_chart",
                )
            } else {
                ChartTypeSelectorRow(
                    selectedType = historyType,
                    availableTypes = if (isProUnlocked) KarbanChartPresets.FINANCIAL_TYPES else freeTypes,
                    isProUnlocked = isProUnlocked,
                    onSelectType = { picked ->
                        historyType = picked
                        if (isProUnlocked) {
                            onUpdateChartStyle { it.copy(financialChartType = picked.name) }
                        }
                    },
                    onLockedClick = onOpenProUpgrade,
                    testTagPrefix = "payroll_history_chart_type",
                )
                KarbanUnifiedChart(
                    chartType = historyType,
                    points = historyPoints,
                    primaryLegend = "کل دریافتی",
                    secondaryLegend = "خالص پرداختی",
                    primaryColor = colors.primary,
                    secondaryColor = colors.chartWork,
                    chartStyle = chartStyle,
                    isProUnlocked = isProUnlocked,
                    chartTitle = "روند ماهانه دریافتی و خالص پرداختی",
                    periodLabel = if (historyPoints.isNotEmpty()) "${PersianFormatters.toPersianDigits(historyPoints.size)} ماه ذخیره‌شده" else monthTitle,
                    unitLabel = currency,
                    emptyMessage = "پس از ذخیره فیش ماه‌ها، نمودار مقایسه مالی بین ماه‌ها در اینجا نمایش داده می‌شود.",
                    testTagPrefix = "payroll_history_chart",
                )
            }
        }
    }
}

@Composable
private fun PayrollSummaryKpiCard(
    title: String,
    amountText: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKarbanColors.current
    KarbanThemedCardSurface(
        shapeCorner = 16.dp,
        borderAccent = accent.copy(alpha = 0.36f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = amountText,
                style = karbanNumericTextStyle(MaterialTheme.typography.labelLarge, FontWeight.ExtraBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PayrollEarningRow(
    line: PayrollEarningLine,
    currencyLabel: String,
    onEdit: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    Surface(
        color = if (line.enabled) colors.surfaceVariant.copy(alpha = 0.7f) else colors.surfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onEdit),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.AccountBalanceWallet,
                contentDescription = null,
                tint = if (line.enabled) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = line.type.titleFa,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (line.enabled) colors.onSurface else colors.onSurfaceVariant,
                    )
                    Surface(
                        color = colors.primaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = line.mode.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                    if (line.isSuggestedFromPreviousMonth && line.mode == PayrollCalculationMode.VARIABLE) {
                        Text(
                            text = "پیشنهادی",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondary,
                        )
                    }
                }
                val subtitle = when {
                    !line.enabled -> "غیرفعال"
                    line.note.isNotBlank() -> line.note
                    else -> line.formulaExplanationFa
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = if (line.enabled) SalaryCalculator.formatCurrencyFa(line.amount, currencyLabel) else "۰",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (line.enabled) colors.onSurface else colors.onSurfaceVariant,
            )
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("payroll_edit_earning_${line.type.name.lowercase()}"),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "ویرایش ${line.type.titleFa}", tint = colors.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PayrollDeductionRow(
    line: PayrollDeductionLine,
    currencyLabel: String,
    onEdit: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    Surface(
        color = if (line.enabled) colors.surfaceVariant.copy(alpha = 0.7f) else colors.surfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onEdit),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.MoneyOff,
                contentDescription = null,
                tint = if (line.enabled) colors.error else colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = line.type.titleFa,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (line.enabled) colors.onSurface else colors.onSurfaceVariant,
                    )
                    Surface(
                        color = colors.error.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = line.mode.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.error,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                    if (line.skippedDueToBaseProration) {
                        Text("جلوگیری از کسر مضاعف", style = MaterialTheme.typography.labelSmall, color = colors.secondary)
                    }
                }
                val subtitle = when {
                    !line.enabled -> "غیرفعال"
                    line.note.isNotBlank() -> line.note
                    else -> line.formulaExplanationFa
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = if (line.enabled) SalaryCalculator.formatCurrencyFa(line.amount, currencyLabel) else "۰",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (line.enabled) colors.error else colors.onSurfaceVariant,
            )
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("payroll_edit_deduction_${line.type.name.lowercase()}"),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "ویرایش ${line.type.titleFa}", tint = colors.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PayrollMiniStatRow(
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
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = accent)
    }
}
