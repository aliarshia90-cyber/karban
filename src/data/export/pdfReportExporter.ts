import { jsPDF } from 'jspdf';
import { WorkCalculator } from '../../domain/calculation/workCalculator';
import {
  JALALI_MONTH_NAMES,
  JalaliDateFormat,
  PersianFormatters,
} from '../../domain/jalali/jalaliDate';
import {
  MonthlyReportSummary,
  RECORD_TYPE_META,
  RecordType,
  WorkSettings,
} from '../../domain/model/models';
import { getTotalAbsenceDays } from './backupAndExportManager';

const PAGE_WIDTH = 595;
const PAGE_HEIGHT = 842;
const MARGIN = 32;
const SCALE = 2;

function createPageCanvas(): { canvas: HTMLCanvasElement; ctx: CanvasRenderingContext2D } {
  const canvas = document.createElement('canvas');
  canvas.width = PAGE_WIDTH * SCALE;
  canvas.height = PAGE_HEIGHT * SCALE;
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    throw new Error('امکان ایجاد بوم رسم PDF وجود ندارد.');
  }
  ctx.scale(SCALE, SCALE);
  ctx.fillStyle = '#FFFFFF';
  ctx.fillRect(0, 0, PAGE_WIDTH, PAGE_HEIGHT);
  ctx.direction = 'rtl';
  return { canvas, ctx };
}

function drawRoundedRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number,
  fill: string
): void {
  ctx.beginPath();
  ctx.roundRect(x, y, w, h, r);
  ctx.fillStyle = fill;
  ctx.fill();
}

export const PdfReportExporter = {
  async exportMonthlyPdf(params: {
    filename: string;
    summary: MonthlyReportSummary;
    periodTitle: string;
    dateFormat: JalaliDateFormat;
    settings: WorkSettings;
  }): Promise<void> {
    if (typeof document !== 'undefined' && document.fonts?.ready) {
      await document.fonts.ready;
    }

    const { filename, summary, periodTitle, dateFormat, settings } = params;
    const rightEdge = PAGE_WIDTH - MARGIN;
    const contentWidth = PAGE_WIDTH - MARGIN * 2;
    const fontFamily = '"Vazirmatn", system-ui, sans-serif';

    const pages: HTMLCanvasElement[] = [];
    let current = createPageCanvas();
    pages.push(current.canvas);
    let ctx = current.ctx;

    // Top banner
    drawRoundedRect(ctx, MARGIN, MARGIN, contentWidth, 68, 12, '#0F2744');
    ctx.fillStyle = '#FFFFFF';
    ctx.textAlign = 'right';
    ctx.font = `700 15px ${fontFamily}`;
    ctx.fillText('گزارش جامع حضور و ساعات کاری — کاربان', rightEdge - 14, MARGIN + 27);

    ctx.fillStyle = '#DCE6F2';
    ctx.font = `400 10.5px ${fontFamily}`;
    ctx.fillText(`${periodTitle}  •  سازنده: جابر وجدانی`, rightEdge - 14, MARGIN + 49);

    let y = MARGIN + 86;

    // Summary KPI card
    drawRoundedRect(ctx, MARGIN, y, contentWidth, 86, 10, '#F1F5FA');
    ctx.fillStyle = '#0F2744';
    ctx.textAlign = 'right';
    ctx.font = `700 12px ${fontFamily}`;
    ctx.fillText('خلاصه عملکرد دوره', rightEdge - 12, y + 21);

    const colW = contentWidth / 4;
    const kpis: Array<[string, string]> = [
      ['مجموع کارکرد', PersianFormatters.formatDurationCompact(summary.totalWorkMinutes)],
      ['اضافه‌کاری', PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes)],
      ['کسری کار', PersianFormatters.formatDurationCompact(summary.totalShortageMinutes)],
      ['تاخیر ورود', PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes)],
    ];
    kpis.forEach(([label, value], idx) => {
      const cx = rightEdge - colW * idx - colW / 2;
      ctx.textAlign = 'center';
      ctx.fillStyle = '#334155';
      ctx.font = `400 9px ${fontFamily}`;
      ctx.fillText(label, cx, y + 44);
      ctx.fillStyle = '#0D9488';
      ctx.font = `700 11.5px ${fontFamily}`;
      ctx.fillText(value, cx, y + 65);
    });
    y += 102;

    const extraLine =
      `حضور: ${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز  |  ` +
      `غیبت: ${PersianFormatters.toPersianDigits(getTotalAbsenceDays(summary))} روز  |  ` +
      `مرخصی استحقاقی: ${PersianFormatters.toPersianDigits(summary.annualLeaveDays)} روز  |  ` +
      `استعلاجی: ${PersianFormatters.toPersianDigits(summary.medicalLeaveDays)} روز  |  ` +
      `ماموریت: ${PersianFormatters.toPersianDigits(summary.businessTripDays)} روز`;

    ctx.textAlign = 'right';
    ctx.fillStyle = '#1E293B';
    ctx.font = `400 9.5px ${fontFamily}`;
    ctx.fillText(extraLine, rightEdge, y + 12);
    y += 28;

    const columns: Array<[string, number]> = [
      ['تاریخ', 0.19],
      ['نوع', 0.16],
      ['ورود', 0.1],
      ['خروج', 0.1],
      ['کارکرد', 0.11],
      ['اضافه', 0.1],
      ['کسری', 0.1],
      ['تاخیر', 0.14],
    ];

    const drawTableHeader = (context: CanvasRenderingContext2D, topY: number): number => {
      context.fillStyle = '#163A5F';
      context.fillRect(MARGIN, topY, contentWidth, 24);
      let xRight = rightEdge;
      context.fillStyle = '#FFFFFF';
      context.textAlign = 'center';
      context.font = `700 9px ${fontFamily}`;
      for (const [title, ratio] of columns) {
        const w = contentWidth * ratio;
        context.fillText(title, xRight - w / 2, topY + 15.5);
        xRight -= w;
      }
      return topY + 24;
    };

    y = drawTableHeader(ctx, y);

    if (summary.records.length === 0) {
      ctx.textAlign = 'right';
      ctx.fillStyle = '#1E293B';
      ctx.font = `400 10px ${fontFamily}`;
      ctx.fillText('هیچ رکوردی در این دوره ثبت نشده است.', rightEdge, y + 24);
    } else {
      summary.records.forEach((record, index) => {
        if (y + 24 > PAGE_HEIGHT - MARGIN) {
          current = createPageCanvas();
          pages.push(current.canvas);
          ctx = current.ctx;
          y = drawTableHeader(ctx, MARGIN);
        }

        if (index % 2 === 1) {
          ctx.fillStyle = '#F8FAFC';
          ctx.fillRect(MARGIN, y, contentWidth, 22);
        }

        const arrival =
          record.arrivalMinutes !== null
            ? PersianFormatters.formatTimeOfDay(record.arrivalMinutes)
            : '-';
        const departure =
          record.departureMinutes !== null
            ? PersianFormatters.formatTimeOfDay(record.departureMinutes)
            : '-';
        const net =
          record.recordType === RecordType.WORK
            ? PersianFormatters.formatDurationCompact(record.netMinutes)
            : record.recordType === RecordType.HOURLY_LEAVE
              ? PersianFormatters.formatDurationCompact(record.leaveMinutes)
              : '-';
        const ot =
          record.recordType === RecordType.WORK
            ? PersianFormatters.formatDurationCompact(record.overtimeMinutes)
            : '-';
        const sh =
          record.recordType === RecordType.WORK
            ? PersianFormatters.formatDurationCompact(record.shortageMinutes)
            : '-';
        const late =
          record.recordType === RecordType.WORK
            ? PersianFormatters.formatDurationCompact(
                WorkCalculator.calculateLatenessMinutes(record, settings)
              )
            : '-';

        const dateShort =
          dateFormat === JalaliDateFormat.NUMERIC_SLASH
            ? record.date.format(dateFormat)
            : `${PersianFormatters.toPersianDigits(record.date.day)} ${JALALI_MONTH_NAMES[record.date.month - 1]}`;

        const cells = [
          dateShort,
          RECORD_TYPE_META[record.recordType].shortLabelFa,
          arrival,
          departure,
          net,
          ot,
          sh,
          late,
        ];

        let xRight = rightEdge;
        ctx.fillStyle = '#0F172A';
        ctx.textAlign = 'center';
        ctx.font = `400 8.5px ${fontFamily}`;
        columns.forEach(([, ratio], colIdx) => {
          const w = contentWidth * ratio;
          ctx.fillText(cells[colIdx], xRight - w / 2, y + 14.5);
          xRight -= w;
        });

        ctx.strokeStyle = '#CBD5E1';
        ctx.lineWidth = 0.8;
        ctx.beginPath();
        ctx.moveTo(MARGIN, y + 22);
        ctx.lineTo(rightEdge, y + 22);
        ctx.stroke();
        y += 22;
      });
    }

    const doc = new jsPDF({
      orientation: 'portrait',
      unit: 'pt',
      format: [PAGE_WIDTH, PAGE_HEIGHT],
    });

    pages.forEach((canvas, idx) => {
      if (idx > 0) doc.addPage([PAGE_WIDTH, PAGE_HEIGHT], 'portrait');
      const imgData = canvas.toDataURL('image/png');
      doc.addImage(imgData, 'PNG', 0, 0, PAGE_WIDTH, PAGE_HEIGHT);
    });

    doc.save(filename);
  },
};
