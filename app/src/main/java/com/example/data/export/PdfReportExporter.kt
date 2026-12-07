package com.example.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.RecordType
import com.example.domain.model.WorkSettings
import java.io.OutputStream

internal interface PdfPageSession {
    val canvas: Canvas
    fun finish()
}

internal interface PdfDocumentSession : AutoCloseable {
    fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageSession
    fun writeTo(outputStream: OutputStream)
}

private class AndroidPdfDocumentSession : PdfDocumentSession {
    private val document = PdfDocument()

    override fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageSession {
        val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
        return object : PdfPageSession {
            override val canvas: Canvas = page.canvas
            override fun finish() {
                document.finishPage(page)
            }
        }
    }

    override fun writeTo(outputStream: OutputStream) {
        document.writeTo(outputStream)
    }

    override fun close() {
        document.close()
    }
}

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
        settings: WorkSettings
    ) {
        AndroidPdfDocumentSession().use { session ->
            exportMonthlyPdfInternal(
                context = context,
                outputStream = outputStream,
                summary = summary,
                periodTitle = periodTitle,
                dateFormat = dateFormat,
                settings = settings,
                session = session
            )
        }
    }

    internal fun exportMonthlyPdfInternal(
        context: Context,
        outputStream: OutputStream,
        summary: MonthlyReportSummary,
        periodTitle: String,
        dateFormat: JalaliDateFormat,
        settings: WorkSettings,
        session: PdfDocumentSession
    ) {
        val typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.vazirmatn)
        }.getOrNull() ?: Typeface.DEFAULT

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.WHITE
            textSize = 16f
            textAlign = Paint.Align.RIGHT
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#DCE6F2")
            textSize = 10.5f
            textAlign = Paint.Align.RIGHT
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.parseColor("#0F2744")
            textSize = 12f
            textAlign = Paint.Align.RIGHT
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        val headerCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.WHITE
            textSize = 9f
            textAlign = Paint.Align.CENTER
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#0F172A")
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }

        val rightEdge = PAGE_WIDTH - MARGIN
        val contentWidth = PAGE_WIDTH - (MARGIN * 2)

        var pageNumber = 1
        var page = session.startPage(PAGE_WIDTH, PAGE_HEIGHT, pageNumber)
        var canvas = page.canvas

        // Top Banner
        bgPaint.color = Color.parseColor("#0F2744")
        canvas.drawRoundRect(
            RectF(MARGIN, MARGIN, rightEdge, MARGIN + 68f),
            12f,
            12f,
            bgPaint
        )
        canvas.drawText("گزارش جامع حضور و ساعات کاری — کاربان", rightEdge - 14f, MARGIN + 26f, titlePaint)
        canvas.drawText(
            "$periodTitle  •  سازنده: جابر وجدانی",
            rightEdge - 14f,
            MARGIN + 48f,
            subtitlePaint
        )

        var y = MARGIN + 86f

        // Summary KPI Card
        bgPaint.color = Color.parseColor("#F1F5FA")
        canvas.drawRoundRect(RectF(MARGIN, y, rightEdge, y + 86f), 10f, 10f, bgPaint)
        canvas.drawText("خلاصه عملکرد دوره", rightEdge - 12f, y + 20f, sectionPaint)

        val colW = contentWidth / 4f
        val kpis = listOf(
            "مجموع کارکرد" to PersianFormatters.formatDurationCompact(summary.totalWorkMinutes),
            "اضافه‌کاری" to PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes),
            "کسری کار" to PersianFormatters.formatDurationCompact(summary.totalShortageMinutes),
            "تاخیر ورود" to PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes)
        )
        kpis.forEachIndexed { idx, (label, value) ->
            val cx = rightEdge - (colW * idx) - (colW / 2f)
            canvas.drawText(label, cx, y + 44f, cellPaint)
            val valPaint = TextPaint(cellPaint).apply {
                this.typeface = Typeface.create(typeface, Typeface.BOLD)
                textSize = 11.5f
                color = Color.parseColor("#0D9488")
            }
            canvas.drawText(value, cx, y + 64f, valPaint)
        }
        y += 102f

        val extraLine = "حضور: ${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز  |  " +
            "غیبت: ${PersianFormatters.toPersianDigits(summary.totalAbsenceDays)} روز  |  " +
            "مرخصی استحقاقی: ${PersianFormatters.toPersianDigits(summary.annualLeaveDays)} روز  |  " +
            "استعلاجی: ${PersianFormatters.toPersianDigits(summary.medicalLeaveDays)} روز  |  " +
            "ماموریت: ${PersianFormatters.toPersianDigits(summary.businessTripDays)} روز"
        canvas.drawText(extraLine, rightEdge, y + 12f, bodyPaint)
        y += 28f

        // Table Header helper
        val columns = listOf(
            "تاریخ" to 0.19f,
            "نوع" to 0.16f,
            "ورود" to 0.10f,
            "خروج" to 0.10f,
            "کارکرد" to 0.11f,
            "اضافه" to 0.10f,
            "کسری" to 0.10f,
            "تاخیر" to 0.14f
        )

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            bgPaint.color = Color.parseColor("#163A5F")
            c.drawRect(MARGIN, topY, rightEdge, topY + 24f, bgPaint)
            var xRight = rightEdge
            columns.forEach { (title, ratio) ->
                val w = contentWidth * ratio
                c.drawText(title, xRight - w / 2f, topY + 15f, headerCellPaint)
                xRight -= w
            }
            return topY + 24f
        }

        y = drawTableHeader(canvas, y)

        if (summary.records.isEmpty()) {
            canvas.drawText("هیچ رکوردی در این دوره ثبت نشده است.", rightEdge, y + 24f, bodyPaint)
        } else {
            summary.records.forEachIndexed { index, record ->
                if (y + 24f > PAGE_HEIGHT - MARGIN) {
                    page.finish()
                    pageNumber += 1
                    page = session.startPage(PAGE_WIDTH, PAGE_HEIGHT, pageNumber)
                    canvas = page.canvas
                    y = MARGIN
                    y = drawTableHeader(canvas, y)
                }

                if (index % 2 == 1) {
                    bgPaint.color = Color.parseColor("#F8FAFC")
                    canvas.drawRect(MARGIN, y, rightEdge, y + 22f, bgPaint)
                }

                val arrival = record.arrivalMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "-"
                val departure = record.departureMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "-"
                val net = if (record.recordType == RecordType.WORK) {
                    PersianFormatters.formatDurationCompact(record.netMinutes)
                } else if (record.recordType == RecordType.HOURLY_LEAVE) {
                    PersianFormatters.formatDurationCompact(record.leaveMinutes)
                } else "-"
                val ot = if (record.recordType == RecordType.WORK) {
                    PersianFormatters.formatDurationCompact(record.overtimeMinutes)
                } else "-"
                val sh = if (record.recordType == RecordType.WORK) {
                    PersianFormatters.formatDurationCompact(record.shortageMinutes)
                } else "-"
                val late = if (record.recordType == RecordType.WORK) {
                    PersianFormatters.formatDurationCompact(WorkCalculator.calculateLatenessMinutes(record, settings))
                } else "-"

                val dateShort = if (dateFormat == JalaliDateFormat.NUMERIC_SLASH) {
                    record.date.format(dateFormat)
                } else {
                    "${PersianFormatters.toPersianDigits(record.date.day)} ${JalaliDate.MONTH_NAMES[record.date.month - 1]}"
                }

                val cells = listOf(
                    dateShort,
                    record.recordType.shortLabelFa,
                    arrival,
                    departure,
                    net,
                    ot,
                    sh,
                    late
                )

                var xRight = rightEdge
                columns.forEachIndexed { colIdx, (_, ratio) ->
                    val w = contentWidth * ratio
                    canvas.drawText(cells[colIdx], xRight - w / 2f, y + 14.5f, cellPaint)
                    xRight -= w
                }
                canvas.drawLine(MARGIN, y + 22f, rightEdge, y + 22f, linePaint)
                y += 22f
            }
        }

        page.finish()
        session.writeTo(outputStream)
    }
}
