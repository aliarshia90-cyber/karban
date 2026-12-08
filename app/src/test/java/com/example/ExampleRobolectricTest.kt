package com.example

import android.app.NotificationManager
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.BackupAndExportManager
import com.example.data.export.ImportSourceKind
import com.example.data.export.PdfReportExporter
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.CustomAlarmEntity
import com.example.data.local.KarbanDatabase
import com.example.data.local.PrayerTimesCacheEntity
import com.example.data.preferences.SettingsRepository
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AppLockSettings
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomAlarm
import com.example.domain.model.CustomHoliday
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.ProEntitlement
import com.example.domain.model.RecordType
import com.example.domain.model.ThemeMode
import com.example.domain.model.UpdateSettings
import com.example.domain.model.WorkSettings
import com.example.domain.pro.ProEntitlementVerifier
import com.example.notifications.AlarmScheduler
import com.example.notifications.NotificationHelper
import com.example.ui.DashboardUiState
import com.example.ui.ReportsUiState
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KarbanTheme
import com.example.update.UpdateChecker
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: KarbanDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, KarbanDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read Persian app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("کاربان", appName)
    }

    @Test
    fun `build config preserves applicationId and sets expected version`() {
        assertEquals("com.aistudio.karban.hrxmpq", BuildConfig.APPLICATION_ID)
        assertEquals(3, BuildConfig.VERSION_CODE)
        assertEquals("1.1.0", BuildConfig.VERSION_NAME)
    }

    @Test
    fun `room database persists attendance records, prayer cache, and custom alarms`() = runTest {
        val dao = db.attendanceDao()
        val record = AttendanceRecord(
            date = JalaliDate(1405, 9, 16),
            recordType = RecordType.WORK,
            arrivalMinutes = 480,
            departureMinutes = 990,
            breakMinutes = 30,
            netMinutes = 480,
            overtimeMinutes = 0,
            shortageMinutes = 0,
            notes = "ثبت تستی در دیتابیس"
        )
        val id = dao.insertRecord(AttendanceRecordEntity.fromDomain(record))
        val loaded = dao.observeMonthRecords(1405, 9).first()

        assertEquals(1, loaded.size)
        assertEquals(id, loaded.first().id)
        assertEquals("ثبت تستی در دیتابیس", loaded.first().notes)

        val prayer = DailyPrayerTimes(
            dateKey = "1405-09-16",
            cityId = "amol",
            cityName = "آمل، مازندران",
            method = PrayerCalculationMethod.TEHRAN,
            fajrMinutes = 315,
            sunriseMinutes = 410,
            dhuhrMinutes = 712,
            sunsetMinutes = 1014,
            maghribMinutes = 1034
        )
        dao.upsertPrayerTimes(PrayerTimesCacheEntity.fromDomain(prayer))
        val cached = dao.getCachedPrayerTimes(
            PrayerTimesCacheEntity.buildKey("1405-09-16", "amol", PrayerCalculationMethod.TEHRAN)
        )
        assertNotNull(cached)
        assertEquals(315, cached?.fajrMinutes)

        val alarm = CustomAlarm(
            label = "زنگ ناهار",
            minutesOfDay = 13 * 60,
            activeWeekdays = setOf(0, 1, 2, 3),
            isEnabled = true,
            sound = AlertSoundOption.SOFT_CHIME,
            volume = 0.8f
        )
        val alarmId = dao.upsertCustomAlarm(CustomAlarmEntity.fromDomain(alarm))
        val alarms = dao.observeCustomAlarms().first()
        assertEquals(1, alarms.size)
        assertEquals(alarmId, alarms.first().id)
        assertEquals("زنگ ناهار", alarms.first().label)
        assertEquals(1, dao.getEnabledCustomAlarmsSnapshot().size)

        dao.deleteCustomAlarmById(alarmId)
        assertEquals(0, dao.getAllCustomAlarmsSnapshot().size)
    }

    @Test
    fun `migration 1 to 2 to 3 preserves existing v1 records and adds custom alarms table`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("migration_test_karban_v3.db")
        if (dbFile.exists()) dbFile.delete()

        val v1Helper = object : SQLiteOpenHelper(context, dbFile.name, null, 1) {
            override fun onCreate(sqLiteDatabase: SQLiteDatabase) {
                sqLiteDatabase.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `attendance_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `jalali_year` INTEGER NOT NULL,
                        `jalali_month` INTEGER NOT NULL,
                        `jalali_day` INTEGER NOT NULL,
                        `jalali_date_key` TEXT NOT NULL,
                        `record_type` TEXT NOT NULL,
                        `arrival_minutes` INTEGER,
                        `departure_minutes` INTEGER,
                        `break_minutes` INTEGER NOT NULL,
                        `is_overnight` INTEGER NOT NULL,
                        `leave_minutes` INTEGER NOT NULL,
                        `net_minutes` INTEGER NOT NULL,
                        `overtime_minutes` INTEGER NOT NULL,
                        `shortage_minutes` INTEGER NOT NULL,
                        `is_manual_override` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `is_demo_data` INTEGER NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                sqLiteDatabase.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_records_jalali_year_jalali_month` ON `attendance_records` (`jalali_year`, `jalali_month`)")
                sqLiteDatabase.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_records_jalali_date_key` ON `attendance_records` (`jalali_date_key`)")
                sqLiteDatabase.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_holidays` (
                        `date_key` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        PRIMARY KEY(`date_key`)
                    )
                    """.trimIndent()
                )
                sqLiteDatabase.execSQL(
                    """
                    INSERT INTO `attendance_records` (
                        jalali_year, jalali_month, jalali_day, jalali_date_key, record_type,
                        arrival_minutes, departure_minutes, break_minutes, is_overnight,
                        leave_minutes, net_minutes, overtime_minutes, shortage_minutes,
                        is_manual_override, notes, is_demo_data, created_at, updated_at
                    ) VALUES (1405, 9, 10, '1405-09-10', 'WORK', 480, 990, 30, 0, 0, 480, 0, 0, 0, 'رکورد قدیمی', 0, 1000, 1000)
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        v1Helper.writableDatabase.close()
        v1Helper.close()

        val migratedDb = Room.databaseBuilder(context, KarbanDatabase::class.java, dbFile.name)
            .addMigrations(KarbanDatabase.MIGRATION_1_2, KarbanDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        val dao = migratedDb.attendanceDao()
        val records = dao.getAllRecordsSnapshot()
        assertEquals(1, records.size)
        assertEquals("رکورد قدیمی", records.first().notes)

        val newAlarmId = dao.upsertCustomAlarm(
            CustomAlarmEntity.fromDomain(
                CustomAlarm(label = "پس از مهاجرت", minutesOfDay = 9 * 60)
            )
        )
        assertTrue(newAlarmId > 0L)
        assertEquals(1, dao.getAllCustomAlarmsSnapshot().size)

        migratedDb.close()
        dbFile.delete()
    }

    @Test
    fun `settings repository persists pro settings, entitlement verification, audio, and app lock`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.updateSettings {
            it.copy(
                dailyRequiredMinutes = 450,
                expectedStartMinutes = 8 * 60 + 30,
                themeMode = ThemeMode.DARK,
                appThemeOption = AppThemeOption.PRO_ELEGANT_PURPLE,
                cornerStyle = AppearanceCornerStyle.SOFT_PILL,
                compactCards = true,
                hasSeenIntro = true,
                audio = it.audio.copy(
                    ambientEnabled = true,
                    ambientVolume = 0.5f,
                    customAudioUri = "content://media/external/audio/123",
                    customAudioName = "track.mp3",
                    autoStartMusic = true
                ),
                reminders = it.reminders.copy(masterEnabled = true, arrivalEnabled = true, arrivalMinutes = 495),
                prayer = it.prayer.copy(adhanMasterEnabled = true, cityId = "tehran", cityName = "تهران"),
                appLock = AppLockSettings(
                    isEnabled = true,
                    pinHash = "hash",
                    pinSalt = "salt",
                    recoveryHash = "rhash",
                    recoverySalt = "rsalt",
                    biometricEnabled = true,
                    lockTimeoutSeconds = 60
                ),
                updateState = UpdateSettings(lastCheckMillis = 1234567L, dismissedVersionCode = 2)
            )
        }
        val snapshot = repo.getSnapshot()
        assertEquals(450, snapshot.dailyRequiredMinutes)
        assertEquals(8 * 60 + 30, snapshot.expectedStartMinutes)
        assertEquals(ThemeMode.DARK, snapshot.themeMode)
        assertEquals(AppThemeOption.PRO_ELEGANT_PURPLE, snapshot.appThemeOption)
        assertEquals(AppearanceCornerStyle.SOFT_PILL, snapshot.cornerStyle)
        assertTrue(snapshot.compactCards)
        assertTrue(snapshot.hasSeenIntro)
        assertTrue(snapshot.audio.ambientEnabled)
        assertEquals("content://media/external/audio/123", snapshot.audio.customAudioUri)
        assertEquals("track.mp3", snapshot.audio.customAudioName)
        assertTrue(snapshot.audio.autoStartMusic)
        assertTrue(snapshot.reminders.masterEnabled)
        assertEquals(495, snapshot.reminders.arrivalMinutes)
        assertEquals("tehran", snapshot.prayer.cityId)
        assertTrue(snapshot.appLock.isEnabled)
        assertTrue(snapshot.appLock.biometricEnabled)
        assertEquals(60, snapshot.appLock.lockTimeoutSeconds)
        assertEquals(2, snapshot.updateState.dismissedVersionCode)

        val verified = ProEntitlementVerifier.createVerifiedEntitlement(
            productId = "karban_pro",
            orderId = "ORD-1",
            purchaseToken = "tok-1",
            purchasedAtMillis = 1000L,
            source = "bazaar"
        )
        repo.saveProEntitlement(verified)
        assertTrue(repo.getEntitlementSnapshot().isProUnlocked)

        // Unsigned/tampered entitlement must not unlock Pro
        repo.saveProEntitlement(ProEntitlement(isProUnlocked = true, productId = "karban_pro"))
        assertFalse(repo.getEntitlementSnapshot().isProUnlocked)
    }

    @Test
    fun `notification channels and alarm schedulers including custom alarms run safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NotificationHelper.ensureChannels(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            assertNotNull(nm.getNotificationChannel(NotificationHelper.CHANNEL_CUSTOM_ALARMS))
        }

        val settings = WorkSettings()
        AlarmScheduler.syncAttendanceReminders(
            context,
            settings.reminders.copy(masterEnabled = true, arrivalEnabled = true)
        )
        AlarmScheduler.syncPrayerAlarms(
            context,
            settings.prayer.copy(adhanMasterEnabled = true)
        )
        val alarm = CustomAlarm(id = 7L, label = "هشدار تست", minutesOfDay = 9 * 60 + 15)
        AlarmScheduler.syncCustomAlarms(context, listOf(alarm), isProUnlocked = true)
        AlarmScheduler.cancelCustomAlarmById(context, 7L)
    }

    @Test
    fun `pdf exporter lays out kpi summary and paginates multiple pages`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = WorkSettings()
        val records = (1..35).map { idx ->
            val day = ((idx - 1) % 30) + 1
            AttendanceRecord(
                id = idx.toLong(),
                date = JalaliDate(1405, 9, day),
                recordType = RecordType.WORK,
                arrivalMinutes = 8 * 60 + 20,
                departureMinutes = 17 * 60,
                breakMinutes = 30,
                netMinutes = 490,
                overtimeMinutes = 10
            )
        }
        val summary = WorkCalculator.summarizeMonth(1405, 9, records, settings)
        val out = ByteArrayOutputStream()
        var startedPages = 0
        var finishedPages = 0
        var wroteOutput = false

        val fakeSession = object : com.example.data.export.PdfDocumentSession {
            override fun startPage(width: Int, height: Int, pageNumber: Int): com.example.data.export.PdfPageSession {
                startedPages++
                val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bitmap)
                return object : com.example.data.export.PdfPageSession {
                    override val canvas: android.graphics.Canvas = canvas
                    override fun finish() {
                        finishedPages++
                        bitmap.recycle()
                    }
                }
            }

            override fun writeTo(outputStream: java.io.OutputStream) {
                wroteOutput = true
                outputStream.write("%PDF-1.4\n".toByteArray(Charsets.US_ASCII))
            }

            override fun close() = Unit
        }

        fakeSession.use { session ->
            PdfReportExporter.exportMonthlyPdfInternal(
                context = context,
                outputStream = out,
                summary = summary,
                periodTitle = "آذر ۱۴۰۵",
                dateFormat = JalaliDateFormat.NUMERIC_SLASH,
                settings = settings,
                session = session
            )
        }

        assertTrue(startedPages >= 2)
        assertEquals(startedPages, finishedPages)
        assertTrue(wroteOutput)
        assertTrue(out.toString(Charsets.US_ASCII.name()).startsWith("%PDF-"))
    }

    @Test
    fun `update checker parses remote json payload cleanly`() {
        val validJson = """
            {
              "latestVersionCode": 3,
              "latestVersionName": "1.1.0",
              "changelogFa": "بهبود گزارش‌های پیشرفته و پوسته‌های حرفه‌ای",
              "forceUpdate": false
            }
        """.trimIndent()
        val parsed = UpdateChecker.parseUpdatePayload(validJson)
        assertNotNull(parsed)
        assertEquals(3, parsed?.latestVersionCode)
        assertEquals("1.1.0", parsed?.latestVersionName)

        assertNull(UpdateChecker.parseUpdatePayload("""{"latestVersionCode": 0}"""))
        assertNull(UpdateChecker.parseUpdatePayload("not-json"))
    }

    @Test
    fun `json backup v2 and excel xml export-import round trips work on Android runtime`() {
        val records = listOf(
            AttendanceRecord(
                id = 10,
                date = JalaliDate(1405, 9, 16),
                recordType = RecordType.WORK,
                arrivalMinutes = 480,
                departureMinutes = 1020,
                breakMinutes = 30,
                netMinutes = 510,
                overtimeMinutes = 30,
                notes = "گزارش تست"
            )
        )
        val holidays = listOf(CustomHoliday("1405-09-20", "تعطیل آزمایشی"))
        val alarms = listOf(
            CustomAlarm(
                id = 5,
                label = "یادآور شیفت عصر",
                minutesOfDay = 14 * 60 + 15,
                activeWeekdays = setOf(0, 2, 4),
                isEnabled = true,
                sound = AlertSoundOption.SOFT_CHIME,
                volume = 0.75f
            )
        )
        val settings = WorkSettings(
            dailyRequiredMinutes = 450,
            expectedStartMinutes = 8 * 60 + 15,
            dateFormat = JalaliDateFormat.NUMERIC_SLASH,
            appThemeOption = AppThemeOption.PRO_ELEGANT_PURPLE,
            cornerStyle = AppearanceCornerStyle.SOFT_PILL,
            compactCards = true
        )

        val json = BackupAndExportManager.exportToJson(records, holidays, settings, alarms)
        val parsed = BackupAndExportManager.parseImportedFile(json).getOrThrow()

        assertEquals(ImportSourceKind.JSON_BACKUP, parsed.kind)
        assertTrue(parsed.replacesAllExistingData)
        assertEquals(1, parsed.records.size)
        assertEquals("گزارش تست", parsed.records.first().notes)
        assertEquals(1, parsed.holidays.size)
        assertEquals(1, parsed.customAlarms.size)
        assertEquals("یادآور شیفت عصر", parsed.customAlarms.first().label)
        assertEquals(450, parsed.settings?.dailyRequiredMinutes)
        assertEquals(AppThemeOption.PRO_ELEGANT_PURPLE, parsed.settings?.appThemeOption)
        assertEquals(AppearanceCornerStyle.SOFT_PILL, parsed.settings?.cornerStyle)

        val summary = WorkCalculator.summarizeMonth(1405, 9, records, settings)
        val excelXml = BackupAndExportManager.exportExcelXml(summary, "آذر ۱۴۰۵", JalaliDateFormat.NUMERIC_SLASH, settings)
        assertTrue(excelXml.contains("<Workbook"))
        assertTrue(excelXml.contains("ss:RightToLeft=\"1\""))
        val xmlPreview = BackupAndExportManager.parseImportedFile(excelXml).getOrThrow()
        assertEquals(ImportSourceKind.EXCEL_XML_REPORT, xmlPreview.kind)
        assertEquals(1, xmlPreview.records.size)
        assertEquals("گزارش تست", xmlPreview.records.first().notes)
    }

    @Test
    fun `dashboard free user sees pro upgrade triggers and routes to upgrade`() {
        var upgradeClicks = 0
        val settings = WorkSettings()
        val today = JalaliDate(1405, 9, 16)
        val summary = WorkCalculator.summarizeMonth(1405, 9, emptyList(), settings)

        composeRule.setContent {
            KarbanTheme(isProUnlocked = false) {
                DashboardScreen(
                    uiState = DashboardUiState(today = today, currentMonthSummary = summary, settings = settings),
                    isProUnlocked = false,
                    onQuickAddAttendance = {},
                    onQuickAddLeave = {},
                    onEditRecord = {},
                    onDeleteRecord = {},
                    onEnableDemoMode = {},
                    onOpenCalendar = {},
                    onOpenPrayerTimes = {},
                    onOpenReports = {},
                    onOpenProUpgrade = { upgradeClicks++ }
                )
            }
        }

        composeRule.onNodeWithTag("hero_pro_upgrade_chip").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("dashboard_pro_locked_card").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(2, upgradeClicks)
    }

    @Test
    fun `settings screen shows pro themes, personalization options, and app lock for free and pro users`() {
        var upgradeClicks = 0
        var selectedAppTheme: AppThemeOption? = null
        var selectedCorner: AppearanceCornerStyle? = null
        var compactChanged: Boolean? = null

        val settings = WorkSettings()
        val today = JalaliDate(1405, 9, 16)

        composeRule.setContent {
            KarbanTheme(isProUnlocked = false) {
                SettingsScreen(
                    settings = settings,
                    today = today,
                    isProUnlocked = false,
                    customAlarms = emptyList(),
                    canUseBiometric = false,
                    isAmbientPlaying = false,
                    audioErrorMessage = null,
                    isCheckingUpdate = false,
                    updateStatusMessage = null,
                    hasNotificationPermission = true,
                    canScheduleExactAlarms = true,
                    onRequestNotificationPermission = {},
                    onOpenExactAlarmSettings = {},
                    onSelectTheme = {},
                    onSelectAppTheme = { selectedAppTheme = it },
                    onSelectCornerStyle = { selectedCorner = it },
                    onToggleCompactCards = { compactChanged = it },
                    onUpdateAudio = {},
                    onPickCustomAudio = {},
                    onClearCustomAudio = {},
                    onPlayPauseAmbient = {},
                    onStopAmbient = {},
                    onUpdateReminders = {},
                    onSaveCustomAlarm = {},
                    onDeleteCustomAlarm = {},
                    onPreviewSound = { _, _ -> },
                    onSetNewPin = {},
                    onToggleLockEnabled = {},
                    onToggleBiometric = {},
                    onUpdateLockTimeout = {},
                    onOpenProUpgrade = { upgradeClicks++ },
                    onCheckForUpdate = {},
                    onOpenPrayerTimes = {},
                    onOpenAbout = {},
                    onReplayIntro = {},
                    onUpdateDailyRequiredMinutes = {},
                    onUpdateExpectedStartMinutes = {},
                    onToggleWorkingDay = {},
                    onToggleWeekendDay = {},
                    onSetUseCustomSchedule = {},
                    onUpdateCustomScheduleDay = { _, _ -> },
                    onUpdateOvertimeRule = {},
                    onUpdateOvertimeThreshold = {},
                    onSetCountHolidayAsOvertime = {},
                    onUpdateAnnualLeaveQuota = {},
                    onUpdateDateFormat = {},
                    onExportJsonBackup = {},
                    onRequestJsonRestore = {},
                    onRequestImportFile = {},
                    onToggleDemoMode = {},
                    onDeleteAllData = {}
                )
            }
        }

        val listNode = composeRule.onNodeWithTag("settings_screen")
        listNode.performScrollToNode(hasTestTag("settings_open_pro_button"))
        composeRule.onNodeWithTag("settings_open_pro_button").assertIsDisplayed().performClick()

        listNode.performScrollToNode(hasTestTag("app_theme_CLASSIC_NAVY_TURQUOISE"))
        composeRule.onNodeWithTag("app_theme_CLASSIC_NAVY_TURQUOISE").assertIsDisplayed()
        listNode.performScrollToNode(hasTestTag("app_theme_PRO_BLUE"))
        composeRule.onNodeWithTag("app_theme_PRO_BLUE").assertIsDisplayed().performClick()
        listNode.performScrollToNode(hasTestTag("app_theme_PRO_MODERN_DARK"))
        composeRule.onNodeWithTag("app_theme_PRO_MODERN_DARK").assertIsDisplayed()
        listNode.performScrollToNode(hasTestTag("app_theme_PRO_ELEGANT_PURPLE"))
        composeRule.onNodeWithTag("app_theme_PRO_ELEGANT_PURPLE").assertIsDisplayed()

        listNode.performScrollToNode(hasTestTag("corner_style_SOFT_PILL"))
        composeRule.onNodeWithTag("corner_style_SOFT_PILL").assertIsDisplayed().performClick()
        listNode.performScrollToNode(hasTestTag("compact_cards_switch"))
        composeRule.onNodeWithTag("compact_cards_switch").assertIsDisplayed()
        listNode.performScrollToNode(hasTestTag("personalization_pro_prompt"))
        composeRule.onNodeWithTag("personalization_pro_prompt").assertIsDisplayed().performClick()

        listNode.performScrollToNode(hasTestTag("app_lock_locked_card"))
        composeRule.onNodeWithTag("app_lock_locked_card").assertIsDisplayed().performClick()

        assertNull(selectedAppTheme)
        assertNull(selectedCorner)
        assertNull(compactChanged)
        assertEquals(5, upgradeClicks)
    }

    @Test
    fun `settings screen unlocked pro lets user configure theme, personalization, and pin recovery`() {
        var selectedAppTheme: AppThemeOption? = null
        var selectedCorner: AppearanceCornerStyle? = null
        var compactChanged: Boolean? = null
        var savedPinCreds: com.example.security.GeneratedPinCredentials? = null

        val settings = WorkSettings()
        val today = JalaliDate(1405, 9, 16)

        composeRule.setContent {
            KarbanTheme(isProUnlocked = true) {
                SettingsScreen(
                    settings = settings,
                    today = today,
                    isProUnlocked = true,
                    customAlarms = emptyList(),
                    canUseBiometric = false,
                    isAmbientPlaying = false,
                    audioErrorMessage = null,
                    isCheckingUpdate = false,
                    updateStatusMessage = null,
                    hasNotificationPermission = true,
                    canScheduleExactAlarms = true,
                    onRequestNotificationPermission = {},
                    onOpenExactAlarmSettings = {},
                    onSelectTheme = {},
                    onSelectAppTheme = { selectedAppTheme = it },
                    onSelectCornerStyle = { selectedCorner = it },
                    onToggleCompactCards = { compactChanged = it },
                    onUpdateAudio = {},
                    onPickCustomAudio = {},
                    onClearCustomAudio = {},
                    onPlayPauseAmbient = {},
                    onStopAmbient = {},
                    onUpdateReminders = {},
                    onSaveCustomAlarm = {},
                    onDeleteCustomAlarm = {},
                    onPreviewSound = { _, _ -> },
                    onSetNewPin = { savedPinCreds = it },
                    onToggleLockEnabled = {},
                    onToggleBiometric = {},
                    onUpdateLockTimeout = {},
                    onOpenProUpgrade = {},
                    onCheckForUpdate = {},
                    onOpenPrayerTimes = {},
                    onOpenAbout = {},
                    onReplayIntro = {},
                    onUpdateDailyRequiredMinutes = {},
                    onUpdateExpectedStartMinutes = {},
                    onToggleWorkingDay = {},
                    onToggleWeekendDay = {},
                    onSetUseCustomSchedule = {},
                    onUpdateCustomScheduleDay = { _, _ -> },
                    onUpdateOvertimeRule = {},
                    onUpdateOvertimeThreshold = {},
                    onSetCountHolidayAsOvertime = {},
                    onUpdateAnnualLeaveQuota = {},
                    onUpdateDateFormat = {},
                    onExportJsonBackup = {},
                    onRequestJsonRestore = {},
                    onRequestImportFile = {},
                    onToggleDemoMode = {},
                    onDeleteAllData = {}
                )
            }
        }

        val listNode = composeRule.onNodeWithTag("settings_screen")
        listNode.performScrollToNode(hasTestTag("app_theme_PRO_BLUE"))
        composeRule.onNodeWithTag("app_theme_PRO_BLUE").performClick()
        listNode.performScrollToNode(hasTestTag("corner_style_SOFT_PILL"))
        composeRule.onNodeWithTag("corner_style_SOFT_PILL").performClick()
        listNode.performScrollToNode(hasTestTag("compact_cards_switch"))
        composeRule.onNodeWithTag("compact_cards_switch").performClick()
        assertEquals(AppThemeOption.PRO_BLUE, selectedAppTheme)
        assertEquals(AppearanceCornerStyle.SOFT_PILL, selectedCorner)
        assertEquals(true, compactChanged)

        listNode.performScrollToNode(hasTestTag("app_lock_enable_switch"))
        composeRule.onNodeWithTag("app_lock_enable_switch").assertIsDisplayed()
        listNode.performScrollToNode(hasTestTag("setup_or_change_pin_button"))
        composeRule.onNodeWithTag("setup_or_change_pin_button").assertIsDisplayed()

        val createdCreds = com.example.security.AppLockManager.createPinCredentials("1234")
        assertTrue(createdCreds.recoveryCodePlain.startsWith("KBN-"))
        val configuredLock = AppLockSettings(
            isEnabled = true,
            pinHash = createdCreds.pinHash,
            pinSalt = createdCreds.pinSalt,
            recoveryHash = createdCreds.recoveryHash,
            recoverySalt = createdCreds.recoverySalt
        )
        assertTrue(com.example.security.AppLockManager.verifyPin("1234", configuredLock))
        assertTrue(com.example.security.AppLockManager.verifyRecoveryCode(createdCreds.recoveryCodePlain, configuredLock))
        val resetCreds = com.example.security.AppLockManager.createPinCredentials("5678")
        val updatedLock = configuredLock.copy(
            pinHash = resetCreds.pinHash,
            pinSalt = resetCreds.pinSalt,
            recoveryHash = resetCreds.recoveryHash,
            recoverySalt = resetCreds.recoverySalt
        )
        assertTrue(com.example.security.AppLockManager.verifyPin("5678", updatedLock))
        assertFalse(com.example.security.AppLockManager.verifyRecoveryCode(createdCreds.recoveryCodePlain, updatedLock))
    }

    @Test
    fun `reports screen shows pdf, excel, import, weekly and monthly charts for free and pro users`() {
        var pdfClicks = 0
        var excelClicks = 0
        var importClicks = 0
        var upgradeClicks = 0
        val settings = WorkSettings()
        val records = listOf(
            AttendanceRecord(
                id = 1,
                date = JalaliDate(1405, 9, 10),
                recordType = RecordType.WORK,
                arrivalMinutes = 480,
                departureMinutes = 1020,
                breakMinutes = 30,
                netMinutes = 510,
                overtimeMinutes = 30
            )
        )
        val summary = WorkCalculator.summarizeMonth(1405, 9, records, settings)

        composeRule.setContent {
            KarbanTheme(isProUnlocked = false) {
                ReportsScreen(
                    uiState = ReportsUiState(year = 1405, month = 9, summary = summary, settings = settings),
                    isProUnlocked = false,
                    onPrevMonth = {},
                    onNextMonth = {},
                    onGoCurrentMonth = {},
                    onExportCsv = {},
                    onExportPdf = { _, _ -> pdfClicks++ },
                    onExportExcel = { _, _ -> excelClicks++ },
                    onRequestImportFile = { importClicks++ },
                    onOpenProUpgrade = { upgradeClicks++ },
                    onEditRecord = {},
                    onDeleteRecord = {}
                )
            }
        }

        composeRule.onNodeWithTag("export_csv_button").assertIsDisplayed()
        composeRule.onNodeWithTag("export_pdf_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("export_excel_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("import_report_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("report_period_MONTHLY").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("report_period_WEEKLY").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("reports_pro_locked_card").performScrollTo().assertIsDisplayed().performClick()

        assertEquals(1, pdfClicks)
        assertEquals(1, excelClicks)
        assertEquals(1, importClicks)
        assertEquals(1, upgradeClicks)
    }
}
