package com.example

import com.example.domain.calculation.MonthlyPayrollDraft
import com.example.domain.calculation.PayrollCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.DeductionCalculationMode
import com.example.domain.model.DeductionItemType
import com.example.domain.model.DeductionPercentageBasis
import com.example.domain.model.EarningItemType
import com.example.domain.model.PayrollCalculationMode
import com.example.domain.model.PayrollDeductionLine
import com.example.domain.model.PayrollEarningLine
import com.example.domain.model.PayrollEmployeeSettings
import com.example.domain.model.RecordType
import com.example.domain.model.VariableMemoryEntry
import com.example.domain.model.WorkSettings
import com.example.domain.payroll.AnnualLegalWageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToLong

class KarbanPayrollUnitTest {

    @Test
    fun annualLegalCatalogContainsVerifiedOfficialCircularsFor1403To1405AndFlags1406() {
        val p1403 = AnnualLegalWageCatalog.defaultProfileForYear(1403)
        assertTrue(p1403.isVerified)
        assertFalse(p1403.requiresManualConfirmation)
        assertEquals("بخشنامه مزد ۲۷۶۷۱۶", p1403.circularNumber)
        assertEquals(2_388_728L, p1403.dailyMinWageRial)
        assertEquals(14_000_000L, p1403.workerFoodAllowanceRial)
        assertEquals(9_000_000L, p1403.housingAllowanceRial)
        assertEquals(7_166_184L, p1403.childAllowancePerChildRial)

        val p1404 = AnnualLegalWageCatalog.defaultProfileForYear(1404)
        assertTrue(p1404.isVerified)
        assertFalse(p1404.requiresManualConfirmation)
        assertEquals("بخشنامه مزد ۲۳۱۷۱۱", p1404.circularNumber)
        assertEquals(3_463_656L, p1404.dailyMinWageRial)
        assertEquals(22_000_000L, p1404.workerFoodAllowanceRial)
        assertEquals(10_390_968L, p1404.childAllowancePerChildRial)

        val p1405 = AnnualLegalWageCatalog.defaultProfileForYear(1405)
        assertTrue(p1405.isVerified)
        assertFalse(p1405.requiresManualConfirmation)
        assertEquals("بخشنامه مزد ۶۶۸۲", p1405.circularNumber)
        assertEquals(5_541_850L, p1405.dailyMinWageRial)
        assertEquals(30_000_000L, p1405.housingAllowanceRial)
        assertEquals(16_625_550L, p1405.childAllowancePerChildRial)

        val p1406 = AnnualLegalWageCatalog.defaultProfileForYear(1406)
        assertFalse(p1406.isVerified)
        assertTrue(p1406.requiresManualConfirmation)
    }

    @Test
    fun allElevenEarningsAndFiveDeductionsComputeWithOvertimeChildrenAndNotes() {
        val annual1404 = AnnualLegalWageCatalog.defaultProfileForYear(1404)
        val employee = PayrollEmployeeSettings(
            currencyLabel = "تومان",
            standardMonthlyHours = 220,
            eligibleChildrenCount = 2,
            hasOneYearTenureForSeniority = true,
            isMarriedForAllowance = true,
            fixedEarnings = mapOf(
                EarningItemType.BASE_SALARY.name to 22_000_000L,
                EarningItemType.GROCERY_ALLOWANCE.name to 500_000L,
                EarningItemType.SUPPLEMENTAL_SUBSIDY.name to 1_000_000L,
            ),
            fixedDeductions = mapOf(
                DeductionItemType.SUPPLEMENTAL_INSURANCE.name to 850_000L,
                DeductionItemType.COMPANY_FUND.name to 300_000L,
            ),
        )

        val attendance = listOf(
            AttendanceRecord(
                id = 1L,
                date = JalaliDate(1404, 2, 6),
                recordType = RecordType.WORK,
                arrivalMinutes = 8 * 60,
                departureMinutes = 18 * 60,
                breakMinutes = 0,
                netMinutes = 600,
                overtimeMinutes = 600, // 10 hours overtime
            ),
        )

        val draft = MonthlyPayrollDraft(
            earningsOverrides = mapOf(
                EarningItemType.BONUS to PayrollEarningLine(
                    type = EarningItemType.BONUS,
                    mode = PayrollCalculationMode.VARIABLE,
                    manualInputAmount = 3_000_000L,
                    isManuallyEdited = true,
                    note = "پاداش عملکرد",
                ),
                EarningItemType.MISSION_ALLOWANCE to PayrollEarningLine(
                    type = EarningItemType.MISSION_ALLOWANCE,
                    mode = PayrollCalculationMode.VARIABLE,
                    manualInputAmount = 1_500_000L,
                    isManuallyEdited = true,
                ),
                EarningItemType.OTHER_EARNINGS to PayrollEarningLine(
                    type = EarningItemType.OTHER_EARNINGS,
                    mode = PayrollCalculationMode.VARIABLE,
                    manualInputAmount = 250_000L,
                    isManuallyEdited = true,
                ),
            ),
            deductionsOverrides = mapOf(
                DeductionItemType.OTHER_DEDUCTIONS to PayrollDeductionLine(
                    type = DeductionItemType.OTHER_DEDUCTIONS,
                    mode = DeductionCalculationMode.MANUAL,
                    manualInputAmount = 200_000L,
                    isManuallyEdited = true,
                    note = "کسر وام",
                ),
            ),
        )

        val payroll = PayrollCalculator.calculateMonthlyPayroll(
            jalaliYear = 1404,
            jalaliMonth = 2, // Ordibehesht -> 31 days
            records = attendance,
            workSettings = WorkSettings(),
            salarySnapshots = emptyList(),
            employeeSettings = employee,
            annualProfile = annual1404,
            draft = draft,
        )

        assertEquals(31, payroll.daysInMonth)
        assertEquals(11, payroll.earnings.size)
        assertEquals(5, payroll.deductions.size)

        // Base = 22,000,000; 10h OT @ (22M/220 * 1.4 = 140,000/h) = 1,400,000
        assertEquals(22_000_000L, payroll.baseSalaryAmount)
        assertEquals(1_400_000L, payroll.overtimeAmount)

        // Child allowance = 2 * 1,039,097 Toman = 2,078,194 Toman (exempt from SSO)
        val childLine = payroll.earnings.first { it.type == EarningItemType.CHILD_ALLOWANCE }
        assertEquals(2_078_194L, childLine.amount)
        assertFalse(childLine.isInsurable)

        // Mission & Bonus default exempt from SSO -> verify SSO only taxes insurable earnings
        val ssoLine = payroll.deductions.first { it.type == DeductionItemType.SOCIAL_SECURITY }
        val expectedInsurable = payroll.earnings.filter { it.enabled && it.isInsurable }.sumOf { it.amount }
        assertEquals(expectedInsurable, payroll.insurableEarningsTotal)
        assertEquals((minOf(expectedInsurable, payroll.ssoCappedInsurableBase) * 0.07).roundToLong(), ssoLine.amount)

        val suppLine = payroll.deductions.first { it.type == DeductionItemType.SUPPLEMENTAL_INSURANCE }
        assertEquals(850_000L, suppLine.amount)
        val otherDed = payroll.deductions.first { it.type == DeductionItemType.OTHER_DEDUCTIONS }
        assertEquals("کسر وام", otherDed.note)
        assertEquals(payroll.grossEarnings - payroll.totalDeductions, payroll.netPay)
    }

    @Test
    fun socialSecurityCapsInsurableBaseAtSevenTimesLegalDailyWage() {
        val annual1404 = AnnualLegalWageCatalog.defaultProfileForYear(1404)
        val employee = PayrollEmployeeSettings(
            currencyLabel = "ریال",
            fixedEarnings = mapOf(
                EarningItemType.BASE_SALARY.name to 1_200_000_000L, // Above 7x cap (~727M)
            ),
        )
        val payroll = PayrollCalculator.calculateMonthlyPayroll(
            jalaliYear = 1404,
            jalaliMonth = 7, // 30 days
            records = emptyList(),
            workSettings = WorkSettings(),
            salarySnapshots = emptyList(),
            employeeSettings = employee,
            annualProfile = annual1404,
        )

        val expectedCap = annual1404.ssoMaxDailyWageCapRial * 30L
        assertEquals(expectedCap, payroll.ssoCappedInsurableBase)
        val sso = payroll.deductions.first { it.type == DeductionItemType.SOCIAL_SECURITY }
        assertEquals((expectedCap * 0.07).roundToLong(), sso.amount)
    }

    @Test
    fun absencePreventsDoubleDeductionWhenBaseSalaryIsProrated() {
        val annual1404 = AnnualLegalWageCatalog.defaultProfileForYear(1404)
        val records = listOf(
            AttendanceRecord(
                id = 1L,
                date = JalaliDate(1404, 1, 10),
                recordType = RecordType.UNAUTHORIZED_ABSENCE,
                arrivalMinutes = null,
                departureMinutes = null,
            ),
            AttendanceRecord(
                id = 2L,
                date = JalaliDate(1404, 1, 11),
                recordType = RecordType.UNAUTHORIZED_ABSENCE,
                arrivalMinutes = null,
                departureMinutes = null,
            ),
        )

        // Case A: prorateBaseSalaryByPayableDays = true -> Base reduced, Absence line skipped!
        val proratedEmp = PayrollEmployeeSettings(
            currencyLabel = "تومان",
            prorateBaseSalaryByPayableDays = true,
            fixedEarnings = mapOf(EarningItemType.BASE_SALARY.name to 31_000_000L),
        )
        val proratedPayroll = PayrollCalculator.calculateMonthlyPayroll(
            jalaliYear = 1404,
            jalaliMonth = 1, // 31 days -> 29 payable days -> 29M
            records = records,
            workSettings = WorkSettings(),
            salarySnapshots = emptyList(),
            employeeSettings = proratedEmp,
            annualProfile = annual1404,
        )
        assertTrue(proratedPayroll.proratedBaseByAbsence)
        assertEquals(29_000_000L, proratedPayroll.baseSalaryAmount)
        val proratedAbsLine = proratedPayroll.deductions.first { it.type == DeductionItemType.ABSENCE }
        assertTrue(proratedAbsLine.skippedDueToBaseProration)
        assertEquals(0L, proratedAbsLine.amount)

        // Case B: prorateBaseSalaryByPayableDays = false -> Base full 31M, Absence deducts 2M!
        val fullBaseEmp = proratedEmp.copy(prorateBaseSalaryByPayableDays = false)
        val fullBasePayroll = PayrollCalculator.calculateMonthlyPayroll(
            jalaliYear = 1404,
            jalaliMonth = 1,
            records = records,
            workSettings = WorkSettings(),
            salarySnapshots = emptyList(),
            employeeSettings = fullBaseEmp,
            annualProfile = annual1404,
        )
        assertFalse(fullBasePayroll.proratedBaseByAbsence)
        assertEquals(31_000_000L, fullBasePayroll.baseSalaryAmount)
        val fullAbsLine = fullBasePayroll.deductions.first { it.type == DeductionItemType.ABSENCE }
        assertFalse(fullAbsLine.skippedDueToBaseProration)
        assertEquals(2_000_000L, fullAbsLine.amount)
    }

    @Test
    fun supports29_30_And31DayJalaliMonthsAndPercentageDeductions() {
        val annual1404 = AnnualLegalWageCatalog.defaultProfileForYear(1404)
        val emp = PayrollEmployeeSettings(
            currencyLabel = "تومان",
            fixedEarnings = mapOf(EarningItemType.BASE_SALARY.name to 20_000_000L),
            deductionModes = mapOf(DeductionItemType.COMPANY_FUND.name to DeductionCalculationMode.PERCENTAGE),
            deductionPercentages = mapOf(DeductionItemType.COMPANY_FUND.name to 2.5),
            deductionPercentageBasis = mapOf(DeductionItemType.COMPANY_FUND.name to DeductionPercentageBasis.BASE_SALARY),
        )

        val esfandNonLeap = PayrollCalculator.calculateMonthlyPayroll(
            jalaliYear = 1404,
            jalaliMonth = 12,
            records = emptyList(),
            workSettings = WorkSettings(),
            salarySnapshots = emptyList(),
            employeeSettings = emp,
            annualProfile = annual1404,
        )
        assertEquals(29, esfandNonLeap.daysInMonth)

        val esfandLeap = PayrollCalculator.calculateMonthlyPayroll(
            jalaliYear = 1403,
            jalaliMonth = 12,
            records = emptyList(),
            workSettings = WorkSettings(),
            salarySnapshots = emptyList(),
            employeeSettings = emp,
            annualProfile = AnnualLegalWageCatalog.defaultProfileForYear(1403),
        )
        assertEquals(30, esfandLeap.daysInMonth)

        val fundLine = esfandNonLeap.deductions.first { it.type == DeductionItemType.COMPANY_FUND }
        assertEquals(500_000L, fundLine.amount) // 2.5% of 20M
    }

    @Test
    fun variableSuggestionCarriesForwardWithoutMutatingPreviousMonthAndValidatesInputs() {
        val emp = PayrollEmployeeSettings(
            currencyLabel = "تومان",
            lastVariableEarnings = mapOf(
                EarningItemType.BONUS.name to VariableMemoryEntry(
                    amount = 4_500_000L,
                    note = "پاداش ثابت فروش",
                    savedYear = 1404,
                    savedMonth = 4,
                ),
            ),
        )
        val month5 = PayrollCalculator.calculateMonthlyPayroll(
            jalaliYear = 1404,
            jalaliMonth = 5,
            records = emptyList(),
            workSettings = WorkSettings(),
            salarySnapshots = emptyList(),
            employeeSettings = emp,
            annualProfile = AnnualLegalWageCatalog.defaultProfileForYear(1404),
        )
        val bonus5 = month5.earnings.first { it.type == EarningItemType.BONUS }
        assertTrue(bonus5.isSuggestedFromPreviousMonth)
        assertEquals(4_500_000L, bonus5.amount)
        assertEquals("پاداش ثابت فروش", bonus5.note)

        assertFalse(PayrollCalculator.validateMonetaryAmount(-10L).isValid)
        assertFalse(PayrollCalculator.validateMonetaryAmount(null).isValid)
        assertFalse(PayrollCalculator.validatePercentage(120.0).isValid)
        assertFalse(PayrollCalculator.validateHours(-1.0).isValid)
        assertFalse(PayrollCalculator.validateChildrenCount(-2).isValid)
        assertTrue(PayrollCalculator.validateMonetaryAmount(0L).isValid)
    }

    @Test
    fun disablingItemsExcludesThemFromGrossAndDeductionsAndOvertimeAcceptsManualHours() {
        val annual1404 = AnnualLegalWageCatalog.defaultProfileForYear(1404)
        val emp = PayrollEmployeeSettings(
            currencyLabel = "تومان",
            standardMonthlyHours = 220,
            fixedEarnings = mapOf(EarningItemType.BASE_SALARY.name to 22_000_000L),
        )
        val draft = MonthlyPayrollDraft(
            earningsOverrides = mapOf(
                EarningItemType.OVERTIME to PayrollEarningLine(
                    type = EarningItemType.OVERTIME,
                    mode = PayrollCalculationMode.COMPUTED,
                    useAttendanceOvertime = false,
                    hours = 5.0,
                    isManuallyEdited = true,
                ),
                EarningItemType.WORKER_VOUCHER to PayrollEarningLine(
                    type = EarningItemType.WORKER_VOUCHER,
                    enabled = false,
                ),
            ),
            deductionsOverrides = mapOf(
                DeductionItemType.SOCIAL_SECURITY to PayrollDeductionLine(
                    type = DeductionItemType.SOCIAL_SECURITY,
                    enabled = false,
                ),
            ),
        )
        val payroll = PayrollCalculator.calculateMonthlyPayroll(
            jalaliYear = 1404,
            jalaliMonth = 3,
            records = emptyList(),
            workSettings = WorkSettings(),
            salarySnapshots = emptyList(),
            employeeSettings = emp,
            annualProfile = annual1404,
            draft = draft,
        )
        assertEquals(700_000L, payroll.overtimeAmount) // 5h * 140,000
        val disabledVoucher = payroll.earnings.first { it.type == EarningItemType.WORKER_VOUCHER }
        assertFalse(disabledVoucher.enabled)
        assertEquals(0L, disabledVoucher.amount)
        assertEquals(0L, payroll.totalDeductions)
        assertEquals(payroll.grossEarnings, payroll.netPay)
    }
}
