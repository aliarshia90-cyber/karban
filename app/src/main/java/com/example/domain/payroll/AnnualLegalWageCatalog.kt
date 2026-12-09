package com.example.domain.payroll

import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AnnualLegalWageProfile

/**
 * کاتالوگ مقادیر رسمی مصوب شورای عالی کار و سازمان تأمین اجتماعی.
 * تمامی مبالغ پایه در واحد دقیق «ریال» نگهداری می‌شوند تا در مقادیر روزانه و ساعتی هیچ خطای گردکردن رخ ندهد.
 */
object AnnualLegalWageCatalog {

    val SUPPORTED_YEARS: List<Int> = listOf(1403, 1404, 1405)

    fun defaultProfileForYear(jalaliYear: Int): AnnualLegalWageProfile {
        return when (jalaliYear) {
            1403 -> AnnualLegalWageProfile(
                jalaliYear = 1403,
                sourceName = "شورای عالی کار / وزارت تعاون، کار و رفاه اجتماعی و قانون تأمین اجتماعی",
                circularNumber = "بخشنامه مزد ۲۷۶۷۱۶",
                circularDateFa = "۱۴۰۲/۱۲/۲۹",
                effectiveDateFa = "۱۴۰۳/۰۱/۰۱",
                isVerified = true,
                requiresManualConfirmation = false,
                isCustomized = false,
                dailyMinWageRial = 2_388_728L,
                monthlyMinWage30DaysRial = 71_661_840L,
                monthlyMinWage31DaysRial = 74_050_568L,
                dailySeniorityAllowanceRial = 70_000L,
                workerFoodAllowanceRial = 14_000_000L,
                housingAllowanceRial = 9_000_000L,
                childAllowancePerChildRial = 7_166_184L,
                marriageAllowanceRial = 5_000_000L,
                groceryAllowanceRial = 0L,
                supplementalSubsidyRial = 0L,
                overtimeMultiplier = 1.4,
                ssoEmployeePercent = 7.0,
                ssoMaxDailyWageCapRial = 16_721_096L,
                notesFa = "بن کارگری شامل کمک‌هزینه اقلام مصرفی خانوار (خواربار) است. «خواربار» مجزا و «یارانه تکمیلی» غیرتکلیفی بوده و در صورت پرداخت کارفرما قابل ویرایش هستند. سقف بیمه معادل ۷ برابر حداقل مزد روزانه و حق اولاد معاف از بیمه است.",
            )

            1404 -> AnnualLegalWageProfile(
                jalaliYear = 1404,
                sourceName = "شورای عالی کار / وزارت تعاون، کار و رفاه اجتماعی و قانون تأمین اجتماعی",
                circularNumber = "بخشنامه مزد ۲۳۱۷۱۱",
                circularDateFa = "۱۴۰۳/۱۲/۲۸",
                effectiveDateFa = "۱۴۰۴/۰۱/۰۱",
                isVerified = true,
                requiresManualConfirmation = false,
                isCustomized = false,
                dailyMinWageRial = 3_463_656L,
                monthlyMinWage30DaysRial = 103_909_680L,
                monthlyMinWage31DaysRial = 107_373_336L,
                dailySeniorityAllowanceRial = 94_000L,
                workerFoodAllowanceRial = 22_000_000L,
                housingAllowanceRial = 9_000_000L,
                childAllowancePerChildRial = 10_390_968L,
                marriageAllowanceRial = 5_000_000L,
                groceryAllowanceRial = 0L,
                supplementalSubsidyRial = 0L,
                overtimeMultiplier = 1.4,
                ssoEmployeePercent = 7.0,
                ssoMaxDailyWageCapRial = 24_245_592L,
                notesFa = "مبالغ بر اساس بخشنامه رسمی مزد ۱۴۰۴ ابلاغ شده‌اند. بن کارگری کمک‌هزینه اقلام مصرفی خانوار (خواربار) را پوشش می‌دهد؛ آیتم خواربار جداگانه و یارانه تکمیلی در صورت توافق کارگاهی وارد می‌شوند.",
            )

            1405 -> AnnualLegalWageProfile(
                jalaliYear = 1405,
                sourceName = "شورای عالی کار / وزارت تعاون، کار و رفاه اجتماعی و مصوبه هیئت وزیران (حق مسکن)",
                circularNumber = "بخشنامه مزد ۶۶۸۲",
                circularDateFa = "۱۴۰۵/۰۱/۳۱",
                effectiveDateFa = "۱۴۰۵/۰۱/۰۱",
                isVerified = true,
                requiresManualConfirmation = false,
                isCustomized = false,
                dailyMinWageRial = 5_541_850L,
                monthlyMinWage30DaysRial = 166_255_500L,
                monthlyMinWage31DaysRial = 171_797_350L,
                dailySeniorityAllowanceRial = 166_667L,
                workerFoodAllowanceRial = 22_000_000L,
                housingAllowanceRial = 30_000_000L,
                childAllowancePerChildRial = 16_625_550L,
                marriageAllowanceRial = 5_000_000L,
                groceryAllowanceRial = 0L,
                supplementalSubsidyRial = 0L,
                overtimeMultiplier = 1.4,
                ssoEmployeePercent = 7.0,
                ssoMaxDailyWageCapRial = 38_792_950L,
                notesFa = "حداقل مزد، پایه سنوات، بن کارگری، حق تأهل و حق اولاد بر اساس بخشنامه ۶۶۸۲ و حق مسکن ۳۰٬۰۰۰٬۰۰۰ ریال مطابق مصوبه هیئت وزیران برای سال ۱۴۰۵ است. سقف دستمزد مشمول بیمه معادل ۷ برابر حداقل مزد روزانه است.",
            )

            else -> {
                val baseReference = defaultProfileForYear(
                    if (jalaliYear > 1405) 1405 else 1403,
                )
                baseReference.copy(
                    jalaliYear = jalaliYear,
                    sourceName = "بخشنامه رسمی سال ${PersianFormatters.toPersianDigits(jalaliYear)} هنوز در کاتالوگ برنامه ثبت یا تایید نشده است",
                    circularNumber = "نیازمند بررسی و تایید دستی کاربر",
                    circularDateFa = "تایید نشده",
                    effectiveDateFa = "${PersianFormatters.toPersianDigits(jalaliYear)}/۰۱/۰۱",
                    isVerified = false,
                    requiresManualConfirmation = true,
                    isCustomized = false,
                    notesFa = "بخشنامه رسمی این سال به‌صورت خودکار تایید نشده و ارقام نمایش‌داده‌شده صرفاً مبنای سال مرجع هستند. لطفاً پیش از نهایی‌سازی حقوق، مبالغ قانونی را بررسی و تایید دستی کنید.",
                )
            }
        }
    }

    fun allDefaultProfiles(): List<AnnualLegalWageProfile> =
        SUPPORTED_YEARS.map { defaultProfileForYear(it) }

    fun rialToCurrency(amountRial: Long, currencyLabel: String): Long {
        if (amountRial <= 0L) return 0L
        return if (currencyLabel.trim() == "ریال") {
            amountRial
        } else {
            (amountRial + 5L) / 10L
        }
    }

    fun currencyToRial(amount: Long, currencyLabel: String): Long {
        if (amount <= 0L) return 0L
        return if (currencyLabel.trim() == "ریال") {
            amount
        } else {
            amount * 10L
        }
    }
}
