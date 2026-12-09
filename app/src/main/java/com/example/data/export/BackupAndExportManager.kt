package com.example.data.export

import android.util.Xml
import com.example.domain.calculation.SalaryCalculator
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JALALI_MONTH_NAMES
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AnnualLegalWageProfile
import com.example.domain.model.AppFontOption
import com.example.domain.model.AppFontScaleOption
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomAlarm
import com.example.domain.model.CustomHoliday
import com.example.domain.model.MonthlyPayrollRecord
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.OvertimeRule
import com.example.domain.model.PayrollEmployeeSettings
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySettings
import com.example.domain.model.SalarySnapshot
import com.example.domain.model.WorkSettings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

data class KarbanBackupPayload(
    val records: List<AttendanceRecord>,
    val holidays: List<CustomHoliday>,
    val settings: WorkSettings?,
    val customAlarms: List<CustomAlarm>,
    val salarySnapshots: List<SalarySnapshot> = emptyList(),
    val monthlyPayrolls: List<MonthlyPayrollRecord> = emptyList(),
    val annualLegalRates: List<AnnualLegalWageProfile> = emptyList(),
    val payrollEmployeeSettings: PayrollEmployeeSettings? = null,
)

enum class ImportSourceKind(val labelFa: String) {
    JSON_BACKUP("فایل پشتیبان کامل (JSON)"),
    CSV_REPORT("گزارش جدول CSV کاربان"),
    EXCEL_XML_REPORT("گزارش اکسل کاربان (XLS)"),
}

data class KarbanImportPreview(
    val kind: ImportSourceKind,
    val records: List<AttendanceRecord>,
    val holidays: List<CustomHoliday>,
    val settings: WorkSettings?,
    val customAlarms: List<CustomAlarm>,
    val salarySnapshots: List<SalarySnapshot> = emptyList(),
    val monthlyPayrolls: List<MonthlyPayrollRecord> = emptyList(),
    val annualLegalRates: List<AnnualLegalWageProfile> = emptyList(),
    val payrollEmployeeSettings: PayrollEmployeeSettings? = null,
    val replacesAllExistingData: Boolean,
)

fun MonthlyReportSummary.totalAbsenceDays(): Int =
    authorizedAbsenceDays + unauthorizedAbsenceDays

@Serializable
private data class BackupSettingsDto(
    val dailyRequiredMinutes: Int = 480,
    val expectedStartMinutes: Int = 480,
    val workingDays: List<Int> = listOf(0, 1, 2, 3, 4),
    val weekendDays: List<Int> = listOf(5, 6),
    val useCustomSchedule: Boolean = false,
    val customScheduleMinutes: Map<Int, Int> = emptyMap(),
    val overtimeRule: String = OvertimeRule.STANDARD_EXCESS.name,
    val overtimeThresholdMinutes: Int = 15,
    val countHolidayWorkAsOvertime: Boolean = true,
    val annualLeaveQuotaDays: Int = 26,
    val dateFormat: String = JalaliDateFormat.WEEKDAY_FULL.name,
    val appThemeOption: String = AppThemeOption.CLASSIC_NAVY_TURQUOISE.name,
    val fontOption: String = AppFontOption.THEME_DEFAULT.name,
    val fontScale: String = AppFontScaleOption.NORMAL.name,
    val cornerStyle: String = AppearanceCornerStyle.ROUNDED.name,
    val compactCards: Boolean = false,
    val salary: SalarySettings = SalarySettings(),
)

@Serializable
private data class BackupRecordDto(
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val jalaliDay: Int,
    val recordType: String = RecordType.WORK.name,
    val arrivalMinutes: Int? = null,
    val departureMinutes: Int? = null,
    val breakMinutes: Int = 0,
    val isOvernight: Boolean = false,
    val leaveMinutes: Int = 0,
    val netMinutes: Int = 0,
    val overtimeMinutes: Int = 0,
    val shortageMinutes: Int = 0,
    val isManualOverride: Boolean = false,
    val isManualEntry: Boolean = false,
    val breakStartMinutes: Int? = null,
    val breakEndMinutes: Int? = null,
    val notes: String = "",
    val isDemoData: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

@Serializable
private data class BackupAlarmDto(
    val label: String = "یادآور سفارشی",
    val minutesOfDay: Int = 480,
    val activeWeekdays: List<Int> = listOf(0, 1, 2, 3, 4),
    val isEnabled: Boolean = true,
    val sound: String = AlertSoundOption.SOFT_CHIME.name,
    val volume: Float = 0.85f,
)

@Serializable
private data class BackupSalarySnapshotDto(
    val effectiveFromDateKey: String,
    val effectiveEpochDay: Int = 0,
    val monthlyBaseSalary: Long = 0L,
    val standardMonthlyHours: Int = 220,
    val overtimeMultiplier: Double = 1.4,
    val note: String = "",
    val createdAt: Long = 0L,
)

@Serializable
private data class BackupPayloadDto(
    val app: String = "Karban",
    val schemaVersion: Int = 4,
    val exportedAtMillis: Long = 0L,
    val settings: BackupSettingsDto? = null,
    val records: List<BackupRecordDto>? = null,
    val holidays: List<CustomHoliday> = emptyList(),
    val customAlarms: List<BackupAlarmDto> = emptyList(),
    val salarySnapshots: List<BackupSalarySnapshotDto> = emptyList(),
    val monthlyPayrolls: List<MonthlyPayrollRecord> = emptyList(),
    val annualLegalRates: List<AnnualLegalWageProfile> = emptyList(),
    val payrollEmployeeSettings: PayrollEmployeeSettings? = null,
)

object BackupAndExportManager {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun xmlEscape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun parseTimeMinutes(raw: String): Int? {
        val latin = PersianFormatters.toLatinDigits(raw).trim()
        if (latin == "-" || latin.isEmpty()) return null
        val parts = latin.split(':')
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h < 0 || m !in 0..59) return null
        return h * 60 + m
    }

    private fun parseFlexibleJalaliDate(raw: String): JalaliDate? {
        val latin = PersianFormatters.toLatinDigits(raw).trim()
        JalaliDate.parseKey(latin)?.let { return it }

        val slashRegex = Regex("""(\d{4})[/-](\d{1,2})[/-](\d{1,2})""")
        slashRegex.find(latin)?.let { match ->
            val y = match.groupValues[1].toIntOrNull()
            val m = match.groupValues[2].toIntOrNull()
            val d = match.groupValues[3].toIntOrNull()
            if (y != null && m != null && d != null) {
                runCatching { return JalaliDate(y, m, d) }
            }
        }

        val tokens = latin.replace("،", " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotEmpty() }
        for (idx in tokens.indices) {
            val monthIndex = JALALI_MONTH_NAMES.indexOf(tokens[idx])
            if (monthIndex >= 0 && idx > 0 && idx + 1 < tokens.size) {
                val day = tokens[idx - 1].toIntOrNull()
                val year = tokens[idx + 1].toIntOrNull()
                if (day != null && year != null) {
                    runCatching { return JalaliDate(year, monthIndex + 1, day) }
                }
            }
        }
        return null
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    current.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        result.add(current.toString())
                        current.clear()
                    }
                    else -> current.append(ch)
                }
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private fun parseExcelXmlRows(xml: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        var currentRow: MutableList<String>? = null
        var inCell = false
        var cellText = StringBuilder()
        var inData = false

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "Row" -> currentRow = mutableListOf()
                        "Cell" -> {
                            inCell = true
                            cellText.clear()
                        }
                        "Data" -> inData = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inCell && inData) {
                        cellText.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "Data" -> inData = false
                        "Cell" -> {
                            currentRow?.add(cellText.toString())
                            inCell = false
                        }
                        "Row" -> {
                            currentRow?.let { rows.add(it) }
                            currentRow = null
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return rows
    }

    private fun parseReportTableRows(rows: List<List<String>>): List<AttendanceRecord> {
        val headerIdx = rows.indexOfFirst { cells ->
            cells.size >= 5 &&
                cells.firstOrNull().orEmpty().contains("تاریخ") &&
                cells.any { it.contains("نوع ثبت") }
        }
        if (headerIdx < 0 || headerIdx + 1 >= rows.size) return emptyList()

        val headers = rows[headerIdx].map { it.trim() }
        val dateCol = headers.indexOfFirst { it.contains("تاریخ") }
        val typeCol = headers.indexOfFirst { it.contains("نوع ثبت") }
        val arrCol = headers.indexOfFirst { it.contains("ورود") && !it.contains("تاخیر") }
        val depCol = headers.indexOfFirst { it.contains("خروج") }
        val breakCol = headers.indexOfFirst { it.contains("استراحت") }
        val overnightCol = headers.indexOfFirst { it.contains("شبانه") }
        val netCol = headers.indexOfFirst { it.contains("کارکرد") }
        val otCol = headers.indexOfFirst { it.contains("اضافه") }
        val shCol = headers.indexOfFirst { it.contains("کسری") }
        val leaveCol = headers.indexOfFirst { it.contains("مرخصی") }
        val manualOverrideCol = headers.indexOfFirst { it.contains("اصلاح دستی") }
        val manualEntryCol = headers.indexOfFirst { it.contains("ثبت دستی") }
        val notesCol = headers.indexOfFirst { it.contains("یادداشت") }

        if (dateCol < 0 || typeCol < 0) return emptyList()

        val out = mutableListOf<AttendanceRecord>()
        val now = System.currentTimeMillis()
        for (i in (headerIdx + 1) until rows.size) {
            val row = rows[i]
            val dateRaw = row.getOrNull(dateCol).orEmpty().trim()
            val date = parseFlexibleJalaliDate(dateRaw) ?: continue

            val typeStr = row.getOrNull(typeCol).orEmpty().trim()
            val recordType = RecordType.entries.firstOrNull {
                it.titleFa == typeStr || it.name == typeStr
            } ?: RecordType.WORK

            val arrival = if (arrCol >= 0) parseTimeMinutes(row.getOrNull(arrCol).orEmpty()) else null
            val departure = if (depCol >= 0) parseTimeMinutes(row.getOrNull(depCol).orEmpty()) else null
            val breakRaw = if (breakCol >= 0) {
                PersianFormatters.toLatinDigits(row.getOrNull(breakCol).orEmpty()).trim()
            } else "0"
            val breakMins = maxOf(0, breakRaw.toIntOrNull() ?: 0)
            val isOvernight = overnightCol >= 0 && row.getOrNull(overnightCol).orEmpty().trim() == "بله"
            val netMins = maxOf(0, (if (netCol >= 0) parseTimeMinutes(row.getOrNull(netCol).orEmpty()) else null) ?: 0)
            val otMins = maxOf(0, (if (otCol >= 0) parseTimeMinutes(row.getOrNull(otCol).orEmpty()) else null) ?: 0)
            val shMins = maxOf(0, (if (shCol >= 0) parseTimeMinutes(row.getOrNull(shCol).orEmpty()) else null) ?: 0)
            val leaveMins = maxOf(0, (if (leaveCol >= 0) parseTimeMinutes(row.getOrNull(leaveCol).orEmpty()) else null) ?: 0)
            val isManual = manualOverrideCol >= 0 && row.getOrNull(manualOverrideCol).orEmpty().trim() == "بله"
            val isManualEntry = manualEntryCol >= 0 && row.getOrNull(manualEntryCol).orEmpty().trim() == "بله"
            val notes = if (notesCol >= 0) row.getOrNull(notesCol).orEmpty().trim() else ""

            out.add(
                AttendanceRecord(
                    id = 0L,
                    date = date,
                    recordType = recordType,
                    arrivalMinutes = arrival,
                    departureMinutes = departure,
                    breakMinutes = breakMins,
                    isOvernight = isOvernight,
                    leaveMinutes = leaveMins,
                    netMinutes = netMins,
                    overtimeMinutes = otMins,
                    shortageMinutes = shMins,
                    isManualOverride = isManual,
                    isManualEntry = isManualEntry,
                    notes = notes,
                    isDemoData = false,
                    createdAt = now,
                    updatedAt = now,
                )
            )
        }
        return out
    }

    fun exportToJson(
        records: List<AttendanceRecord>,
        holidays: List<CustomHoliday>,
        settings: WorkSettings,
        customAlarms: List<CustomAlarm> = emptyList(),
        salarySnapshots: List<SalarySnapshot> = emptyList(),
        monthlyPayrolls: List<MonthlyPayrollRecord> = emptyList(),
        annualLegalRates: List<AnnualLegalWageProfile> = emptyList(),
        payrollEmployeeSettings: PayrollEmployeeSettings? = null,
    ): String {
        val payload = BackupPayloadDto(
            app = "Karban",
            schemaVersion = 4,
            exportedAtMillis = System.currentTimeMillis(),
            settings = BackupSettingsDto(
                dailyRequiredMinutes = settings.dailyRequiredMinutes,
                expectedStartMinutes = settings.expectedStartMinutes,
                workingDays = settings.workingDays.sorted(),
                weekendDays = settings.weekendDays.sorted(),
                useCustomSchedule = settings.useCustomSchedule,
                customScheduleMinutes = settings.customScheduleMinutes,
                overtimeRule = settings.overtimeRule.name,
                overtimeThresholdMinutes = settings.overtimeThresholdMinutes,
                countHolidayWorkAsOvertime = settings.countHolidayWorkAsOvertime,
                annualLeaveQuotaDays = settings.annualLeaveQuotaDays,
                dateFormat = settings.dateFormat.name,
                appThemeOption = settings.appThemeOption.name,
                fontOption = settings.fontOption.name,
                fontScale = settings.fontScale.name,
                cornerStyle = settings.cornerStyle.name,
                compactCards = settings.compactCards,
                salary = settings.salary,
            ),
            records = records.map { r ->
                BackupRecordDto(
                    jalaliYear = r.date.year,
                    jalaliMonth = r.date.month,
                    jalaliDay = r.date.day,
                    recordType = r.recordType.name,
                    arrivalMinutes = r.arrivalMinutes,
                    departureMinutes = r.departureMinutes,
                    breakMinutes = r.breakMinutes,
                    isOvernight = r.isOvernight,
                    leaveMinutes = r.leaveMinutes,
                    netMinutes = r.netMinutes,
                    overtimeMinutes = r.overtimeMinutes,
                    shortageMinutes = r.shortageMinutes,
                    isManualOverride = r.isManualOverride,
                    isManualEntry = r.isManualEntry,
                    breakStartMinutes = r.breakStartMinutes,
                    breakEndMinutes = r.breakEndMinutes,
                    notes = r.notes,
                    isDemoData = r.isDemoData,
                    createdAt = r.createdAt,
                    updatedAt = r.updatedAt,
                )
            },
            holidays = holidays.map { CustomHoliday(it.dateKey, it.title) },
            customAlarms = customAlarms.map { a ->
                BackupAlarmDto(
                    label = a.label,
                    minutesOfDay = a.minutesOfDay,
                    activeWeekdays = a.activeWeekdays.sorted(),
                    isEnabled = a.isEnabled,
                    sound = a.sound.name,
                    volume = a.volume,
                )
            },
            salarySnapshots = salarySnapshots.map { s ->
                BackupSalarySnapshotDto(
                    effectiveFromDateKey = s.effectiveFromDateKey,
                    effectiveEpochDay = s.effectiveEpochDay,
                    monthlyBaseSalary = s.monthlyBaseSalary,
                    standardMonthlyHours = s.standardMonthlyHours,
                    overtimeMultiplier = s.overtimeMultiplier,
                    note = s.note,
                    createdAt = s.createdAt,
                )
            },
            monthlyPayrolls = monthlyPayrolls,
            annualLegalRates = annualLegalRates.filter { it.isCustomized },
            payrollEmployeeSettings = payrollEmployeeSettings,
        )
        return json.encodeToString(BackupPayloadDto.serializer(), payload)
    }

    fun parseFromJson(jsonString: String): KarbanBackupPayload {
        val dto = json.decodeFromString(BackupPayloadDto.serializer(), jsonString)
        val rawRecords = dto.records ?: throw IllegalArgumentException("فایل پشتیبان معتبر نیست.")
        val now = System.currentTimeMillis()

        val records = rawRecords.map { item ->
            val date = JalaliDate(item.jalaliYear, item.jalaliMonth, item.jalaliDay)
            val type = runCatching { RecordType.valueOf(item.recordType) }.getOrDefault(RecordType.WORK)
            AttendanceRecord(
                id = 0L,
                date = date,
                recordType = type,
                arrivalMinutes = item.arrivalMinutes,
                departureMinutes = item.departureMinutes,
                breakMinutes = maxOf(0, item.breakMinutes),
                isOvernight = item.isOvernight,
                leaveMinutes = maxOf(0, item.leaveMinutes),
                netMinutes = maxOf(0, item.netMinutes),
                overtimeMinutes = maxOf(0, item.overtimeMinutes),
                shortageMinutes = maxOf(0, item.shortageMinutes),
                isManualOverride = item.isManualOverride,
                isManualEntry = item.isManualEntry,
                breakStartMinutes = item.breakStartMinutes,
                breakEndMinutes = item.breakEndMinutes,
                notes = item.notes,
                isDemoData = item.isDemoData,
                createdAt = if (item.createdAt > 0L) item.createdAt else now,
                updatedAt = if (item.updatedAt > 0L) item.updatedAt else now,
            )
        }

        val holidays = dto.holidays.filter { JalaliDate.parseKey(it.dateKey) != null }
            .map { CustomHoliday(it.dateKey, it.title.ifBlank { "تعطیل رسمی" }) }

        val customAlarms = dto.customAlarms.map { a ->
            val days = a.activeWeekdays.filter { it in 0..6 }.ifEmpty { listOf(0, 1, 2, 3, 4) }
            val sound = runCatching { AlertSoundOption.valueOf(a.sound) }.getOrDefault(AlertSoundOption.SOFT_CHIME)
            CustomAlarm(
                id = 0L,
                label = a.label.ifBlank { "یادآور سفارشی" },
                minutesOfDay = a.minutesOfDay.coerceIn(0, 1439),
                activeWeekdays = days,
                isEnabled = a.isEnabled,
                sound = sound,
                volume = a.volume.coerceIn(0f, 1f),
                createdAt = now,
            )
        }

        val salarySnapshots = dto.salarySnapshots.mapNotNull { s ->
            val date = JalaliDate.parseKey(s.effectiveFromDateKey) ?: return@mapNotNull null
            SalarySnapshot(
                id = 0L,
                effectiveFromDateKey = date.key,
                effectiveEpochDay = if (s.effectiveEpochDay > 0) s.effectiveEpochDay else date.toJulianDayNumber(),
                monthlyBaseSalary = maxOf(0L, s.monthlyBaseSalary),
                standardMonthlyHours = s.standardMonthlyHours.coerceIn(1, 744),
                overtimeMultiplier = s.overtimeMultiplier.coerceIn(1.0, 5.0),
                note = s.note,
                createdAt = if (s.createdAt > 0L) s.createdAt else now,
            )
        }

        val parsedSettings = dto.settings?.let { s ->
            val defaults = WorkSettings()
            val workingDays = s.workingDays.filter { it in 0..6 }.ifEmpty { defaults.workingDays }
            val weekendDays = s.weekendDays.filter { it in 0..6 }.ifEmpty { defaults.weekendDays }
            val customMap = defaults.customScheduleMinutes.toMutableMap()
            s.customScheduleMinutes.forEach { (k, v) ->
                if (k in 0..6) customMap[k] = v
            }
            defaults.copy(
                dailyRequiredMinutes = s.dailyRequiredMinutes,
                expectedStartMinutes = s.expectedStartMinutes,
                workingDays = workingDays,
                weekendDays = weekendDays,
                useCustomSchedule = s.useCustomSchedule,
                customScheduleMinutes = customMap,
                overtimeRule = runCatching { OvertimeRule.valueOf(s.overtimeRule) }.getOrDefault(defaults.overtimeRule),
                overtimeThresholdMinutes = s.overtimeThresholdMinutes,
                countHolidayWorkAsOvertime = s.countHolidayWorkAsOvertime,
                annualLeaveQuotaDays = s.annualLeaveQuotaDays,
                dateFormat = runCatching { JalaliDateFormat.valueOf(s.dateFormat) }.getOrDefault(defaults.dateFormat),
                appThemeOption = AppThemeOption.fromSerializedName(s.appThemeOption),
                fontOption = runCatching { AppFontOption.valueOf(s.fontOption) }.getOrDefault(defaults.fontOption),
                fontScale = runCatching { AppFontScaleOption.valueOf(s.fontScale) }.getOrDefault(defaults.fontScale),
                cornerStyle = runCatching { AppearanceCornerStyle.valueOf(s.cornerStyle) }.getOrDefault(defaults.cornerStyle),
                compactCards = s.compactCards,
                salary = s.salary,
                isDemoModeEnabled = false,
            )
        }

        return KarbanBackupPayload(
            records = records,
            holidays = holidays,
            settings = parsedSettings,
            customAlarms = customAlarms,
            salarySnapshots = salarySnapshots,
            monthlyPayrolls = dto.monthlyPayrolls.filter { it.jalaliMonth in 1..12 && it.jalaliYear in 1300..1500 },
            annualLegalRates = dto.annualLegalRates.filter { it.jalaliYear in 1300..1500 },
            payrollEmployeeSettings = dto.payrollEmployeeSettings,
        )
    }

    fun exportMonthlyReportCsv(
        summary: MonthlyReportSummary,
        dateFormat: JalaliDateFormat,
        settings: WorkSettings = WorkSettings(),
        salarySnapshots: List<SalarySnapshot> = emptyList(),
    ): String {
        val lines = mutableListOf<String>()
        val monthName = JALALI_MONTH_NAMES[summary.month - 1]
        lines.add("گزارش ماهانه کاربان,${csvEscape("$monthName ${PersianFormatters.toPersianDigits(summary.year)}")}")
        lines.add("مجموع کارکرد,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalWorkMinutes))}")
        lines.add("مجموع اضافه‌کاری,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes))}")
        lines.add("مجموع کسری کار,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalShortageMinutes))}")
        lines.add("مجموع تاخیر ورود,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes))}")
        lines.add("روزهای حضور,${summary.attendanceDays}")
        lines.add("روزهای غیبت,${summary.totalAbsenceDays()}")
        lines.add("مرخصی استحقاقی (روز),${summary.annualLeaveDays}")
        lines.add("مرخصی استعلاجی (روز),${summary.medicalLeaveDays}")
        lines.add("مرخصی ساعتی,${csvEscape(PersianFormatters.formatDurationCompact(summary.hourlyLeaveMinutes))}")
        lines.add("ماموریت کاری (روز),${summary.businessTripDays}")
        val earningsSummary = SalaryCalculator.summarizePeriod(
            label = monthName,
            records = summary.records,
            snapshots = salarySnapshots,
            fallbackSettings = settings.salary,
        )
        if (earningsSummary.hasSalaryConfigured) {
            lines.add("درآمد برآوردی کل (تخمینی),${csvEscape(SalaryCalculator.formatCurrencyFa(earningsSummary.totalEarnings, settings.salary.currencyLabel))}")
            lines.add("درآمد ساعات عادی (تخمینی),${csvEscape(SalaryCalculator.formatCurrencyFa(earningsSummary.normalEarnings, settings.salary.currencyLabel))}")
            lines.add("درآمد اضافه‌کاری (تخمینی),${csvEscape(SalaryCalculator.formatCurrencyFa(earningsSummary.overtimeEarnings, settings.salary.currencyLabel))}")
        }
        lines.add("")
        lines.add("تاریخ,روز هفته,نوع ثبت,ساعت ورود,ساعت خروج,استراحت (دقیقه),شیفت شبانه,کارکرد خالص,اضافه‌کاری,کسری کار,تاخیر ورود,مدت مرخصی ساعتی,اصلاح دستی,ثبت دستی,یادداشت")

        for (r in summary.records) {
            val dateStr = r.date.format(dateFormat)
            val weekday = r.date.weekdayName()
            val arrival = r.arrivalMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "-"
            val departure = r.departureMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "-"
            val net = if (r.recordType == RecordType.WORK) PersianFormatters.formatDurationCompact(r.netMinutes) else "-"
            val ot = if (r.recordType == RecordType.WORK) PersianFormatters.formatDurationCompact(r.overtimeMinutes) else "-"
            val sh = if (r.recordType == RecordType.WORK) PersianFormatters.formatDurationCompact(r.shortageMinutes) else "-"
            val late = if (r.recordType == RecordType.WORK) {
                PersianFormatters.formatDurationCompact(WorkCalculator.calculateLatenessMinutes(r, settings))
            } else "-"
            val leave = if (r.recordType == RecordType.HOURLY_LEAVE) {
                PersianFormatters.formatDurationCompact(r.leaveMinutes)
            } else "-"
            val overnight = if (r.isOvernight) "بله" else "خیر"
            val manual = if (r.isManualOverride) "بله" else "خیر"
            val manualEntry = if (r.isManualEntry) "بله" else "خیر"

            lines.add(
                listOf(
                    csvEscape(dateStr),
                    csvEscape(weekday),
                    csvEscape(r.recordType.titleFa),
                    csvEscape(arrival),
                    csvEscape(departure),
                    r.breakMinutes.toString(),
                    csvEscape(overnight),
                    csvEscape(net),
                    csvEscape(ot),
                    csvEscape(sh),
                    csvEscape(late),
                    csvEscape(leave),
                    csvEscape(manual),
                    csvEscape(manualEntry),
                    csvEscape(r.notes),
                ).joinToString(",")
            )
        }
        return "\uFEFF" + lines.joinToString("\n")
    }

    fun exportExcelXml(
        summary: MonthlyReportSummary,
        periodTitle: stringAlias,
        dateFormat: JalaliDateFormat,
        settings: WorkSettings,
        salarySnapshots: List<SalarySnapshot> = emptyList(),
    ): String {
        val out = mutableListOf<String>()
        out.add("""<?xml version="1.0" encoding="UTF-8"?>""")
        out.add("""<?mso-application progid="Excel.Sheet"?>""")
        out.add("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:x="urn:schemas-microsoft-com:office:excel" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
        out.add("  <Styles>")
        out.add("""    <Style ss:ID="Header"><Font ss:Bold="1" ss:Color="#FFFFFF"/><Interior ss:Color="#0F2744" ss:Pattern="Solid"/></Style>""")
        out.add("""    <Style ss:ID="Title"><Font ss:Bold="1" ss:Size="13" ss:Color="#0F2744"/></Style>""")
        out.add("  </Styles>")
        out.add("""  <Worksheet ss:Name="گزارش کاربان" ss:RightToLeft="1">""")
        out.add("    <Table>")

        fun appendRow(values: List<String>, styleId: String? = null) {
            val attr = if (styleId != null) """ ss:StyleID="$styleId"""" else ""
            val cells = values.joinToString("") { v ->
                """<Cell$attr><Data ss:Type="String">${xmlEscape(v)}</Data></Cell>"""
            }
            out.add("      <Row>$cells</Row>")
        }

        val earningsSummary = SalaryCalculator.summarizePeriod(
            label = periodTitle,
            records = summary.records,
            snapshots = salarySnapshots,
            fallbackSettings = settings.salary,
        )

        appendRow(listOf("گزارش کاربان", periodTitle), "Title")
        appendRow(listOf("مجموع کارکرد", PersianFormatters.formatDurationCompact(summary.totalWorkMinutes)))
        appendRow(listOf("مجموع اضافه‌کاری", PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes)))
        appendRow(listOf("مجموع کسری کار", PersianFormatters.formatDurationCompact(summary.totalShortageMinutes)))
        appendRow(listOf("مجموع تاخیر ورود", PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes)))
        appendRow(listOf("روزهای حضور", summary.attendanceDays.toString()))
        appendRow(listOf("روزهای غیبت", summary.totalAbsenceDays().toString()))
        if (earningsSummary.hasSalaryConfigured) {
            appendRow(listOf("برآورد کل درآمد (تخمینی)", SalaryCalculator.formatCurrencyFa(earningsSummary.totalEarnings, settings.salary.currencyLabel)))
        }
        appendRow(listOf(""))
        appendRow(
            listOf(
                "تاریخ",
                "روز هفته",
                "نوع ثبت",
                "ساعت ورود",
                "ساعت خروج",
                "استراحت (دقیقه)",
                "شیفت شبانه",
                "کارکرد خالص",
                "اضافه‌کاری",
                "کسری کار",
                "تاخیر ورود",
                "مدت مرخصی ساعتی",
                "اصلاح دستی",
                "ثبت دستی",
                "یادداشت",
            ),
            "Header",
        )

        for (r in summary.records) {
            val arr = r.arrivalMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "-"
            val dep = r.departureMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "-"
            val net = if (r.recordType == RecordType.WORK) PersianFormatters.formatDurationCompact(r.netMinutes) else "-"
            val ot = if (r.recordType == RecordType.WORK) PersianFormatters.formatDurationCompact(r.overtimeMinutes) else "-"
            val sh = if (r.recordType == RecordType.WORK) PersianFormatters.formatDurationCompact(r.shortageMinutes) else "-"
            val late = if (r.recordType == RecordType.WORK) {
                PersianFormatters.formatDurationCompact(WorkCalculator.calculateLatenessMinutes(r, settings))
            } else "-"
            val leave = if (r.recordType == RecordType.HOURLY_LEAVE) {
                PersianFormatters.formatDurationCompact(r.leaveMinutes)
            } else "-"
            appendRow(
                listOf(
                    r.date.format(dateFormat),
                    r.date.weekdayName(),
                    r.recordType.titleFa,
                    arr,
                    dep,
                    r.breakMinutes.toString(),
                    if (r.isOvernight) "بله" else "خیر",
                    net,
                    ot,
                    sh,
                    late,
                    leave,
                    if (r.isManualOverride) "بله" else "خیر",
                    if (r.isManualEntry) "بله" else "خیر",
                    r.notes,
                )
            )
        }

        out.add("    </Table>")
        out.add("  </Worksheet>")
        out.add("</Workbook>")
        return out.joinToString("\n")
    }

    fun parseImportedFile(content: String): KarbanImportPreview {
        val trimmed = content.removePrefix("\uFEFF").trim()
        require(trimmed.isNotEmpty()) { "فایل انتخاب‌شده خالی است." }

        if (trimmed.startsWith("{")) {
            val backup = parseFromJson(trimmed)
            return KarbanImportPreview(
                kind = ImportSourceKind.JSON_BACKUP,
                records = backup.records,
                holidays = backup.holidays,
                settings = backup.settings,
                customAlarms = backup.customAlarms,
                salarySnapshots = backup.salarySnapshots,
                monthlyPayrolls = backup.monthlyPayrolls,
                annualLegalRates = backup.annualLegalRates,
                payrollEmployeeSettings = backup.payrollEmployeeSettings,
                replacesAllExistingData = true,
            )
        }

        if (trimmed.startsWith("<?xml") || trimmed.contains("<Workbook")) {
            val rows = parseExcelXmlRows(trimmed)
            val parsedRecords = parseReportTableRows(rows)
            require(parsedRecords.isNotEmpty()) { "هیچ رکورد معتبری در فایل اکسل یافت نشد." }
            return KarbanImportPreview(
                kind = ImportSourceKind.EXCEL_XML_REPORT,
                records = parsedRecords,
                holidays = emptyList(),
                settings = null,
                customAlarms = emptyList(),
                replacesAllExistingData = false,
            )
        }

        val csvRows = trimmed
            .lineSequence()
            .filter { it.trim().isNotEmpty() }
            .map { parseCsvLine(it) }
            .toList()
        val parsedCsvRecords = parseReportTableRows(csvRows)
        require(parsedCsvRecords.isNotEmpty()) {
            "ساختار فایل انتخاب‌شده پشتیبانی نمی‌شود یا رکورد معتبری در آن یافت نشد."
        }
        return KarbanImportPreview(
            kind = ImportSourceKind.CSV_REPORT,
            records = parsedCsvRecords,
            holidays = emptyList(),
            settings = null,
            customAlarms = emptyList(),
            replacesAllExistingData = false,
        )
    }
}

private typealias stringAlias = String
