package com.example.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.calculation.SalaryCalculator
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JALALI_MONTH_NAMES
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.MonthlyPayrollRecord
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySnapshot
import com.example.domain.model.WorkSettings
import java.io.OutputStream

object PdfReportExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 32f

    fun exportMonthlyPdf(
        context: Context,
        outputStream: OutputStream,
        summary: MonthlyReportSummary,
        periodTitle: String,
        dateFormat: JalaliDateFormat,
        settings: WorkSettings,
        salarySnapshots: List<SalarySnapshot> = emptyList(),
        monthlyPayroll: MonthlyPayrollRecord? = null,
    ) {
        val baseTypeface = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)
        val regularTypeface = Typeface.create(baseTypeface, Typeface.NORMAL)

        val document = PdfDocument()
        try {
            val contentWidth = PAGE_WIDTH - MARGIN * 2f
            val rightEdge = PAGE_WIDTH - MARGIN

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas

            fun preparePageCanvas(c: Canvas) {
                c.drawColor(Color.WHITE)
            }
            preparePageCanvas(canvas)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
                color = Color.parseColor("#CBD5E1")
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

            // Top banner
            fillPaint.color = Color.parseColor("#0F2744")
            canvas.drawRoundRect(
                RectF(MARGIN, MARGIN, MARGIN + contentWidth, MARGIN + 68f),
                12f,
                12f,
                fillPaint,
            )

            textPaint.apply {
                color = Color.WHITE
                textAlign = Paint.Align.RIGHT
                typeface = boldTypeface
                textSize = 15f
            }
            canvas.drawText(
                "گزارش جامع حضور و ساعات کاری — کاربان",
                rightEdge - 14f,
                MARGIN + 27f,
                textPaint,
            )

            textPaint.apply {
                color = Color.parseColor("#DCE6F2")
                typeface = regularTypeface
                textSize = 10.5f
            }
            canvas.drawText(
                "$periodTitle  •  سازنده: جابر وجدانی",
                rightEdge - 14f,
                MARGIN + 49f,
                textPaint,
            )

            var y = MARGIN + 86f

            // Summary KPI card
            fillPaint.color = Color.parseColor("#F1F5FA")
            canvas.drawRoundRect(
                RectF(MARGIN, y, MARGIN + contentWidth, y + 86f),
                10f,
                10f,
                fillPaint,
            )

            textPaint.apply {
                color = Color.parseColor("#0F2744")
                textAlign = Paint.Align.RIGHT
                typeface = boldTypeface
                textSize = 12f
            }
            canvas.drawText("خلاصه عملکرد دوره", rightEdge - 12f, y + 21f, textPaint)

            val colW = contentWidth / 4f
            val kpis = listOf(
                "مجموع کارکرد" to PersianFormatters.formatDurationCompact(summary.totalWorkMinutes),
                "اضافه‌کاری" to PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes),
                "کسری کار" to PersianFormatters.formatDurationCompact(summary.totalShortageMinutes),
                "تاخیر ورود" to PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes),
            )
            kpis.forEachIndexed { idx, (label, value) ->
                val cx = rightEdge - colW * idx - colW / 2f
                textPaint.apply {
                    textAlign = Paint.Align.CENTER
                    color = Color.parseColor("#334155")
                    typeface = regularTypeface
                    textSize = 9f
                }
                canvas.drawText(label, cx, y + 44f, textPaint)

                textPaint.apply {
                    color = Color.parseColor("#0D9488")
                    typeface = boldTypeface
                    textSize = 11.5f
                }
                canvas.drawText(value, cx, y + 65f, textPaint)
            }
            y += 102f

            val extraLine =
                "حضور: ${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز  |  " +
                    "غیبت: ${PersianFormatters.toPersianDigits(summary.totalAbsenceDays())} روز  |  " +
                    "مرخصی استحقاقی: ${PersianFormatters.toPersianDigits(summary.annualLeaveDays)} روز  |  " +
                    "استعلاجی: ${PersianFormatters.toPersianDigits(summary.medicalLeaveDays)} روز  |  " +
                    "ماموریت: ${PersianFormatters.toPersianDigits(summary.businessTripDays)} روز"

            textPaint.apply {
                textAlign = Paint.Align.RIGHT
                color = Color.parseColor("#1E293B")
                typeface = regularTypeface
                textSize = 9.5f
            }
            canvas.drawText(extraLine, rightEdge, y + 12f, textPaint)
            y += 22f

            val earningsSummary = SalaryCalculator.summarizePeriod(
                label = periodTitle,
                records = summary.records,
                snapshots = salarySnapshots,
                fallbackSettings = settings.salary,
            )
            if (earningsSummary.hasSalaryConfigured) {
                val salaryLine =
                    "برآورد تقریبی حقوق دوره: ${
                        SalaryCalculator.formatCurrencyFa(earningsSummary.totalEarnings, settings.salary.currencyLabel)
                    }  (عادی ${
                        SalaryCalculator.formatCurrencyFa(earningsSummary.normalEarnings, settings.salary.currencyLabel)
                    } • اضافه‌کار ${
                        SalaryCalculator.formatCurrencyFa(earningsSummary.overtimeEarnings, settings.salary.currencyLabel)
                    })"
                textPaint.apply {
                    textAlign = Paint.Align.RIGHT
                    color = Color.parseColor("#0F766E")
                    typeface = boldTypeface
                    textSize = 9.5f
                }
                canvas.drawText(salaryLine, rightEdge, y + 10f, textPaint)
                y += 18f
            } else {
                y += 6f
            }

            val columns = listOf(
                "تاریخ" to 0.19f,
                "نوع" to 0.16f,
                "ورود" to 0.10f,
                "خروج" to 0.10f,
                "کارکرد" to 0.11f,
                "اضافه" to 0.10f,
                "کسری" to 0.10f,
                "تاخیر" to 0.14f,
            )

            fun drawTableHeader(c: Canvas, topY: Float): Float {
                fillPaint.color = Color.parseColor("#163A5F")
                c.drawRect(MARGIN, topY, rightEdge, topY + 24f, fillPaint)
                var xRight = rightEdge
                textPaint.apply {
                    color = Color.WHITE
                    textAlign = Paint.Align.CENTER
                    typeface = boldTypeface
                    textSize = 9f
                }
                for ((title, ratio) in columns) {
                    val w = contentWidth * ratio
                    c.drawText(title, xRight - w / 2f, topY + 15.5f, textPaint)
                    xRight -= w
                }
                return topY + 24f
            }

            y = drawTableHeader(canvas, y)

            if (summary.records.isEmpty()) {
                textPaint.apply {
                    textAlign = Paint.Align.RIGHT
                    color = Color.parseColor("#1E293B")
                    typeface = regularTypeface
                    textSize = 10f
                }
                canvas.drawText("هیچ رکوردی در این دوره ثبت نشده است.", rightEdge, y + 24f, textPaint)
            } else {
                summary.records.forEachIndexed { index, record ->
                    if (y + 24f > PAGE_HEIGHT - MARGIN) {
                        document.finishPage(page)
                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                        page = document.startPage(pageInfo)
                        canvas = page.canvas
                        preparePageCanvas(canvas)
                        y = drawTableHeader(canvas, MARGIN)
                    }

                    if (index % 2 == 1) {
                        fillPaint.color = Color.parseColor("#F8FAFC")
                        canvas.drawRect(MARGIN, y, rightEdge, y + 22f, fillPaint)
                    }

                    val arrival = record.arrivalMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "-"
                    val departure = record.departureMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "-"
                    val net = when (record.recordType) {
                        RecordType.WORK -> PersianFormatters.formatDurationCompact(record.netMinutes)
                        RecordType.HOURLY_LEAVE -> PersianFormatters.formatDurationCompact(record.leaveMinutes)
                        else -> "-"
                    }
                    val ot = if (record.recordType == RecordType.WORK) {
                        PersianFormatters.formatDurationCompact(record.overtimeMinutes)
                    } else "-"
                    val sh = if (record.recordType == RecordType.WORK) {
                        PersianFormatters.formatDurationCompact(record.shortageMinutes)
                    } else "-"
                    val late = if (record.recordType == RecordType.WORK) {
                        PersianFormatters.formatDurationCompact(
                            WorkCalculator.calculateLatenessMinutes(record, settings)
                        )
                    } else "-"

                    val dateShort = if (dateFormat == JalaliDateFormat.NUMERIC_SLASH) {
                        record.date.format(dateFormat)
                    } else {
                        "${PersianFormatters.toPersianDigits(record.date.day)} ${JALALI_MONTH_NAMES[record.date.month - 1]}"
                    }

                    val cells = listOf(
                        dateShort,
                        record.recordType.shortLabelFa,
                        arrival,
                        departure,
                        net,
                        ot,
                        sh,
                        late,
                    )

                    var xRight = rightEdge
                    textPaint.apply {
                        color = Color.parseColor("#0F172A")
                        textAlign = Paint.Align.CENTER
                        typeface = regularTypeface
                        textSize = 8.5f
                    }
                    columns.forEachIndexed { colIdx, (_, ratio) ->
                        val w = contentWidth * ratio
                        canvas.drawText(cells[colIdx], xRight - w / 2f, y + 14.5f, textPaint)
                        xRight -= w
                    }

                    canvas.drawLine(MARGIN, y + 22f, rightEdge, y + 22f, strokePaint)
                    y += 22f
                }
            }

            if (monthlyPayroll != null) {
                val activeEarnings = monthlyPayroll.earnings.filter { it.enabled && it.amount > 0L }
                val activeDeductions = monthlyPayroll.deductions.filter { it.enabled && it.amount > 0L }
                val neededHeight = 148f +
                    (activeEarnings.size + activeDeductions.size) * 16f +
                    (if (monthlyPayroll.notes.isNotBlank()) 22f else 0f)

                if (y + minOf(neededHeight, 160f) > PAGE_HEIGHT - MARGIN) {
                    document.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    preparePageCanvas(canvas)
                    y = MARGIN
                } else {
                    y += 16f
                }

                val payCurrency = monthlyPayroll.currencyLabel.ifBlank { "تومان" }
                fillPaint.color = Color.parseColor("#EEF2FF")
                canvas.drawRoundRect(
                    RectF(MARGIN, y, rightEdge, y + 74f),
                    10f,
                    10f,
                    fillPaint,
                )

                val statusText = if (monthlyPayroll.isSavedSnapshot) {
                    "فیش تایید و ذخیره‌شده"
                } else {
                    "برآورد زنده ماهانه"
                }
                textPaint.apply {
                    color = Color.parseColor("#1E3A8A")
                    textAlign = Paint.Align.RIGHT
                    typeface = boldTypeface
                    textSize = 11.5f
                }
                canvas.drawText(
                    "خلاصه حقوق و مزایای $periodTitle ($statusText)",
                    rightEdge - 12f,
                    y + 20f,
                    textPaint,
                )

                val payCols = listOf(
                    "کل دریافتی" to SalaryCalculator.formatCurrencyFa(monthlyPayroll.grossEarnings, payCurrency),
                    "کل کسورات" to SalaryCalculator.formatCurrencyFa(monthlyPayroll.totalDeductions, payCurrency),
                    "خالص پرداختی" to SalaryCalculator.formatCurrencyFa(monthlyPayroll.netPay, payCurrency),
                )
                val pColW = contentWidth / 3f
                payCols.forEachIndexed { idx, (label, valText) ->
                    val cx = rightEdge - pColW * idx - pColW / 2f
                    textPaint.apply {
                        textAlign = Paint.Align.CENTER
                        color = Color.parseColor("#475569")
                        typeface = regularTypeface
                        textSize = 8.5f
                    }
                    canvas.drawText(label, cx, y + 40f, textPaint)
                    textPaint.apply {
                        color = when (idx) {
                            1 -> Color.parseColor("#B91C1C")
                            2 -> Color.parseColor("#0F766E")
                            else -> Color.parseColor("#0F2744")
                        }
                        typeface = boldTypeface
                        textSize = 10.5f
                    }
                    canvas.drawText(valText, cx, y + 58f, textPaint)
                }
                y += 88f

                fun ensurePayrollPageSpace(rowH: Float) {
                    if (y + rowH > PAGE_HEIGHT - MARGIN) {
                        document.finishPage(page)
                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                        page = document.startPage(pageInfo)
                        canvas = page.canvas
                        preparePageCanvas(canvas)
                        y = MARGIN
                    }
                }

                if (activeEarnings.isNotEmpty()) {
                    ensurePayrollPageSpace(24f)
                    textPaint.apply {
                        textAlign = Paint.Align.RIGHT
                        color = Color.parseColor("#0F766E")
                        typeface = boldTypeface
                        textSize = 10f
                    }
                    canvas.drawText("دریافتی‌ها:", rightEdge, y + 12f, textPaint)
                    y += 18f
                    activeEarnings.forEach { line ->
                        ensurePayrollPageSpace(16f)
                        textPaint.apply {
                            textAlign = Paint.Align.RIGHT
                            color = Color.parseColor("#1E293B")
                            typeface = regularTypeface
                            textSize = 9f
                        }
                        canvas.drawText(
                            "• ${line.type.titleFa} (${line.mode.titleFa})",
                            rightEdge - 8f,
                            y + 11f,
                            textPaint,
                        )
                        textPaint.apply {
                            textAlign = Paint.Align.LEFT
                            typeface = boldTypeface
                        }
                        canvas.drawText(
                            SalaryCalculator.formatCurrencyFa(line.amount, payCurrency),
                            MARGIN + 8f,
                            y + 11f,
                            textPaint,
                        )
                        y += 15f
                    }
                    y += 6f
                }

                if (activeDeductions.isNotEmpty()) {
                    ensurePayrollPageSpace(24f)
                    textPaint.apply {
                        textAlign = Paint.Align.RIGHT
                        color = Color.parseColor("#B91C1C")
                        typeface = boldTypeface
                        textSize = 10f
                    }
                    canvas.drawText("کسورات:", rightEdge, y + 12f, textPaint)
                    y += 18f
                    activeDeductions.forEach { line ->
                        ensurePayrollPageSpace(16f)
                        textPaint.apply {
                            textAlign = Paint.Align.RIGHT
                            color = Color.parseColor("#1E293B")
                            typeface = regularTypeface
                            textSize = 9f
                        }
                        canvas.drawText(
                            "• ${line.type.titleFa} (${line.mode.titleFa})",
                            rightEdge - 8f,
                            y + 11f,
                            textPaint,
                        )
                        textPaint.apply {
                            textAlign = Paint.Align.LEFT
                            typeface = boldTypeface
                        }
                        canvas.drawText(
                            SalaryCalculator.formatCurrencyFa(line.amount, payCurrency),
                            MARGIN + 8f,
                            y + 11f,
                            textPaint,
                        )
                        y += 15f
                    }
                }

                if (monthlyPayroll.notes.isNotBlank()) {
                    ensurePayrollPageSpace(20f)
                    textPaint.apply {
                        textAlign = Paint.Align.RIGHT
                        color = Color.parseColor("#475569")
                        typeface = regularTypeface
                        textSize = 8.5f
                    }
                    canvas.drawText("یادداشت فیش: ${monthlyPayroll.notes}", rightEdge, y + 14f, textPaint)
                }
            }

            document.finishPage(page)
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }
}
