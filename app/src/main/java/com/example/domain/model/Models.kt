package com.example.domain.model

import com.example.BuildConfig
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import kotlinx.serialization.Serializable

val APP_VERSION_NAME: String = BuildConfig.VERSION_NAME
val APP_VERSION_CODE: Int = BuildConfig.VERSION_CODE

@Serializable
enum class ThemeMode(val labelFa: String) {
    SYSTEM("خودکار سیستم"),
    LIGHT("روشن"),
    DARK("تیره"),
}

@Serializable
enum class AppThemeOption(
    val titleFa: String,
    val descriptionFa: String,
    val requiresPro: Boolean,
) {
    CLASSIC_NAVY_TURQUOISE(
        titleFa = "کاربان کلاسیک (سرمه‌ای و فیروزه‌ای)",
        descriptionFa = "پوسته پیش‌فرض نسخه رایگان با پشتیبانی از حالت روشن، تیره و سیستم",
        requiresPro = false,
    ),
    PRO_BLUE(
        titleFa = "آبی حرفه‌ای",
        descriptionFa = "طراحی روشن، شفاف و اداری با طیف آبی مدرن و کنتراست بالا",
        requiresPro = true,
    ),
    PRO_MODERN_DARK(
        titleFa = "تیره مدرن",
        descriptionFa = "پس‌زمینه تیره چشم‌نواز با کارت‌های برجسته و نمودارهای درخشان",
        requiresPro = true,
    ),
    PRO_ELEGANT_PURPLE(
        titleFa = "بنفش شیک",
        descriptionFa = "پالت بنفش و یاسی مدرن با هماهنگی کامل کارت‌ها، دکمه‌ها و نمودارها",
        requiresPro = true,
    ),
}

@Serializable
enum class AppearanceCornerStyle(
    val titleFa: String,
    val cardCornerDp: Int,
    val buttonCornerDp: Int,
) {
    ROUNDED("گرد استاندارد", 20, 14),
    SOFT_PILL("نرم و کپسولی", 26, 20),
    SHARP("زاویه‌دار اداری", 10, 8),
}

@Serializable
enum class ProFeature(
    val titleFa: String,
    val descriptionFa: String,
) {
    THREE_PRO_THEMES(
        "سه پوسته کامل حرفه‌ای",
        "پوسته‌های آبی حرفه‌ای، تیره مدرن و بنفش شیک",
    ),
    APPEARANCE_CUSTOMIZATION(
        "شخصی‌سازی پیشرفته ظاهر",
        "تغییر انحنای کارت‌ها و فشردگی نمایش عناصر",
    ),
    CUSTOM_STORAGE_MUSIC(
        "انتخاب موسیقی از حافظه دستگاه",
        "انتخاب فایل صوتی دلخواه با پخش، توقف و شروع خودکار",
    ),
    ADVANCED_MULTI_ALARMS(
        "زنگ‌ها و هشدارهای متعدد پیشرفته",
        "ایجاد چندین یادآور با نام، روزها و صدای اختصاصی",
    ),
    PRO_DASHBOARD(
        "داشبورد حرفه‌ای",
        "نمای تحلیلی جامع همراه با شاخص‌های عملکرد",
    ),
    DAILY_WEEKLY_MONTHLY_STATS(
        "آمار روزانه، هفتگی و ماهانه",
        "نمودارها و تحلیل روند کارکرد، اضافه‌کاری و تاخیر",
    ),
    ADVANCED_REPORTS(
        "گزارش‌های پیشرفته حضور و غیاب",
        "تحلیل تاخیر ورود، کسری کار و سوابق کامل",
    ),
    PDF_EXPORT(
        "خروجی PDF فارسی",
        "ساخت فایل PDF رسمی و آماده چاپ از گزارش‌ها",
    ),
    EXCEL_EXPORT(
        "خروجی سازگار با اکسل",
        "ساخت فایل جدولی سازگار با Microsoft Excel",
    ),
    IMPORT_REPORTS_AND_BACKUPS(
        "وارد کردن گزارش‌ها و پشتیبان‌ها",
        "خواندن فایل‌های پشتیبان و گزارش از حافظه دستگاه",
    ),
    FULL_BACKUP_RESTORE(
        "پشتیبان‌گیری و بازیابی کامل",
        "انتقال امن تمام رکوردها، تعطیلات و تنظیمات",
    ),
    APP_LOCK_PIN(
        "قفل برنامه با پین اختصاصی",
        "محافظت از اطلاعات شخصی با کد پین و قفل خودکار",
    ),
    APP_LOCK_BIOMETRIC(
        "ورود با اثر انگشت / بیومتریک",
        "بازگشایی سریع و امن در دستگاه‌های پشتیبانی‌شده",
    ),
    CHART_CUSTOMIZATION(
        "شخصی‌سازی ظاهر نمودارها",
        "تغییر سبک میله‌ها، پالت رنگ، خطوط راهنما و ارتفاع نمودارها",
    ),
}

enum class ProAccessSource {
    NONE,
    ONE_TIME_PREVIEW,
    PLAY_BILLING_PURCHASE,
    BAZAAR_BILLING_PURCHASE,
    DEBUG_OVERRIDE,
}

data class ProAccessStatus(
    val hasPurchasedPro: Boolean = false,
    val isOneTimePreviewActive: Boolean = false,
    val isDebugOverrideActive: Boolean = false,
    val isPreviewConsumed: Boolean = false,
    val entitlement: ProEntitlement = ProEntitlement(),
) {
    val isProAccessible: Boolean
        get() = hasPurchasedPro || isOneTimePreviewActive || isDebugOverrideActive

    val accessSource: ProAccessSource
        get() = when {
            hasPurchasedPro -> when (entitlement.source) {
                "bazaar", "cafe_bazaar" -> ProAccessSource.BAZAAR_BILLING_PURCHASE
                else -> ProAccessSource.PLAY_BILLING_PURCHASE
            }
            isDebugOverrideActive -> ProAccessSource.DEBUG_OVERRIDE
            isOneTimePreviewActive -> ProAccessSource.ONE_TIME_PREVIEW
            else -> ProAccessSource.NONE
        }
}

object CardCollapseIds {
    const val DASHBOARD_PRO_ANALYTICS = "dashboard_pro_analytics"
    const val DASHBOARD_PRAYER_TIMES = "dashboard_prayer_times"
    const val DASHBOARD_MONTHLY_KPIS = "dashboard_monthly_kpis"
    const val DASHBOARD_RECENT_RECORDS = "dashboard_recent_records"

    const val CALENDAR_GRID = "calendar_grid"
    const val CALENDAR_SELECTED_DAY = "calendar_selected_day"

    const val REPORTS_ACTIONS = "reports_actions"
    const val REPORTS_ANALYTICS = "reports_analytics"
    const val REPORTS_AGGREGATE = "reports_aggregate"
    const val REPORTS_RECORDS = "reports_records"

    const val PRAYER_ADHAN_SETTINGS = "prayer_adhan_settings"
    const val PRAYER_CITY_SELECTION = "prayer_city_selection"
    const val PRAYER_CALCULATION_METHOD = "prayer_calculation_method"

    val ALL_DEFAULT_COLLAPSED: Set<String> = setOf(
        DASHBOARD_PRO_ANALYTICS,
        DASHBOARD_PRAYER_TIMES,
        DASHBOARD_MONTHLY_KPIS,
        DASHBOARD_RECENT_RECORDS,
        CALENDAR_GRID,
        CALENDAR_SELECTED_DAY,
        REPORTS_ACTIONS,
        REPORTS_ANALYTICS,
        REPORTS_AGGREGATE,
        REPORTS_RECORDS,
        PRAYER_ADHAN_SETTINGS,
        PRAYER_CITY_SELECTION,
        PRAYER_CALCULATION_METHOD,
    )
}

@Serializable
enum class ChartBarStyle(val titleFa: String, val cornerDp: Int) {
    ROUNDED("گرد استاندارد", 6),
    PILL("کپسولی نرم", 14),
    SHARP("تیز و اداری", 2),
}

@Serializable
enum class ChartColorPalette(val titleFa: String) {
    THEME_DEFAULT("هماهنگ با پوسته"),
    OCEAN_TEAL("فیروزه‌ای و اقیانوسی"),
    EMERALD_AMBER("زمردی و کهربایی"),
    VIOLET_ROSE("بنفش و سرخابی"),
}

@Serializable
enum class ChartHeightMode(val titleFa: String, val heightDp: Int) {
    COMPACT("فشرده", 92),
    STANDARD("استاندارد", 112),
    TALL("بزرگ و تحلیلی", 148),
}

@Serializable
data class ChartStyleSettings(
    val barStyle: ChartBarStyle = ChartBarStyle.ROUNDED,
    val colorPalette: ChartColorPalette = ChartColorPalette.THEME_DEFAULT,
    val showGridLines: Boolean = true,
    val showLegend: Boolean = true,
    val showOvertimeOverlay: Boolean = true,
    val heightMode: ChartHeightMode = ChartHeightMode.STANDARD,
)

@Serializable
data class ProEntitlement(
    val isProUnlocked: Boolean = false,
    val productId: String = "",
    val orderId: String = "",
    val purchaseToken: String = "",
    val purchasedAtMillis: Long = 0L,
    val source: String = "",
    val verificationDigest: String = "",
)

@Serializable
enum class AlertSoundOption(val labelFa: String) {
    SOFT_CHIME("آوای ملایم"),
    ADHAN_CHIME("ندای آرام معنوی"),
    SYSTEM_DEFAULT("صدای اعلان سیستم"),
    SILENT("بی‌صدا"),
}

@Serializable
data class CustomAlarm(
    val id: Long = 0L,
    val label: String = "",
    val minutesOfDay: Int = 480,
    val activeWeekdays: List<Int> = listOf(0, 1, 2, 3, 4),
    val isEnabled: Boolean = true,
    val sound: AlertSoundOption = AlertSoundOption.SOFT_CHIME,
    val volume: Float = 0.8f,
    val createdAt: Long = 0L,
)

@Serializable
data class AppLockSettings(
    val isEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val recoveryHash: String = "",
    val recoverySalt: String = "",
    val biometricEnabled: Boolean = false,
    val lockTimeoutSeconds: Int = 0,
) {
    val hasPinConfigured: Boolean
        get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
}

@Serializable
data class UpdateSettings(
    val lastCheckMillis: Long = 0L,
    val dismissedVersionCode: Int = 0,
    val lastNotifiedVersionCode: Int = 0,
)

@Serializable
data class RatingPromptState(
    val launchCount: Int = 0,
    val firstSeenMillis: Long = 0L,
    val permanentlySuppressed: Boolean = false,
    val hasSubmittedOrOpenedStore: Boolean = false,
    val snoozedUntilMillis: Long = 0L,
)

object BazaarRatingPolicy {
    const val MIN_LAUNCHES_WITH_DAYS = 4
    const val MIN_ELAPSED_DAYS = 2L
    const val MIN_LAUNCHES_FAST_FALLBACK = 6
    const val SNOOZE_DURATION_MILLIS = 7L * 24L * 60L * 60L * 1000L
    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

    fun shouldShowPrompt(
        state: RatingPromptState,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        if (state.permanentlySuppressed || state.hasSubmittedOrOpenedStore) return false
        if (state.launchCount <= 1) return false
        if (state.snoozedUntilMillis > 0L && nowMillis < state.snoozedUntilMillis) return false
        val elapsedDays = if (state.firstSeenMillis > 0L && nowMillis >= state.firstSeenMillis) {
            (nowMillis - state.firstSeenMillis) / DAY_MILLIS
        } else {
            0L
        }
        return (state.launchCount >= MIN_LAUNCHES_WITH_DAYS && elapsedDays >= MIN_ELAPSED_DAYS) ||
            state.launchCount >= MIN_LAUNCHES_FAST_FALLBACK
    }
}

@Serializable
enum class PrayerCalculationMethod(
    val titleFa: String,
    val descriptionFa: String,
    val fajrAngle: Double,
    val maghribAngle: Double?,
) {
    TEHRAN(
        "مؤسسه ژئوفیزیک دانشگاه تهران",
        "روش رسمی رایج در ایران (زاویه فجر ۱۷٫۷° و مغرب ۴٫۵°)",
        17.7,
        4.5,
    ),
    QOM_JAFARI(
        "مرکز تحقیقات لوا (قم)",
        "روش فقه جعفری (زاویه فجر ۱۶° و مغرب ۴°)",
        16.0,
        4.0,
    ),
    MWL(
        "اتحادیه جهانی اسلام (MWL)",
        "زاویه فجر ۱۸° و مغرب هم‌زمان با غروب آفتاب",
        18.0,
        null,
    ),
    ISNA(
        "انجمن اسلامی آمریکای شمالی (ISNA)",
        "زاویه فجر ۱۵° و مغرب هم‌زمان با غروب آفتاب",
        15.0,
        null,
    ),
}

@Serializable
enum class PrayerKey(val labelFa: String) {
    FAJR("اذان صبح"),
    SUNRISE("طلوع آفتاب"),
    DHUHR("اذان ظهر"),
    SUNSET("غروب آفتاب"),
    MAGHRIB("اذان مغرب"),
}

@Serializable
data class PrayerCity(
    val id: String,
    val nameFa: String,
    val provinceFa: String,
    val latitude: Double,
    val longitude: Double,
) {
    val fullNameFa: String
        get() = if (provinceFa.isNotBlank()) "$nameFa، $provinceFa" else nameFa
}

@Serializable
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
    val isFromCache: Boolean = false,
) {
    fun getMinutes(key: PrayerKey): Int = when (key) {
        PrayerKey.FAJR -> fajrMinutes
        PrayerKey.SUNRISE -> sunriseMinutes
        PrayerKey.DHUHR -> dhuhrMinutes
        PrayerKey.SUNSET -> sunsetMinutes
        PrayerKey.MAGHRIB -> maghribMinutes
    }
}

@Serializable
enum class RecordType(
    val titleFa: String,
    val shortLabelFa: String,
    val countsAsWorkHours: Boolean,
    val countsAsAbsenceDay: Boolean,
    val isLeaveType: Boolean,
) {
    WORK("حضور کاری", "حضور", true, false, false),
    ANNUAL_LEAVE("مرخصی استحقاقی", "استحقاقی", false, false, true),
    MEDICAL_LEAVE("مرخصی استعلاجی", "استعلاجی", false, false, true),
    HOURLY_LEAVE("مرخصی ساعتی", "ساعتی", false, false, true),
    AUTHORIZED_ABSENCE("غیبت موجه", "غیبت موجه", false, true, false),
    UNAUTHORIZED_ABSENCE("غیبت غیرموجه", "غیبت غیرموجه", false, true, false),
    BUSINESS_TRIP("ماموریت کاری", "ماموریت", false, false, false),
}

@Serializable
enum class OvertimeRule(val titleFa: String, val descriptionFa: String) {
    STANDARD_EXCESS(
        "مازاد بر ساعت موظف",
        "هر مقدار کارکرد بیشتر از ساعت موظف روزانه به عنوان اضافه‌کاری محاسبه می‌شود.",
    ),
    THRESHOLD_EXCESS(
        "با آستانه حداقل اضافه‌کاری",
        "اضافه‌کاری تنها در صورتی ثبت می‌شود که مازاد کارکرد حداقل به آستانه تعیین‌شده برسد.",
    ),
    MANUAL_ONLY(
        "محاسبه نشدن خودکار اضافه‌کاری",
        "اضافه‌کاری به صورت خودکار ۰ در نظر گرفته می‌شود و فقط در اصلاح دستی ثبت می‌گردد.",
    ),
}

@Serializable
data class AudioSettings(
    val ambientEnabled: Boolean = false,
    val ambientVolume: Float = 0.25f,
    val sfxEnabled: Boolean = true,
    val clickSfxEnabled: Boolean = true,
    val successSfxEnabled: Boolean = true,
    val warningSfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.7f,
    val customAudioUri: String? = null,
    val customAudioName: String? = null,
    val autoStartMusic: Boolean = false,
)

@Serializable
data class ReminderSettings(
    val masterEnabled: Boolean = false,
    val arrivalEnabled: Boolean = false,
    val arrivalMinutes: Int = 8 * 60,
    val departureEnabled: Boolean = false,
    val departureMinutes: Int = 17 * 60,
    val activeWeekdays: List<Int> = listOf(0, 1, 2, 3, 4),
    val sound: AlertSoundOption = AlertSoundOption.SOFT_CHIME,
    val volume: Float = 0.8f,
)

@Serializable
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
    val volume: Float = 0.85f,
) {
    fun isPrayerKeyEnabled(key: PrayerKey): Boolean = when (key) {
        PrayerKey.FAJR -> fajrEnabled
        PrayerKey.SUNRISE -> sunriseEnabled
        PrayerKey.DHUHR -> dhuhrEnabled
        PrayerKey.SUNSET -> sunsetEnabled
        PrayerKey.MAGHRIB -> maghribEnabled
    }
}

@Serializable
data class WorkSettings(
    val dailyRequiredMinutes: Int = 480,
    val expectedStartMinutes: Int = 8 * 60,
    val workingDays: List<Int> = listOf(0, 1, 2, 3, 4),
    val weekendDays: List<Int> = listOf(5, 6),
    val useCustomSchedule: Boolean = false,
    val customScheduleMinutes: Map<Int, Int> = mapOf(
        0 to 480,
        1 to 480,
        2 to 480,
        3 to 480,
        4 to 480,
        5 to 240,
        6 to 0,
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
    val updateState: UpdateSettings = UpdateSettings(),
    val chartStyle: ChartStyleSettings = ChartStyleSettings(),
) {
    fun requiredMinutesForDay(
        date: JalaliDate,
        isOfficialOrCustomHoliday: Boolean,
    ): Int {
        if (isOfficialOrCustomHoliday) return 0
        val dow = date.persianDayOfWeek()
        if (dow in weekendDays || dow !in workingDays) return 0
        if (useCustomSchedule) {
            return maxOf(0, customScheduleMinutes[dow] ?: dailyRequiredMinutes)
        }
        return maxOf(0, dailyRequiredMinutes)
    }

    fun isNonWorkingDay(
        date: JalaliDate,
        isOfficialOrCustomHoliday: Boolean,
    ): Boolean {
        val dow = date.persianDayOfWeek()
        return isOfficialOrCustomHoliday || dow in weekendDays || dow !in workingDays
    }
}

data class AttendanceRecord(
    val id: Long = 0L,
    val date: JalaliDate,
    val recordType: RecordType,
    val arrivalMinutes: Int?,
    val departureMinutes: Int?,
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
    val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class CustomHoliday(
    val dateKey: String,
    val title: String,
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
    val totalLatenessMinutes: Int,
)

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
    val records: List<AttendanceRecord>,
)

data class DailyTrendPoint(
    val day: Int,
    val workMinutes: Int,
    val overtimeMinutes: Int,
    val shortageMinutes: Int,
    val latenessMinutes: Int,
)
