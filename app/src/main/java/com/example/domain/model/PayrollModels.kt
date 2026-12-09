package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class PayrollCalculationMode(val titleFa: String) {
    FIXED("ثابت"),
    VARIABLE("متغیر"),
    COMPUTED("محاسباتی"),
}

@Serializable
enum class DeductionCalculationMode(val titleFa: String) {
    COMPUTED("محاسباتی"),
    FIXED("ثابت"),
    PERCENTAGE("درصدی"),
    VARIABLE("متغیر"),
    MANUAL("دستی"),
}

@Serializable
enum class DeductionPercentageBasis(val titleFa: String) {
    INSURABLE_EARNINGS("دستمزد مشمول بیمه"),
    BASE_SALARY("حقوق پایه"),
    GROSS_EARNINGS("جمع کل دریافتی"),
}

@Serializable
enum class EarningItemType(
    val titleFa: String,
    val defaultMode: PayrollCalculationMode,
    val defaultInsurable: Boolean,
    val isRecurringBenefitByDefault: Boolean,
) {
    BASE_SALARY(
        titleFa = "حقوق پایه",
        defaultMode = PayrollCalculationMode.COMPUTED,
        defaultInsurable = true,
        isRecurringBenefitByDefault = false,
    ),
    OVERTIME(
        titleFa = "اضافه‌کاری",
        defaultMode = PayrollCalculationMode.COMPUTED,
        defaultInsurable = true,
        isRecurringBenefitByDefault = false,
    ),
    WORKER_VOUCHER(
        titleFa = "بن کارگری",
        defaultMode = PayrollCalculationMode.COMPUTED,
        defaultInsurable = true,
        isRecurringBenefitByDefault = true,
    ),
    HOUSING_ALLOWANCE(
        titleFa = "حق مسکن",
        defaultMode = PayrollCalculationMode.COMPUTED,
        defaultInsurable = true,
        isRecurringBenefitByDefault = true,
    ),
    GROCERY_ALLOWANCE(
        titleFa = "خواربار",
        defaultMode = PayrollCalculationMode.FIXED,
        defaultInsurable = true,
        isRecurringBenefitByDefault = true,
    ),
    SUPPLEMENTAL_SUBSIDY(
        titleFa = "یارانه تکمیلی",
        defaultMode = PayrollCalculationMode.FIXED,
        defaultInsurable = true,
        isRecurringBenefitByDefault = true,
    ),
    CHILD_ALLOWANCE(
        titleFa = "حق اولاد",
        defaultMode = PayrollCalculationMode.COMPUTED,
        defaultInsurable = false, // معاف از کسر حق بیمه مطابق قانون تأمین اجتماعی
        isRecurringBenefitByDefault = true,
    ),
    BENEFITS(
        titleFa = "مزایا",
        defaultMode = PayrollCalculationMode.FIXED,
        defaultInsurable = true,
        isRecurringBenefitByDefault = true,
    ),
    BONUS(
        titleFa = "پاداش",
        defaultMode = PayrollCalculationMode.VARIABLE,
        defaultInsurable = false,
        isRecurringBenefitByDefault = false,
    ),
    MISSION_ALLOWANCE(
        titleFa = "حق مأموریت",
        defaultMode = PayrollCalculationMode.VARIABLE,
        defaultInsurable = false, // معاف از بیمه مطابق ماده ۳۰ تأمین اجتماعی
        isRecurringBenefitByDefault = false,
    ),
    OTHER_EARNINGS(
        titleFa = "سایر دریافتی‌ها",
        defaultMode = PayrollCalculationMode.VARIABLE,
        defaultInsurable = false,
        isRecurringBenefitByDefault = false,
    ),
}

@Serializable
enum class DeductionItemType(
    val titleFa: String,
    val defaultMode: DeductionCalculationMode,
) {
    SOCIAL_SECURITY(
        titleFa = "بیمه تأمین اجتماعی",
        defaultMode = DeductionCalculationMode.COMPUTED,
    ),
    SUPPLEMENTAL_INSURANCE(
        titleFa = "بیمه تکمیلی",
        defaultMode = DeductionCalculationMode.FIXED,
    ),
    COMPANY_FUND(
        titleFa = "حق عضویت صندوق شرکت",
        defaultMode = DeductionCalculationMode.FIXED,
    ),
    ABSENCE(
        titleFa = "غیبت",
        defaultMode = DeductionCalculationMode.COMPUTED,
    ),
    OTHER_DEDUCTIONS(
        titleFa = "سایر کسورات",
        defaultMode = DeductionCalculationMode.VARIABLE,
    ),
}

@Serializable
data class VariableMemoryEntry(
    val amount: Long = 0L,
    val hours: Double = 0.0,
    val percentage: Double = 0.0,
    val absentDays: Int = 0,
    val absentHours: Double = 0.0,
    val note: String = "",
    val savedYear: Int = 0,
    val savedMonth: Int = 0,
)

@Serializable
data class PayrollEarningLine(
    val type: EarningItemType,
    val enabled: Boolean = true,
    val mode: PayrollCalculationMode = type.defaultMode,
    val amount: Long = 0L,
    val manualInputAmount: Long = 0L,
    val hours: Double = 0.0,
    val useAttendanceOvertime: Boolean = true,
    val childrenCount: Int = 0,
    val isInsurable: Boolean = type.defaultInsurable,
    val isSuggestedFromPreviousMonth: Boolean = false,
    val isManuallyEdited: Boolean = false,
    val note: String = "",
    val formulaExplanationFa: String = "",
)

@Serializable
data class PayrollDeductionLine(
    val type: DeductionItemType,
    val enabled: Boolean = true,
    val mode: DeductionCalculationMode = type.defaultMode,
    val amount: Long = 0L,
    val manualInputAmount: Long = 0L,
    val percentage: Double = 0.0,
    val percentageBasis: DeductionPercentageBasis = DeductionPercentageBasis.BASE_SALARY,
    val absentDays: Int = 0,
    val absentHours: Double = 0.0,
    val useAttendanceAbsence: Boolean = true,
    val skippedDueToBaseProration: Boolean = false,
    val isSuggestedFromPreviousMonth: Boolean = false,
    val isManuallyEdited: Boolean = false,
    val note: String = "",
    val formulaExplanationFa: String = "",
)

@Serializable
data class AnnualLegalWageProfile(
    val jalaliYear: Int,
    val sourceName: String,
    val circularNumber: String,
    val circularDateFa: String,
    val effectiveDateFa: String,
    val isVerified: Boolean,
    val requiresManualConfirmation: Boolean,
    val isCustomized: Boolean = false,
    val dailyMinWageRial: Long,
    val monthlyMinWage30DaysRial: Long,
    val monthlyMinWage31DaysRial: Long,
    val dailySeniorityAllowanceRial: Long,
    val workerFoodAllowanceRial: Long,
    val housingAllowanceRial: Long,
    val childAllowancePerChildRial: Long,
    val marriageAllowanceRial: Long,
    val groceryAllowanceRial: Long = 0L,
    val supplementalSubsidyRial: Long = 0L,
    val overtimeMultiplier: Double = 1.4,
    val ssoEmployeePercent: Double = 7.0,
    val ssoMaxDailyWageCapRial: Long,
    val notesFa: String = "",
)

@Serializable
data class PayrollEmployeeSettings(
    val employeeId: String = "default",
    val employeeName: String = "",
    val currencyLabel: String = "تومان",
    val standardMonthlyHours: Int = 220,
    val overtimeMultiplierOverride: Double? = null,
    val eligibleChildrenCount: Int = 0,
    val hasOneYearTenureForSeniority: Boolean = false,
    val isMarriedForAllowance: Boolean = false,
    val prorateBaseSalaryByPayableDays: Boolean = false,
    val dailyMissionRate: Long = 0L,
    val fixedEarnings: Map<String, Long> = emptyMap(),
    val earningModes: Map<String, PayrollCalculationMode> = emptyMap(),
    val earningEnabled: Map<String, Boolean> = emptyMap(),
    val earningInsurable: Map<String, Boolean> = emptyMap(),
    val earningNotes: Map<String, String> = emptyMap(),
    val lastVariableEarnings: Map<String, VariableMemoryEntry> = emptyMap(),
    val fixedDeductions: Map<String, Long> = emptyMap(),
    val deductionPercentages: Map<String, Double> = emptyMap(),
    val deductionPercentageBasis: Map<String, DeductionPercentageBasis> = emptyMap(),
    val deductionModes: Map<String, DeductionCalculationMode> = emptyMap(),
    val deductionEnabled: Map<String, Boolean> = emptyMap(),
    val deductionNotes: Map<String, String> = emptyMap(),
    val lastVariableDeductions: Map<String, VariableMemoryEntry> = emptyMap(),
) {
    fun modeFor(type: EarningItemType): PayrollCalculationMode =
        earningModes[type.name] ?: type.defaultMode

    fun isEnabled(type: EarningItemType): Boolean =
        earningEnabled[type.name] ?: true

    fun isInsurable(type: EarningItemType): Boolean =
        earningInsurable[type.name] ?: type.defaultInsurable

    fun fixedAmountFor(type: EarningItemType): Long =
        maxOf(0L, fixedEarnings[type.name] ?: 0L)

    fun modeFor(type: DeductionItemType): DeductionCalculationMode =
        deductionModes[type.name] ?: type.defaultMode

    fun isEnabled(type: DeductionItemType): Boolean =
        deductionEnabled[type.name] ?: true

    fun fixedAmountFor(type: DeductionItemType): Long =
        maxOf(0L, fixedDeductions[type.name] ?: 0L)

    fun percentageFor(type: DeductionItemType, defaultPercent: Double = 0.0): Double =
        deductionPercentages[type.name] ?: defaultPercent

    fun percentageBasisFor(type: DeductionItemType): DeductionPercentageBasis =
        deductionPercentageBasis[type.name] ?: if (type == DeductionItemType.SOCIAL_SECURITY) {
            DeductionPercentageBasis.INSURABLE_EARNINGS
        } else {
            DeductionPercentageBasis.BASE_SALARY
        }
}

@Serializable
data class MonthlyPayrollRecord(
    val id: Long = 0L,
    val employeeId: String = "default",
    val employeeName: String = "",
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val currencyLabel: String = "تومان",
    val daysInMonth: Int,
    val payableDays: Int,
    val attendanceWorkDays: Int = 0,
    val attendanceLeaveDays: Int = 0,
    val attendanceBusinessTripDays: Int = 0,
    val attendanceAbsentDays: Int = 0,
    val attendanceOvertimeMinutes: Int = 0,
    val attendanceShortageMinutes: Int = 0,
    val proratedBaseByAbsence: Boolean = false,
    val earnings: List<PayrollEarningLine>,
    val deductions: List<PayrollDeductionLine>,
    val baseSalaryAmount: Long = 0L,
    val overtimeAmount: Long = 0L,
    val fixedBenefitsTotal: Long = 0L,
    val variableBenefitsTotal: Long = 0L,
    val insurableEarningsTotal: Long = 0L,
    val ssoCappedInsurableBase: Long = 0L,
    val grossEarnings: Long = 0L,
    val totalDeductions: Long = 0L,
    val netPay: Long = 0L,
    val annualLegalProfile: AnnualLegalWageProfile,
    val employeeSettingsSnapshot: PayrollEmployeeSettings,
    val linkedSalarySnapshotId: Long? = null,
    val isSavedSnapshot: Boolean = false,
    val isManuallyConfirmed: Boolean = false,
    val notes: String = "",
    val calculationSummaryFa: String = "",
    val calculatedAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)
