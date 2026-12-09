package com.example.domain.calculation

import com.example.domain.jalali.JALALI_MONTH_NAMES
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AnnualLegalWageProfile
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.DeductionCalculationMode
import com.example.domain.model.DeductionItemType
import com.example.domain.model.DeductionPercentageBasis
import com.example.domain.model.EarningItemType
import com.example.domain.model.MonthlyPayrollRecord
import com.example.domain.model.PayrollCalculationMode
import com.example.domain.model.PayrollDeductionLine
import com.example.domain.model.PayrollEmployeeSettings
import com.example.domain.model.PayrollEarningLine
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySnapshot
import com.example.domain.model.WorkSettings
import com.example.domain.payroll.AnnualLegalWageCatalog
import kotlin.math.roundToLong

data class AttendanceMonthStats(
    val daysInMonth: Int,
    val workDays: Int,
    val annualLeaveDays: Int,
    val medicalLeaveDays: Int,
    val businessTripDays: Int,
    val absentDays: Int,
    val overtimeMinutes: Int,
    val shortageMinutes: Int,
    val payableDays: Int,
)

data class MonthlyPayrollDraft(
    val earningsOverrides: Map<EarningItemType, PayrollEarningLine> = emptyMap(),
    val deductionsOverrides: Map<DeductionItemType, PayrollDeductionLine> = emptyMap(),
    val notes: String = "",
)

object PayrollCalculator {
    const val MAX_SAFE_MONEY_AMOUNT = 10_000_000_000_000L

    fun validateMonetaryAmount(amount: Long?): SalaryValidationResult {
        if (amount == null) {
            return SalaryValidationResult(false, "مبلغ واردشده معتبر نیست.")
        }
        if (amount < 0L) {
            return SalaryValidationResult(false, "مبلغ نمی‌تواند منفی باشد.")
        }
        if (amount > MAX_SAFE_MONEY_AMOUNT) {
            return SalaryValidationResult(false, "مبلغ واردشده بیش از حد مجاز است.")
        }
        return SalaryValidationResult(true)
    }

    fun validatePercentage(percent: Double?): SalaryValidationResult {
        if (percent == null || percent.isNaN() || percent.isInfinite()) {
            return SalaryValidationResult(false, "درصد واردشده معتبر نیست.")
        }
        if (percent < 0.0 || percent > 100.0) {
            return SalaryValidationResult(false, "درصد باید بین ۰ تا ۱۰۰ باشد.")
        }
        return SalaryValidationResult(true)
    }

    fun validateHours(hours: Double?): SalaryValidationResult {
        if (hours == null || hours.isNaN() || hours.isInfinite()) {
            return SalaryValidationResult(false, "ساعت واردشده معتبر نیست.")
        }
        if (hours < 0.0 || hours > 744.0) {
            return SalaryValidationResult(false, "ساعات باید بین ۰ تا ۷۴۴ ساعت باشد.")
        }
        return SalaryValidationResult(true)
    }

    fun validateChildrenCount(count: Int?): SalaryValidationResult {
        if (count == null || count < 0 || count > 20) {
            return SalaryValidationResult(false, "تعداد فرزند باید بین ۰ تا ۲۰ باشد.")
        }
        return SalaryValidationResult(true)
    }

    fun extractAttendanceMonthStats(
        jalaliYear: Int,
        jalaliMonth: Int,
        records: List<AttendanceRecord>,
    ): AttendanceMonthStats {
        val daysInMonth = JalaliDate.daysInMonth(jalaliYear, jalaliMonth)
        val monthRecords = records.filter { it.date.year == jalaliYear && it.date.month == jalaliMonth }

        val workDays = monthRecords
            .filter { it.recordType == RecordType.WORK }
            .map { it.date.day }
            .distinct()
            .size
        val annualLeaveDays = monthRecords
            .filter { it.recordType == RecordType.ANNUAL_LEAVE }
            .map { it.date.day }
            .distinct()
            .size
        val medicalLeaveDays = monthRecords
            .filter { it.recordType == RecordType.MEDICAL_LEAVE }
            .map { it.date.day }
            .distinct()
            .size
        val businessTripDays = monthRecords
            .filter { it.recordType == RecordType.BUSINESS_TRIP }
            .map { it.date.day }
            .distinct()
            .size
        val absentDays = monthRecords
            .filter { it.recordType.countsAsAbsenceDay }
            .map { it.date.day }
            .distinct()
            .size

        val overtimeMinutes = monthRecords
            .filter { it.recordType == RecordType.WORK && !WorkCalculator.isIncompleteWorkRecord(it) }
            .sumOf { maxOf(0, it.overtimeMinutes) }
        val shortageMinutes = monthRecords
            .filter { it.recordType == RecordType.WORK && !WorkCalculator.isIncompleteWorkRecord(it) }
            .sumOf { maxOf(0, it.shortageMinutes) }

        val payableDays = (daysInMonth - absentDays).coerceIn(0, daysInMonth)

        return AttendanceMonthStats(
            daysInMonth = daysInMonth,
            workDays = workDays,
            annualLeaveDays = annualLeaveDays,
            medicalLeaveDays = medicalLeaveDays,
            businessTripDays = businessTripDays,
            absentDays = absentDays,
            overtimeMinutes = overtimeMinutes,
            shortageMinutes = shortageMinutes,
            payableDays = payableDays,
        )
    }

    fun calculateMonthlyPayroll(
        jalaliYear: Int,
        jalaliMonth: Int,
        records: List<AttendanceRecord>,
        workSettings: WorkSettings,
        salarySnapshots: List<SalarySnapshot>,
        employeeSettings: PayrollEmployeeSettings,
        annualProfile: AnnualLegalWageProfile,
        draft: MonthlyPayrollDraft = MonthlyPayrollDraft(),
        linkedSalarySnapshotId: Long? = null,
        existingRecordId: Long = 0L,
        isSavedSnapshot: Boolean = false,
        isManuallyConfirmed: Boolean = false,
        nowMillis: Long = System.currentTimeMillis(),
    ): MonthlyPayrollRecord {
        val stats = extractAttendanceMonthStats(jalaliYear, jalaliMonth, records)
        val currency = employeeSettings.currencyLabel
            .ifBlank { workSettings.salary.currencyLabel }
            .ifBlank { "تومان" }
        val stdHours = employeeSettings.standardMonthlyHours.coerceIn(1, 744)
        val otMultiplier = (employeeSettings.overtimeMultiplierOverride ?: annualProfile.overtimeMultiplier)
            .coerceIn(1.0, 5.0)

        val endOfMonthDate = JalaliDate(jalaliYear, jalaliMonth, stats.daysInMonth)
        val resolvedSnapshotTerms = SalaryCalculator.resolveEffectiveTerms(
            date = endOfMonthDate,
            snapshots = salarySnapshots,
            fallbackSettings = workSettings.salary,
        )

        val employeeFixedBase = employeeSettings.fixedAmountFor(EarningItemType.BASE_SALARY)
        val snapshotBase = if (resolvedSnapshotTerms.currencyLabel == currency) {
            resolvedSnapshotTerms.monthlyBaseSalary
        } else {
            0L
        }
        val configuredMonthlyBase = when {
            employeeFixedBase > 0L -> employeeFixedBase
            snapshotBase > 0L -> snapshotBase
            else -> 0L
        }

        val statutoryDailyWage = AnnualLegalWageCatalog.rialToCurrency(annualProfile.dailyMinWageRial, currency)
        val statutoryMonthFullBase = AnnualLegalWageCatalog.rialToCurrency(
            annualProfile.dailyMinWageRial * stats.daysInMonth.toLong(),
            currency,
        )
        val fullMonthlyBaseReference = if (configuredMonthlyBase > 0L) configuredMonthlyBase else statutoryMonthFullBase

        var didBaseSalaryDeductAbsence = false

        // 1. Compute BASE_SALARY first because OVERTIME and ABSENCE may reference it
        val baseOverride = draft.earningsOverrides[EarningItemType.BASE_SALARY]
        val baseLine = computeBaseSalaryLine(
            overrideLine = baseOverride,
            employeeSettings = employeeSettings,
            configuredMonthlyBase = configuredMonthlyBase,
            fullMonthlyBaseReference = fullMonthlyBaseReference,
            statutoryDailyWage = statutoryDailyWage,
            stats = stats,
            annualProfile = annualProfile,
            currency = currency,
            onBaseDeductedAbsence = { didBaseSalaryDeductAbsence = it },
        )

        val effectiveHourlyWageReferenceBase = when {
            configuredMonthlyBase > 0L -> configuredMonthlyBase
            baseLine.amount > 0L && stats.payableDays > 0 -> {
                ((baseLine.amount.toDouble() / stats.payableDays.toDouble()) * stats.daysInMonth.toDouble()).roundToLong()
            }
            else -> fullMonthlyBaseReference
        }

        // 2. Compute all 11 earnings
        val computedEarnings = EarningItemType.entries.map { type ->
            if (type == EarningItemType.BASE_SALARY) {
                baseLine
            } else {
                computeEarningLine(
                    type = type,
                    overrideLine = draft.earningsOverrides[type],
                    employeeSettings = employeeSettings,
                    annualProfile = annualProfile,
                    stats = stats,
                    fullMonthlyBaseReference = effectiveHourlyWageReferenceBase,
                    standardMonthlyHours = stdHours,
                    overtimeMultiplier = otMultiplier,
                    currency = currency,
                    jalaliYear = jalaliYear,
                    jalaliMonth = jalaliMonth,
                )
            }
        }

        val grossEarnings = computedEarnings.filter { it.enabled }.sumOf { it.amount }
        val baseSalaryAmount = computedEarnings.firstOrNull { it.type == EarningItemType.BASE_SALARY && it.enabled }?.amount ?: 0L
        val overtimeAmount = computedEarnings.firstOrNull { it.type == EarningItemType.OVERTIME && it.enabled }?.amount ?: 0L

        val fixedBenefitsTotal = computedEarnings
            .filter {
                it.enabled &&
                    it.type != EarningItemType.BASE_SALARY &&
                    it.type != EarningItemType.OVERTIME &&
                    (it.mode == PayrollCalculationMode.FIXED ||
                        (it.mode == PayrollCalculationMode.COMPUTED && it.type.isRecurringBenefitByDefault))
            }
            .sumOf { it.amount }

        val variableBenefitsTotal = computedEarnings
            .filter {
                it.enabled &&
                    it.type != EarningItemType.BASE_SALARY &&
                    it.type != EarningItemType.OVERTIME &&
                    !(it.mode == PayrollCalculationMode.FIXED ||
                        (it.mode == PayrollCalculationMode.COMPUTED && it.type.isRecurringBenefitByDefault))
            }
            .sumOf { it.amount }

        val insurableEarningsTotal = computedEarnings
            .filter { it.enabled && it.isInsurable }
            .sumOf { it.amount }

        val ssoMonthlyCap = AnnualLegalWageCatalog.rialToCurrency(
            annualProfile.ssoMaxDailyWageCapRial * stats.daysInMonth.toLong(),
            currency,
        )
        val ssoCappedInsurableBase = if (ssoMonthlyCap > 0L) {
            minOf(insurableEarningsTotal, ssoMonthlyCap)
        } else {
            insurableEarningsTotal
        }

        // 3. Compute all 5 deductions
        val computedDeductions = DeductionItemType.entries.map { type ->
            computeDeductionLine(
                type = type,
                overrideLine = draft.deductionsOverrides[type],
                employeeSettings = employeeSettings,
                annualProfile = annualProfile,
                stats = stats,
                baseSalaryAmount = baseSalaryAmount,
                fullMonthlyBaseReference = effectiveHourlyWageReferenceBase,
                grossEarnings = grossEarnings,
                insurableEarningsTotal = insurableEarningsTotal,
                ssoCappedInsurableBase = ssoCappedInsurableBase,
                standardMonthlyHours = stdHours,
                didBaseSalaryDeductAbsence = didBaseSalaryDeductAbsence,
                currency = currency,
                jalaliYear = jalaliYear,
                jalaliMonth = jalaliMonth,
            )
        }

        val totalDeductions = computedDeductions.filter { it.enabled }.sumOf { it.amount }
        val netPay = grossEarnings - totalDeductions

        val monthName = JALALI_MONTH_NAMES[jalaliMonth - 1]
        val summaryFa = buildString {
            append("$monthName ${PersianFormatters.toPersianDigits(jalaliYear)} (")
            append("${PersianFormatters.toPersianDigits(stats.daysInMonth)} روزه • کارکرد قابل‌پرداخت: ")
            append("${PersianFormatters.toPersianDigits(stats.payableDays)} روز")
            if (stats.absentDays > 0) {
                append(" • غیبت: ${PersianFormatters.toPersianDigits(stats.absentDays)} روز")
            }
            append(")")
        }

        return MonthlyPayrollRecord(
            id = existingRecordId,
            employeeId = employeeSettings.employeeId.ifBlank { "default" },
            employeeName = employeeSettings.employeeName,
            jalaliYear = jalaliYear,
            jalaliMonth = jalaliMonth,
            currencyLabel = currency,
            daysInMonth = stats.daysInMonth,
            payableDays = stats.payableDays,
            attendanceWorkDays = stats.workDays,
            attendanceLeaveDays = stats.annualLeaveDays + stats.medicalLeaveDays,
            attendanceBusinessTripDays = stats.businessTripDays,
            attendanceAbsentDays = stats.absentDays,
            attendanceOvertimeMinutes = stats.overtimeMinutes,
            attendanceShortageMinutes = stats.shortageMinutes,
            proratedBaseByAbsence = didBaseSalaryDeductAbsence,
            earnings = computedEarnings,
            deductions = computedDeductions,
            baseSalaryAmount = baseSalaryAmount,
            overtimeAmount = overtimeAmount,
            fixedBenefitsTotal = fixedBenefitsTotal,
            variableBenefitsTotal = variableBenefitsTotal,
            insurableEarningsTotal = insurableEarningsTotal,
            ssoCappedInsurableBase = ssoCappedInsurableBase,
            grossEarnings = grossEarnings,
            totalDeductions = totalDeductions,
            netPay = netPay,
            annualLegalProfile = annualProfile,
            employeeSettingsSnapshot = employeeSettings,
            linkedSalarySnapshotId = linkedSalarySnapshotId ?: resolvedSnapshotTerms.snapshotId,
            isSavedSnapshot = isSavedSnapshot,
            isManuallyConfirmed = isManuallyConfirmed,
            notes = draft.notes,
            calculationSummaryFa = summaryFa,
            calculatedAtMillis = nowMillis,
            updatedAtMillis = nowMillis,
        )
    }

    private fun computeBaseSalaryLine(
        overrideLine: PayrollEarningLine?,
        employeeSettings: PayrollEmployeeSettings,
        configuredMonthlyBase: Long,
        fullMonthlyBaseReference: Long,
        statutoryDailyWage: Long,
        stats: AttendanceMonthStats,
        annualProfile: AnnualLegalWageProfile,
        currency: String,
        onBaseDeductedAbsence: (Boolean) -> Unit,
    ): PayrollEarningLine {
        val type = EarningItemType.BASE_SALARY
        val enabled = overrideLine?.enabled ?: employeeSettings.isEnabled(type)
        val mode = overrideLine?.mode ?: employeeSettings.modeFor(type)
        val isInsurable = overrideLine?.isInsurable ?: employeeSettings.isInsurable(type)
        val note = overrideLine?.note ?: employeeSettings.earningNotes[type.name].orEmpty()

        if (!enabled) {
            onBaseDeductedAbsence(false)
            return PayrollEarningLine(
                type = type,
                enabled = false,
                mode = mode,
                amount = 0L,
                manualInputAmount = overrideLine?.manualInputAmount ?: 0L,
                isInsurable = isInsurable,
                isManuallyEdited = overrideLine?.isManuallyEdited ?: false,
                note = note,
                formulaExplanationFa = "غیرفعال شده توسط کاربر",
            )
        }

        val lastVar = employeeSettings.lastVariableEarnings[type.name]
        val hasExplicitManual = overrideLine?.isManuallyEdited == true

        return when (mode) {
            PayrollCalculationMode.FIXED -> {
                onBaseDeductedAbsence(false)
                val valAmount = if (hasExplicitManual) {
                    maxOf(0L, overrideLine?.manualInputAmount ?: 0L)
                } else {
                    maxOf(0L, fullMonthlyBaseReference)
                }
                PayrollEarningLine(
                    type = type,
                    enabled = true,
                    mode = PayrollCalculationMode.FIXED,
                    amount = valAmount,
                    manualInputAmount = valAmount,
                    isInsurable = isInsurable,
                    isManuallyEdited = hasExplicitManual,
                    note = note,
                    formulaExplanationFa = "مبلغ ثابت ماهانه کارمند",
                )
            }

            PayrollCalculationMode.VARIABLE -> {
                onBaseDeductedAbsence(false)
                val isSuggested = !hasExplicitManual && lastVar != null && lastVar.amount > 0L
                val valAmount = when {
                    hasExplicitManual -> maxOf(0L, overrideLine?.manualInputAmount ?: 0L)
                    lastVar != null -> maxOf(0L, lastVar.amount)
                    else -> 0L
                }
                val resolvedNote = if (note.isNotBlank()) note else (if (isSuggested) lastVar?.note.orEmpty() else "")
                PayrollEarningLine(
                    type = type,
                    enabled = true,
                    mode = PayrollCalculationMode.VARIABLE,
                    amount = valAmount,
                    manualInputAmount = valAmount,
                    isInsurable = isInsurable,
                    isSuggestedFromPreviousMonth = isSuggested,
                    isManuallyEdited = hasExplicitManual,
                    note = resolvedNote,
                    formulaExplanationFa = if (isSuggested) "پیشنهاد خودکار از آخرین مبلغ متغیر ثبت‌شده" else "مبلغ متغیر ماهانه",
                )
            }

            PayrollCalculationMode.COMPUTED -> {
                if (hasExplicitManual) {
                    onBaseDeductedAbsence(false)
                    val valAmount = maxOf(0L, overrideLine?.manualInputAmount ?: 0L)
                    PayrollEarningLine(
                        type = type,
                        enabled = true,
                        mode = PayrollCalculationMode.COMPUTED,
                        amount = valAmount,
                        manualInputAmount = valAmount,
                        isInsurable = isInsurable,
                        isManuallyEdited = true,
                        note = note,
                        formulaExplanationFa = "مقدار اصلاح‌شده دستی",
                    )
                } else if (configuredMonthlyBase > 0L) {
                    val amount = if (employeeSettings.prorateBaseSalaryByPayableDays && stats.absentDays > 0) {
                        onBaseDeductedAbsence(true)
                        ((configuredMonthlyBase.toDouble() * stats.payableDays.toDouble()) / stats.daysInMonth.toDouble())
                            .roundToLong()
                    } else {
                        onBaseDeductedAbsence(false)
                        configuredMonthlyBase
                    }
                    val desc = if (employeeSettings.prorateBaseSalaryByPayableDays && stats.absentDays > 0) {
                        "تناسب حقوق پایه با ${PersianFormatters.toPersianDigits(stats.payableDays)} روز قابل‌پرداخت از ${PersianFormatters.toPersianDigits(stats.daysInMonth)} روز"
                    } else {
                        "حقوق پایه ثابت ماهانه (${PersianFormatters.toPersianDigits(stats.daysInMonth)} روزه)"
                    }
                    PayrollEarningLine(
                        type = type,
                        enabled = true,
                        mode = PayrollCalculationMode.COMPUTED,
                        amount = amount,
                        manualInputAmount = configuredMonthlyBase,
                        isInsurable = isInsurable,
                        isManuallyEdited = false,
                        note = note,
                        formulaExplanationFa = desc,
                    )
                } else {
                    val payableForLegalBase = if (stats.absentDays > 0) stats.payableDays else stats.daysInMonth
                    if (stats.absentDays > 0) {
                        onBaseDeductedAbsence(true)
                    } else {
                        onBaseDeductedAbsence(false)
                    }
                    val amount = AnnualLegalWageCatalog.rialToCurrency(
                        annualProfile.dailyMinWageRial * payableForLegalBase.toLong(),
                        currency,
                    )
                    PayrollEarningLine(
                        type = type,
                        enabled = true,
                        mode = PayrollCalculationMode.COMPUTED,
                        amount = amount,
                        manualInputAmount = amount,
                        isInsurable = isInsurable,
                        isManuallyEdited = false,
                        note = note,
                        formulaExplanationFa = "${PersianFormatters.toPersianDigits(payableForLegalBase)} روز × حداقل مزد روزانه قانونی (${SalaryCalculator.formatCurrencyFa(statutoryDailyWage, currency)})",
                    )
                }
            }
        }
    }

    private fun computeEarningLine(
        type: EarningItemType,
        overrideLine: PayrollEarningLine?,
        employeeSettings: PayrollEmployeeSettings,
        annualProfile: AnnualLegalWageProfile,
        stats: AttendanceMonthStats,
        fullMonthlyBaseReference: Long,
        standardMonthlyHours: Int,
        overtimeMultiplier: Double,
        currency: String,
        jalaliYear: Int,
        jalaliMonth: Int,
    ): PayrollEarningLine {
        val enabled = overrideLine?.enabled ?: employeeSettings.isEnabled(type)
        val mode = overrideLine?.mode ?: employeeSettings.modeFor(type)
        val isInsurable = overrideLine?.isInsurable ?: employeeSettings.isInsurable(type)
        val note = overrideLine?.note ?: employeeSettings.earningNotes[type.name].orEmpty()
        val hasExplicitManual = overrideLine?.isManuallyEdited == true
        val lastVar = employeeSettings.lastVariableEarnings[type.name]
        val useAttendanceOt = overrideLine?.useAttendanceOvertime ?: true
        val childrenCount = (overrideLine?.childrenCount ?: employeeSettings.eligibleChildrenCount).coerceIn(0, 20)

        if (!enabled) {
            return PayrollEarningLine(
                type = type,
                enabled = false,
                mode = mode,
                amount = 0L,
                manualInputAmount = overrideLine?.manualInputAmount ?: 0L,
                hours = overrideLine?.hours ?: 0.0,
                useAttendanceOvertime = useAttendanceOt,
                childrenCount = childrenCount,
                isInsurable = isInsurable,
                isManuallyEdited = hasExplicitManual,
                note = note,
                formulaExplanationFa = "غیرفعال شده",
            )
        }

        val hoursForOt = if (type == EarningItemType.OVERTIME) {
            if (useAttendanceOt && !hasExplicitManual) {
                stats.overtimeMinutes / 60.0
            } else {
                maxOf(0.0, overrideLine?.hours ?: (if (mode == PayrollCalculationMode.VARIABLE && lastVar != null) lastVar.hours else 0.0))
            }
        } else {
            0.0
        }

        return when (mode) {
            PayrollCalculationMode.FIXED -> {
                val fixedAmt = if (hasExplicitManual) {
                    maxOf(0L, overrideLine?.manualInputAmount ?: 0L)
                } else {
                    employeeSettings.fixedAmountFor(type)
                }
                PayrollEarningLine(
                    type = type,
                    enabled = true,
                    mode = PayrollCalculationMode.FIXED,
                    amount = fixedAmt,
                    manualInputAmount = fixedAmt,
                    hours = hoursForOt,
                    useAttendanceOvertime = useAttendanceOt,
                    childrenCount = childrenCount,
                    isInsurable = isInsurable,
                    isManuallyEdited = hasExplicitManual,
                    note = note,
                    formulaExplanationFa = "مبلغ ثابت تنظیم‌شده در پروفایل کارمند",
                )
            }

            PayrollCalculationMode.VARIABLE -> {
                val isFromSameOrPrevMonth = lastVar != null &&
                    (lastVar.savedYear != jalaliYear || lastVar.savedMonth != jalaliMonth)
                val isSuggested = !hasExplicitManual && lastVar != null && (lastVar.amount > 0L || lastVar.hours > 0.0) && isFromSameOrPrevMonth
                val amountVal = when {
                    hasExplicitManual -> maxOf(0L, overrideLine?.manualInputAmount ?: 0L)
                    lastVar != null -> maxOf(0L, lastVar.amount)
                    else -> 0L
                }
                val resolvedNote = if (note.isNotBlank()) note else (if (isSuggested) lastVar?.note.orEmpty() else "")
                PayrollEarningLine(
                    type = type,
                    enabled = true,
                    mode = PayrollCalculationMode.VARIABLE,
                    amount = amountVal,
                    manualInputAmount = amountVal,
                    hours = hoursForOt,
                    useAttendanceOvertime = useAttendanceOt,
                    childrenCount = childrenCount,
                    isInsurable = isInsurable,
                    isSuggestedFromPreviousMonth = isSuggested,
                    isManuallyEdited = hasExplicitManual,
                    note = resolvedNote,
                    formulaExplanationFa = if (isSuggested) "مقدار پیشنهادی برگرفته از ماه قبل" else "مبلغ متغیر ماهانه",
                )
            }

            PayrollCalculationMode.COMPUTED -> {
                val prorationRatio = if (employeeSettings.prorateBaseSalaryByPayableDays && stats.daysInMonth > 0) {
                    stats.payableDays.toDouble() / stats.daysInMonth.toDouble()
                } else {
                    1.0
                }
                when (type) {
                    EarningItemType.OVERTIME -> {
                        val otHourlyRate = SalaryCalculator.overtimeHourlyRate(
                            SalaryCalculator.regularHourlyRate(fullMonthlyBaseReference, standardMonthlyHours),
                            overtimeMultiplier,
                        )
                        val computedOt = if (hasExplicitManual && (overrideLine?.manualInputAmount ?: 0L) > 0L && overrideLine?.hours == 0.0) {
                            maxOf(0L, overrideLine.manualInputAmount)
                        } else {
                            (hoursForOt * otHourlyRate).roundToLong()
                        }
                        val hoursLabel = PersianFormatters.toPersianDigits(
                            String.format(java.util.Locale.US, "%.2f", hoursForOt).trimEnd('0').trimEnd('.'),
                        )
                        PayrollEarningLine(
                            type = type,
                            enabled = true,
                            mode = PayrollCalculationMode.COMPUTED,
                            amount = computedOt,
                            manualInputAmount = overrideLine?.manualInputAmount ?: computedOt,
                            hours = hoursForOt,
                            useAttendanceOvertime = useAttendanceOt,
                            isInsurable = isInsurable,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = "$hoursLabel ساعت × نرخ اضافه‌کاری ${SalaryCalculator.formatCurrencyFa(otHourlyRate.roundToLong(), currency)} (ضریب ${PersianFormatters.toPersianDigits(overtimeMultiplier.toString())})",
                        )
                    }

                    EarningItemType.WORKER_VOUCHER -> {
                        val fullVoucher = AnnualLegalWageCatalog.rialToCurrency(annualProfile.workerFoodAllowanceRial, currency)
                        val computed = (fullVoucher * prorationRatio).roundToLong()
                        PayrollEarningLine(
                            type = type,
                            enabled = true,
                            mode = PayrollCalculationMode.COMPUTED,
                            amount = computed,
                            manualInputAmount = fullVoucher,
                            isInsurable = isInsurable,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = "مطابق نرخ قانونی سال ${PersianFormatters.toPersianDigits(annualProfile.jalaliYear)}${if (prorationRatio < 1.0) " (متناسب با کارکرد)" else ""}",
                        )
                    }

                    EarningItemType.HOUSING_ALLOWANCE -> {
                        val fullHousing = AnnualLegalWageCatalog.rialToCurrency(annualProfile.housingAllowanceRial, currency)
                        val computed = (fullHousing * prorationRatio).roundToLong()
                        PayrollEarningLine(
                            type = type,
                            enabled = true,
                            mode = PayrollCalculationMode.COMPUTED,
                            amount = computed,
                            manualInputAmount = fullHousing,
                            isInsurable = isInsurable,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = "مطابق حق مسکن مصوب سال ${PersianFormatters.toPersianDigits(annualProfile.jalaliYear)}${if (prorationRatio < 1.0) " (متناسب با کارکرد)" else ""}",
                        )
                    }

                    EarningItemType.GROCERY_ALLOWANCE -> {
                        val fullGrocery = AnnualLegalWageCatalog.rialToCurrency(annualProfile.groceryAllowanceRial, currency)
                        val computed = (fullGrocery * prorationRatio).roundToLong()
                        PayrollEarningLine(
                            type = type,
                            enabled = true,
                            mode = PayrollCalculationMode.COMPUTED,
                            amount = computed,
                            manualInputAmount = fullGrocery,
                            isInsurable = isInsurable,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = if (fullGrocery == 0L) {
                                "خواربار قانونی در «بن کارگری» لحاظ شده؛ در صورت پرداخت مجزا مبلغ را وارد کنید"
                            } else {
                                "محاسبه از نرخ سالانه خواربار"
                            },
                        )
                    }

                    EarningItemType.SUPPLEMENTAL_SUBSIDY -> {
                        val fullSub = AnnualLegalWageCatalog.rialToCurrency(annualProfile.supplementalSubsidyRial, currency)
                        PayrollEarningLine(
                            type = type,
                            enabled = true,
                            mode = PayrollCalculationMode.COMPUTED,
                            amount = fullSub,
                            manualInputAmount = fullSub,
                            isInsurable = isInsurable,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = if (fullSub == 0L) {
                                "کمک‌هزینه توافقی کارفرما (نیازمند ثبت دستی یا ثابت در صورت پرداخت)"
                            } else {
                                "یارانه تکمیلی سالانه تنظیم‌شده"
                            },
                        )
                    }

                    EarningItemType.CHILD_ALLOWANCE -> {
                        val perChild = AnnualLegalWageCatalog.rialToCurrency(annualProfile.childAllowancePerChildRial, currency)
                        val computed = childrenCount.toLong() * perChild
                        PayrollEarningLine(
                            type = type,
                            enabled = true,
                            mode = PayrollCalculationMode.COMPUTED,
                            amount = computed,
                            manualInputAmount = computed,
                            childrenCount = childrenCount,
                            isInsurable = isInsurable,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = "${PersianFormatters.toPersianDigits(childrenCount)} فرزند × ${SalaryCalculator.formatCurrencyFa(perChild, currency)} (معاف از بیمه)",
                        )
                    }

                    EarningItemType.BENEFITS -> {
                        val seniorityDays = if (employeeSettings.prorateBaseSalaryByPayableDays) stats.payableDays else stats.daysInMonth
                        val seniority = if (employeeSettings.hasOneYearTenureForSeniority) {
                            AnnualLegalWageCatalog.rialToCurrency(
                                annualProfile.dailySeniorityAllowanceRial * seniorityDays.toLong(),
                                currency,
                            )
                        } else {
                            0L
                        }
                        val marriage = if (employeeSettings.isMarriedForAllowance) {
                            AnnualLegalWageCatalog.rialToCurrency(annualProfile.marriageAllowanceRial, currency)
                        } else {
                            0L
                        }
                        val fixedExtra = employeeSettings.fixedAmountFor(EarningItemType.BENEFITS)
                        val total = seniority + marriage + fixedExtra
                        val parts = buildList {
                            if (seniority > 0L) add("پایه سنوات")
                            if (marriage > 0L) add("حق تأهل")
                            if (fixedExtra > 0L) add("مزایای ثابت")
                        }
                        PayrollEarningLine(
                            type = type,
                            enabled = true,
                            mode = PayrollCalculationMode.COMPUTED,
                            amount = total,
                            manualInputAmount = total,
                            isInsurable = isInsurable,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = if (parts.isEmpty()) {
                                "برای محاسبه خودکار، سابقه ۱ سال (پایه سنوات) یا حق تأهل را فعال کنید"
                            } else {
                                parts.joinToString(" + ")
                            },
                        )
                    }

                    EarningItemType.MISSION_ALLOWANCE -> {
                        val computed = stats.businessTripDays.toLong() * maxOf(0L, employeeSettings.dailyMissionRate)
                        PayrollEarningLine(
                            type = type,
                            enabled = true,
                            mode = PayrollCalculationMode.COMPUTED,
                            amount = computed,
                            manualInputAmount = computed,
                            isInsurable = isInsurable,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = "${PersianFormatters.toPersianDigits(stats.businessTripDays)} روز ماموریت × نرخ روزانه (معاف از بیمه)",
                        )
                    }

                    EarningItemType.BONUS,
                    EarningItemType.OTHER_EARNINGS,
                    EarningItemType.BASE_SALARY,
                    -> {
                        val amountVal = if (hasExplicitManual) {
                            maxOf(0L, overrideLine?.manualInputAmount ?: 0L)
                        } else {
                            employeeSettings.fixedAmountFor(type)
                        }
                        PayrollEarningLine(
                            type = type,
                            enabled = true,
                            mode = PayrollCalculationMode.COMPUTED,
                            amount = amountVal,
                            manualInputAmount = amountVal,
                            isInsurable = isInsurable,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = "مبلغ محاسبه‌شده / واردشده",
                        )
                    }
                }
            }
        }
    }

    private fun computeDeductionLine(
        type: DeductionItemType,
        overrideLine: PayrollDeductionLine?,
        employeeSettings: PayrollEmployeeSettings,
        annualProfile: AnnualLegalWageProfile,
        stats: AttendanceMonthStats,
        baseSalaryAmount: Long,
        fullMonthlyBaseReference: Long,
        grossEarnings: Long,
        insurableEarningsTotal: Long,
        ssoCappedInsurableBase: Long,
        standardMonthlyHours: Int,
        didBaseSalaryDeductAbsence: Boolean,
        currency: String,
        jalaliYear: Int,
        jalaliMonth: Int,
    ): PayrollDeductionLine {
        val enabled = overrideLine?.enabled ?: employeeSettings.isEnabled(type)
        val mode = overrideLine?.mode ?: employeeSettings.modeFor(type)
        val note = overrideLine?.note ?: employeeSettings.deductionNotes[type.name].orEmpty()
        val hasExplicitManual = overrideLine?.isManuallyEdited == true
        val lastVar = employeeSettings.lastVariableDeductions[type.name]
        val useAttendanceAbs = overrideLine?.useAttendanceAbsence ?: true
        val percentBasis = overrideLine?.percentageBasis ?: employeeSettings.percentageBasisFor(type)
        val defaultPct = if (type == DeductionItemType.SOCIAL_SECURITY) annualProfile.ssoEmployeePercent else 0.0
        val pct = (overrideLine?.percentage ?: employeeSettings.percentageFor(type, defaultPct)).coerceIn(0.0, 100.0)

        val effectiveAbsentDays = if (type == DeductionItemType.ABSENCE && useAttendanceAbs && !hasExplicitManual) {
            stats.absentDays
        } else {
            maxOf(0, overrideLine?.absentDays ?: (if (mode == DeductionCalculationMode.VARIABLE && lastVar != null) lastVar.absentDays else 0))
        }
        val effectiveAbsentHours = if (type == DeductionItemType.ABSENCE && useAttendanceAbs && !hasExplicitManual) {
            stats.shortageMinutes / 60.0
        } else {
            maxOf(0.0, overrideLine?.absentHours ?: (if (mode == DeductionCalculationMode.VARIABLE && lastVar != null) lastVar.absentHours else 0.0))
        }

        if (!enabled) {
            return PayrollDeductionLine(
                type = type,
                enabled = false,
                mode = mode,
                amount = 0L,
                manualInputAmount = overrideLine?.manualInputAmount ?: 0L,
                percentage = pct,
                percentageBasis = percentBasis,
                absentDays = effectiveAbsentDays,
                absentHours = effectiveAbsentHours,
                useAttendanceAbsence = useAttendanceAbs,
                isManuallyEdited = hasExplicitManual,
                note = note,
                formulaExplanationFa = "غیرفعال شده",
            )
        }

        return when (mode) {
            DeductionCalculationMode.FIXED -> {
                val fixedAmt = if (hasExplicitManual) {
                    maxOf(0L, overrideLine?.manualInputAmount ?: 0L)
                } else {
                    employeeSettings.fixedAmountFor(type)
                }
                PayrollDeductionLine(
                    type = type,
                    enabled = true,
                    mode = DeductionCalculationMode.FIXED,
                    amount = fixedAmt,
                    manualInputAmount = fixedAmt,
                    percentage = pct,
                    percentageBasis = percentBasis,
                    absentDays = effectiveAbsentDays,
                    absentHours = effectiveAbsentHours,
                    useAttendanceAbsence = useAttendanceAbs,
                    isManuallyEdited = hasExplicitManual,
                    note = note,
                    formulaExplanationFa = "کسورات ثابت ذخیره‌شده کارمند",
                )
            }

            DeductionCalculationMode.PERCENTAGE -> {
                val rawBasisAmount = when (percentBasis) {
                    DeductionPercentageBasis.INSURABLE_EARNINGS -> if (type == DeductionItemType.SOCIAL_SECURITY) ssoCappedInsurableBase else insurableEarningsTotal
                    DeductionPercentageBasis.BASE_SALARY -> baseSalaryAmount
                    DeductionPercentageBasis.GROSS_EARNINGS -> grossEarnings
                }
                val computed = (rawBasisAmount.toDouble() * (pct / 100.0)).roundToLong()
                PayrollDeductionLine(
                    type = type,
                    enabled = true,
                    mode = DeductionCalculationMode.PERCENTAGE,
                    amount = computed,
                    manualInputAmount = computed,
                    percentage = pct,
                    percentageBasis = percentBasis,
                    absentDays = effectiveAbsentDays,
                    absentHours = effectiveAbsentHours,
                    useAttendanceAbsence = useAttendanceAbs,
                    isManuallyEdited = hasExplicitManual,
                    note = note,
                    formulaExplanationFa = "${PersianFormatters.toPersianDigits(pct.toString())}٪ از ${percentBasis.titleFa} (${SalaryCalculator.formatCurrencyFa(rawBasisAmount, currency)})",
                )
            }

            DeductionCalculationMode.VARIABLE -> {
                val isFromOtherMonth = lastVar != null &&
                    (lastVar.savedYear != jalaliYear || lastVar.savedMonth != jalaliMonth)
                val isSuggested = !hasExplicitManual && lastVar != null && lastVar.amount > 0L && isFromOtherMonth
                val valAmt = when {
                    hasExplicitManual -> maxOf(0L, overrideLine?.manualInputAmount ?: 0L)
                    lastVar != null -> maxOf(0L, lastVar.amount)
                    else -> 0L
                }
                val resolvedNote = if (note.isNotBlank()) note else (if (isSuggested) lastVar?.note.orEmpty() else "")
                PayrollDeductionLine(
                    type = type,
                    enabled = true,
                    mode = DeductionCalculationMode.VARIABLE,
                    amount = valAmt,
                    manualInputAmount = valAmt,
                    percentage = pct,
                    percentageBasis = percentBasis,
                    absentDays = effectiveAbsentDays,
                    absentHours = effectiveAbsentHours,
                    useAttendanceAbsence = useAttendanceAbs,
                    isSuggestedFromPreviousMonth = isSuggested,
                    isManuallyEdited = hasExplicitManual,
                    note = resolvedNote,
                    formulaExplanationFa = if (isSuggested) "پیشنهاد خودکار از ماه قبل" else "مبلغ متغیر ماهانه",
                )
            }

            DeductionCalculationMode.MANUAL -> {
                val valAmt = maxOf(0L, overrideLine?.manualInputAmount ?: 0L)
                PayrollDeductionLine(
                    type = type,
                    enabled = true,
                    mode = DeductionCalculationMode.MANUAL,
                    amount = valAmt,
                    manualInputAmount = valAmt,
                    percentage = pct,
                    percentageBasis = percentBasis,
                    absentDays = effectiveAbsentDays,
                    absentHours = effectiveAbsentHours,
                    useAttendanceAbsence = useAttendanceAbs,
                    isManuallyEdited = hasExplicitManual,
                    note = note,
                    formulaExplanationFa = "ثبت دستی برای این ماه",
                )
            }

            DeductionCalculationMode.COMPUTED -> {
                when (type) {
                    DeductionItemType.SOCIAL_SECURITY -> {
                        val effectivePct = annualProfile.ssoEmployeePercent.coerceIn(0.0, 100.0)
                        val computed = if (hasExplicitManual && overrideLine?.manualInputAmount != null && overrideLine.manualInputAmount >= 0L && overrideLine.mode == DeductionCalculationMode.COMPUTED && overrideLine.amount > 0L) {
                            overrideLine.manualInputAmount
                        } else {
                            (ssoCappedInsurableBase.toDouble() * (effectivePct / 100.0)).roundToLong()
                        }
                        val wasCapped = insurableEarningsTotal > ssoCappedInsurableBase
                        val capNote = if (wasCapped) " (اعمال سقف دستمزد مشمول بیمه)" else ""
                        PayrollDeductionLine(
                            type = type,
                            enabled = true,
                            mode = DeductionCalculationMode.COMPUTED,
                            amount = computed,
                            manualInputAmount = computed,
                            percentage = effectivePct,
                            percentageBasis = DeductionPercentageBasis.INSURABLE_EARNINGS,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = "${PersianFormatters.toPersianDigits(effectivePct.toString())}٪ سهم کارگر از دستمزد مشمول (${SalaryCalculator.formatCurrencyFa(ssoCappedInsurableBase, currency)})$capNote — اقلام معاف لحاظ نشدند",
                        )
                    }

                    DeductionItemType.ABSENCE -> {
                        val dailyRate = if (stats.daysInMonth > 0) {
                            fullMonthlyBaseReference.toDouble() / stats.daysInMonth.toDouble()
                        } else 0.0
                        val hourlyRate = fullMonthlyBaseReference.toDouble() / standardMonthlyHours.toDouble()

                        val skippedDaily = didBaseSalaryDeductAbsence && effectiveAbsentDays > 0
                        val daysDeduction = if (skippedDaily) {
                            0L
                        } else {
                            (dailyRate * effectiveAbsentDays.toDouble()).roundToLong()
                        }
                        val hoursDeduction = (hourlyRate * effectiveAbsentHours).roundToLong()
                        val totalAbsenceDeduction = daysDeduction + hoursDeduction

                        val explanation = buildString {
                            if (skippedDaily) {
                                append("غیبت روزانه قبلاً از حقوق پایه کسر شده (جلوگیری از کسر مضاعف)")
                                if (hoursDeduction > 0L) {
                                    append(" • کسری ساعتی کارکرد: ${SalaryCalculator.formatCurrencyFa(hoursDeduction, currency)}")
                                }
                            } else if (effectiveAbsentDays == 0 && effectiveAbsentHours <= 0.0) {
                                append("بدون غیبت یا کسری در این ماه")
                            } else {
                                append("${PersianFormatters.toPersianDigits(effectiveAbsentDays)} روز غیبت")
                                if (effectiveAbsentHours > 0.0) {
                                    val hStr = PersianFormatters.toPersianDigits(
                                        String.format(java.util.Locale.US, "%.2f", effectiveAbsentHours).trimEnd('0').trimEnd('.'),
                                    )
                                    append(" و $hStr ساعت کسری")
                                }
                            }
                        }

                        PayrollDeductionLine(
                            type = type,
                            enabled = true,
                            mode = DeductionCalculationMode.COMPUTED,
                            amount = totalAbsenceDeduction,
                            manualInputAmount = totalAbsenceDeduction,
                            absentDays = effectiveAbsentDays,
                            absentHours = effectiveAbsentHours,
                            useAttendanceAbsence = useAttendanceAbs,
                            skippedDueToBaseProration = skippedDaily,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = explanation,
                        )
                    }

                    DeductionItemType.SUPPLEMENTAL_INSURANCE,
                    DeductionItemType.COMPANY_FUND,
                    DeductionItemType.OTHER_DEDUCTIONS,
                    -> {
                        val computed = if (pct > 0.0) {
                            val basis = when (percentBasis) {
                                DeductionPercentageBasis.INSURABLE_EARNINGS -> ssoCappedInsurableBase
                                DeductionPercentageBasis.BASE_SALARY -> baseSalaryAmount
                                DeductionPercentageBasis.GROSS_EARNINGS -> grossEarnings
                            }
                            (basis.toDouble() * (pct / 100.0)).roundToLong()
                        } else {
                            employeeSettings.fixedAmountFor(type)
                        }
                        PayrollDeductionLine(
                            type = type,
                            enabled = true,
                            mode = DeductionCalculationMode.COMPUTED,
                            amount = computed,
                            manualInputAmount = computed,
                            percentage = pct,
                            percentageBasis = percentBasis,
                            isManuallyEdited = hasExplicitManual,
                            note = note,
                            formulaExplanationFa = if (pct > 0.0) {
                                "${PersianFormatters.toPersianDigits(pct.toString())}٪ از ${percentBasis.titleFa}"
                            } else {
                                "محاسبه از مبلغ ثابت ثبت‌شده"
                            },
                        )
                    }
                }
            }
        }
    }
}
