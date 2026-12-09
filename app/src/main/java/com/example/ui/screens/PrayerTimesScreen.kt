package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerSettings
import com.example.domain.prayer.PRESET_PRAYER_CITIES
import com.example.ui.components.CollapsibleSectionCard
import com.example.ui.components.karbanCardColor
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import com.example.ui.theme.SemanticColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrayerTimesScreen(
    today: JalaliDate,
    dateFormat: JalaliDateFormat,
    prayerTimes: DailyPrayerTimes?,
    settings: PrayerSettings,
    collapsedCards: Set<String>,
    onToggleCardCollapsed: (String) -> Unit,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onUpdateSettings: ((PrayerSettings) -> PrayerSettings) -> Unit,
    onPreviewSound: (AlertSoundOption, Float) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    var showCustomCityDialog by remember { mutableStateOf(false) }

    if (showCustomCityDialog) {
        CustomCityDialog(
            initialName = settings.cityName,
            initialLat = settings.latitude,
            initialLon = settings.longitude,
            onConfirm = { name, lat, lon ->
                onUpdateSettings { prev ->
                    prev.copy(
                        cityId = "custom_$name",
                        cityName = name,
                        latitude = lat,
                        longitude = lon,
                    )
                }
                showCustomCityDialog = false
            },
            onDismiss = { showCustomCityDialog = false },
        )
    }

    val containerBg = if (appearance.useGlassBackdrop) Color.Transparent else colors.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (appearance.useGlassBackdrop) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.backdropGradientStart,
                                colors.backdropGradientMid,
                                colors.backdropGradientEnd,
                            ),
                        ),
                    )
                } else {
                    Modifier.background(colors.background)
                },
            ),
    ) {
    Scaffold(
        containerColor = containerBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = karbanCardColor(colors, appearance),
                    titleContentColor = colors.onSurface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("prayer_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                        )
                    }
                },
                title = {
                    Text(
                        text = "اوقات شرعی و اعلان اذان",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header Gradient Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(appearance.cardCorner))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        colors.heroGradientStart,
                                        colors.heroGradientMid,
                                        colors.heroGradientEnd,
                                    ),
                                ),
                            )
                            .padding(18.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = SemanticColors.SplashAccent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column {
                                        Text(
                                            text = settings.cityName,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = today.format(dateFormat),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.8f),
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = SemanticColors.SplashAccent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = if (prayerTimes?.isFromCache == true) "ذخیره محلی" else "محاسبه نجومی",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }

                            prayerTimes?.let { times ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    PrayerKey.entries.forEach { key ->
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = key.labelFa.replace("اذان ", "").replace(" آفتاب", ""),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.8f),
                                                textAlign = TextAlign.Center,
                                            )
                                            Text(
                                                text = PersianFormatters.formatTimeOfDay(times.getMinutes(key)),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(top = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = "روش محاسبه: ${settings.method.titleFa}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                )
                            }
                        }
                    }
                }

                if (!hasNotificationPermission) {
                    item {
                        Surface(
                            color = colors.secondaryContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "مجوز لازم برای نمایش اعلان اوقات شرعی",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSecondaryContainer,
                                )
                                Text(
                                    text = "برای دریافت اعلان اذان و اوقات شرعی در پس‌زمینه و زمان قفل بودن صفحه، مجوز نمایش اعلان سیستم لازم است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSecondaryContainer.copy(alpha = 0.9f),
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
                                        .testTag("grant_notification_permission_prayer"),
                                ) {
                                    Text("فعال‌سازی مجوز نمایش اعلان", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Adhan Toggles Card (Collapsible, default collapsed)
                item {
                    val activePrayersCount = PrayerKey.entries.count { settings.isPrayerKeyEnabled(it) }
                    CollapsibleSectionCard(
                        cardId = CardCollapseIds.PRAYER_ADHAN_SETTINGS,
                        title = "تنظیمات اعلان اوقات شرعی و اذان",
                        subtitle = "اعلان‌های اذان، صدای هشدار و بلندی صدا",
                        collapsedSummary = if (settings.adhanMasterEnabled) {
                            "فعال (${PersianFormatters.toPersianDigits(activePrayersCount)} نوبت)"
                        } else {
                            "غیرفعال • برای تنظیم ضربه بزنید"
                        },
                        icon = Icons.Filled.NotificationsActive,
                        isExpanded = CardCollapseIds.PRAYER_ADHAN_SETTINGS !in collapsedCards,
                        onToggle = { onToggleCardCollapsed(CardCollapseIds.PRAYER_ADHAN_SETTINGS) },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        val next = !settings.adhanMasterEnabled
                                        if (next && !hasNotificationPermission) onRequestNotificationPermission()
                                        onUpdateSettings { it.copy(adhanMasterEnabled = next) }
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = colors.secondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column {
                                        Text(
                                            text = "اعلان اوقات شرعی و اذان",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSurface,
                                        )
                                        Text(
                                            text = "کلید اصلی فعال‌سازی یا غیرفعال‌سازی اعلان‌ها",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                                Switch(
                                    checked = settings.adhanMasterEnabled,
                                    onCheckedChange = { enabled ->
                                        if (enabled && !hasNotificationPermission) {
                                            onRequestNotificationPermission()
                                        }
                                        onUpdateSettings { it.copy(adhanMasterEnabled = enabled) }
                                    },
                                    modifier = Modifier.testTag("switch_adhan_master"),
                                )
                            }

                            HorizontalDivider(color = colors.outlineVariant)

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PrayerKey.entries.forEach { key ->
                                    val enabled = settings.isPrayerKeyEnabled(key)
                                    val timeText = prayerTimes?.let {
                                        PersianFormatters.formatTimeOfDay(it.getMinutes(key))
                                    } ?: "--:--"
                                    Row(
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.WbTwilight,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = "${key.labelFa} ($timeText)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.onSurface,
                                            )
                                        }
                                        Switch(
                                            checked = enabled,
                                            enabled = settings.adhanMasterEnabled,
                                            onCheckedChange = { checked ->
                                                onUpdateSettings { curr ->
                                                    when (key) {
                                                        PrayerKey.FAJR -> curr.copy(fajrEnabled = checked)
                                                        PrayerKey.SUNRISE -> curr.copy(sunriseEnabled = checked)
                                                        PrayerKey.DHUHR -> curr.copy(dhuhrEnabled = checked)
                                                        PrayerKey.SUNSET -> curr.copy(sunsetEnabled = checked)
                                                        PrayerKey.MAGHRIB -> curr.copy(maghribEnabled = checked)
                                                    }
                                                }
                                            },
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.outlineVariant)

                            Text(
                                text = "صدای اعلان اذان",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AlertSoundOption.entries.forEach { opt ->
                                    val active = settings.sound == opt
                                    Surface(
                                        color = if (active) colors.primaryContainer else colors.surfaceVariant,
                                        shape = RoundedCornerShape(12.dp),
                                        border = if (active) BorderStroke(1.dp, colors.primary) else null,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onUpdateSettings { it.copy(sound = opt) } },
                                    ) {
                                        Text(
                                            text = opt.labelFa,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (active) colors.onPrimaryContainer else colors.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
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
                                        text = "بلندی صدا: ${PersianFormatters.toPersianDigits((settings.volume * 100f).roundToInt())}٪",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                                TextButton(
                                    onClick = { onPreviewSound(settings.sound, settings.volume) },
                                    modifier = Modifier.testTag("preview_adhan_sound_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("پیش‌نمایش صدا", color = colors.primary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Slider(
                                value = settings.volume,
                                onValueChange = { vol ->
                                    onUpdateSettings { it.copy(volume = vol.coerceIn(0f, 1f)) }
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

                // City Selection Card (Collapsible, default collapsed)
                item {
                    CollapsibleSectionCard(
                        cardId = CardCollapseIds.PRAYER_CITY_SELECTION,
                        title = "انتخاب شهر و مختصات",
                        subtitle = "تنظیم افق شرعی بر اساس شهرهای ایران یا مختصات دلخواه",
                        collapsedSummary = settings.cityName,
                        icon = Icons.Filled.LocationOn,
                        trailingAction = {
                            TextButton(
                                onClick = { showCustomCityDialog = true },
                                modifier = Modifier.testTag("custom_city_coords_button"),
                            ) {
                                Text("مختصات دلخواه", color = colors.primary, fontWeight = FontWeight.SemiBold)
                            }
                        },
                        isExpanded = CardCollapseIds.PRAYER_CITY_SELECTION !in collapsedCards,
                        onToggle = { onToggleCardCollapsed(CardCollapseIds.PRAYER_CITY_SELECTION) },
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PRESET_PRAYER_CITIES.forEach { city ->
                                val active = settings.cityId == city.id
                                Surface(
                                    color = if (active) colors.primaryContainer else colors.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    border = if (active) BorderStroke(1.dp, colors.primary) else null,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onUpdateSettings { prev ->
                                                prev.copy(
                                                    cityId = city.id,
                                                    cityName = city.fullNameFa,
                                                    latitude = city.latitude,
                                                    longitude = city.longitude,
                                                )
                                            }
                                        }
                                        .testTag("prayer_city_${city.id}"),
                                ) {
                                    Text(
                                        text = city.nameFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) colors.onPrimaryContainer else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Calculation Method Selection (Collapsible, default collapsed)
                item {
                    CollapsibleSectionCard(
                        cardId = CardCollapseIds.PRAYER_CALCULATION_METHOD,
                        title = "روش محاسبه اوقات شرعی",
                        subtitle = "تعیین فرمول زاویه فجر و مغرب",
                        collapsedSummary = settings.method.titleFa,
                        icon = Icons.Filled.WbTwilight,
                        isExpanded = CardCollapseIds.PRAYER_CALCULATION_METHOD !in collapsedCards,
                        onToggle = { onToggleCardCollapsed(CardCollapseIds.PRAYER_CALCULATION_METHOD) },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrayerCalculationMethod.entries.forEach { method ->
                                val selected = settings.method == method
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onUpdateSettings { it.copy(method = method) } }
                                        .padding(vertical = 4.dp),
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { onUpdateSettings { it.copy(method = method) } },
                                    )
                                    Column {
                                        Text(
                                            text = method.titleFa,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                        )
                                        Text(
                                            text = method.descriptionFa,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun CustomCityDialog(
    initialName: String,
    initialLat: Double,
    initialLon: Double,
    onConfirm: (String, Double, Double) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    var name by remember { mutableStateOf(initialName) }
    var latText by remember { mutableStateOf(initialLat.toString()) }
    var lonText by remember { mutableStateOf(initialLon.toString()) }

    val parsedLat = PersianFormatters.toLatinDigits(latText).toDoubleOrNull()
    val parsedLon = PersianFormatters.toLatinDigits(lonText).toDoubleOrNull()
    val valid = name.trim().isNotEmpty() &&
        parsedLat != null && parsedLat in -90.0..90.0 &&
        parsedLon != null && parsedLon in -180.0..180.0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.onSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("تنظیم شهر و مختصات دلخواه", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام شهر") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = latText,
                            onValueChange = { latText = it },
                            label = { Text("Latitude") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = lonText,
                            onValueChange = { lonText = it },
                            label = { Text("Longitude") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = valid,
                onClick = {
                    if (parsedLat != null && parsedLon != null) {
                        onConfirm(name.trim(), parsedLat, parsedLon)
                    }
                },
                shape = RoundedCornerShape(appearance.buttonCorner),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
            ) {
                Text("ذخیره", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = colors.primary)
            }
        },
    )
}
