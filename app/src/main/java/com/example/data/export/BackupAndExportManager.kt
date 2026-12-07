package com.example.data.export

import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomAlarm
import com.example.domain.model.CustomHoliday
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.OvertimeRule
import com.example.domain.model.RecordType
import com.example.domain.model.WorkSettings
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

data class KarbanBackupPayload(
    val records: List<AttendanceRecord>,
    val holidays: List<CustomHoliday>,
    val settings: WorkSettings?,
    val customAlarms: List<CustomAlarm> = emptyList()
)

enum class ImportSourceKind(val titleFa: String) {
    JSON_BACKUP("فایل پشتیبان کامل (JSON)"),
    CSV_REPORT("گزارش جدول CSV کاربان"),
    EXCEL_XML_REPORT("گزارش اکسل کاربان (XLS)")
}

data class KarbanImportPreview(
    val kind: ImportSourceKind,
    val records: List<AttendanceRecord>,
    val holidays: List<CustomHoliday> = emptyList(),
    val settings: WorkSettings? = null,
    val customAlarms: List<CustomAlarm> = emptyList(),
    val replacesAllExistingData: Boolean
)

object BackupAndExportManager {

    fun exportToJson(
        records: List<AttendanceRecord>,
        holidays: List<CustomHoliday>,
        settings: WorkSettings,
        customAlarms: List<CustomAlarm> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("app", "Karban")
        root.put("schemaVersion", 2)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val settingsObj = JSONObject().apply {
            put("dailyRequiredMinutes", settings.dailyRequiredMinutes)
            put("expectedStartMinutes", settings.expectedStartMinutes)
            put("workingDays", JSONArray(settings.workingDays.sorted()))
            put("weekendDays", JSONArray(settings.weekendDays.sorted()))
            put("useCustomSchedule", settings.useCustomSchedule)
            put("customScheduleMinutes", JSONObject().apply {
                settings.customScheduleMinutes.forEach { (k, v) -> put(k.toString(), v) }
            })
            put("overtimeRule", settings.overtimeRule.name)
            put("overtimeThresholdMinutes", settings.overtimeThresholdMinutes)
            put("countHolidayWorkAsOvertime", settings.countHolidayWorkAsOvertime)
            put("annualLeaveQuotaDays", settings.annualLeaveQuotaDays)
            put("dateFormat", settings.dateFormat.name)
            put("appThemeOption", settings.appThemeOption.name)
            put("cornerStyle", settings.cornerStyle.name)
            put("compactCards", settings.compactCards)
        }
        root.put("settings", settingsObj)

        val recordsArr = JSONArray()
        records.forEach { r ->
            recordsArr.put(
                JSONObject().apply {
                    put("jalaliYear", r.date.year)
                    put("jalaliMonth", r.date.month)
                    put("jalaliDay", r.date.day)
                    put("recordType", r.recordType.name)
                    if (r.arrivalMinutes != null) put("arrivalMinutes", r.arrivalMinutes)
                    if (r.departureMinutes != null) put("departureMinutes", r.departureMinutes)
                    put("breakMinutes", r.breakMinutes)
                    put("isOvernight", r.isOvernight)
                    put("leaveMinutes", r.leaveMinutes)
                    put("netMinutes", r.netMinutes)
                    put("overtimeMinutes", r.overtimeMinutes)
                    put("shortageMinutes", r.shortageMinutes)
                    put("isManualOverride", r.isManualOverride)
                    put("notes", r.notes)
                    put("isDemoData", r.isDemoData)
                    put("createdAt", r.createdAt)
                    put("updatedAt", r.updatedAt)
                }
            )
        }
        root.put("records", recordsArr)

        val holidaysArr = JSONArray()
        holidays.forEach { h ->
            holidaysArr.put(
                JSONObject().apply {
                    put("dateKey", h.dateKey)
                    put("title", h.title)
                }
            )
        }
        root.put("holidays", holidaysArr)

        val alarmsArr = JSONArray()
        customAlarms.forEach { a ->
            alarmsArr.put(
                JSONObject().apply {
                    put("label", a.label)
                    put("minutesOfDay", a.minutesOfDay)
                    put("activeWeekdays", JSONArray(a.activeWeekdays.sorted()))
                    put("isEnabled", a.isEnabled)
                    put("sound", a.sound.name)
                    put("volume", a.volume.toDouble())
                }
            )
        }
        root.put("customAlarms", alarmsArr)

        return root.toString(2)
    }

    fun parseFromJson(jsonString: String): Result<KarbanBackupPayload> = runCatching {
        val root = JSONObject(jsonString)
        require(root.has("records")) { "فایل پشتیبان معتبر نیست." }

        val recordsArr = root.getJSONArray("records")
        val records = mutableListOf<AttendanceRecord>()
        for (i in 0 until recordsArr.length()) {
            val obj = recordsArr.getJSONObject(i)
            val y = obj.getInt("jalaliYear")
            val m = obj.getInt("jalaliMonth")
            val d = obj.getInt("jalaliDay")
            val date = JalaliDate(y, m, d)
            val type = runCatching { RecordType.valueOf(obj.getString("recordType")) }
                .getOrDefault(RecordType.WORK)

            records.add(
                AttendanceRecord(
                    id = 0L,
                    date = date,
                    recordType = type,
                    arrivalMinutes = if (obj.has("arrivalMinutes") && !obj.isNull("arrivalMinutes"))
                        obj.getInt("arrivalMinutes") else null,
                    departureMinutes = if (obj.has("departureMinutes") && !obj.isNull("departureMinutes"))
                        obj.getInt("departureMinutes") else null,
                    breakMinutes = obj.optInt("breakMinutes", 0),
                    isOvernight = obj.optBoolean("isOvernight", false),
                    leaveMinutes = obj.optInt("leaveMinutes", 0),
                    netMinutes = obj.optInt("netMinutes", 0),
                    overtimeMinutes = obj.optInt("overtimeMinutes", 0),
                    shortageMinutes = obj.optInt("shortageMinutes", 0),
                    isManualOverride = obj.optBoolean("isManualOverride", false),
                    notes = obj.optString("notes", ""),
                    isDemoData = obj.optBoolean("isDemoData", false),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        val holidays = mutableListOf<CustomHoliday>()
        if (root.has("holidays")) {
            val hArr = root.getJSONArray("holidays")
            for (i in 0 until hArr.length()) {
                val obj = hArr.getJSONObject(i)
                val key = obj.getString("dateKey")
                if (JalaliDate.parseKey(key) != null) {
                    holidays.add(
                        CustomHoliday(
                            dateKey = key,
                            title = obj.optString("title", "تعطیل رسمی")
                        )
                    )
                }
            }
        }

        val alarms = mutableListOf<CustomAlarm>()
        if (root.has("customAlarms")) {
            val aArr = root.getJSONArray("customAlarms")
            for (i in 0 until aArr.length()) {
                val obj = aArr.getJSONObject(i)
                val days = mutableSetOf<Int>()
                obj.optJSONArray("activeWeekdays")?.let { dArr ->
                    for (j in 0 until dArr.length()) {
                        val day = dArr.optInt(j, -1)
                        if (day in 0..6) days.add(day)
                    }
                }
                alarms.add(
                    CustomAlarm(
                        id = 0L,
                        label = obj.optString("label", "یادآور سفارشی"),
                        minutesOfDay = obj.optInt("minutesOfDay", 8 * 60).coerceIn(0, 1439),
                        activeWeekdays = days.ifEmpty { setOf(0, 1, 2, 3, 4) },
                        isEnabled = obj.optBoolean("isEnabled", true),
                        sound = runCatching {
                            AlertSoundOption.valueOf(obj.optString("sound", AlertSoundOption.SOFT_CHIME.name))
                        }.getOrDefault(AlertSoundOption.SOFT_CHIME),
                        volume = obj.optDouble("volume", 0.85).toFloat().coerceIn(0f, 1f)
                    )
                )
            }
        }

        val parsedSettings = if (root.has("settings")) {
            val sObj = root.getJSONObject("settings")
            val defaults = WorkSettings()
            val workDays = mutableSetOf<Int>()
            sObj.optJSONArray("workingDays")?.let { arr ->
                for (i in 0 until arr.length()) workDays.add(arr.getInt(i))
            }
            val weekEnds = mutableSetOf<Int>()
            sObj.optJSONArray("weekendDays")?.let { arr ->
                for (i in 0 until arr.length()) weekEnds.add(arr.getInt(i))
            }
            val customMap = mutableMapOf<Int, Int>()
            sObj.optJSONObject("customScheduleMinutes")?.let { cObj ->
                cObj.keys().forEach { k ->
                    k.toIntOrNull()?.let { day -> customMap[day] = cObj.optInt(k, 480) }
                }
            }
            WorkSettings(
                dailyRequiredMinutes = sObj.optInt("dailyRequiredMinutes", defaults.dailyRequiredMinutes),
                expectedStartMinutes = sObj.optInt("expectedStartMinutes", defaults.expectedStartMinutes),
                workingDays = workDays.ifEmpty { defaults.workingDays },
                weekendDays = weekEnds.ifEmpty { defaults.weekendDays },
                useCustomSchedule = sObj.optBoolean("useCustomSchedule", defaults.useCustomSchedule),
                customScheduleMinutes = customMap.ifEmpty { defaults.customScheduleMinutes },
                overtimeRule = runCatching {
                    OvertimeRule.valueOf(sObj.optString("overtimeRule", defaults.overtimeRule.name))
                }.getOrDefault(defaults.overtimeRule),
                overtimeThresholdMinutes = sObj.optInt("overtimeThresholdMinutes", defaults.overtimeThresholdMinutes),
                countHolidayWorkAsOvertime = sObj.optBoolean("countHolidayWorkAsOvertime", defaults.countHolidayWorkAsOvertime),
                annualLeaveQuotaDays = sObj.optInt("annualLeaveQuotaDays", defaults.annualLeaveQuotaDays),
                dateFormat = runCatching {
                    JalaliDateFormat.valueOf(sObj.optString("dateFormat", defaults.dateFormat.name))
                }.getOrDefault(defaults.dateFormat),
                appThemeOption = runCatching {
                    AppThemeOption.valueOf(sObj.optString("appThemeOption", defaults.appThemeOption.name))
                }.getOrDefault(defaults.appThemeOption),
                cornerStyle = runCatching {
                    AppearanceCornerStyle.valueOf(sObj.optString("cornerStyle", defaults.cornerStyle.name))
                }.getOrDefault(defaults.cornerStyle),
                compactCards = sObj.optBoolean("compactCards", defaults.compactCards),
                isDemoModeEnabled = false
            )
        } else null

        KarbanBackupPayload(
            records = records,
            holidays = holidays,
            settings = parsedSettings,
            customAlarms = alarms
        )
    }

    fun exportMonthlyReportCsv(
        summary: MonthlyReportSummary,
        dateFormat: JalaliDateFormat,
        settings: WorkSettings = WorkSettings()
    ): String {
        val sb = StringBuilder()
        // UTF-8 BOM for proper Persian rendering in Excel
        sb.append('\uFEFF')
        val monthName = JalaliDate.MONTH_NAMES[summary.month - 1]
        sb.appendLine("گزارش ماهانه کاربان,${csvEscape("$monthName ${PersianFormatters.toPersianDigits(summary.year)}")}")
        sb.appendLine("مجموع کارکرد,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalWorkMinutes))}")
        sb.appendLine("مجموع اضافه‌کاری,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes))}")
        sb.appendLine("مجموع کسری کار,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalShortageMinutes))}")
        sb.appendLine("مجموع تاخیر ورود,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes))}")
        sb.appendLine("روزهای حضور,${summary.attendanceDays}")
        sb.appendLine("روزهای غیبت,${summary.totalAbsenceDays}")
        sb.appendLine("مرخصی استحقاقی (روز),${summary.annualLeaveDays}")
        sb.appendLine("مرخصی استعلاجی (روز),${summary.medicalLeaveDays}")
        sb.appendLine("مرخصی ساعتی,${csvEscape(PersianFormatters.formatDurationCompact(summary.hourlyLeaveMinutes))}")
        sb.appendLine("ماموریت کاری (روز),${summary.businessTripDays}")
        sb.appendLine()
        sb.appendLine("تاریخ,روز هفته,نوع ثبت,ساعت ورود,ساعت خروج,استراحت (دقیقه),شیفت شبانه,کارکرد خالص,اضافه‌کاری,کسری کار,تاخیر ورود,مدت مرخصی ساعتی,اصلاح دستی,یادداشت")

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
            val leave = if (r.recordType == RecordType.HOURLY_LEAVE) PersianFormatters.formatDurationCompact(r.leaveMinutes) else "-"
            val overnight = if (r.isOvernight) "بله" else "خیر"
            val manual = if (r.isManualOverride) "بله" else "خیر"
            sb.appendLine(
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
                    csvEscape(r.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun exportExcelXml(
        summary: MonthlyReportSummary,
        periodTitle: String,
        dateFormat: JalaliDateFormat,
        settings: WorkSettings
    ): String {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine(
            """<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:x="urn:schemas-microsoft-com:office:excel" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">"""
        )
        sb.appendLine("""  <Styles>""")
        sb.appendLine("""    <Style ss:ID="Header"><Font ss:Bold="1" ss:Color="#FFFFFF"/><Interior ss:Color="#0F2744" ss:Pattern="Solid"/></Style>""")
        sb.appendLine("""    <Style ss:ID="Title"><Font ss:Bold="1" ss:Size="13" ss:Color="#0F2744"/></Style>""")
        sb.appendLine("""  </Styles>""")
        sb.appendLine("""  <Worksheet ss:Name="گزارش کاربان" ss:RightToLeft="1">""")
        sb.appendLine("""    <Table>""")

        fun appendRow(values: List<String>, styleId: String? = null) {
            sb.append("      <Row>")
            values.forEach { v ->
                val attr = if (styleId != null) """ ss:StyleID="$styleId"""" else ""
                sb.append("""<Cell$attr><Data ss:Type="String">${xmlEscape(v)}</Data></Cell>""")
            }
            sb.appendLine("</Row>")
        }

        appendRow(listOf("گزارش کاربان", periodTitle), "Title")
        appendRow(listOf("مجموع کارکرد", PersianFormatters.formatDurationCompact(summary.totalWorkMinutes)))
        appendRow(listOf("مجموع اضافه‌کاری", PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes)))
        appendRow(listOf("مجموع کسری کار", PersianFormatters.formatDurationCompact(summary.totalShortageMinutes)))
        appendRow(listOf("مجموع تاخیر ورود", PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes)))
        appendRow(listOf("روزهای حضور", "${summary.attendanceDays}"))
        appendRow(listOf("روزهای غیبت", "${summary.totalAbsenceDays}"))
        appendRow(listOf(""))

        appendRow(
            listOf(
                "تاریخ", "روز هفته", "نوع ثبت", "ساعت ورود", "ساعت خروج",
                "استراحت (دقیقه)", "شیفت شبانه", "کارکرد خالص", "اضافه‌کاری",
                "کسری کار", "تاخیر ورود", "مدت مرخصی ساعتی", "اصلاح دستی", "یادداشت"
            ),
            "Header"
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
                    r.notes
                )
            )
        }

        sb.appendLine("""    </Table>""")
        sb.appendLine("""  </Worksheet>""")
        sb.appendLine("""</Workbook>""")
        return sb.toString()
    }

    fun parseImportedFile(content: String): Result<KarbanImportPreview> = runCatching {
        val trimmed = content.trim().removePrefix("\uFEFF")
        require(trimmed.isNotEmpty()) { "فایل انتخاب‌شده خالی است." }

        if (trimmed.startsWith("{")) {
            val backup = parseFromJson(trimmed).getOrThrow()
            return@runCatching KarbanImportPreview(
                kind = ImportSourceKind.JSON_BACKUP,
                records = backup.records,
                holidays = backup.holidays,
                settings = backup.settings,
                customAlarms = backup.customAlarms,
                replacesAllExistingData = true
            )
        }

        if (trimmed.startsWith("<?xml") || trimmed.contains("<Workbook")) {
            val rows = parseExcelXmlRows(trimmed)
            val parsedRecords = parseReportTableRows(rows)
            require(parsedRecords.isNotEmpty()) { "هیچ رکورد معتبری در فایل اکسل یافت نشد." }
            return@runCatching KarbanImportPreview(
                kind = ImportSourceKind.EXCEL_XML_REPORT,
                records = parsedRecords,
                replacesAllExistingData = false
            )
        }

        // Try CSV report parsing
        val csvRows = trimmed.lines()
            .filter { it.isNotBlank() }
            .map { parseCsvLine(it) }
        val parsedCsvRecords = parseReportTableRows(csvRows)
        require(parsedCsvRecords.isNotEmpty()) {
            "ساختار فایل انتخاب‌شده پشتیبانی نمی‌شود یا رکورد معتبری در آن یافت نشد."
        }
        KarbanImportPreview(
            kind = ImportSourceKind.CSV_REPORT,
            records = parsedCsvRecords,
            replacesAllExistingData = false
        )
    }

    private fun parseReportTableRows(rows: List<List<String>>): List<AttendanceRecord> {
        val headerIdx = rows.indexOfFirst { cells ->
            cells.size >= 5 && cells.firstOrNull()?.contains("تاریخ") == true && cells.any { it.contains("نوع ثبت") }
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
        val manualCol = headers.indexOfFirst { it.contains("دستی") }
        val notesCol = headers.indexOfFirst { it.contains("یادداشت") }

        val out = mutableListOf<AttendanceRecord>()
        for (i in (headerIdx + 1) until rows.size) {
            val row = rows[i]
            val dateRaw = row.getOrNull(dateCol)?.trim().orEmpty()
            val date = parseFlexibleJalaliDate(dateRaw) ?: continue
            val typeStr = row.getOrNull(typeCol)?.trim().orEmpty()
            val recordType = RecordType.entries.firstOrNull {
                it.titleFa == typeStr || it.name == typeStr
            } ?: RecordType.WORK

            val arrival = row.getOrNull(arrCol)?.let(::parseTimeMinutes)
            val departure = row.getOrNull(depCol)?.let(::parseTimeMinutes)
            val breakMins = row.getOrNull(breakCol)?.let {
                PersianFormatters.toLatinDigits(it).trim().toIntOrNull()
            } ?: 0
            val isOvernight = row.getOrNull(overnightCol)?.trim() == "بله"
            val netMins = row.getOrNull(netCol)?.let(::parseTimeMinutes) ?: 0
            val otMins = row.getOrNull(otCol)?.let(::parseTimeMinutes) ?: 0
            val shMins = row.getOrNull(shCol)?.let(::parseTimeMinutes) ?: 0
            val leaveMins = row.getOrNull(leaveCol)?.let(::parseTimeMinutes) ?: 0
            val isManual = row.getOrNull(manualCol)?.trim() == "بله"
            val notes = row.getOrNull(notesCol)?.trim().orEmpty()

            out.add(
                AttendanceRecord(
                    id = 0L,
                    date = date,
                    recordType = recordType,
                    arrivalMinutes = arrival,
                    departureMinutes = departure,
                    breakMinutes = breakMins.coerceAtLeast(0),
                    isOvernight = isOvernight,
                    leaveMinutes = leaveMins.coerceAtLeast(0),
                    netMinutes = netMins.coerceAtLeast(0),
                    overtimeMinutes = otMins.coerceAtLeast(0),
                    shortageMinutes = shMins.coerceAtLeast(0),
                    isManualOverride = isManual,
                    notes = notes
                )
            )
        }
        return out
    }

    private fun parseFlexibleJalaliDate(raw: String): JalaliDate? {
        val latin = PersianFormatters.toLatinDigits(raw).trim()
        JalaliDate.parseKey(latin)?.let { return it }
        val match = Regex("""(\d{4})[/\-](\d{1,2})[/\-](\d{1,2})""").find(latin)
        if (match != null) {
            val y = match.groupValues[1].toIntOrNull() ?: return null
            val m = match.groupValues[2].toIntOrNull() ?: return null
            val d = match.groupValues[3].toIntOrNull() ?: return null
            return runCatching { JalaliDate(y, m, d) }.getOrNull()
        }
        // Fallback for named month e.g. "15 فروردین 1405" or "شنبه 15 فروردین 1405"
        val tokens = latin.replace("،", " ").split(Regex("\\s+")).filter { it.isNotBlank() }
        for (idx in tokens.indices) {
            val monthIndex = JalaliDate.MONTH_NAMES.indexOf(tokens[idx])
            if (monthIndex >= 0 && idx > 0 && idx + 1 < tokens.size) {
                val day = tokens[idx - 1].toIntOrNull()
                val year = tokens[idx + 1].toIntOrNull()
                if (day != null && year != null) {
                    return runCatching { JalaliDate(year, monthIndex + 1, day) }.getOrNull()
                }
            }
        }
        return null
    }

    private fun parseTimeMinutes(raw: String): Int? {
        val latin = PersianFormatters.toLatinDigits(raw).trim()
        if (latin == "-" || latin.isEmpty()) return null
        val parts = latin.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h < 0 || m !in 0..59) return null
        return h * 60 + m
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
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var currentRow: MutableList<String>? = null
        var inData = false
        val cellText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "Row" -> currentRow = mutableListOf()
                        "Data" -> {
                            inData = true
                            cellText.clear()
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inData) cellText.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "Data" -> {
                            currentRow?.add(cellText.toString())
                            inData = false
                        }
                        "Row" -> {
                            currentRow?.let { rows.add(it) }
                            currentRow = null
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun xmlEscape(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
