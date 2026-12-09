package com.example.domain.calculation

import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.DailyEarningsItem
import com.example.domain.model.PeriodEarningsSummary
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySettings
import com.example.domain.model.SalarySnapshot
import kotlin.math.roundToLong

data class SalaryValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
)

data class ResolvedSalaryTerms(
    val monthlyBaseSalary: Long,
    val standardMonthlyHours: Int,
    val overtimeMultiplier: Double,
    val currencyLabel: String,
    val regularHourlyRate: Double,
    val overtimeHourlyRate: Double,
    val isConfigured: Boolean,
    val snapshotId: Long? = null,
    val effectiveFromDateKey: String? = null,
)

object SalaryCalculator {
    const val DEFAULT_STANDARD_MONTHLY_HOURS = 220
    const val DEFAULT_OVERTIME_MULTIPLIER = 1.4

    fun validateInputs(
        monthlyBaseSalary: Long,
        standardMonthlyHours: Int,
        overtimeMultiplier: Double,
    ): SalaryValidationResult {
        if (monthlyBaseSalary < 0L) {
            return SalaryValidationResult(false, "حقوق پایه ماهانه نمی‌تواند منفی باشد.")
        }
        if (standardMonthlyHours !in 1..744) {
            return SalaryValidationResult(false, "ساعات موظف ماهانه باید بین ۱ تا ۷۴۴ ساعت باشد.")
        }
        if (overtimeMultiplier.isNaN() || overtimeMultiplier.isInfinite() || overtimeMultiplier < 1.0 || overtimeMultiplier > 5.0) {
            return SalaryValidationResult(false, "ضریب اضافه‌کاری باید بین ۱٫۰ تا ۵٫۰ باشد.")
        }
        return SalaryValidationResult(true)
    }

    fun regularHourlyRate(monthlyBaseSalary: Long, standardMonthlyHours: Int): Double {
        if (monthlyBaseSalary <= 0L || standardMonthlyHours <= 0) return 0.0
        return monthlyBaseSalary.toDouble() / standardMonthlyHours.toDouble()
    }

    fun overtimeHourlyRate(regularRate: Double, overtimeMultiplier: Double): Double {
        if (regularRate <= 0.0 || overtimeMultiplier.isNaN() || overtimeMultiplier < 1.0) return 0.0
        return regularRate * overtimeMultiplier
    }

    fun resolveEffectiveTerms(
        date: JalaliDate,
        snapshots: List<SalarySnapshot>,
        fallbackSettings: SalarySettings,
    ): ResolvedSalaryTerms {
        if (snapshots.isNotEmpty()) {
            val dateEpoch = date.toJulianDayNumber()
            val matched = snapshots
                .filter { it.effectiveEpochDay <= dateEpoch }
                .maxWithOrNull(
                    compareBy<SalarySnapshot> { it.effectiveEpochDay }
                        .thenBy { it.createdAt }
                        .thenBy { it.id },
                )
            if (matched == null) {
                return ResolvedSalaryTerms(
                    monthlyBaseSalary = 0L,
                    standardMonthlyHours = fallbackSettings.standardMonthlyHours.coerceIn(1, 744),
                    overtimeMultiplier = fallbackSettings.overtimeMultiplier.coerceIn(1.0, 5.0),
                    currencyLabel = fallbackSettings.currencyLabel.ifBlank { "تومان" },
                    regularHourlyRate = 0.0,
                    overtimeHourlyRate = 0.0,
                    isConfigured = false,
                )
            }
            val stdHours = matched.standardMonthlyHours.coerceIn(1, 744)
            val otMult = matched.overtimeMultiplier.coerceIn(1.0, 5.0)
            val regular = regularHourlyRate(matched.monthlyBaseSalary, stdHours)
            val overtime = overtimeHourlyRate(regular, otMult)
            return ResolvedSalaryTerms(
                monthlyBaseSalary = matched.monthlyBaseSalary,
                standardMonthlyHours = stdHours,
                overtimeMultiplier = otMult,
                currencyLabel = fallbackSettings.currencyLabel.ifBlank { "تومان" },
                regularHourlyRate = regular,
                overtimeHourlyRate = overtime,
                isConfigured = matched.monthlyBaseSalary > 0L,
                snapshotId = matched.id,
                effectiveFromDateKey = matched.effectiveFromDateKey,
            )
        }

        val stdHours = fallbackSettings.standardMonthlyHours.coerceIn(1, 744)
        val otMult = fallbackSettings.overtimeMultiplier.coerceIn(1.0, 5.0)
        val regular = regularHourlyRate(fallbackSettings.monthlyBaseSalary, stdHours)
        val overtime = overtimeHourlyRate(regular, otMult)
        return ResolvedSalaryTerms(
            monthlyBaseSalary = fallbackSettings.monthlyBaseSalary,
            standardMonthlyHours = stdHours,
            overtimeMultiplier = otMult,
            currencyLabel = fallbackSettings.currencyLabel.ifBlank { "تومان" },
            regularHourlyRate = regular,
            overtimeHourlyRate = overtime,
            isConfigured = fallbackSettings.isConfigured,
        )
    }

    fun calculateDayEarnings(
        date: JalaliDate,
        dayRecords: List<AttendanceRecord>,
        snapshots: List<SalarySnapshot>,
        fallbackSettings: SalarySettings,
    ): DailyEarningsItem {
        val terms = resolveEffectiveTerms(date, snapshots, fallbackSettings)
        var normalMinutes = 0
        var overtimeMinutes = 0
        var hasManual = false
        var hasIncomplete = false

        for (record in dayRecords) {
            if (record.isManualEntry) hasManual = true
            if (record.recordType != RecordType.WORK) continue
            if (WorkCalculator.isIncompleteWorkRecord(record)) {
                hasIncomplete = true
                continue
            }
            val net = maxOf(0, record.netMinutes)
            val ot = maxOf(0, minOf(record.overtimeMinutes, net))
            val normal = net - ot
            normalMinutes += normal
            overtimeMinutes += ot
        }

        val normalEarnings = if (terms.isConfigured && normalMinutes > 0) {
            ((normalMinutes / 60.0) * terms.regularHourlyRate).roundToLong()
        } else {
            0L
        }
        val overtimeEarnings = if (terms.isConfigured && overtimeMinutes > 0) {
            ((overtimeMinutes / 60.0) * terms.overtimeHourlyRate).roundToLong()
        } else {
            0L
        }

        return DailyEarningsItem(
            date = date,
            normalMinutes = normalMinutes,
            overtimeMinutes = overtimeMinutes,
            regularHourlyRate = terms.regularHourlyRate,
            overtimeHourlyRate = terms.overtimeHourlyRate,
            normalEarnings = normalEarnings,
            overtimeEarnings = overtimeEarnings,
            totalEarnings = normalEarnings + overtimeEarnings,
            hasSalaryConfigured = terms.isConfigured,
            hasManualRecord = hasManual,
            hasIncompleteRecord = hasIncomplete,
        )
    }

    fun dailyEarningsForMonth(
        year: Int,
        month: Int,
        records: List<AttendanceRecord>,
        snapshots: List<SalarySnapshot>,
        fallbackSettings: SalarySettings,
    ): List<DailyEarningsItem> {
        val daysInMonth = JalaliDate.daysInMonth(year, month)
        val byDay = records.groupBy { it.date.day }
        return (1..daysInMonth).map { day ->
            val date = JalaliDate(year, month, day)
            calculateDayEarnings(
                date = date,
                dayRecords = byDay[day].orEmpty(),
                snapshots = snapshots,
                fallbackSettings = fallbackSettings,
            )
        }
    }

    fun summarizePeriod(
        label: String,
        records: List<AttendanceRecord>,
        snapshots: List<SalarySnapshot>,
        fallbackSettings: SalarySettings,
    ): PeriodEarningsSummary {
        var totalNormalMin = 0
        var totalOtMin = 0
        var totalNormalEarn = 0L
        var totalOtEarn = 0L
        var rateRegularSum = 0.0
        var rateOtSum = 0.0
        var rateCount = 0
        var anySalaryConfigured = false
        var activeCount = 0
        var manualCount = 0
        var incompleteCount = 0

        val byDate = records.groupBy { it.date.key }
        for ((_, dateRecords) in byDate) {
            val date = dateRecords.first().date
            val dayItem = calculateDayEarnings(date, dateRecords, snapshots, fallbackSettings)
            totalNormalMin += dayItem.normalMinutes
            totalOtMin += dayItem.overtimeMinutes
            totalNormalEarn += dayItem.normalEarnings
            totalOtEarn += dayItem.overtimeEarnings
            if (dayItem.hasSalaryConfigured) {
                anySalaryConfigured = true
                rateRegularSum += dayItem.regularHourlyRate
                rateOtSum += dayItem.overtimeHourlyRate
                rateCount++
            }
            for (r in dateRecords) {
                if (r.isManualEntry) manualCount++
                if (r.recordType == RecordType.WORK) {
                    if (WorkCalculator.isIncompleteWorkRecord(r)) {
                        incompleteCount++
                    } else if (r.netMinutes > 0) {
                        activeCount++
                    }
                }
            }
        }

        if (!anySalaryConfigured && fallbackSettings.isConfigured && snapshots.isEmpty()) {
            anySalaryConfigured = true
        }

        val currentRates = resolveEffectiveTerms(JalaliDate.today(), snapshots, fallbackSettings)
        val avgReg = if (rateCount > 0) rateRegularSum / rateCount else currentRates.regularHourlyRate
        val avgOt = if (rateCount > 0) rateOtSum / rateCount else currentRates.overtimeHourlyRate

        return PeriodEarningsSummary(
            label = label,
            normalMinutes = totalNormalMin,
            overtimeMinutes = totalOtMin,
            normalEarnings = totalNormalEarn,
            overtimeEarnings = totalOtEarn,
            totalEarnings = totalNormalEarn + totalOtEarn,
            averageRegularHourlyRate = avgReg,
            averageOvertimeHourlyRate = avgOt,
            hasSalaryConfigured = anySalaryConfigured,
            activeRecordsCount = activeCount,
            manualRecordsCount = manualCount,
            incompleteRecordsCount = incompleteCount,
        )
    }

    fun weeklyEarningsForMonth(
        year: Int,
        month: Int,
        records: List<AttendanceRecord>,
        snapshots: List<SalarySnapshot>,
        fallbackSettings: SalarySettings,
    ): List<PeriodEarningsSummary> {
        val daysInMonth = JalaliDate.daysInMonth(year, month)
        val ranges = mutableListOf(1 to 7, 8 to 14, 15 to 21, 22 to 28)
        if (daysInMonth >= 29) ranges.add(29 to daysInMonth)

        return ranges.mapIndexed { idx, (start, end) ->
            val weekRecords = records.filter { it.date.day in start..end }
            val label = "هفته ${PersianFormatters.toPersianDigits(idx + 1)} (${PersianFormatters.toPersianDigits(start)} تا ${PersianFormatters.toPersianDigits(end)})"
            summarizePeriod(label, weekRecords, snapshots, fallbackSettings)
        }
    }

    fun formatCurrencyFa(amount: Long, currencyLabel: String = "تومان"): String {
        val sign = if (amount < 0) "−" else ""
        val absStr = kotlin.math.abs(amount).toString()
        val grouped = buildString {
            for (i in absStr.indices) {
                if (i > 0 && (absStr.length - i) % 3 == 0) {
                    append('٬')
                }
                append(absStr[i])
            }
        }
        val persianDigits = PersianFormatters.toPersianDigits(grouped)
        return if (currencyLabel.isNotBlank()) "$sign$persianDigits $currencyLabel" else "$sign$persianDigits"
    }
}
