package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JALALI_MONTH_NAMES
import com.example.domain.jalali.JALALI_WEEKDAY_SHORT_NAMES
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.RecordType
import com.example.ui.theme.KarbanAppearanceConfig
import com.example.ui.theme.KarbanColorTokens
import com.example.ui.theme.KarbanThemeVisualStyle
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import com.example.ui.theme.SemanticColors
import kotlin.math.ceil

@Composable
fun karbanThemedBorder(
    colors: KarbanColorTokens = LocalKarbanColors.current,
    appearance: KarbanAppearanceConfig = LocalKarbanAppearance.current,
    accentOverride: Color? = null,
): BorderStroke {
    val borderColor = when {
        accentOverride != null -> accentOverride
        appearance.visualStyle == KarbanThemeVisualStyle.GLASS -> colors.glassBorderHighlight
        else -> colors.outlineVariant.copy(alpha = appearance.cardBorderColorAlpha)
    }
    return BorderStroke(appearance.cardBorderWidth, borderColor)
}

@Composable
fun karbanThemedBorder(
    accentColor: Color,
    colors: KarbanColorTokens = LocalKarbanColors.current,
    appearance: KarbanAppearanceConfig = LocalKarbanAppearance.current,
): BorderStroke = karbanThemedBorder(colors = colors, appearance = appearance, accentOverride = accentColor)

@Composable
fun karbanCardColor(
    colors: KarbanColorTokens = LocalKarbanColors.current,
    appearance: KarbanAppearanceConfig = LocalKarbanAppearance.current,
): Color = colors.surface.copy(alpha = appearance.cardSurfaceAlpha)

@Composable
fun karbanCardColor(
    baseColor: Color,
    appearance: KarbanAppearanceConfig = LocalKarbanAppearance.current,
): Color = baseColor.copy(alpha = appearance.cardSurfaceAlpha)

/**
 * Multi-layer atmospheric Glassmorphism backdrop rendered behind app content.
 * Uses soft radial ambient glow orbs (with hardware-safe blur on Android 12+)
 * so foreground frosted cards gain authentic depth while keeping typography razor-sharp.
 */
@Composable
fun KarbanGlassBackdrop(
    modifier: Modifier = Modifier,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    if (!appearance.useGlassBackdrop) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background),
        )
        return
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        colors.backdropGradientStart,
                        colors.backdropGradientMid,
                        colors.backdropGradientEnd,
                    ),
                ),
            ),
    ) {
        val orbModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier
                .fillMaxSize()
                .blur(radius = 28.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
        } else {
            Modifier.fillMaxSize()
        }
        Canvas(modifier = orbModifier) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val primaryOrbCenter = Offset(w * 0.85f, h * 0.10f)
            val secondaryOrbCenter = Offset(w * 0.14f, h * 0.42f)
            val tertiaryOrbCenter = Offset(w * 0.78f, h * 0.84f)
            val r1 = maxOf(w, h) * 0.36f
            val r2 = maxOf(w, h) * 0.32f
            val r3 = maxOf(w, h) * 0.34f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.glassAmbientOrbPrimary, Color.Transparent),
                    center = primaryOrbCenter,
                    radius = r1,
                ),
                radius = r1,
                center = primaryOrbCenter,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.glassAmbientOrbSecondary, Color.Transparent),
                    center = secondaryOrbCenter,
                    radius = r2,
                ),
                radius = r2,
                center = secondaryOrbCenter,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.glassAmbientOrbTertiary, Color.Transparent),
                    center = tertiaryOrbCenter,
                    radius = r3,
                ),
                radius = r3,
                center = tertiaryOrbCenter,
            )
        }
    }
}

@Composable
fun KarbanThemedCardSurface(
    modifier: Modifier = Modifier,
    shapeCorner: Dp? = null,
    borderAccent: Color? = null,
    content: @Composable () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val corner = shapeCorner ?: appearance.cardCorner
    val shape = RoundedCornerShape(corner)

    if (appearance.visualStyle == KarbanThemeVisualStyle.GLASS) {
        val borderBrush = if (borderAccent != null) {
            Brush.linearGradient(
                colors = listOf(
                    borderAccent.copy(alpha = 0.72f),
                    borderAccent.copy(alpha = 0.25f),
                ),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    colors.glassBorderHighlight,
                    colors.glassBorderEnd,
                ),
            )
        }
        val glassSurfaceBrush = Brush.verticalGradient(
            colors = listOf(
                colors.glassSurfaceTop,
                colors.glassSurfaceBottom,
            ),
        )
        Box(
            modifier = modifier
                .shadow(
                    elevation = appearance.cardShadowElevation,
                    shape = shape,
                    ambientColor = colors.glassShadowTint.copy(alpha = if (colors.isDarkSurface) 0.42f else 0.14f),
                    spotColor = colors.glassShadowTint.copy(alpha = if (colors.isDarkSurface) 0.48f else 0.16f),
                )
                .clip(shape)
                .background(glassSurfaceBrush)
                .border(
                    width = appearance.cardBorderWidth,
                    brush = borderBrush,
                    shape = shape,
                ),
        ) {
            content()
        }
    } else {
        Surface(
            color = karbanCardColor(colors, appearance),
            shape = shape,
            border = karbanThemedBorder(colors, appearance, borderAccent),
            tonalElevation = if (appearance.visualStyle == KarbanThemeVisualStyle.MINIMAL) 0.dp else 1.dp,
            shadowElevation = appearance.cardShadowElevation,
            modifier = modifier,
            content = content,
        )
    }
}

fun getRecordAccentColor(recordType: RecordType): Color = when (recordType) {
    RecordType.WORK -> SemanticColors.Work
    RecordType.ANNUAL_LEAVE, RecordType.MEDICAL_LEAVE, RecordType.HOURLY_LEAVE -> SemanticColors.Leave
    RecordType.AUTHORIZED_ABSENCE, RecordType.UNAUTHORIZED_ABSENCE -> SemanticColors.Absence
    RecordType.BUSINESS_TRIP -> SemanticColors.Mission
}

fun getRecordIcon(recordType: RecordType): ImageVector = when (recordType) {
    RecordType.WORK -> Icons.Filled.Work
    RecordType.ANNUAL_LEAVE -> Icons.Filled.BeachAccess
    RecordType.MEDICAL_LEAVE -> Icons.Filled.LocalHospital
    RecordType.HOURLY_LEAVE -> Icons.Filled.Schedule
    RecordType.AUTHORIZED_ABSENCE, RecordType.UNAUTHORIZED_ABSENCE -> Icons.Filled.EventBusy
    RecordType.BUSINESS_TRIP -> Icons.Filled.FlightTakeoff
}

@Composable
fun RecordTypeBadge(recordType: RecordType) {
    val color = getRecordAccentColor(recordType)
    val appearance = LocalKarbanAppearance.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(maxOf(6.dp, appearance.buttonCorner - 4.dp)))
            .background(color.copy(alpha = 0.13f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Icon(
            imageVector = getRecordIcon(recordType),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = recordType.titleFa,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun CollapsibleSectionHeader(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    cardId: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    badgeContent: (@Composable () -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val colors = LocalKarbanColors.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "chevron_rotation_$cardId",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.secondary.copy(alpha = if (colors.isDarkSurface) 0.18f else 0.12f))
                        .border(
                            width = 0.8.dp,
                            color = colors.secondary.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                        ),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    badgeContent?.invoke()
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            trailingAction?.invoke()
            IconButton(
                onClick = onToggle,
                modifier = Modifier.testTag("collapse_toggle_$cardId"),
            ) {
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) "بستن بخش $title" else "باز کردن بخش $title",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation),
                )
            }
        }
    }
}

@Composable
fun CollapsibleSectionCard(
    cardId: String,
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    collapsedSummary: String? = null,
    icon: ImageVector? = null,
    badgeContent: (@Composable () -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val effectiveSubtitle = if (!isExpanded && !collapsedSummary.isNullOrBlank()) {
        collapsedSummary
    } else {
        subtitle
    }
    KarbanThemedCardSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_$cardId"),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = appearance.cardPadding,
                vertical = if (isExpanded) appearance.cardPadding else 10.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (isExpanded) 10.dp else 0.dp),
        ) {
            CollapsibleSectionHeader(
                title = title,
                subtitle = effectiveSubtitle,
                isExpanded = isExpanded,
                onToggle = onToggle,
                cardId = cardId,
                icon = icon,
                badgeContent = badgeContent,
                trailingAction = trailingAction,
            )
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = colors.outlineVariant)
                    content()
                }
            }
        }
    }
}

@Composable
fun MiniMetricChip(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(color.copy(alpha = 0.13f))
            .border(0.75.dp, color.copy(alpha = 0.24f), RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceRecordCard(
    record: AttendanceRecord,
    dateFormat: JalaliDateFormat,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit,
    showDateHeader: Boolean = true,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val accent = getRecordAccentColor(record.recordType)
    val arr = record.arrivalMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "--:--"
    val dep = record.departureMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "--:--"
    val isIncomplete = WorkCalculator.isIncompleteWorkRecord(record)

    val extras = buildList {
        if (record.breakStartMinutes != null && record.breakEndMinutes != null) {
            add(
                "بازه استراحت: ${PersianFormatters.formatTimeOfDay(record.breakStartMinutes)} تا ${PersianFormatters.formatTimeOfDay(record.breakEndMinutes)} (${PersianFormatters.toPersianDigits(record.breakMinutes)} دق)"
            )
        } else if (record.breakMinutes > 0) {
            add("استراحت: ${PersianFormatters.toPersianDigits(record.breakMinutes)} دقیقه")
        }
        if (record.isManualEntry) {
            add("ثبت دستی")
        }
        if (record.isManualOverride) {
            add("اصلاح دستی")
        }
    }

    KarbanThemedCardSurface(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .width(4.dp)
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(accent),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    RecordTypeBadge(recordType = record.recordType)
                    if (record.isManualEntry) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.secondaryContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "ثبت دستی",
                                color = colors.onSecondaryContainer,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    if (isIncomplete) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.errorContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "ثبت ناقص",
                                color = colors.onErrorContainer,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    if (record.isDemoData) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.tertiaryContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "آزمایشی",
                                color = colors.onTertiaryContainer,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }

                if (showDateHeader) {
                    Text(
                        text = record.date.format(dateFormat),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                }

                when (record.recordType) {
                    RecordType.WORK -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "ورود $arr • خروج $dep",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                            if (record.isOvernight) {
                                Icon(
                                    imageVector = Icons.Filled.NightsStay,
                                    contentDescription = "شیفت شبانه",
                                    tint = colors.secondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MiniMetricChip(
                                label = "کارکرد ${PersianFormatters.formatDurationCompact(record.netMinutes)}",
                                color = SemanticColors.Work,
                            )
                            if (record.overtimeMinutes > 0) {
                                MiniMetricChip(
                                    label = "اضافه ${PersianFormatters.formatDurationCompact(record.overtimeMinutes)}",
                                    color = SemanticColors.Overtime,
                                )
                            }
                            if (record.shortageMinutes > 0) {
                                MiniMetricChip(
                                    label = "کسری ${PersianFormatters.formatDurationCompact(record.shortageMinutes)}",
                                    color = SemanticColors.Shortage,
                                )
                            }
                        }
                        if (extras.isNotEmpty()) {
                            Text(
                                text = extras.joinToString("  •  "),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                    RecordType.HOURLY_LEAVE -> {
                        Text(
                            text = "مدت مرخصی ساعتی: ${PersianFormatters.formatDurationWords(record.leaveMinutes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    else -> {
                        Text(
                            text = "ثبت روزانه بدون احتساب در ساعات کارکرد واقعی",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                if (record.notes.isNotBlank()) {
                    Text(
                        text = record.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_record_${record.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "ویرایش رکورد",
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onDeleteRequest,
                    modifier = Modifier.testTag("delete_record_${record.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "حذف رکورد",
                        tint = colors.error,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    confirmText: String = "تایید و حذف",
    dismissText: String = "انصراف",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurfaceVariant,
        shape = RoundedCornerShape(maxOf(16.dp, appearance.cardCorner)),
        modifier = modifier,
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = { Text(text = message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(appearance.buttonCorner),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) colors.error else colors.primary,
                    contentColor = Color.White,
                ),
                modifier = Modifier.testTag("confirm_dialog_ok"),
            ) {
                Text(text = confirmText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("confirm_dialog_cancel"),
            ) {
                Text(text = dismissText, color = colors.primary, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersianTimePickerDialog(
    title: String,
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val safe = ((initialMinutes % 1440) + 1440) % 1440
    var hour by remember(initialMinutes) { mutableIntStateOf(safe / 60) }
    var minute by remember(initialMinutes) { mutableIntStateOf(safe % 60) }

    val presets = listOf(
        "۰۷:۳۰" to (7 * 60 + 30),
        "۰۸:۰۰" to (8 * 60),
        "۰۸:۳۰" to (8 * 60 + 30),
        "۱۶:۳۰" to (16 * 60 + 30),
        "۱۷:۰۰" to (17 * 60),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.onSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TimeStepperColumn(
                            label = "ساعت",
                            valueText = PersianFormatters.toPersianDigits("%02d".format(hour)),
                            onIncrement = { hour = (hour + 1) % 24 },
                            onDecrement = { hour = (hour + 23) % 24 },
                        )
                        Text(
                            text = ":",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                        )
                        TimeStepperColumn(
                            label = "دقیقه",
                            valueText = PersianFormatters.toPersianDigits("%02d".format(minute)),
                            onIncrement = { minute = (minute + 5) % 60 },
                            onIncrementSingle = { minute = (minute + 1) % 60 },
                            onDecrement = { minute = (minute + 55) % 60 },
                            onDecrementSingle = { minute = (minute + 59) % 60 },
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presets.forEach { (label, mins) ->
                        Surface(
                            color = colors.primaryContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable {
                                hour = mins / 60
                                minute = mins % 60
                            },
                        ) {
                            Text(
                                text = label,
                                color = colors.onPrimaryContainer,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(hour * 60 + minute) },
                shape = RoundedCornerShape(appearance.buttonCorner),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                modifier = Modifier.testTag("time_picker_confirm"),
            ) {
                Text("تایید", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = colors.primary)
            }
        },
    )
}

@Composable
private fun TimeStepperColumn(
    label: String,
    valueText: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onIncrementSingle: (() -> Unit)? = null,
    onDecrementSingle: (() -> Unit)? = null,
) {
    val colors = LocalKarbanColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            TextButton(
                onClick = onIncrement,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.heightIn(min = 40.dp),
            ) {
                Text(
                    text = if (onIncrementSingle != null) "+۵" else "+",
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
            }
            if (onIncrementSingle != null) {
                TextButton(
                    onClick = onIncrementSingle,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = 40.dp),
                ) {
                    Text("+۱", fontWeight = FontWeight.Bold, color = colors.secondary)
                }
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 88.dp, height = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surfaceVariant)
                .border(1.dp, colors.outline, RoundedCornerShape(14.dp)),
        ) {
            Text(
                text = valueText,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            TextButton(
                onClick = onDecrement,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.heightIn(min = 40.dp),
            ) {
                Text(
                    text = if (onDecrementSingle != null) "-۵" else "-",
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
            }
            if (onDecrementSingle != null) {
                TextButton(
                    onClick = onDecrementSingle,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = 40.dp),
                ) {
                    Text("-۱", fontWeight = FontWeight.Bold, color = colors.secondary)
                }
            }
        }
    }
}

@Composable
fun JalaliDatePickerDialog(
    initialDate: JalaliDate,
    onConfirm: (JalaliDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    var displayYear by remember { mutableIntStateOf(initialDate.year) }
    var displayMonth by remember { mutableIntStateOf(initialDate.month) }
    var selectedDay by remember { mutableIntStateOf(initialDate.day) }

    val daysCount = JalaliDate.daysInMonth(displayYear, displayMonth)
    val clampedDay = minOf(selectedDay, daysCount)
    val firstDayOfWeek = JalaliDate(displayYear, displayMonth, 1).persianDayOfWeek()
    val rows = ceil((firstDayOfWeek + daysCount) / 7.0).toInt()

    fun shiftMonth(delta: Int) {
        val shifted = JalaliDate(displayYear, displayMonth, 1).plusMonths(delta)
        displayYear = shifted.year
        displayMonth = shifted.month
        selectedDay = minOf(selectedDay, JalaliDate.daysInMonth(shifted.year, shifted.month))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.onSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("انتخاب تاریخ شمسی", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { shiftMonth(-1) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "ماه قبل",
                        )
                    }
                    Text(
                        text = "${JALALI_MONTH_NAMES[displayMonth - 1]} ${PersianFormatters.toPersianDigits(displayYear)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = { shiftMonth(1) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "ماه بعد",
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    JALALI_WEEKDAY_SHORT_NAMES.forEach { name ->
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }

                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        for (c in 0 until 7) {
                            val dayNum = r * 7 + c - firstDayOfWeek + 1
                            if (dayNum !in 1..daysCount) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val isSelected = dayNum == clampedDay
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(if (isSelected) colors.secondary else Color.Transparent)
                                        .clickable { selectedDay = dayNum },
                                ) {
                                    Text(
                                        text = PersianFormatters.toPersianDigits(dayNum),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) colors.onSecondary else colors.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = {
                        val t = JalaliDate.today()
                        displayYear = t.year
                        displayMonth = t.month
                        selectedDay = t.day
                    },
                ) {
                    Text("امروز", color = colors.secondary, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { onConfirm(JalaliDate(displayYear, displayMonth, clampedDay)) },
                    shape = RoundedCornerShape(appearance.buttonCorner),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                ) {
                    Text("تایید", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = colors.primary)
            }
        },
    )
}
