package com.example.domain.calculation

import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.DailyTrendPoint
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.OvertimeRule
import com.example.domain.model.PeriodStatsSummary
import com.example.domain.model.RecordType
import com.example.domain.model.WorkSettings

data class CalculationResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val rawSpanMinutes: Int = 0,
    val netMinutes: Int = 0,
    val requiredMinutes: Int = 0,
    val overtimeMinutes: Int = 0,
    val shortageMinutes: Int = 0
)

object WorkCalculator {

    fun calculateWorkMetrics(
        date: JalaliDate,
        arrivalMinutes: Int?,
        departureMinutes: Int?,
        breakMinutes: Int,
        isOvernight: Boolean,
        isCustomHoliday: Boolean,
        settings: WorkSettings
    ): CalculationResult {
        if (arrivalMinutes == null || departureMinutes == null) {
            return CalculationResult(
                isValid = false,
                errorMessage = "لطفاً ساعت ورود و خروج را وارد کنید."
            )
        }
        if (arrivalMinutes !in 0..1439 || departureMinutes !in 0..1439) {
            return CalculationResult(
                isValid = false,
                errorMessage = "ساعت واردشده معتبر نیست."
            )
        }
        if (breakMinutes < 0) {
            return CalculationResult(
                isValid = false,
                errorMessage = "مدت استراحت نمی‌تواند منفی باشد."
            )
        }

        val rawSpan = if (isOvernight) {
            if (departureMinutes > arrivalMinutes) {
                // User marked overnight, or span < 24h
                (1440 - arrivalMinutes) + departureMinutes
            } else if (departureMinutes == arrivalMinutes) {
                return CalculationResult(
                    isValid = false,
                    errorMessage = "در شیفت شبانه، ساعت خروج و ورود نمی‌توانند یکسان باشند."
                )
            } else {
                (1440 - arrivalMinutes) + departureMinutes
            }
        } else {
            if (departureMinutes <= arrivalMinutes) {
                return CalculationResult(
                    isValid = false,
                    errorMessage = "ساعت خروج باید بعد از ساعت ورود باشد (برای عبور از نیمه‌شب گزینه شیفت شبانه را فعال کنید)."
                )
            }
            departureMinutes - arrivalMinutes
        }

        if (rawSpan > 24 * 60) {
            return CalculationResult(
                isValid = false,
                errorMessage = "مدت کل حضور نمی‌تواند بیشتر از ۲۴ ساعت باشد."
            )
        }

        if (breakMinutes >= rawSpan) {
            return CalculationResult(
                isValid = false,
                errorMessage = "مدت استراحت باید کمتر از کل زمان حضور باشد."
            )
        }

        val net = rawSpan - breakMinutes
        val isNonWorkingDay = settings.isNonWorkingDay(date, isCustomHoliday)
        val required = settings.requiredMinutesForDay(date, isCustomHoliday)

        val (overtime, shortage) = if (isNonWorkingDay) {
            val ot = when {
                !settings.countHolidayWorkAsOvertime -> 0
                settings.overtimeRule == OvertimeRule.MANUAL_ONLY -> 0
                settings.overtimeRule == OvertimeRule.THRESHOLD_EXCESS ->
                    if (net >= settings.overtimeThresholdMinutes) net else 0
                else -> net
            }
            ot to 0
        } else {
            val diff = net - required
            if (diff > 0) {
                val ot = when (settings.overtimeRule) {
                    OvertimeRule.STANDARD_EXCESS -> diff
                    OvertimeRule.THRESHOLD_EXCESS ->
                        if (diff >= settings.overtimeThresholdMinutes) diff else 0
                    OvertimeRule.MANUAL_ONLY -> 0
                }
                ot to 0
            } else if (diff < 0) {
                0 to (-diff)
            } else {
                0 to 0
            }
        }

        return CalculationResult(
            isValid = true,
            rawSpanMinutes = rawSpan,
            netMinutes = net,
            requiredMinutes = required,
            overtimeMinutes = overtime,
            shortageMinutes = shortage
        )
    }

    fun summarizeMonth(
        year: Int,
        month: Int,
        records: List<AttendanceRecord>,
        settings: WorkSettings = WorkSettings()
    ): MonthlyReportSummary {
        var totalWork = 0
        var totalOvertime = 0
        var totalShortage = 0
        var totalLateness = 0
        val workDates = mutableSetOf<String>()
        val authAbsenceDates = mutableSetOf<String>()
        val unauthAbsenceDates = mutableSetOf<String>()
        val annualLeaveDates = mutableSetOf<String>()
        val medicalLeaveDates = mutableSetOf<String>()
        var hourlyLeaveMinutes = 0
        val missionDates = mutableSetOf<String>()

        for (record in records) {
            when (record.recordType) {
                RecordType.WORK -> {
                    totalWork += record.netMinutes.coerceAtLeast(0)
                    totalOvertime += record.overtimeMinutes.coerceAtLeast(0)
                    totalShortage += record.shortageMinutes.coerceAtLeast(0)
                    totalLateness += calculateLatenessMinutes(record, settings)
                    workDates.add(record.date.key)
                }
                RecordType.ANNUAL_LEAVE -> annualLeaveDates.add(record.date.key)
                RecordType.MEDICAL_LEAVE -> medicalLeaveDates.add(record.date.key)
                RecordType.HOURLY_LEAVE -> hourlyLeaveMinutes += record.leaveMinutes.coerceAtLeast(0)
                RecordType.AUTHORIZED_ABSENCE -> authAbsenceDates.add(record.date.key)
                RecordType.UNAUTHORIZED_ABSENCE -> unauthAbsenceDates.add(record.date.key)
                RecordType.BUSINESS_TRIP -> missionDates.add(record.date.key)
            }
        }

        return MonthlyReportSummary(
            year = year,
            month = month,
            totalWorkMinutes = totalWork,
            totalOvertimeMinutes = totalOvertime,
            totalShortageMinutes = totalShortage,
            attendanceDays = workDates.size,
            authorizedAbsenceDays = authAbsenceDates.size,
            unauthorizedAbsenceDays = unauthAbsenceDates.size,
            annualLeaveDays = annualLeaveDates.size,
            medicalLeaveDays = medicalLeaveDates.size,
            hourlyLeaveMinutes = hourlyLeaveMinutes,
            businessTripDays = missionDates.size,
            records = records.sortedWith(compareBy({ it.date }, { it.id })),
            totalLatenessMinutes = totalLateness
        )
    }

    fun calculateLatenessMinutes(record: AttendanceRecord, settings: WorkSettings): Int {
        if (record.recordType != RecordType.WORK) return 0
        val arrival = record.arrivalMinutes ?: return 0
        if (record.isOvernight && arrival >= 12 * 60) return 0
        val dow = record.date.persianDayOfWeek()
        if (settings.weekendDays.contains(dow) || !settings.workingDays.contains(dow)) return 0
        return (arrival - settings.expectedStartMinutes).coerceAtLeast(0)
    }

    fun summarizePeriod(
        label: String,
        records: List<AttendanceRecord>,
        settings: WorkSettings
    ): PeriodStatsSummary {
        var totalWork = 0
        var totalOvertime = 0
        var totalShortage = 0
        var totalLateness = 0
        val workDates = mutableSetOf<String>()
        val absenceDates = mutableSetOf<String>()
        val leaveDates = mutableSetOf<String>()
        var hourlyLeaveMins = 0
        val tripDates = mutableSetOf<String>()

        for (r in records) {
            when (r.recordType) {
                RecordType.WORK -> {
                    totalWork += r.netMinutes.coerceAtLeast(0)
                    totalOvertime += r.overtimeMinutes.coerceAtLeast(0)
                    totalShortage += r.shortageMinutes.coerceAtLeast(0)
                    totalLateness += calculateLatenessMinutes(r, settings)
                    workDates.add(r.date.key)
                }
                RecordType.ANNUAL_LEAVE, RecordType.MEDICAL_LEAVE -> leaveDates.add(r.date.key)
                RecordType.HOURLY_LEAVE -> hourlyLeaveMins += r.leaveMinutes.coerceAtLeast(0)
                RecordType.AUTHORIZED_ABSENCE, RecordType.UNAUTHORIZED_ABSENCE -> absenceDates.add(r.date.key)
                RecordType.BUSINESS_TRIP -> tripDates.add(r.date.key)
            }
        }

        return PeriodStatsSummary(
            label = label,
            totalWorkMinutes = totalWork,
            totalOvertimeMinutes = totalOvertime,
            totalShortageMinutes = totalShortage,
            totalLatenessMinutes = totalLateness,
            attendanceDays = workDates.size,
            absenceDays = absenceDates.size,
            leaveDays = leaveDates.size,
            hourlyLeaveMinutes = hourlyLeaveMins,
            businessTripDays = tripDates.size,
            records = records.sortedWith(compareBy({ it.date }, { it.id }))
        )
    }

    fun summarizeWeeklyForMonth(
        year: Int,
        month: Int,
        records: List<AttendanceRecord>,
        settings: WorkSettings
    ): List<PeriodStatsSummary> {
        val daysInMonth = JalaliDate.daysInMonth(year, month)
        val ranges = listOf(
            1..7,
            8..14,
            15..21,
            22..28,
            29..daysInMonth
        ).filter { !it.isEmpty() }

        return ranges.mapIndexed { idx, range ->
            val weekRecords = records.filter { it.date.day in range }
            val label = "هفته ${PersianFormatters.toPersianDigits(idx + 1)} (${PersianFormatters.toPersianDigits(range.first)} تا ${PersianFormatters.toPersianDigits(range.last)})"
            summarizePeriod(label, weekRecords, settings)
        }
    }

    fun dailyTrendForMonth(
        year: Int,
        month: Int,
        records: List<AttendanceRecord>,
        settings: WorkSettings
    ): List<DailyTrendPoint> {
        val daysInMonth = JalaliDate.daysInMonth(year, month)
        val byDay = records.groupBy { it.date.day }
        return (1..daysInMonth).map { day ->
            val dayRecords = byDay[day].orEmpty()
            var work = 0
            var ot = 0
            var sh = 0
            var late = 0
            for (r in dayRecords) {
                if (r.recordType == RecordType.WORK) {
                    work += r.netMinutes.coerceAtLeast(0)
                    ot += r.overtimeMinutes.coerceAtLeast(0)
                    sh += r.shortageMinutes.coerceAtLeast(0)
                    late += calculateLatenessMinutes(r, settings)
                }
            }
            DailyTrendPoint(
                day = day,
                workMinutes = work,
                overtimeMinutes = ot,
                shortageMinutes = sh,
                latenessMinutes = late
            )
        }
    }

    fun remainingAnnualLeaveDays(
        yearRecords: List<AttendanceRecord>,
        settings: WorkSettings
    ): Double {
        val fullDaysUsed = yearRecords
            .filter { it.recordType == RecordType.ANNUAL_LEAVE }
            .map { it.date.key }
            .distinct()
            .size
        return (settings.annualLeaveQuotaDays - fullDaysUsed).coerceAtLeast(0).toDouble()
    }
}
