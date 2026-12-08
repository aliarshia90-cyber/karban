package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.JALALI_WEEKDAY_NAMES
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AudioSettings
import com.example.domain.model.PrayerSettings
import com.example.domain.model.ReminderSettings
import com.example.domain.model.ThemeMode
import com.example.ui.components.PersianTimePickerDialog
import com.example.ui.components.ProBadgeChip
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import kotlin.math.roundToInt

@Composable
fun ThemeSettingsSection(
    themeMode: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
) {
    val colors = LocalKarbanColors.current
    SettingsSectionCard(
        title = "حالت روشنایی پوسته",
        icon = Icons.Filled.DarkMode,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ThemeMode.entries.forEach { mode ->
                val selected = themeMode == mode
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectTheme(mode) }
                        .padding(horizontal = 4.dp)
                        .testTag("theme_mode_${mode.name.lowercase()}"),
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelectTheme(mode) },
                    )
                    Text(
                        text = mode.labelFa,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = colors.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
fun AudioSettingsSection(
    audio: AudioSettings,
    isProUnlocked: Boolean,
    isAmbientPlaying: Boolean,
    onUpdateAudio: ((AudioSettings) -> AudioSettings) -> Unit,
    onPickCustomAudio: () -> Unit,
    onClearCustomAudio: () -> Unit,
    onPlayPauseAmbient: () -> Unit,
    onStopAmbient: () -> Unit,
    onOpenProUpgrade: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val fileLabel = audio.customAudioName?.takeIf { it.isNotBlank() }
        ?: "آهنگ پیش‌فرض کاربان (فعال)"

    SettingsSectionCard(
        title = "موسیقی پس‌زمینه و افکت‌های صوتی",
        icon = Icons.Filled.MusicNote,
    ) {
        SettingsSwitchRow(
            title = "موسیقی آرام پس‌زمینه",
            subtitle = "پخش ملایم هنگام باز بودن برنامه و توقف خودکار در پس‌زمینه",
            checked = audio.ambientEnabled,
            testTag = "switch_ambient_enabled",
            onCheckedChange = { enabled ->
                onUpdateAudio { it.copy(ambientEnabled = enabled) }
            },
        )

        if (audio.ambientEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "بلندی موسیقی پس‌زمینه: ${PersianFormatters.toPersianDigits((audio.ambientVolume * 100f).roundToInt())}٪",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Slider(
                    value = audio.ambientVolume,
                    onValueChange = { vol ->
                        onUpdateAudio { it.copy(ambientVolume = vol.coerceIn(0f, 1f)) }
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primary,
                        activeTrackColor = colors.primary,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onPlayPauseAmbient,
                        shape = RoundedCornerShape(appearance.buttonCorner),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("ambient_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (isAmbientPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isAmbientPlaying) "توقف موقت" else "پخش",
                            color = colors.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = onStopAmbient,
                        shape = RoundedCornerShape(appearance.buttonCorner),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("ambient_stop_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "توقف کامل",
                            color = colors.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Surface(
            color = colors.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AudioFile,
                            contentDescription = null,
                            tint = colors.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "انتخاب موسیقی از حافظه دستگاه",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    ProBadgeChip(label = if (isProUnlocked) "Pro" else "نسخه حرفه‌ای")
                }

                if (isProUnlocked) {
                    Text(
                        text = "فایل انتخاب‌شده: $fileLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = onPickCustomAudio,
                            shape = RoundedCornerShape(appearance.buttonCorner),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("pick_custom_audio_button"),
                        ) {
                            Text("انتخاب فایل صوتی", fontWeight = FontWeight.Bold)
                        }
                        if (!audio.customAudioUri.isNullOrBlank()) {
                            IconButton(
                                onClick = onClearCustomAudio,
                                modifier = Modifier.testTag("clear_custom_audio_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "بازگشت به موسیقی پیش‌فرض",
                                    tint = colors.onSurface,
                                )
                            }
                        }
                    }
                    SettingsSwitchRow(
                        title = "شروع خودکار موسیقی هنگام باز شدن",
                        subtitle = "در صورت فعال بودن موسیقی پس‌زمینه",
                        checked = audio.autoStartMusic,
                        testTag = "switch_auto_start_music",
                        onCheckedChange = { auto ->
                            onUpdateAudio { it.copy(autoStartMusic = auto) }
                        },
                    )
                } else {
                    Text(
                        text = "در نسخه رایگان موسیقی آرام پیش‌فرض در دسترس است. برای انتخاب فایل صوتی دلخواه از حافظه دستگاه به نسخه حرفه‌ای ارتقا دهید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onOpenProUpgrade,
                        shape = RoundedCornerShape(appearance.buttonCorner),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("custom_audio_upgrade_button"),
                    ) {
                        Text(
                            text = "باز کردن با نسخه حرفه‌ای",
                            color = colors.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = colors.outlineVariant)

        SettingsSwitchRow(
            title = "افکت‌های صوتی برنامه",
            subtitle = "پخش صداهای تعاملی دکمه‌ها و اعلان‌های درون‌برنامه‌ای",
            checked = audio.sfxEnabled,
            testTag = "switch_sfx_enabled",
            onCheckedChange = { enabled ->
                onUpdateAudio { it.copy(sfxEnabled = enabled) }
            },
        )

        if (audio.sfxEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSwitchRow(
                    title = "صدای کلیک دکمه‌ها",
                    checked = audio.clickSfxEnabled,
                    testTag = "switch_click_sfx",
                    onCheckedChange = { v -> onUpdateAudio { it.copy(clickSfxEnabled = v) } },
                )
                SettingsSwitchRow(
                    title = "صدای ثبت موفق تردد",
                    checked = audio.successSfxEnabled,
                    testTag = "switch_success_sfx",
                    onCheckedChange = { v -> onUpdateAudio { it.copy(successSfxEnabled = v) } },
                )
                SettingsSwitchRow(
                    title = "صدای هشدار و خطا",
                    checked = audio.warningSfxEnabled,
                    testTag = "switch_warning_sfx",
                    onCheckedChange = { v -> onUpdateAudio { it.copy(warningSfxEnabled = v) } },
                )
                Text(
                    text = "بلندی افکت‌های صوتی: ${PersianFormatters.toPersianDigits((audio.sfxVolume * 100f).roundToInt())}٪",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Slider(
                    value = audio.sfxVolume,
                    onValueChange = { vol ->
                        onUpdateAudio { it.copy(sfxVolume = vol.coerceIn(0f, 1f)) }
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primary,
                        activeTrackColor = colors.primary,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersSettingsSection(
    reminders: ReminderSettings,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onUpdateReminders: ((ReminderSettings) -> ReminderSettings) -> Unit,
    onPreviewSound: (AlertSoundOption, Float) -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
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
            onDismiss = { showArrivalPicker = false },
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
            onDismiss = { showDeparturePicker = false },
        )
    }

    SettingsSectionCard(
        title = "یادآورها و اعلان‌های روزانه",
        icon = Icons.Filled.NotificationsActive,
    ) {
        if (!hasNotificationPermission) {
            Surface(
                color = colors.secondaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "برای نمایش یادآورها و زنگ‌های هشدار در پس‌زمینه، مجوز نمایش اعلان در اندروید لازم است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSecondaryContainer,
                    )
                    Button(
                        onClick = onRequestNotificationPermission,
                        shape = RoundedCornerShape(appearance.buttonCorner),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("grant_notification_permission_reminders"),
                    ) {
                        Text("اعطای مجوز اعلان", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        SettingsSwitchRow(
            title = "فعال‌سازی یادآورهای حضور",
            subtitle = "کلید اصلی خاموش/روشن کردن همه یادآورهای ورود و خروج",
            checked = reminders.masterEnabled,
            testTag = "switch_reminders_master",
            onCheckedChange = { enabled ->
                if (enabled && !hasNotificationPermission) {
                    onRequestNotificationPermission()
                }
                onUpdateReminders { it.copy(masterEnabled = enabled) }
            },
        )

        HorizontalDivider(color = colors.outlineVariant)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "یادآور ساعت ورود",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                TextButton(
                    enabled = reminders.masterEnabled,
                    onClick = { showArrivalPicker = true },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("reminder_arrival_time_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Alarm,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ساعت: ${PersianFormatters.formatTimeOfDay(reminders.arrivalMinutes)}",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Switch(
                checked = reminders.arrivalEnabled,
                enabled = reminders.masterEnabled,
                onCheckedChange = { checked ->
                    onUpdateReminders { it.copy(arrivalEnabled = checked) }
                },
                modifier = Modifier.testTag("switch_reminder_arrival"),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "یادآور ساعت خروج",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                TextButton(
                    enabled = reminders.masterEnabled,
                    onClick = { showDeparturePicker = true },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("reminder_departure_time_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Alarm,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ساعت: ${PersianFormatters.formatTimeOfDay(reminders.departureMinutes)}",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Switch(
                checked = reminders.departureEnabled,
                enabled = reminders.masterEnabled,
                onCheckedChange = { checked ->
                    onUpdateReminders { it.copy(departureEnabled = checked) }
                },
                modifier = Modifier.testTag("switch_reminder_departure"),
            )
        }

        Text(
            text = "روزهای فعال یادآور",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            JALALI_WEEKDAY_NAMES.forEachIndexed { idx, name ->
                val selected = idx in reminders.activeWeekdays
                Surface(
                    color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = reminders.masterEnabled) {
                            onUpdateReminders { curr ->
                                val set = curr.activeWeekdays.toMutableSet()
                                if (idx in set) set.remove(idx) else set.add(idx)
                                curr.copy(activeWeekdays = set.sorted())
                            }
                        },
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Text(
            text = "صدای یادآور",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AlertSoundOption.entries.forEach { opt ->
                val selected = reminders.sound == opt
                Surface(
                    color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onUpdateReminders { it.copy(sound = opt) } },
                ) {
                    Text(
                        text = opt.labelFa,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.VolumeUp,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "بلندی صدا: ${PersianFormatters.toPersianDigits((reminders.volume * 100f).roundToInt())}٪",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = { onPreviewSound(reminders.sound, reminders.volume) },
                modifier = Modifier.testTag("test_reminder_sound_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("تست صدا", color = colors.primary, fontWeight = FontWeight.SemiBold)
            }
        }
        Slider(
            value = reminders.volume,
            onValueChange = { vol ->
                onUpdateReminders { it.copy(volume = vol.coerceIn(0f, 1f)) }
            },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
            ),
        )
    }
}

@Composable
fun PrayerAndAboutLinksSection(
    prayerSettings: PrayerSettings,
    onOpenPrayerTimes: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplayIntro: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    SettingsSectionCard(
        title = "اوقات شرعی و معرفی برنامه",
        icon = Icons.Filled.AccountBalance,
    ) {
        Text(
            text = "شهر فعلی: ${prayerSettings.cityName} • روش: ${prayerSettings.method.titleFa}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        Button(
            onClick = onOpenPrayerTimes,
            shape = RoundedCornerShape(appearance.buttonCorner),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("open_prayer_times_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.AccountBalance,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("تنظیمات اوقات شرعی و اعلان اذان", fontWeight = FontWeight.Bold)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onOpenAbout,
                shape = RoundedCornerShape(appearance.buttonCorner),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
                    .testTag("open_about_from_settings"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "درباره کاربان",
                    color = colors.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            OutlinedButton(
                onClick = onReplayIntro,
                shape = RoundedCornerShape(appearance.buttonCorner),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
                    .testTag("replay_intro_from_settings"),
            ) {
                Text(
                    text = "معرفی برنامه",
                    color = colors.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(appearance.cardCorner),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.secondary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
            }
            content()
        }
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalKarbanColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .let { if (testTag != null) it.testTag(testTag) else it },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
