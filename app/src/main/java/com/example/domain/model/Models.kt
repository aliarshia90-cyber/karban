package com.example.domain.model

import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat

enum class ThemeMode(val titleFa: String) {
    SYSTEM("خودکار سیستم"),
    LIGHT("روشن"),
    DARK("تیره")
}

enum class AppThemeOption(
    val titleFa: String,
    val descriptionFa: String,
    val requiresPro: Boolean
) {
    CLASSIC_NAVY_TURQUOISE(
        titleFa = "کاربان کلاسیک (سرمه‌ای و فیروزه‌ای)",
        descriptionFa = "پوسته پیش‌فرض نسخه رایگان با پشتیبانی از حالت روشن، تیره و سیستم",
        requiresPro = false
    ),
    PRO_BLUE(
        titleFa = "آبی حرفه‌ای",
        descriptionFa = "طراحی روشن، شفاف و اداری با طیف آبی مدرن و کنتراست بالا",
        requiresPro = true
    ),
    PRO_MODERN_DARK(
        titleFa = "تیره مدرن",
        descriptionFa = "پس‌زمینه تیره چشم‌نواز با کارت‌های برجسته و نمودارهای درخشان",
        requiresPro = true
    ),
    PRO_ELEGANT_PURPLE(
        titleFa = "بنفش شیک",
        descriptionFa = "پالت بنفش و یاسی مدرن با هماهنگی کامل کارت‌ها، دکمه‌ها و نمودارها",
        requiresPro = true
    )
}

enum class AppearanceCornerStyle(val titleFa: String, val cardCornerDp: Int, val buttonCornerDp: Int) {
    ROUNDED("گرد استاندارد", 20, 14),
    SOFT_PILL("نرم و کپسولی", 26, 20),
    SHARP("زاویه‌دار اداری", 10, 8)
}

enum class ProFeature(val titleFa: String, val descriptionFa: String) {
    THREE_PRO_THEMES("سه پوسته کامل حرفه‌ای", "پوسته‌های آبی حرفه‌ای، تیره مدرن و بنفش شیک"),
    APPEARANCE_CUSTOMIZATION("شخصی‌سازی پیشرفته ظاهر", "تغییر انحنای کارت‌ها و فشردگی نمایش عناصر"),
    CUSTOM_STORAGE_MUSIC("انتخاب موسیقی از حافظه گوشی", "انتخاب فایل صوتی دلخواه با پخش، توقف و شروع خودکار"),
    ADVANCED_MULTI_ALARMS("زنگ‌ها و هشدارهای متعدد پیشرفته", "ایجاد چندین یادآور با نام، روزها و صدای اختصاصی"),
    PRO_DASHBOARD("داشبورد حرفه‌ای", "نمای تحلیلی جامع همراه با شاخص‌های عملکرد"),
    DAILY_WEEKLY_MONTHLY_STATS("آمار روزانه، هفتگی و ماهانه", "نمودارها و تحلیل روند کارکرد، اضافه‌کاری و تاخیر"),
    ADVANCED_REPORTS("گزارش‌های پیشرفته حضور و غیاب", "تحلیل تاخیر ورود، کسری کار و سوابق کامل"),
    PDF_EXPORT("خروجی PDF فارسی", "ساخت فایل PDF رسمی و آماده چاپ از گزارش‌ها"),
    EXCEL_EXPORT("خروجی سازگار با اکسل", "ساخت فایل جدولی سازگار با Microsoft Excel"),
    IMPORT_REPORTS_AND_BACKUPS("وارد کردن گزارش‌ها و پشتیبان‌ها", "خواندن فایل‌های پشتیبان و گزارش از حافظه گوشی"),
    FULL_BACKUP_RESTORE("پشتیبان‌گیری و بازیابی کامل", "انتقال امن تمام رکوردها، تعطیلات و تنظیمات"),
    APP_LOCK_PIN("قفل برنامه با پین اختصاصی", "محافظت از اطلاعات شخصی با کد پین و قفل خودکار"),
    APP_LOCK_BIOMETRIC("ورود با اثر انگشت / بیومتریک", "بازگشایی سریع و امن در دستگاه‌های پشتیبانی‌شده")
}

data class ProEntitlement(
    val isProUnlocked: Boolean = false,
    val productId: String = "",
    val orderId: String = "",
    val purchaseToken: String = "",
    val purchasedAtMillis: Long = 0L,
    val source: String = "",
    val verificationDigest: String = ""
)

data class CustomAlarm(
    val id: Long = 0L,
    val label: String,
    val minutesOfDay: Int,
    val activeWeekdays: Set<Int> = setOf(0, 1, 2, 3, 4),
    val isEnabled: Boolean = true,
    val sound: AlertSoundOption = AlertSoundOption.SOFT_CHIME,
    val volume: Float = 0.85f,
    val createdAt: Long = System.currentTimeMillis()
)

data class AppLockSettings(
    val isEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val recoveryHash: String = "",
    val recoverySalt: String = "",
    val biometricEnabled: Boolean = false,
    val lockTimeoutSeconds: Int = 0
) {
    val hasPinConfigured: Boolean
        get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
}

data class UpdateSettings(
    val lastCheckMillis: Long = 0L,
    val dismissedVersionCode: Int = 0
)

enum class AlertSoundOption(val titleFa: String) {
    SOFT_CHIME("آوای ملایم"),
    ADHAN_CHIME("ندای آرام معنوی"),
    SYSTEM_DEFAULT("صدای اعلان سیستم"),
    SILENT("بی‌صدا")
}

enum class PrayerCalculationMethod(
    val titleFa: String,
    val descriptionFa: String,
    val fajrAngle: Double,
    val maghribAngle: Double? // null means sunset (0.833 deg)
) {
    TEHRAN(
        titleFa = "مؤسسه ژئوفیزیک دانشگاه تهران",
        descriptionFa = "روش رسمی رایج در ایران (زاویه فجر ۱۷٫۷° و مغرب ۴٫۵°)",
        fajrAngle = 17.7,
        maghribAngle = 4.5
    ),
    QOM_JAFARI(
        titleFa = "مرکز تحقیقات لوا (قم)",
        descriptionFa = "روش فقه جعفری (زاویه فجر ۱۶° و مغرب ۴°)",
        fajrAngle = 16.0,
        maghribAngle = 4.0
    ),
    MWL(
        titleFa = "اتحادیه جهانی اسلام (MWL)",
        descriptionFa = "زاویه فجر ۱۸° و مغرب هم‌زمان با غروب آفتاب",
        fajrAngle = 18.0,
        maghribAngle = null
    ),
    ISNA(
        titleFa = "انجمن اسلامی آمریکای شمالی (ISNA)",
        descriptionFa = "زاویه فجر ۱۵° و مغرب هم‌زمان با غروب آفتاب",
        fajrAngle = 15.0,
        maghribAngle = null
    )
}

enum class PrayerKey(val titleFa: String, val notificationId: Int, val requestCode: Int) {
    FAJR("اذان صبح", 2001, 2001),
    SUNRISE("طلوع آفتاب", 2002, 2002),
    DHUHR("اذان ظهر", 2003, 2003),
    SUNSET("غروب آفتاب", 2004, 2004),
    MAGHRIB("اذان مغرب", 2005, 2005)
}

data class PrayerCity(
    val id: String,
    val nameFa: String,
    val provinceFa: String,
    val latitude: Double,
    val longitude: Double
) {
    val fullNameFa: String
        get() = if (provinceFa.isBlank()) nameFa else "$nameFa، $provinceFa"
}

data class DailyPrayerTimes(
    val dateKey: String,
    val cityId: String,
    val cityName: String,
    val method: PrayerCalculationMethod,
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val sunsetMinutes: Int,
    val maghribMinutes: Int,
    val isFromCache: Boolean = false
) {
    fun minutesFor(key: PrayerKey): Int = when (key) {
        PrayerKey.FAJR -> fajrMinutes
        PrayerKey.SUNRISE -> sunriseMinutes
        PrayerKey.DHUHR -> dhuhrMinutes
        PrayerKey.SUNSET -> sunsetMinutes
        PrayerKey.MAGHRIB -> maghribMinutes
    }
}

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

data class AudioSettings(
    val ambientEnabled: Boolean = false,
    val ambientVolume: Float = 0.35f,
    val sfxEnabled: Boolean = true,
    val clickSfxEnabled: Boolean = true,
    val successSfxEnabled: Boolean = true,
    val warningSfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.7f,
    val customAudioUri: String? = null,
    val customAudioName: String? = null,
    val autoStartMusic: Boolean = false
)

data class ReminderSettings(
    val masterEnabled: Boolean = false,
    val arrivalEnabled: Boolean = false,
    val arrivalMinutes: Int = 8 * 60,
    val departureEnabled: Boolean = false,
    val departureMinutes: Int = 17 * 60,
    val activeWeekdays: Set<Int> = setOf(0, 1, 2, 3, 4),
    val sound: AlertSoundOption = AlertSoundOption.SOFT_CHIME,
    val volume: Float = 0.8f
)

data class PrayerSettings(
    val cityId: String = "amol",
    val cityName: String = "آمل، مازندران",
    val latitude: Double = 36.4696,
    val longitude: Double = 52.3507,
    val method: PrayerCalculationMethod = PrayerCalculationMethod.TEHRAN,
    val adhanMasterEnabled: Boolean = false,
    val fajrEnabled: Boolean = true,
    val sunriseEnabled: Boolean = false,
    val dhuhrEnabled: Boolean = true,
    val sunsetEnabled: Boolean = false,
    val maghribEnabled: Boolean = true,
    val sound: AlertSoundOption = AlertSoundOption.ADHAN_CHIME,
    val volume: Float = 0.85f
) {
    fun isPrayerEnabled(key: PrayerKey): Boolean = when (key) {
        PrayerKey.FAJR -> fajrEnabled
        PrayerKey.SUNRISE -> sunriseEnabled
        PrayerKey.DHUHR -> dhuhrEnabled
        PrayerKey.SUNSET -> sunsetEnabled
        PrayerKey.MAGHRIB -> maghribEnabled
    }
}

data class WorkSettings(
    val dailyRequiredMinutes: Int = 480,
    val expectedStartMinutes: Int = 8 * 60,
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
    val isDemoModeEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appThemeOption: AppThemeOption = AppThemeOption.CLASSIC_NAVY_TURQUOISE,
    val cornerStyle: AppearanceCornerStyle = AppearanceCornerStyle.ROUNDED,
    val compactCards: Boolean = false,
    val hasSeenIntro: Boolean = false,
    val audio: AudioSettings = AudioSettings(),
    val reminders: ReminderSettings = ReminderSettings(),
    val prayer: PrayerSettings = PrayerSettings(),
    val appLock: AppLockSettings = AppLockSettings(),
    val updateState: UpdateSettings = UpdateSettings()
) {
    fun requiredMinutesForDay(date: JalaliDate, isOfficialOrCustomHoliday: Boolean): Int {
        if (isOfficialOrCustomHoliday) return 0
        val dow = date.persianDayOfWeek()
        if (weekendDays.contains(dow) || !workingDays.contains(dow)) return 0
        return if (useCustomSchedule) {
            (customScheduleMinutes[dow] ?: dailyRequiredMinutes).coerceAtLeast(0)
        } else {
            dailyRequiredMinutes.coerceAtLeast(0)
        }
    }

    fun isNonWorkingDay(date: JalaliDate, isOfficialOrCustomHoliday: Boolean): Boolean {
        val dow = date.persianDayOfWeek()
        return isOfficialOrCustomHoliday || weekendDays.contains(dow) || !workingDays.contains(dow)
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
    val records: List<AttendanceRecord>,
    val totalLatenessMinutes: Int = 0
) {
    val totalAbsenceDays: Int
        get() = authorizedAbsenceDays + unauthorizedAbsenceDays
}

data class PeriodStatsSummary(
    val label: String,
    val totalWorkMinutes: Int,
    val totalOvertimeMinutes: Int,
    val totalShortageMinutes: Int,
    val totalLatenessMinutes: Int,
    val attendanceDays: Int,
    val absenceDays: Int,
    val leaveDays: Int,
    val hourlyLeaveMinutes: Int,
    val businessTripDays: Int,
    val records: List<AttendanceRecord>
)

data class DailyTrendPoint(
    val day: Int,
    val workMinutes: Int,
    val overtimeMinutes: Int,
    val shortageMinutes: Int,
    val latenessMinutes: Int
)
