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
    val shortageMinutes: Int = 0,
)

object WorkCalculator {
    fun calculateWorkMetrics(
        date: JalaliDate,
        arrivalMinutes: Int?,
        departureMinutes: Int?,
        breakMinutes: Int,
        isOvernight: Boolean,
        isCustomHoliday: Boolean,
        settings: WorkSettings,
    ): CalculationResult {
        if (arrivalMinutes == null || departureMinutes == null) {
            return CalculationResult(
                isValid = false,
                errorMessage = "لطفاً ساعت ورود و خروج را وارد کنید.",
            )
        }
        if (arrivalMinutes !in 0..1439 || departureMinutes !in 0..1439) {
            return CalculationResult(
                isValid = false,
                errorMessage = "ساعت واردشده معتبر نیست.",
            )
        }
        if (breakMinutes < 0) {
            return CalculationResult(
                isValid = false,
                errorMessage = "مدت استراحت نمی‌تواند منفی باشد.",
            )
        }

        val rawSpan: Int = if (isOvernight) {
            if (departureMinutes == arrivalMinutes) {
                return CalculationResult(
                    isValid = false,
                    errorMessage = "در شیفت شبانه، ساعت خروج و ورود نمی‌توانند یکسان باشند.",
                )
            }
            1440 - arrivalMinutes + departureMinutes
        } else {
            if (departureMinutes <= arrivalMinutes) {
                return CalculationResult(
                    isValid = false,
                    errorMessage = "ساعت خروج باید بعد از ساعت ورود باشد (برای عبور از نیمه‌شب گزینه شیفت شبانه را فعال کنید).",
                )
            }
            departureMinutes - arrivalMinutes
        }

        if (rawSpan > 24 * 60) {
            return CalculationResult(
                isValid = false,
                errorMessage = "مدت کل حضور نمی‌تواند بیشتر از ۲۴ ساعت باشد.",
            )
        }

        if (breakMinutes >= rawSpan) {
            return CalculationResult(
                isValid = false,
                errorMessage = "مدت استراحت باید کمتر از کل زمان حضور باشد.",
            )
        }

        val net = rawSpan - breakMinutes
        val nonWorking = settings.isNonWorkingDay(date, isCustomHoliday)
        val required = settings.requiredMinutesForDay(date, isCustomHoliday)

        var overtime = 0
        var shortage = 0

        if (nonWorking) {
            overtime = when {
                !settings.countHolidayWorkAsOvertime || settings.overtimeRule == OvertimeRule.MANUAL_ONLY -> 0
                settings.overtimeRule == OvertimeRule.THRESHOLD_EXCESS ->
                    if (net >= settings.overtimeThresholdMinutes) net else 0
                else -> net
            }
            shortage = 0
        } else {
            val diff = net - required
            if (diff > 0) {
                overtime = when (settings.overtimeRule) {
                    OvertimeRule.STANDARD_EXCESS -> diff
                    OvertimeRule.THRESHOLD_EXCESS ->
                        if (diff >= settings.overtimeThresholdMinutes) diff else 0
                    OvertimeRule.MANUAL_ONLY -> 0
                }
                shortage = 0
            } else if (diff < 0) {
                overtime = 0
                shortage = -diff
            }
        }

        return CalculationResult(
            isValid = true,
            rawSpanMinutes = rawSpan,
            netMinutes = net,
            requiredMinutes = required,
            overtimeMinutes = overtime,
            shortageMinutes = shortage,
        )
    }

    fun calculateLatenessMinutes(record: AttendanceRecord, settings: WorkSettings): Int {
        if (record.recordType != RecordType.WORK) return 0
        val arrival = record.arrivalMinutes ?: return 0
        if (record.isOvernight && arrival >= 12 * 60) return 0
        val dow = record.date.persianDayOfWeek()
        if (dow in settings.weekendDays || dow !in settings.workingDays) return 0
        return maxOf(0, arrival - settings.expectedStartMinutes)
    }

    fun summarizeMonth(
        year: Int,
        month: Int,
        records: List<AttendanceRecord>,
        settings: WorkSettings = WorkSettings(),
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
                    totalWork += maxOf(0, record.netMinutes)
                    totalOvertime += maxOf(0, record.overtimeMinutes)
                    totalShortage += maxOf(0, record.shortageMinutes)
                    totalLateness += calculateLatenessMinutes(record, settings)
                    workDates.add(record.date.key)
                }
                RecordType.ANNUAL_LEAVE -> annualLeaveDates.add(record.date.key)
                RecordType.MEDICAL_LEAVE -> medicalLeaveDates.add(record.date.key)
                RecordType.HOURLY_LEAVE -> hourlyLeaveMinutes += maxOf(0, record.leaveMinutes)
                RecordType.AUTHORIZED_ABSENCE -> authAbsenceDates.add(record.date.key)
                RecordType.UNAUTHORIZED_ABSENCE -> unauthAbsenceDates.add(record.date.key)
                RecordType.BUSINESS_TRIP -> missionDates.add(record.date.key)
            }
        }

        val sorted = records.sortedWith(compareBy<AttendanceRecord> { it.date }.thenBy { it.id })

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
            records = sorted,
            totalLatenessMinutes = totalLateness,
        )
    }

    fun summarizePeriod(
        label: String,
        records: List<AttendanceRecord>,
        settings: WorkSettings,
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
                    totalWork += maxOf(0, r.netMinutes)
                    totalOvertime += maxOf(0, r.overtimeMinutes)
                    totalShortage += maxOf(0, r.shortageMinutes)
                    totalLateness += calculateLatenessMinutes(r, settings)
                    workDates.add(r.date.key)
                }
                RecordType.ANNUAL_LEAVE, RecordType.MEDICAL_LEAVE -> leaveDates.add(r.date.key)
                RecordType.HOURLY_LEAVE -> hourlyLeaveMins += maxOf(0, r.leaveMinutes)
                RecordType.AUTHORIZED_ABSENCE, RecordType.UNAUTHORIZED_ABSENCE -> absenceDates.add(r.date.key)
                RecordType.BUSINESS_TRIP -> tripDates.add(r.date.key)
            }
        }

        val sorted = records.sortedWith(compareBy<AttendanceRecord> { it.date }.thenBy { it.id })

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
            records = sorted,
        )
    }

    fun summarizeWeeklyForMonth(
        year: Int,
        month: Int,
        records: List<AttendanceRecord>,
        settings: WorkSettings,
    ): List<PeriodStatsSummary> {
        val daysInMonth = JalaliDate.daysInMonth(year, month)
        val ranges = mutableListOf(
            1 to 7,
            8 to 14,
            15 to 21,
            22 to 28,
        )
        if (daysInMonth >= 29) {
            ranges.add(29 to daysInMonth)
        }

        return ranges.mapIndexed { idx, (start, end) ->
            val weekRecords = records.filter { it.date.day in start..end }
            val label = "هفته ${PersianFormatters.toPersianDigits(idx + 1)} (${PersianFormatters.toPersianDigits(start)} تا ${PersianFormatters.toPersianDigits(end)})"
            summarizePeriod(label, weekRecords, settings)
        }
    }

    fun dailyTrendForMonth(
        year: Int,
        month: Int,
        records: List<AttendanceRecord>,
        settings: WorkSettings,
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
                    work += maxOf(0, r.netMinutes)
                    ot += maxOf(0, r.overtimeMinutes)
                    sh += maxOf(0, r.shortageMinutes)
                    late += calculateLatenessMinutes(r, settings)
                }
            }
            DailyTrendPoint(
                day = day,
                workMinutes = work,
                overtimeMinutes = ot,
                shortageMinutes = sh,
                latenessMinutes = late,
            )
        }
    }

    fun remainingAnnualLeaveDays(yearRecords: List<AttendanceRecord>, settings: WorkSettings): Int {
        val fullDaysUsed = yearRecords
            .filter { it.recordType == RecordType.ANNUAL_LEAVE }
            .map { it.date.key }
            .toSet()
            .size
        return maxOf(0, settings.annualLeaveQuotaDays - fullDaysUsed)
    }
}
