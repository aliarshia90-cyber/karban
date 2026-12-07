package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.AudioSettings
import com.example.domain.model.CustomAlarm
import com.example.domain.model.OvertimeRule
import com.example.domain.model.ReminderSettings
import com.example.domain.model.ThemeMode
import com.example.domain.model.WorkSettings
import com.example.security.GeneratedPinCredentials
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PersianTimePickerDialog
import com.example.ui.components.ProBadgeChip
import com.example.ui.theme.karbanAppearance

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: WorkSettings,
    today: JalaliDate,
    isProUnlocked: Boolean,
    customAlarms: List<CustomAlarm>,
    canUseBiometric: Boolean,
    isAmbientPlaying: Boolean,
    audioErrorMessage: String?,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAppTheme: (AppThemeOption) -> Unit,
    onSelectCornerStyle: (AppearanceCornerStyle) -> Unit,
    onToggleCompactCards: (Boolean) -> Unit,
    onUpdateAudio: ((AudioSettings) -> AudioSettings) -> Unit,
    onPickCustomAudio: () -> Unit,
    onClearCustomAudio: () -> Unit,
    onPlayPauseAmbient: () -> Unit,
    onStopAmbient: () -> Unit,
    onUpdateReminders: ((ReminderSettings) -> ReminderSettings) -> Unit,
    onSaveCustomAlarm: (CustomAlarm) -> Unit,
    onDeleteCustomAlarm: (Long) -> Unit,
    onPreviewSound: (AlertSoundOption, Float) -> Unit,
    onSetNewPin: (GeneratedPinCredentials) -> Unit,
    onToggleLockEnabled: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onUpdateLockTimeout: (Int) -> Unit,
    onOpenProUpgrade: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplayIntro: () -> Unit,
    onUpdateDailyRequiredMinutes: (Int) -> Unit,
    onUpdateExpectedStartMinutes: (Int) -> Unit,
    onToggleWorkingDay: (Int) -> Unit,
    onToggleWeekendDay: (Int) -> Unit,
    onSetUseCustomSchedule: (Boolean) -> Unit,
    onUpdateCustomScheduleDay: (Int, Int) -> Unit,
    onUpdateOvertimeRule: (OvertimeRule) -> Unit,
    onUpdateOvertimeThreshold: (Int) -> Unit,
    onSetCountHolidayAsOvertime: (Boolean) -> Unit,
    onUpdateAnnualLeaveQuota: (Int) -> Unit,
    onUpdateDateFormat: (JalaliDateFormat) -> Unit,
    onExportJsonBackup: () -> Unit,
    onRequestJsonRestore: () -> Unit,
    onRequestImportFile: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onDeleteAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDisableDemoConfirm by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var showExpectedStartPicker by remember { mutableStateOf(false) }

    val appearance = MaterialTheme.karbanAppearance

    if (showExpectedStartPicker) {
        PersianTimePickerDialog(
            title = "ساعت شروع استاندارد شیفت",
            initialMinutes = settings.expectedStartMinutes,
            onConfirm = { mins ->
                onUpdateExpectedStartMinutes(mins)
                showExpectedStartPicker = false
            },
            onDismiss = { showExpectedStartPicker = false }
        )
    }

    if (showDisableDemoConfirm) {
        ConfirmActionDialog(
            title = "خروج از حالت آزمایشی",
            message = "با غیرفعال کردن حالت آزمایشی، فقط رکوردهای نمونه حذف می‌شوند و اطلاعات شخصی شما دست‌نخورده باقی می‌ماند. ادامه می‌دهید؟",
            confirmText = "حذف داده‌های نمونه",
            onConfirm = {
                showDisableDemoConfirm = false
                onToggleDemoMode(false)
            },
            onDismiss = { showDisableDemoConfirm = false }
        )
    }

    if (showDeleteAllConfirm) {
        ConfirmActionDialog(
            title = "حذف کامل تمام اطلاعات",
            message = "تمام رکوردهای حضور، مرخصی‌ها و تعطیلات ثبت‌شده برای همیشه پاک می‌شوند. آیا مطمئن هستید؟",
            confirmText = "حذف کامل",
            onConfirm = {
                showDeleteAllConfirm = false
                onDeleteAllData()
            },
            onDismiss = { showDeleteAllConfirm = false }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(if (appearance.compactCards) 10.dp else 14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تنظیمات کاربان",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("settings_version_badge")
                ) {
                    Text(
                        text = "نسخه ${PersianFormatters.toPersianDigits(BuildConfig.VERSION_NAME)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Pro Status & App Update Checker
        item {
            UpdateAndProStatusSection(
                isProUnlocked = isProUnlocked,
                isCheckingUpdate = isCheckingUpdate,
                updateStatusMessage = updateStatusMessage,
                onOpenProUpgrade = onOpenProUpgrade,
                onCheckForUpdate = onCheckForUpdate
            )
        }

        // Theme Mode Selection (Light / Dark / System)
        item {
            ThemeSettingsSection(
                themeMode = settings.themeMode,
                onSelectTheme = onSelectTheme
            )
        }

        // Pro Themes & Appearance Customization
        item {
            ProThemeAndAppearanceSection(
                selectedThemeOption = settings.appThemeOption,
                cornerStyle = settings.cornerStyle,
                compactCards = settings.compactCards,
                isProUnlocked = isProUnlocked,
                onSelectAppTheme = onSelectAppTheme,
                onSelectCornerStyle = onSelectCornerStyle,
                onToggleCompactCards = onToggleCompactCards,
                onOpenProUpgrade = onOpenProUpgrade
            )
        }

        // Audio & Sound Effects (with Pro SAF custom storage audio)
        item {
            AudioSettingsSection(
                audio = settings.audio,
                isProUnlocked = isProUnlocked,
                isAmbientPlaying = isAmbientPlaying,
                audioErrorMessage = audioErrorMessage,
                onUpdateAudio = onUpdateAudio,
                onPickCustomAudio = onPickCustomAudio,
                onClearCustomAudio = onClearCustomAudio,
                onPlayPauseAmbient = onPlayPauseAmbient,
                onStopAmbient = onStopAmbient,
                onOpenProUpgrade = onOpenProUpgrade
            )
        }

        // Free Arrival/Departure Reminders
        item {
            RemindersSettingsSection(
                reminders = settings.reminders,
                hasNotificationPermission = hasNotificationPermission,
                canScheduleExactAlarms = canScheduleExactAlarms,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                onUpdateReminders = onUpdateReminders,
                onPreviewSound = onPreviewSound
            )
        }

        // Pro Multiple Custom Alarms
        item {
            CustomAlarmsProSection(
                alarms = customAlarms,
                isProUnlocked = isProUnlocked,
                hasNotificationPermission = hasNotificationPermission,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onSaveAlarm = onSaveCustomAlarm,
                onDeleteAlarm = onDeleteCustomAlarm,
                onPreviewSound = onPreviewSound,
                onOpenProUpgrade = onOpenProUpgrade
            )
        }

        // Pro App Lock (PIN + Recovery + Biometric)
        item {
            AppLockProSection(
                appLock = settings.appLock,
                isProUnlocked = isProUnlocked,
                canUseBiometric = canUseBiometric,
                onSetNewPin = onSetNewPin,
                onToggleLockEnabled = onToggleLockEnabled,
                onToggleBiometric = onToggleBiometric,
                onUpdateLockTimeout = onUpdateLockTimeout,
                onOpenProUpgrade = onOpenProUpgrade
            )
        }

        // Prayer Times & About Us links
        item {
            PrayerAndAboutLinksSection(
                prayerSettings = settings.prayer,
                onOpenPrayerTimes = onOpenPrayerTimes,
                onOpenAbout = onOpenAbout,
                onReplayIntro = onReplayIntro
            )
        }

        // Work Hours, Expected Start (Lateness) & Schedule
        item {
            SettingsCard(title = "ساعات موظف و برنامه کاری") {
                StepperRow(
                    label = "ساعت موظف روزانه",
                    valueText = PersianFormatters.formatDurationWords(settings.dailyRequiredMinutes),
                    onDecrement = { onUpdateDailyRequiredMinutes(settings.dailyRequiredMinutes - 15) },
                    onIncrement = { onUpdateDailyRequiredMinutes(settings.dailyRequiredMinutes + 15) },
                    testTagPrefix = "daily_required"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ساعت شروع استاندارد شیفت (مبنای تاخیر)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "ورود بعد از این ساعت به عنوان تاخیر محاسبه می‌شود",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showExpectedStartPicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("expected_start_time_button")
                    ) {
                        Icon(Icons.Outlined.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(PersianFormatters.formatTimeOfDay(settings.expectedStartMinutes))
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "روزهای کاری هفته",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    JalaliDate.WEEKDAY_NAMES.forEachIndexed { idx, name ->
                        FilterChip(
                            selected = settings.workingDays.contains(idx),
                            onClick = { onToggleWorkingDay(idx) },
                            label = { Text(name) },
                            modifier = Modifier.testTag("working_day_chip_$idx")
                        )
                    }
                }

                Text(
                    text = "روزهای تعطیل پایان هفته",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    JalaliDate.WEEKDAY_NAMES.forEachIndexed { idx, name ->
                        FilterChip(
                            selected = settings.weekendDays.contains(idx),
                            onClick = { onToggleWeekendDay(idx) },
                            label = { Text(name) },
                            modifier = Modifier.testTag("weekend_day_chip_$idx")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "برنامه ساعتی سفارشی روزهای هفته",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "تعیین ساعت موظف متفاوت برای هر روز (مثلاً پنج‌شنبه ۴ ساعت)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.useCustomSchedule,
                        onCheckedChange = onSetUseCustomSchedule,
                        modifier = Modifier.testTag("custom_schedule_switch")
                    )
                }

                if (settings.useCustomSchedule) {
                    settings.workingDays.sorted().forEach { dayIdx ->
                        val mins = settings.customScheduleMinutes[dayIdx] ?: settings.dailyRequiredMinutes
                        StepperRow(
                            label = JalaliDate.WEEKDAY_NAMES[dayIdx],
                            valueText = PersianFormatters.formatDurationCompact(mins),
                            onDecrement = { onUpdateCustomScheduleDay(dayIdx, mins - 30) },
                            onIncrement = { onUpdateCustomScheduleDay(dayIdx, mins + 30) },
                            testTagPrefix = "custom_day_$dayIdx"
                        )
                    }
                }
            }
        }

        // Overtime Rules
        item {
            SettingsCard(title = "قوانین محاسبه اضافه‌کاری") {
                OvertimeRule.entries.forEach { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateOvertimeRule(rule) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        RadioButton(
                            selected = settings.overtimeRule == rule,
                            onClick = { onUpdateOvertimeRule(rule) }
                        )
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Text(
                                text = rule.titleFa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = rule.descriptionFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (settings.overtimeRule == OvertimeRule.THRESHOLD_EXCESS) {
                    StepperRow(
                        label = "آستانه حداقل اضافه‌کاری",
                        valueText = "${PersianFormatters.toPersianDigits(settings.overtimeThresholdMinutes)} دقیقه",
                        onDecrement = { onUpdateOvertimeThreshold(settings.overtimeThresholdMinutes - 5) },
                        onIncrement = { onUpdateOvertimeThreshold(settings.overtimeThresholdMinutes + 5) },
                        testTagPrefix = "overtime_threshold"
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "کارکرد در تعطیلات = اضافه‌کاری",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "تمام ساعات کارکرد در روزهای تعطیل و آخر هفته به عنوان اضافه‌کاری ثبت شود",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.countHolidayWorkAsOvertime,
                        onCheckedChange = onSetCountHolidayAsOvertime
                    )
                }
            }
        }

        // Leave Quota & Jalali Format
        item {
            SettingsCard(title = "سهمیه مرخصی و قالب تاریخ") {
                StepperRow(
                    label = "سقف مرخصی استحقاقی سالانه",
                    valueText = "${PersianFormatters.toPersianDigits(settings.annualLeaveQuotaDays)} روز",
                    onDecrement = { onUpdateAnnualLeaveQuota(settings.annualLeaveQuotaDays - 1) },
                    onIncrement = { onUpdateAnnualLeaveQuota(settings.annualLeaveQuotaDays + 1) },
                    testTagPrefix = "leave_quota"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "قالب نمایش تاریخ جلالی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                JalaliDateFormat.entries.forEach { fmt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateDateFormat(fmt) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.dateFormat == fmt,
                            onClick = { onUpdateDateFormat(fmt) }
                        )
                        Column {
                            Text(
                                text = fmt.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = today.format(fmt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // Backup, Restore, Import & Demo Mode
        item {
            SettingsCard(title = "پشتیبان‌گیری، وارد کردن فایل و داده‌ها") {
                Text(
                    text = "تمام اطلاعات به صورت آفلاین در حافظه گوشی نگهداری می‌شوند. می‌توانید نسخه پشتیبان کامل JSON تهیه یا بازیابی کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onExportJsonBackup,
                        shape = RoundedCornerShape(appearance.buttonCornerDp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("backup_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Backup,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("پشتیبان کامل")
                    }
                    OutlinedButton(
                        onClick = onRequestJsonRestore,
                        shape = RoundedCornerShape(appearance.buttonCornerDp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("restore_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بازیابی JSON")
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (isProUnlocked) onRequestImportFile() else onOpenProUpgrade()
                    },
                    shape = RoundedCornerShape(appearance.buttonCornerDp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_import_file_button")
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("وارد کردن گزارش یا پشتیبان (CSV / XLS / JSON)")
                    if (!isProUnlocked) {
                        Spacer(modifier = Modifier.width(6.dp))
                        ProBadgeChip(label = "Pro")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حالت آزمایشی (داده‌های نمونه)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "افزودن رکوردهای نمونه برای مشاهده گزارش‌ها و تقویم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.isDemoModeEnabled,
                        onCheckedChange = { enable ->
                            if (enable) onToggleDemoMode(true)
                            else showDisableDemoConfirm = true
                        },
                        modifier = Modifier.testTag("settings_demo_switch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                OutlinedButton(
                    onClick = { showDeleteAllConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(appearance.buttonCornerDp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_all_data_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("پاکسازی کامل تمام اطلاعات")
                }
            }
        }

        // Bottom Developer Credit & Version Footer (preserved)
        item {
            Card(
                shape = RoundedCornerShape(appearance.cardCornerDp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_developer_footer")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "کاربان • نسخه ${PersianFormatters.toPersianDigits(BuildConfig.VERSION_NAME)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "سازنده: جابر وجدانی",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("settings_developer_credit")
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val appearance = MaterialTheme.karbanAppearance
    Card(
        shape = RoundedCornerShape(appearance.cardCornerDp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPaddingDp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier.testTag("${testTagPrefix}_dec")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = "کاهش $label"
                )
            }
            IconButton(
                onClick = onIncrement,
                modifier = Modifier.testTag("${testTagPrefix}_inc")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "افزایش $label"
                )
            }
        }
    }
}
