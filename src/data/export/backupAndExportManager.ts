import { WorkCalculator } from '../../domain/calculation/workCalculator';
import {
  JALALI_MONTH_NAMES,
  JalaliDate,
  JalaliDateFormat,
  PersianFormatters,
} from '../../domain/jalali/jalaliDate';
import {
  AlertSoundOption,
  AppearanceCornerStyle,
  AppThemeOption,
  AttendanceRecord,
  CustomAlarm,
  CustomHoliday,
  DEFAULT_WORK_SETTINGS,
  MonthlyReportSummary,
  OvertimeRule,
  RECORD_TYPE_META,
  RecordType,
  WorkSettings,
} from '../../domain/model/models';

export interface KarbanBackupPayload {
  records: AttendanceRecord[];
  holidays: CustomHoliday[];
  settings: WorkSettings | null;
  customAlarms: CustomAlarm[];
}

export enum ImportSourceKind {
  JSON_BACKUP = 'JSON_BACKUP',
  CSV_REPORT = 'CSV_REPORT',
  EXCEL_XML_REPORT = 'EXCEL_XML_REPORT',
}

export const IMPORT_SOURCE_KIND_LABELS: Record<ImportSourceKind, string> = {
  [ImportSourceKind.JSON_BACKUP]: 'فایل پشتیبان کامل (JSON)',
  [ImportSourceKind.CSV_REPORT]: 'گزارش جدول CSV کاربان',
  [ImportSourceKind.EXCEL_XML_REPORT]: 'گزارش اکسل کاربان (XLS)',
};

export interface KarbanImportPreview {
  kind: ImportSourceKind;
  records: AttendanceRecord[];
  holidays: CustomHoliday[];
  settings: WorkSettings | null;
  customAlarms: CustomAlarm[];
  replacesAllExistingData: boolean;
}

export function getTotalAbsenceDays(summary: MonthlyReportSummary): number {
  return summary.authorizedAbsenceDays + summary.unauthorizedAbsenceDays;
}

export function downloadTextFile(
  filename: string,
  content: string,
  mimeType: string = 'text/plain;charset=utf-8'
): void {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = filename;
  anchor.style.display = 'none';
  document.body.appendChild(anchor);
  anchor.click();
  setTimeout(() => {
    document.body.removeChild(anchor);
    URL.revokeObjectURL(url);
  }, 500);
}

function csvEscape(value: string): string {
  const escaped = value.replaceAll('"', '""');
  return `"${escaped}"`;
}

function xmlEscape(value: string): string {
  return value
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&apos;');
}

function parseTimeMinutes(raw: string): number | null {
  const latin = PersianFormatters.toLatinDigits(raw).trim();
  if (latin === '-' || !latin) return null;
  const parts = latin.split(':');
  if (parts.length !== 2) return null;
  const h = Number.parseInt(parts[0], 10);
  const m = Number.parseInt(parts[1], 10);
  if (!Number.isFinite(h) || !Number.isFinite(m) || h < 0 || m < 0 || m > 59) return null;
  return h * 60 + m;
}

function parseFlexibleJalaliDate(raw: string): JalaliDate | null {
  const latin = PersianFormatters.toLatinDigits(raw).trim();
  const direct = JalaliDate.parseKey(latin);
  if (direct) return direct;
  const match = latin.match(/(\d{4})[/-](\d{1,2})[/-](\d{1,2})/);
  if (match) {
    const y = Number.parseInt(match[1], 10);
    const m = Number.parseInt(match[2], 10);
    const d = Number.parseInt(match[3], 10);
    try {
      return new JalaliDate(y, m, d);
    } catch {
      return null;
    }
  }
  const tokens = latin
    .replaceAll('،', ' ')
    .split(/\s+/)
    .filter((t) => t.length > 0);
  for (let idx = 0; idx < tokens.length; idx++) {
    const monthIndex = (JALALI_MONTH_NAMES as readonly string[]).indexOf(tokens[idx]);
    if (monthIndex >= 0 && idx > 0 && idx + 1 < tokens.length) {
      const day = Number.parseInt(tokens[idx - 1], 10);
      const year = Number.parseInt(tokens[idx + 1], 10);
      if (Number.isFinite(day) && Number.isFinite(year)) {
        try {
          return new JalaliDate(year, monthIndex + 1, day);
        } catch {
          return null;
        }
      }
    }
  }
  return null;
}

function parseCsvLine(line: string): string[] {
  const result: string[] = [];
  let current = '';
  let inQuotes = false;
  for (let i = 0; i < line.length; i++) {
    const ch = line[i];
    if (inQuotes) {
      if (ch === '"') {
        if (i + 1 < line.length && line[i + 1] === '"') {
          current += '"';
          i++;
        } else {
          inQuotes = false;
        }
      } else {
        current += ch;
      }
    } else if (ch === '"') {
      inQuotes = true;
    } else if (ch === ',') {
      result.push(current);
      current = '';
    } else {
      current += ch;
    }
  }
  result.push(current);
  return result;
}

function parseExcelXmlRows(xml: string): string[][] {
  const parser = new DOMParser();
  const doc = parser.parseFromString(xml, 'text/xml');
  const rows: string[][] = [];
  const rowNodes = Array.from(doc.getElementsByTagName('Row'));
  for (const rowNode of rowNodes) {
    const cells: string[] = [];
    const cellNodes = Array.from(rowNode.getElementsByTagName('Cell'));
    for (const cell of cellNodes) {
      const dataNode = cell.getElementsByTagName('Data')[0];
      cells.push(dataNode?.textContent ?? '');
    }
    rows.push(cells);
  }
  return rows;
}

function parseReportTableRows(rows: string[][]): AttendanceRecord[] {
  const headerIdx = rows.findIndex(
    (cells) =>
      cells.length >= 5 &&
      (cells[0] ?? '').includes('تاریخ') &&
      cells.some((c) => c.includes('نوع ثبت'))
  );
  if (headerIdx < 0 || headerIdx + 1 >= rows.length) return [];

  const headers = rows[headerIdx].map((h) => h.trim());
  const dateCol = headers.findIndex((h) => h.includes('تاریخ'));
  const typeCol = headers.findIndex((h) => h.includes('نوع ثبت'));
  const arrCol = headers.findIndex((h) => h.includes('ورود') && !h.includes('تاخیر'));
  const depCol = headers.findIndex((h) => h.includes('خروج'));
  const breakCol = headers.findIndex((h) => h.includes('استراحت'));
  const overnightCol = headers.findIndex((h) => h.includes('شبانه'));
  const netCol = headers.findIndex((h) => h.includes('کارکرد'));
  const otCol = headers.findIndex((h) => h.includes('اضافه'));
  const shCol = headers.findIndex((h) => h.includes('کسری'));
  const leaveCol = headers.findIndex((h) => h.includes('مرخصی'));
  const manualCol = headers.findIndex((h) => h.includes('دستی'));
  const notesCol = headers.findIndex((h) => h.includes('یادداشت'));

  const out: AttendanceRecord[] = [];
  const now = Date.now();
  for (let i = headerIdx + 1; i < rows.length; i++) {
    const row = rows[i];
    const dateRaw = (row[dateCol] ?? '').trim();
    const date = parseFlexibleJalaliDate(dateRaw);
    if (!date) continue;

    const typeStr = (row[typeCol] ?? '').trim();
    const matchedType = (Object.values(RecordType) as RecordType[]).find(
      (rt) => RECORD_TYPE_META[rt].titleFa === typeStr || rt === typeStr
    );
    const recordType = matchedType ?? RecordType.WORK;

    const arrival = arrCol >= 0 ? parseTimeMinutes(row[arrCol] ?? '') : null;
    const departure = depCol >= 0 ? parseTimeMinutes(row[depCol] ?? '') : null;
    const breakRaw = breakCol >= 0 ? PersianFormatters.toLatinDigits(row[breakCol] ?? '').trim() : '0';
    const breakMins = Math.max(0, Number.parseInt(breakRaw, 10) || 0);
    const isOvernight = overnightCol >= 0 && (row[overnightCol] ?? '').trim() === 'بله';
    const netMins = Math.max(0, (netCol >= 0 ? parseTimeMinutes(row[netCol] ?? '') : null) ?? 0);
    const otMins = Math.max(0, (otCol >= 0 ? parseTimeMinutes(row[otCol] ?? '') : null) ?? 0);
    const shMins = Math.max(0, (shCol >= 0 ? parseTimeMinutes(row[shCol] ?? '') : null) ?? 0);
    const leaveMins = Math.max(0, (leaveCol >= 0 ? parseTimeMinutes(row[leaveCol] ?? '') : null) ?? 0);
    const isManual = manualCol >= 0 && (row[manualCol] ?? '').trim() === 'بله';
    const notes = notesCol >= 0 ? (row[notesCol] ?? '').trim() : '';

    out.push({
      id: 0,
      date,
      recordType,
      arrivalMinutes: arrival,
      departureMinutes: departure,
      breakMinutes: breakMins,
      isOvernight,
      leaveMinutes: leaveMins,
      netMinutes: netMins,
      overtimeMinutes: otMins,
      shortageMinutes: shMins,
      isManualOverride: isManual,
      notes,
      isDemoData: false,
      createdAt: now,
      updatedAt: now,
    });
  }
  return out;
}

export const BackupAndExportManager = {
  exportToJson(
    records: AttendanceRecord[],
    holidays: CustomHoliday[],
    settings: WorkSettings,
    customAlarms: CustomAlarm[] = []
  ): string {
    const payload = {
      app: 'Karban',
      schemaVersion: 2,
      exportedAtMillis: Date.now(),
      settings: {
        dailyRequiredMinutes: settings.dailyRequiredMinutes,
        expectedStartMinutes: settings.expectedStartMinutes,
        workingDays: [...settings.workingDays].sort((a, b) => a - b),
        weekendDays: [...settings.weekendDays].sort((a, b) => a - b),
        useCustomSchedule: settings.useCustomSchedule,
        customScheduleMinutes: settings.customScheduleMinutes,
        overtimeRule: settings.overtimeRule,
        overtimeThresholdMinutes: settings.overtimeThresholdMinutes,
        countHolidayWorkAsOvertime: settings.countHolidayWorkAsOvertime,
        annualLeaveQuotaDays: settings.annualLeaveQuotaDays,
        dateFormat: settings.dateFormat,
        appThemeOption: settings.appThemeOption,
        cornerStyle: settings.cornerStyle,
        compactCards: settings.compactCards,
      },
      records: records.map((r) => ({
        jalaliYear: r.date.year,
        jalaliMonth: r.date.month,
        jalaliDay: r.date.day,
        recordType: r.recordType,
        ...(r.arrivalMinutes !== null ? { arrivalMinutes: r.arrivalMinutes } : {}),
        ...(r.departureMinutes !== null ? { departureMinutes: r.departureMinutes } : {}),
        breakMinutes: r.breakMinutes,
        isOvernight: r.isOvernight,
        leaveMinutes: r.leaveMinutes,
        netMinutes: r.netMinutes,
        overtimeMinutes: r.overtimeMinutes,
        shortageMinutes: r.shortageMinutes,
        isManualOverride: r.isManualOverride,
        notes: r.notes,
        isDemoData: r.isDemoData,
        createdAt: r.createdAt,
        updatedAt: r.updatedAt,
      })),
      holidays: holidays.map((h) => ({ dateKey: h.dateKey, title: h.title })),
      customAlarms: customAlarms.map((a) => ({
        label: a.label,
        minutesOfDay: a.minutesOfDay,
        activeWeekdays: [...a.activeWeekdays].sort((x, y) => x - y),
        isEnabled: a.isEnabled,
        sound: a.sound,
        volume: a.volume,
      })),
    };
    return JSON.stringify(payload, null, 2);
  },

  parseFromJson(jsonString: string): KarbanBackupPayload {
    const root = JSON.parse(jsonString) as Record<string, unknown>;
    if (!Array.isArray(root.records)) {
      throw new Error('فایل پشتیبان معتبر نیست.');
    }

    const now = Date.now();
    const records: AttendanceRecord[] = [];
    for (const item of root.records as Array<Record<string, unknown>>) {
      const y = Number(item.jalaliYear);
      const m = Number(item.jalaliMonth);
      const d = Number(item.jalaliDay);
      const date = new JalaliDate(y, m, d);
      const rawType = String(item.recordType ?? RecordType.WORK);
      const type = (Object.values(RecordType) as string[]).includes(rawType)
        ? (rawType as RecordType)
        : RecordType.WORK;

      records.push({
        id: 0,
        date,
        recordType: type,
        arrivalMinutes:
          item.arrivalMinutes !== undefined && item.arrivalMinutes !== null
            ? Number(item.arrivalMinutes)
            : null,
        departureMinutes:
          item.departureMinutes !== undefined && item.departureMinutes !== null
            ? Number(item.departureMinutes)
            : null,
        breakMinutes: Number(item.breakMinutes ?? 0) || 0,
        isOvernight: Boolean(item.isOvernight),
        leaveMinutes: Number(item.leaveMinutes ?? 0) || 0,
        netMinutes: Number(item.netMinutes ?? 0) || 0,
        overtimeMinutes: Number(item.overtimeMinutes ?? 0) || 0,
        shortageMinutes: Number(item.shortageMinutes ?? 0) || 0,
        isManualOverride: Boolean(item.isManualOverride),
        notes: String(item.notes ?? ''),
        isDemoData: Boolean(item.isDemoData),
        createdAt: Number(item.createdAt ?? now) || now,
        updatedAt: Number(item.updatedAt ?? now) || now,
      });
    }

    const holidays: CustomHoliday[] = [];
    if (Array.isArray(root.holidays)) {
      for (const h of root.holidays as Array<Record<string, unknown>>) {
        const key = String(h.dateKey ?? '');
        if (JalaliDate.parseKey(key)) {
          holidays.push({
            dateKey: key,
            title: String(h.title ?? 'تعطیل رسمی'),
          });
        }
      }
    }

    const customAlarms: CustomAlarm[] = [];
    if (Array.isArray(root.customAlarms)) {
      for (const a of root.customAlarms as Array<Record<string, unknown>>) {
        const rawDays = Array.isArray(a.activeWeekdays)
          ? (a.activeWeekdays as unknown[])
              .map((v) => Number(v))
              .filter((v) => Number.isInteger(v) && v >= 0 && v <= 6)
          : [];
        const rawSound = String(a.sound ?? AlertSoundOption.SOFT_CHIME);
        const sound = (Object.values(AlertSoundOption) as string[]).includes(rawSound)
          ? (rawSound as AlertSoundOption)
          : AlertSoundOption.SOFT_CHIME;
        customAlarms.push({
          id: 0,
          label: String(a.label ?? 'یادآور سفارشی'),
          minutesOfDay: Math.min(1439, Math.max(0, Number(a.minutesOfDay ?? 480) || 480)),
          activeWeekdays: rawDays.length > 0 ? rawDays : [0, 1, 2, 3, 4],
          isEnabled: a.isEnabled === undefined ? true : Boolean(a.isEnabled),
          sound,
          volume: Math.min(1, Math.max(0, Number(a.volume ?? 0.85) || 0.85)),
          createdAt: now,
        });
      }
    }

    let parsedSettings: WorkSettings | null = null;
    if (root.settings && typeof root.settings === 'object') {
      const sObj = root.settings as Record<string, unknown>;
      const defaults = DEFAULT_WORK_SETTINGS;
      const workingDays = Array.isArray(sObj.workingDays)
        ? (sObj.workingDays as unknown[]).map(Number).filter((n) => n >= 0 && n <= 6)
        : defaults.workingDays;
      const weekendDays = Array.isArray(sObj.weekendDays)
        ? (sObj.weekendDays as unknown[]).map(Number).filter((n) => n >= 0 && n <= 6)
        : defaults.weekendDays;

      const customScheduleMinutes: Record<number, number> = { ...defaults.customScheduleMinutes };
      if (sObj.customScheduleMinutes && typeof sObj.customScheduleMinutes === 'object') {
        for (const [k, v] of Object.entries(sObj.customScheduleMinutes as Record<string, unknown>)) {
          const day = Number.parseInt(k, 10);
          if (day >= 0 && day <= 6 && Number.isFinite(Number(v))) {
            customScheduleMinutes[day] = Number(v);
          }
        }
      }

      const overtimeRule = (Object.values(OvertimeRule) as string[]).includes(String(sObj.overtimeRule))
        ? (sObj.overtimeRule as OvertimeRule)
        : defaults.overtimeRule;
      const dateFormat = (Object.values(JalaliDateFormat) as string[]).includes(String(sObj.dateFormat))
        ? (sObj.dateFormat as JalaliDateFormat)
        : defaults.dateFormat;
      const appThemeOption = (Object.values(AppThemeOption) as string[]).includes(
        String(sObj.appThemeOption)
      )
        ? (sObj.appThemeOption as AppThemeOption)
        : defaults.appThemeOption;
      const cornerStyle = (Object.values(AppearanceCornerStyle) as string[]).includes(
        String(sObj.cornerStyle)
      )
        ? (sObj.cornerStyle as AppearanceCornerStyle)
        : defaults.cornerStyle;

      parsedSettings = {
        ...defaults,
        dailyRequiredMinutes: Number(sObj.dailyRequiredMinutes ?? defaults.dailyRequiredMinutes),
        expectedStartMinutes: Number(sObj.expectedStartMinutes ?? defaults.expectedStartMinutes),
        workingDays: workingDays.length > 0 ? workingDays : defaults.workingDays,
        weekendDays: weekendDays.length > 0 ? weekendDays : defaults.weekendDays,
        useCustomSchedule: Boolean(sObj.useCustomSchedule ?? defaults.useCustomSchedule),
        customScheduleMinutes,
        overtimeRule,
        overtimeThresholdMinutes: Number(
          sObj.overtimeThresholdMinutes ?? defaults.overtimeThresholdMinutes
        ),
        countHolidayWorkAsOvertime: Boolean(
          sObj.countHolidayWorkAsOvertime ?? defaults.countHolidayWorkAsOvertime
        ),
        annualLeaveQuotaDays: Number(sObj.annualLeaveQuotaDays ?? defaults.annualLeaveQuotaDays),
        dateFormat,
        appThemeOption,
        cornerStyle,
        compactCards: Boolean(sObj.compactCards ?? defaults.compactCards),
        isDemoModeEnabled: false,
      };
    }

    return { records, holidays, settings: parsedSettings, customAlarms };
  },

  exportMonthlyReportCsv(
    summary: MonthlyReportSummary,
    dateFormat: JalaliDateFormat,
    settings: WorkSettings = DEFAULT_WORK_SETTINGS
  ): string {
    const lines: string[] = [];
    const monthName = JALALI_MONTH_NAMES[summary.month - 1];
    lines.push(
      `گزارش ماهانه کاربان,${csvEscape(`${monthName} ${PersianFormatters.toPersianDigits(summary.year)}`)}`
    );
    lines.push(
      `مجموع کارکرد,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalWorkMinutes))}`
    );
    lines.push(
      `مجموع اضافه‌کاری,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes))}`
    );
    lines.push(
      `مجموع کسری کار,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalShortageMinutes))}`
    );
    lines.push(
      `مجموع تاخیر ورود,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes))}`
    );
    lines.push(`روزهای حضور,${summary.attendanceDays}`);
    lines.push(`روزهای غیبت,${getTotalAbsenceDays(summary)}`);
    lines.push(`مرخصی استحقاقی (روز),${summary.annualLeaveDays}`);
    lines.push(`مرخصی استعلاجی (روز),${summary.medicalLeaveDays}`);
    lines.push(
      `مرخصی ساعتی,${csvEscape(PersianFormatters.formatDurationCompact(summary.hourlyLeaveMinutes))}`
    );
    lines.push(`ماموریت کاری (روز),${summary.businessTripDays}`);
    lines.push('');
    lines.push(
      'تاریخ,روز هفته,نوع ثبت,ساعت ورود,ساعت خروج,استراحت (دقیقه),شیفت شبانه,کارکرد خالص,اضافه‌کاری,کسری کار,تاخیر ورود,مدت مرخصی ساعتی,اصلاح دستی,یادداشت'
    );

    for (const r of summary.records) {
      const dateStr = r.date.format(dateFormat);
      const weekday = r.date.weekdayName();
      const arrival = r.arrivalMinutes !== null ? PersianFormatters.formatTimeOfDay(r.arrivalMinutes) : '-';
      const departure =
        r.departureMinutes !== null ? PersianFormatters.formatTimeOfDay(r.departureMinutes) : '-';
      const net =
        r.recordType === RecordType.WORK ? PersianFormatters.formatDurationCompact(r.netMinutes) : '-';
      const ot =
        r.recordType === RecordType.WORK
          ? PersianFormatters.formatDurationCompact(r.overtimeMinutes)
          : '-';
      const sh =
        r.recordType === RecordType.WORK
          ? PersianFormatters.formatDurationCompact(r.shortageMinutes)
          : '-';
      const late =
        r.recordType === RecordType.WORK
          ? PersianFormatters.formatDurationCompact(WorkCalculator.calculateLatenessMinutes(r, settings))
          : '-';
      const leave =
        r.recordType === RecordType.HOURLY_LEAVE
          ? PersianFormatters.formatDurationCompact(r.leaveMinutes)
          : '-';
      const overnight = r.isOvernight ? 'بله' : 'خیر';
      const manual = r.isManualOverride ? 'بله' : 'خیر';
      lines.push(
        [
          csvEscape(dateStr),
          csvEscape(weekday),
          csvEscape(RECORD_TYPE_META[r.recordType].titleFa),
          csvEscape(arrival),
          csvEscape(departure),
          String(r.breakMinutes),
          csvEscape(overnight),
          csvEscape(net),
          csvEscape(ot),
          csvEscape(sh),
          csvEscape(late),
          csvEscape(leave),
          csvEscape(manual),
          csvEscape(r.notes),
        ].join(',')
      );
    }
    return '\uFEFF' + lines.join('\n');
  },

  exportExcelXml(
    summary: MonthlyReportSummary,
    periodTitle: string,
    dateFormat: JalaliDateFormat,
    settings: WorkSettings
  ): string {
    const out: string[] = [];
    out.push('<?xml version="1.0" encoding="UTF-8"?>');
    out.push('<?mso-application progid="Excel.Sheet"?>');
    out.push(
      '<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:x="urn:schemas-microsoft-com:office:excel" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">'
    );
    out.push('  <Styles>');
    out.push(
      '    <Style ss:ID="Header"><Font ss:Bold="1" ss:Color="#FFFFFF"/><Interior ss:Color="#0F2744" ss:Pattern="Solid"/></Style>'
    );
    out.push('    <Style ss:ID="Title"><Font ss:Bold="1" ss:Size="13" ss:Color="#0F2744"/></Style>');
    out.push('  </Styles>');
    out.push('  <Worksheet ss:Name="گزارش کاربان" ss:RightToLeft="1">');
    out.push('    <Table>');

    const appendRow = (values: string[], styleId?: string) => {
      const cells = values
        .map((v) => {
          const attr = styleId ? ` ss:StyleID="${styleId}"` : '';
          return `<Cell${attr}><Data ss:Type="String">${xmlEscape(v)}</Data></Cell>`;
        })
        .join('');
      out.push(`      <Row>${cells}</Row>`);
    };

    appendRow(['گزارش کاربان', periodTitle], 'Title');
    appendRow(['مجموع کارکرد', PersianFormatters.formatDurationCompact(summary.totalWorkMinutes)]);
    appendRow([
      'مجموع اضافه‌کاری',
      PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes),
    ]);
    appendRow([
      'مجموع کسری کار',
      PersianFormatters.formatDurationCompact(summary.totalShortageMinutes),
    ]);
    appendRow([
      'مجموع تاخیر ورود',
      PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes),
    ]);
    appendRow(['روزهای حضور', String(summary.attendanceDays)]);
    appendRow(['روزهای غیبت', String(getTotalAbsenceDays(summary))]);
    appendRow(['']);
    appendRow(
      [
        'تاریخ',
        'روز هفته',
        'نوع ثبت',
        'ساعت ورود',
        'ساعت خروج',
        'استراحت (دقیقه)',
        'شیفت شبانه',
        'کارکرد خالص',
        'اضافه‌کاری',
        'کسری کار',
        'تاخیر ورود',
        'مدت مرخصی ساعتی',
        'اصلاح دستی',
        'یادداشت',
      ],
      'Header'
    );

    for (const r of summary.records) {
      const arr = r.arrivalMinutes !== null ? PersianFormatters.formatTimeOfDay(r.arrivalMinutes) : '-';
      const dep =
        r.departureMinutes !== null ? PersianFormatters.formatTimeOfDay(r.departureMinutes) : '-';
      const net =
        r.recordType === RecordType.WORK ? PersianFormatters.formatDurationCompact(r.netMinutes) : '-';
      const ot =
        r.recordType === RecordType.WORK
          ? PersianFormatters.formatDurationCompact(r.overtimeMinutes)
          : '-';
      const sh =
        r.recordType === RecordType.WORK
          ? PersianFormatters.formatDurationCompact(r.shortageMinutes)
          : '-';
      const late =
        r.recordType === RecordType.WORK
          ? PersianFormatters.formatDurationCompact(WorkCalculator.calculateLatenessMinutes(r, settings))
          : '-';
      const leave =
        r.recordType === RecordType.HOURLY_LEAVE
          ? PersianFormatters.formatDurationCompact(r.leaveMinutes)
          : '-';
      appendRow([
        r.date.format(dateFormat),
        r.date.weekdayName(),
        RECORD_TYPE_META[r.recordType].titleFa,
        arr,
        dep,
        String(r.breakMinutes),
        r.isOvernight ? 'بله' : 'خیر',
        net,
        ot,
        sh,
        late,
        leave,
        r.isManualOverride ? 'بله' : 'خیر',
        r.notes,
      ]);
    }

    out.push('    </Table>');
    out.push('  </Worksheet>');
    out.push('</Workbook>');
    return out.join('\n');
  },

  parseImportedFile(content: string): KarbanImportPreview {
    const trimmed = content.replace(/^\uFEFF/, '').trim();
    if (!trimmed) {
      throw new Error('فایل انتخاب‌شده خالی است.');
    }

    if (trimmed.startsWith('{')) {
      const backup = this.parseFromJson(trimmed);
      return {
        kind: ImportSourceKind.JSON_BACKUP,
        records: backup.records,
        holidays: backup.holidays,
        settings: backup.settings,
        customAlarms: backup.customAlarms,
        replacesAllExistingData: true,
      };
    }

    if (trimmed.startsWith('<?xml') || trimmed.includes('<Workbook')) {
      const rows = parseExcelXmlRows(trimmed);
      const parsedRecords = parseReportTableRows(rows);
      if (parsedRecords.length === 0) {
        throw new Error('هیچ رکورد معتبری در فایل اکسل یافت نشد.');
      }
      return {
        kind: ImportSourceKind.EXCEL_XML_REPORT,
        records: parsedRecords,
        holidays: [],
        settings: null,
        customAlarms: [],
        replacesAllExistingData: false,
      };
    }

    const csvRows = trimmed
      .split(/\r?\n/)
      .filter((line) => line.trim().length > 0)
      .map((line) => parseCsvLine(line));
    const parsedCsvRecords = parseReportTableRows(csvRows);
    if (parsedCsvRecords.length === 0) {
      throw new Error('ساختار فایل انتخاب‌شده پشتیبانی نمی‌شود یا رکورد معتبری در آن یافت نشد.');
    }
    return {
      kind: ImportSourceKind.CSV_REPORT,
      records: parsedCsvRecords,
      holidays: [],
      settings: null,
      customAlarms: [],
      replacesAllExistingData: false,
    };
  },
};
