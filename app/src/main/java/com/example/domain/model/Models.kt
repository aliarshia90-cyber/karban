package com.example.domain.model

import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat

enum class RecordType(
    val titleFa: String,
    val shortLabelFa: String,
    val countsAsWorkHours: Boolean,
    val countsAsAbsenceDay: Boolean,
    val isLeaveType: Boolean
) {
    WORK(
        titleFa = "حضور کاری",
        shortLabelFa = "حضور",
        countsAsWorkHours = true,
        countsAsAbsenceDay = false,
        isLeaveType = false
    ),
    ANNUAL_LEAVE(
        titleFa = "مرخصی استحقاقی",
        shortLabelFa = "استحقاقی",
        countsAsWorkHours = false,
        countsAsAbsenceDay = false,
        isLeaveType = true
    ),
    MEDICAL_LEAVE(
        titleFa = "مرخصی استعلاجی",
        shortLabelFa = "استعلاجی",
        countsAsWorkHours = false,
        countsAsAbsenceDay = false,
        isLeaveType = true
    ),
    HOURLY_LEAVE(
        titleFa = "مرخصی ساعتی",
        shortLabelFa = "ساعتی",
        countsAsWorkHours = false,
        countsAsAbsenceDay = false,
        isLeaveType = true
    ),
    AUTHORIZED_ABSENCE(
        titleFa = "غیبت موجه",
        shortLabelFa = "غیبت موجه",
        countsAsWorkHours = false,
        countsAsAbsenceDay = true,
        isLeaveType = false
    ),
    UNAUTHORIZED_ABSENCE(
        titleFa = "غیبت غیرموجه",
        shortLabelFa = "غیبت غیرموجه",
        countsAsWorkHours = false,
        countsAsAbsenceDay = true,
        isLeaveType = false
    ),
    BUSINESS_TRIP(
        titleFa = "ماموریت کاری",
        shortLabelFa = "ماموریت",
        countsAsWorkHours = false,
        countsAsAbsenceDay = false,
        isLeaveType = false
    )
}

enum class OvertimeRule(val titleFa: String, val descriptionFa: String) {
    STANDARD_EXCESS(
        titleFa = "مازاد بر ساعت موظف",
        descriptionFa = "هر مقدار کارکرد بیشتر از ساعت موظف روزانه به عنوان اضافه‌کاری محاسبه می‌شود."
    ),
    THRESHOLD_EXCESS(
        titleFa = "با آستانه حداقل اضافه‌کاری",
        descriptionFa = "اضافه‌کاری تنها در صورتی ثبت می‌شود که مازاد کارکرد حداقل به آستانه تعیین‌شده برسد."
    ),
    MANUAL_ONLY(
        titleFa = "محاسبه نشدن خودکار اضافه‌کاری",
        descriptionFa = "اضافه‌کاری به صورت خودکار ۰ در نظر گرفته می‌شود و فقط در اصلاح دستی ثبت می‌گردد."
    )
}

data class WorkSettings(
    val dailyRequiredMinutes: Int = 480,
    val workingDays: Set<Int> = setOf(0, 1, 2, 3, 4), // شنبه تا چهارشنبه
    val weekendDays: Set<Int> = setOf(5, 6), // پنج‌شنبه و جمعه
    val useCustomSchedule: Boolean = false,
    val customScheduleMinutes: Map<Int, Int> = mapOf(
        0 to 480,
        1 to 480,
        2 to 480,
        3 to 480,
        4 to 480,
        5 to 240,
        6 to 0
    ),
    val overtimeRule: OvertimeRule = OvertimeRule.STANDARD_EXCESS,
    val overtimeThresholdMinutes: Int = 15,
    val countHolidayWorkAsOvertime: Boolean = true,
    val annualLeaveQuotaDays: Int = 26,
    val dateFormat: JalaliDateFormat = JalaliDateFormat.WEEKDAY_FULL,
    val isDemoModeEnabled: Boolean = false
) {
    fun requiredMinutesForDay(date: JalaliDate, isCustomHoliday: Boolean): Int {
        if (isCustomHoliday) return 0
        val dow = date.persianDayOfWeek()
        if (weekendDays.contains(dow) || !workingDays.contains(dow)) return 0
        return if (useCustomSchedule) {
            (customScheduleMinutes[dow] ?: dailyRequiredMinutes).coerceAtLeast(0)
        } else {
            dailyRequiredMinutes.coerceAtLeast(0)
        }
    }

    fun isNonWorkingDay(date: JalaliDate, isCustomHoliday: Boolean): Boolean {
        val dow = date.persianDayOfWeek()
        return isCustomHoliday || weekendDays.contains(dow) || !workingDays.contains(dow)
    }
}

data class AttendanceRecord(
    val id: Long = 0L,
    val date: JalaliDate,
    val recordType: RecordType,
    val arrivalMinutes: Int? = null,
    val departureMinutes: Int? = null,
    val breakMinutes: Int = 0,
    val isOvernight: Boolean = false,
    val leaveMinutes: Int = 0,
    val netMinutes: Int = 0,
    val overtimeMinutes: Int = 0,
    val shortageMinutes: Int = 0,
    val isManualOverride: Boolean = false,
    val notes: String = "",
    val isDemoData: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CustomHoliday(
    val dateKey: String,
    val title: String
)

data class MonthlyReportSummary(
    val year: Int,
    val month: Int,
    val totalWorkMinutes: Int,
    val totalOvertimeMinutes: Int,
    val totalShortageMinutes: Int,
    val attendanceDays: Int,
    val authorizedAbsenceDays: Int,
    val unauthorizedAbsenceDays: Int,
    val annualLeaveDays: Int,
    val medicalLeaveDays: Int,
    val hourlyLeaveMinutes: Int,
    val businessTripDays: Int,
    val records: List<AttendanceRecord>
) {
    val totalAbsenceDays: Int
        get() = authorizedAbsenceDays + unauthorizedAbsenceDays
}
