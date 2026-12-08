import { JalaliDate, PersianFormatters } from '../jalali/jalaliDate';
import {
  AttendanceRecord,
  DailyTrendPoint,
  DEFAULT_WORK_SETTINGS,
  isNonWorkingDay,
  MonthlyReportSummary,
  OvertimeRule,
  PeriodStatsSummary,
  RecordType,
  requiredMinutesForDay,
  WorkSettings,
} from '../model/models';

export interface CalculationResult {
  isValid: boolean;
  errorMessage?: string;
  rawSpanMinutes: number;
  netMinutes: number;
  requiredMinutes: number;
  overtimeMinutes: number;
  shortageMinutes: number;
}

export const WorkCalculator = {
  calculateWorkMetrics(params: {
    date: JalaliDate;
    arrivalMinutes: number | null;
    departureMinutes: number | null;
    breakMinutes: number;
    isOvernight: boolean;
    isCustomHoliday: boolean;
    settings: WorkSettings;
  }): CalculationResult {
    const {
      date,
      arrivalMinutes,
      departureMinutes,
      breakMinutes,
      isOvernight,
      isCustomHoliday,
      settings,
    } = params;

    if (arrivalMinutes === null || departureMinutes === null) {
      return {
        isValid: false,
        errorMessage: 'لطفاً ساعت ورود و خروج را وارد کنید.',
        rawSpanMinutes: 0,
        netMinutes: 0,
        requiredMinutes: 0,
        overtimeMinutes: 0,
        shortageMinutes: 0,
      };
    }
    if (
      arrivalMinutes < 0 ||
      arrivalMinutes > 1439 ||
      departureMinutes < 0 ||
      departureMinutes > 1439
    ) {
      return {
        isValid: false,
        errorMessage: 'ساعت واردشده معتبر نیست.',
        rawSpanMinutes: 0,
        netMinutes: 0,
        requiredMinutes: 0,
        overtimeMinutes: 0,
        shortageMinutes: 0,
      };
    }
    if (breakMinutes < 0) {
      return {
        isValid: false,
        errorMessage: 'مدت استراحت نمی‌تواند منفی باشد.',
        rawSpanMinutes: 0,
        netMinutes: 0,
        requiredMinutes: 0,
        overtimeMinutes: 0,
        shortageMinutes: 0,
      };
    }

    let rawSpan: number;
    if (isOvernight) {
      if (departureMinutes === arrivalMinutes) {
        return {
          isValid: false,
          errorMessage: 'در شیفت شبانه، ساعت خروج و ورود نمی‌توانند یکسان باشند.',
          rawSpanMinutes: 0,
          netMinutes: 0,
          requiredMinutes: 0,
          overtimeMinutes: 0,
          shortageMinutes: 0,
        };
      }
      rawSpan = 1440 - arrivalMinutes + departureMinutes;
    } else {
      if (departureMinutes <= arrivalMinutes) {
        return {
          isValid: false,
          errorMessage:
            'ساعت خروج باید بعد از ساعت ورود باشد (برای عبور از نیمه‌شب گزینه شیفت شبانه را فعال کنید).',
          rawSpanMinutes: 0,
          netMinutes: 0,
          requiredMinutes: 0,
          overtimeMinutes: 0,
          shortageMinutes: 0,
        };
      }
      rawSpan = departureMinutes - arrivalMinutes;
    }

    if (rawSpan > 24 * 60) {
      return {
        isValid: false,
        errorMessage: 'مدت کل حضور نمی‌تواند بیشتر از ۲۴ ساعت باشد.',
        rawSpanMinutes: 0,
        netMinutes: 0,
        requiredMinutes: 0,
        overtimeMinutes: 0,
        shortageMinutes: 0,
      };
    }

    if (breakMinutes >= rawSpan) {
      return {
        isValid: false,
        errorMessage: 'مدت استراحت باید کمتر از کل زمان حضور باشد.',
        rawSpanMinutes: 0,
        netMinutes: 0,
        requiredMinutes: 0,
        overtimeMinutes: 0,
        shortageMinutes: 0,
      };
    }

    const net = rawSpan - breakMinutes;
    const nonWorking = isNonWorkingDay(settings, date, isCustomHoliday);
    const required = requiredMinutesForDay(settings, date, isCustomHoliday);

    let overtime = 0;
    let shortage = 0;

    if (nonWorking) {
      if (!settings.countHolidayWorkAsOvertime || settings.overtimeRule === OvertimeRule.MANUAL_ONLY) {
        overtime = 0;
      } else if (settings.overtimeRule === OvertimeRule.THRESHOLD_EXCESS) {
        overtime = net >= settings.overtimeThresholdMinutes ? net : 0;
      } else {
        overtime = net;
      }
      shortage = 0;
    } else {
      const diff = net - required;
      if (diff > 0) {
        if (settings.overtimeRule === OvertimeRule.STANDARD_EXCESS) {
          overtime = diff;
        } else if (settings.overtimeRule === OvertimeRule.THRESHOLD_EXCESS) {
          overtime = diff >= settings.overtimeThresholdMinutes ? diff : 0;
        } else {
          overtime = 0;
        }
        shortage = 0;
      } else if (diff < 0) {
        overtime = 0;
        shortage = -diff;
      }
    }

    return {
      isValid: true,
      rawSpanMinutes: rawSpan,
      netMinutes: net,
      requiredMinutes: required,
      overtimeMinutes: overtime,
      shortageMinutes: shortage,
    };
  },

  calculateLatenessMinutes(record: AttendanceRecord, settings: WorkSettings): number {
    if (record.recordType !== RecordType.WORK) return 0;
    const arrival = record.arrivalMinutes;
    if (arrival === null) return 0;
    if (record.isOvernight && arrival >= 12 * 60) return 0;
    const dow = record.date.persianDayOfWeek();
    if (settings.weekendDays.includes(dow) || !settings.workingDays.includes(dow)) return 0;
    return Math.max(0, arrival - settings.expectedStartMinutes);
  },

  summarizeMonth(
    year: number,
    month: number,
    records: AttendanceRecord[],
    settings: WorkSettings = DEFAULT_WORK_SETTINGS
  ): MonthlyReportSummary {
    let totalWork = 0;
    let totalOvertime = 0;
    let totalShortage = 0;
    let totalLateness = 0;
    const workDates = new Set<string>();
    const authAbsenceDates = new Set<string>();
    const unauthAbsenceDates = new Set<string>();
    const annualLeaveDates = new Set<string>();
    const medicalLeaveDates = new Set<string>();
    let hourlyLeaveMinutes = 0;
    const missionDates = new Set<string>();

    for (const record of records) {
      switch (record.recordType) {
        case RecordType.WORK:
          totalWork += Math.max(0, record.netMinutes);
          totalOvertime += Math.max(0, record.overtimeMinutes);
          totalShortage += Math.max(0, record.shortageMinutes);
          totalLateness += this.calculateLatenessMinutes(record, settings);
          workDates.add(record.date.key);
          break;
        case RecordType.ANNUAL_LEAVE:
          annualLeaveDates.add(record.date.key);
          break;
        case RecordType.MEDICAL_LEAVE:
          medicalLeaveDates.add(record.date.key);
          break;
        case RecordType.HOURLY_LEAVE:
          hourlyLeaveMinutes += Math.max(0, record.leaveMinutes);
          break;
        case RecordType.AUTHORIZED_ABSENCE:
          authAbsenceDates.add(record.date.key);
          break;
        case RecordType.UNAUTHORIZED_ABSENCE:
          unauthAbsenceDates.add(record.date.key);
          break;
        case RecordType.BUSINESS_TRIP:
          missionDates.add(record.date.key);
          break;
      }
    }

    const sorted = [...records].sort((a, b) => {
      const cmp = a.date.compareTo(b.date);
      return cmp !== 0 ? cmp : a.id - b.id;
    });

    return {
      year,
      month,
      totalWorkMinutes: totalWork,
      totalOvertimeMinutes: totalOvertime,
      totalShortageMinutes: totalShortage,
      attendanceDays: workDates.size,
      authorizedAbsenceDays: authAbsenceDates.size,
      unauthorizedAbsenceDays: unauthAbsenceDates.size,
      annualLeaveDays: annualLeaveDates.size,
      medicalLeaveDays: medicalLeaveDates.size,
      hourlyLeaveMinutes,
      businessTripDays: missionDates.size,
      records: sorted,
      totalLatenessMinutes: totalLateness,
    };
  },

  summarizePeriod(
    label: string,
    records: AttendanceRecord[],
    settings: WorkSettings
  ): PeriodStatsSummary {
    let totalWork = 0;
    let totalOvertime = 0;
    let totalShortage = 0;
    let totalLateness = 0;
    const workDates = new Set<string>();
    const absenceDates = new Set<string>();
    const leaveDates = new Set<string>();
    let hourlyLeaveMins = 0;
    const tripDates = new Set<string>();

    for (const r of records) {
      switch (r.recordType) {
        case RecordType.WORK:
          totalWork += Math.max(0, r.netMinutes);
          totalOvertime += Math.max(0, r.overtimeMinutes);
          totalShortage += Math.max(0, r.shortageMinutes);
          totalLateness += this.calculateLatenessMinutes(r, settings);
          workDates.add(r.date.key);
          break;
        case RecordType.ANNUAL_LEAVE:
        case RecordType.MEDICAL_LEAVE:
          leaveDates.add(r.date.key);
          break;
        case RecordType.HOURLY_LEAVE:
          hourlyLeaveMins += Math.max(0, r.leaveMinutes);
          break;
        case RecordType.AUTHORIZED_ABSENCE:
        case RecordType.UNAUTHORIZED_ABSENCE:
          absenceDates.add(r.date.key);
          break;
        case RecordType.BUSINESS_TRIP:
          tripDates.add(r.date.key);
          break;
      }
    }

    const sorted = [...records].sort((a, b) => {
      const cmp = a.date.compareTo(b.date);
      return cmp !== 0 ? cmp : a.id - b.id;
    });

    return {
      label,
      totalWorkMinutes: totalWork,
      totalOvertimeMinutes: totalOvertime,
      totalShortageMinutes: totalShortage,
      totalLatenessMinutes: totalLateness,
      attendanceDays: workDates.size,
      absenceDays: absenceDates.size,
      leaveDays: leaveDates.size,
      hourlyLeaveMinutes: hourlyLeaveMins,
      businessTripDays: tripDates.size,
      records: sorted,
    };
  },

  summarizeWeeklyForMonth(
    year: number,
    month: number,
    records: AttendanceRecord[],
    settings: WorkSettings
  ): PeriodStatsSummary[] {
    const daysInMonth = JalaliDate.daysInMonth(year, month);
    const ranges: Array<[number, number]> = [
      [1, 7],
      [8, 14],
      [15, 21],
      [22, 28],
    ];
    if (daysInMonth >= 29) {
      ranges.push([29, daysInMonth]);
    }

    return ranges.map(([start, end], idx) => {
      const weekRecords = records.filter((r) => r.date.day >= start && r.date.day <= end);
      const label = `هفته ${PersianFormatters.toPersianDigits(idx + 1)} (${PersianFormatters.toPersianDigits(start)} تا ${PersianFormatters.toPersianDigits(end)})`;
      return this.summarizePeriod(label, weekRecords, settings);
    });
  },

  dailyTrendForMonth(
    year: number,
    month: number,
    records: AttendanceRecord[],
    settings: WorkSettings
  ): DailyTrendPoint[] {
    const daysInMonth = JalaliDate.daysInMonth(year, month);
    const byDay = new Map<number, AttendanceRecord[]>();
    for (const r of records) {
      const list = byDay.get(r.date.day) ?? [];
      list.push(r);
      byDay.set(r.date.day, list);
    }

    const out: DailyTrendPoint[] = [];
    for (let day = 1; day <= daysInMonth; day++) {
      const dayRecords = byDay.get(day) ?? [];
      let work = 0;
      let ot = 0;
      let sh = 0;
      let late = 0;
      for (const r of dayRecords) {
        if (r.recordType === RecordType.WORK) {
          work += Math.max(0, r.netMinutes);
          ot += Math.max(0, r.overtimeMinutes);
          sh += Math.max(0, r.shortageMinutes);
          late += this.calculateLatenessMinutes(r, settings);
        }
      }
      out.push({
        day,
        workMinutes: work,
        overtimeMinutes: ot,
        shortageMinutes: sh,
        latenessMinutes: late,
      });
    }
    return out;
  },

  remainingAnnualLeaveDays(yearRecords: AttendanceRecord[], settings: WorkSettings): number {
    const fullDaysUsed = new Set(
      yearRecords
        .filter((r) => r.recordType === RecordType.ANNUAL_LEAVE)
        .map((r) => r.date.key)
    ).size;
    return Math.max(0, settings.annualLeaveQuotaDays - fullDaysUsed);
  },
};
