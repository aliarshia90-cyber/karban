package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AudioSettings
import com.example.domain.model.PrayerSettings
import com.example.domain.model.ReminderSettings
import com.example.domain.model.ThemeMode
import com.example.ui.components.PersianTimePickerDialog

@Composable
fun ThemeSettingsSection(
    themeMode: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit
) {
    SettingsSectionCard(title = "ظاهر و پوسته برنامه", icon = Icons.Outlined.DarkMode) {
        ThemeMode.entries.forEach { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectTheme(mode) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = themeMode == mode,
                    onClick = { onSelectTheme(mode) },
                    modifier = Modifier.testTag("theme_radio_${mode.name}")
                )
                Text(
                    text = mode.titleFa,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (themeMode == mode) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun AudioSettingsSection(
    audio: AudioSettings,
    onUpdateAudio: ((AudioSettings) -> AudioSettings) -> Unit
) {
    SettingsSectionCard(title = "موسیقی پس‌زمینه و افکت‌های صوتی", icon = Icons.Outlined.MusicNote) {
        SwitchRow(
            title = "موسیقی آرام پس‌زمینه",
            subtitle = "پخش ملایم هنگام باز بودن برنامه و توقف خودکار در پس‌زمینه",
            checked = audio.ambientEnabled,
            onCheckedChange = { enabled -> onUpdateAudio { it.copy(ambientEnabled = enabled) } },
            testTag = "ambient_audio_switch"
        )
        if (audio.ambientEnabled) {
            Text(
                text = "بلندی موسیقی پس‌زمینه: ${PersianFormatters.toPersianDigits((audio.ambientVolume * 100).toInt())}٪",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = audio.ambientVolume,
                onValueChange = { v -> onUpdateAudio { it.copy(ambientVolume = v) } },
                valueRange = 0f..1f
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SwitchRow(
            title = "افکت‌های صوتی برنامه",
            subtitle = "پخش صداهای تعاملی دکمه‌ها و اعلان‌های درون‌برنامه‌ای",
            checked = audio.sfxEnabled,
            onCheckedChange = { enabled -> onUpdateAudio { it.copy(sfxEnabled = enabled) } },
            testTag = "sfx_master_switch"
        )

        if (audio.sfxEnabled) {
            SwitchRow(
                title = "صدای کلیک دکمه‌ها",
                subtitle = null,
                checked = audio.clickSfxEnabled,
                onCheckedChange = { v -> onUpdateAudio { it.copy(clickSfxEnabled = v) } },
                testTag = "sfx_click_switch"
            )
            SwitchRow(
                title = "صدای ثبت موفق تردد",
                subtitle = null,
                checked = audio.successSfxEnabled,
                onCheckedChange = { v -> onUpdateAudio { it.copy(successSfxEnabled = v) } },
                testTag = "sfx_success_switch"
            )
            SwitchRow(
                title = "صدای هشدار و خطا",
                subtitle = null,
                checked = audio.warningSfxEnabled,
                onCheckedChange = { v -> onUpdateAudio { it.copy(warningSfxEnabled = v) } },
                testTag = "sfx_warning_switch"
            )
            Text(
                text = "بلندی افکت‌های صوتی: ${PersianFormatters.toPersianDigits((audio.sfxVolume * 100).toInt())}٪",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = audio.sfxVolume,
                onValueChange = { v -> onUpdateAudio { it.copy(sfxVolume = v) } },
                valueRange = 0f..1f
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersSettingsSection(
    reminders: ReminderSettings,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onUpdateReminders: ((ReminderSettings) -> ReminderSettings) -> Unit,
    onPreviewSound: (AlertSoundOption, Float) -> Unit
) {
    var showArrivalPicker by remember { mutableStateOf(false) }
    var showDeparturePicker by remember { mutableStateOf(false) }

    if (showArrivalPicker) {
        PersianTimePickerDialog(
            title = "زمان یادآور ورود",
            initialMinutes = reminders.arrivalMinutes,
            onConfirm = { mins ->
                onUpdateReminders { it.copy(arrivalMinutes = mins) }
                showArrivalPicker = false
            },
            onDismiss = { showArrivalPicker = false }
        )
    }
    if (showDeparturePicker) {
        PersianTimePickerDialog(
            title = "زمان یادآور خروج",
            initialMinutes = reminders.departureMinutes,
            onConfirm = { mins ->
                onUpdateReminders { it.copy(departureMinutes = mins) }
                showDeparturePicker = false
            },
            onDismiss = { showDeparturePicker = false }
        )
    }

    SettingsSectionCard(title = "یادآورها و اعلان‌ها", icon = Icons.Outlined.NotificationsActive) {
        if (!hasNotificationPermission) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "برای نمایش یادآورها، مجوز اعلان سیستم لازم است.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = onRequestNotificationPermission, modifier = Modifier.fillMaxWidth()) {
                        Text("اعطای مجوز اعلان")
                    }
                }
            }
        }
        if (!canScheduleExactAlarms) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "برای زنگ دقیق در ساعت تعیین‌شده، مجوز زنگ دقیق اندروید توصیه می‌شود.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(onClick = onOpenExactAlarmSettings, modifier = Modifier.fillMaxWidth()) {
                        Text("تنظیم مجوز زنگ دقیق")
                    }
                }
            }
        }

        SwitchRow(
            title = "فعال‌سازی یادآورهای حضور",
            subtitle = "کلید اصلی خاموش/روشن کردن همه یادآورهای ورود و خروج",
            checked = reminders.masterEnabled,
            onCheckedChange = { enabled ->
                if (enabled && !hasNotificationPermission) onRequestNotificationPermission()
                onUpdateReminders { it.copy(masterEnabled = enabled) }
            },
            testTag = "reminders_master_switch"
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Arrival reminder
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("یادآور ساعت ورود", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                TextButton(
                    onClick = { showArrivalPicker = true },
                    enabled = reminders.masterEnabled,
                    modifier = Modifier.testTag("arrival_reminder_time_btn")
                ) {
                    Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ساعت: ${PersianFormatters.formatTimeOfDay(reminders.arrivalMinutes)}")
                }
            }
            Switch(
                checked = reminders.arrivalEnabled,
                enabled = reminders.masterEnabled,
                onCheckedChange = { v -> onUpdateReminders { it.copy(arrivalEnabled = v) } },
                modifier = Modifier.testTag("arrival_reminder_switch")
            )
        }

        // Departure reminder
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("یادآور ساعت خروج", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                TextButton(
                    onClick = { showDeparturePicker = true },
                    enabled = reminders.masterEnabled,
                    modifier = Modifier.testTag("departure_reminder_time_btn")
                ) {
                    Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ساعت: ${PersianFormatters.formatTimeOfDay(reminders.departureMinutes)}")
                }
            }
            Switch(
                checked = reminders.departureEnabled,
                enabled = reminders.masterEnabled,
                onCheckedChange = { v -> onUpdateReminders { it.copy(departureEnabled = v) } },
                modifier = Modifier.testTag("departure_reminder_switch")
            )
        }

        Text("روزهای فعال یادآور", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            JalaliDate.WEEKDAY_NAMES.forEachIndexed { idx, name ->
                FilterChip(
                    selected = reminders.activeWeekdays.contains(idx),
                    enabled = reminders.masterEnabled,
                    onClick = {
                        onUpdateReminders { current ->
                            val set = current.activeWeekdays.toMutableSet()
                            if (set.contains(idx)) set.remove(idx) else set.add(idx)
                            current.copy(activeWeekdays = set)
                        }
                    },
                    label = { Text(name) }
                )
            }
        }

        Text("صدای یادآور", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AlertSoundOption.entries.forEach { opt ->
                FilterChip(
                    selected = reminders.sound == opt,
                    onClick = { onUpdateReminders { it.copy(sound = opt) } },
                    label = { Text(opt.titleFa) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    text = "بلندی صدا: ${PersianFormatters.toPersianDigits((reminders.volume * 100).toInt())}٪",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = { onPreviewSound(reminders.sound, reminders.volume) }) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("تست صدا")
            }
        }
        Slider(
            value = reminders.volume,
            onValueChange = { vol -> onUpdateReminders { it.copy(volume = vol) } },
            valueRange = 0f..1f
        )
    }
}

@Composable
fun PrayerAndAboutLinksSection(
    prayerSettings: PrayerSettings,
    onOpenPrayerTimes: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplayIntro: () -> Unit
) {
    SettingsSectionCard(title = "اوقات شرعی و معرفی برنامه", icon = Icons.Outlined.Mosque) {
        Text(
            text = "شهر فعلی: ${prayerSettings.cityName} • روش: ${prayerSettings.method.titleFa}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = onOpenPrayerTimes,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_open_prayer_btn")
        ) {
            Icon(Icons.Outlined.Mosque, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("تنظیمات اوقات شرعی و اعلان اذان")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenAbout,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_open_about_btn")
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("درباره کاربان")
            }
            OutlinedButton(
                onClick = onReplayIntro,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_replay_intro_btn")
            ) {
                Text("معرفی برنامه")
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
