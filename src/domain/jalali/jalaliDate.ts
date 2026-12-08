export enum JalaliDateFormat {
  NUMERIC_SLASH = 'NUMERIC_SLASH',
  FULL_TEXT = 'FULL_TEXT',
  WEEKDAY_FULL = 'WEEKDAY_FULL',
}

export const JALALI_DATE_FORMAT_META: Record<
  JalaliDateFormat,
  { label: string; example: string }
> = {
  [JalaliDateFormat.NUMERIC_SLASH]: { label: 'عددی با اسلش', example: '۱۴۰۵/۰۹/۱۶' },
  [JalaliDateFormat.FULL_TEXT]: { label: 'متنی کامل', example: '۱۶ آذر ۱۴۰۵' },
  [JalaliDateFormat.WEEKDAY_FULL]: {
    label: 'نام روز و تاریخ کامل',
    example: 'دوشنبه، ۱۶ آذر ۱۴۰۵',
  },
};

export const JALALI_MONTH_NAMES = [
  'فروردین',
  'اردیبهشت',
  'خرداد',
  'تیر',
  'مرداد',
  'شهریور',
  'مهر',
  'آبان',
  'آذر',
  'دی',
  'بهمن',
  'اسفند',
] as const;

export const JALALI_WEEKDAY_NAMES = [
  'شنبه',
  'یکشنبه',
  'دوشنبه',
  'سه‌شنبه',
  'چهارشنبه',
  'پنج‌شنبه',
  'جمعه',
] as const;

export const JALALI_WEEKDAY_SHORT_NAMES = ['ش', 'ی', 'د', 'س', 'چ', 'پ', 'ج'] as const;

const BREAKS = [
  -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
  1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
];

const PERSIAN_DIGITS = ['۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹'];

export const PersianFormatters = {
  toPersianDigits(input: string | number): string {
    const str = String(input);
    let out = '';
    for (let i = 0; i < str.length; i++) {
      const ch = str[i];
      if (ch >= '0' && ch <= '9') {
        out += PERSIAN_DIGITS[ch.charCodeAt(0) - 48];
      } else {
        out += ch;
      }
    }
    return out;
  },

  toLatinDigits(input: string): string {
    let out = '';
    for (let i = 0; i < input.length; i++) {
      const code = input.charCodeAt(i);
      if (code >= 0x06f0 && code <= 0x06f9) {
        out += String.fromCharCode(48 + (code - 0x06f0));
      } else if (code >= 0x0660 && code <= 0x0669) {
        out += String.fromCharCode(48 + (code - 0x0660));
      } else {
        out += input[i];
      }
    }
    return out;
  },

  formatTimeOfDay(totalMinutes: number): string {
    const normalized = ((Math.trunc(totalMinutes) % 1440) + 1440) % 1440;
    const h = Math.floor(normalized / 60);
    const m = normalized % 60;
    return this.toPersianDigits(`${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`);
  },

  formatDurationCompact(totalMinutes: number): string {
    const safe = Math.max(0, Math.trunc(totalMinutes));
    const h = Math.floor(safe / 60);
    const m = safe % 60;
    return this.toPersianDigits(`${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`);
  },

  formatDurationWords(totalMinutes: number): string {
    const safe = Math.max(0, Math.trunc(totalMinutes));
    const h = Math.floor(safe / 60);
    const m = safe % 60;
    if (h === 0 && m === 0) return '۰ ساعت';
    if (h > 0 && m === 0) return `${this.toPersianDigits(h)} ساعت`;
    if (h === 0) return `${this.toPersianDigits(m)} دقیقه`;
    return `${this.toPersianDigits(h)} ساعت و ${this.toPersianDigits(m)} دقیقه`;
  },

  formatDecimalDays(days: number): string {
    const rounded = Math.trunc(days * 10);
    if (rounded % 10 === 0) {
      return this.toPersianDigits(Math.trunc(rounded / 10));
    }
    return this.toPersianDigits(days.toFixed(1).replace('.', '٫'));
  },
};

function div(a: number, b: number): number {
  return Math.trunc(a / b);
}

function jalCal(jy: number): { leap: number; gy: number; march: number } {
  const gy = jy + 621;
  let leapJ = -14;
  let jp = BREAKS[0];
  let jump = 0;

  for (let i = 1; i < BREAKS.length; i++) {
    const jm = BREAKS[i];
    jump = jm - jp;
    if (jy < jm) break;
    leapJ += div(jump, 33) * 8 + div(jump % 33, 4);
    jp = jm;
  }

  let n = jy - jp;
  leapJ += div(n, 33) * 8 + div((n % 33) + 3, 4);
  if (jump % 33 === 4 && jump - n === 4) {
    leapJ += 1;
  }

  const leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150;
  const march = 20 + leapJ - leapG;

  if (jump - n < 6) {
    n = n - jump + div(jump + 4, 33) * 33;
  }
  let leap = (((n + 1) % 33) - 1) % 4;
  if (leap === -1) leap = 4;

  return { leap, gy, march };
}

export function gregorianToJulianDay(year: number, month: number, day: number): number {
  const a = div(14 - month, 12);
  const y = year + 4800 - a;
  const m = month + 12 * a - 3;
  return (
    day +
    div(153 * m + 2, 5) +
    365 * y +
    div(y, 4) -
    div(y, 100) +
    div(y, 400) -
    32045
  );
}

export function julianDayToGregorian(jdn: number): [number, number, number] {
  const a = jdn + 32044;
  const b = div(4 * a + 3, 146097);
  const c = a - div(146097 * b, 4);
  const d = div(4 * c + 3, 1461);
  const e = c - div(1461 * d, 4);
  const m = div(5 * e + 2, 153);
  const day = e - div(153 * m + 2, 5) + 1;
  const month = m + 3 - 12 * div(m, 10);
  const year = 100 * b + d - 4800 + div(m, 10);
  return [year, month, day];
}

export class JalaliDate {
  readonly year: number;
  readonly month: number;
  readonly day: number;

  constructor(year: number, month: number, day: number) {
    if (month < 1 || month > 12) {
      throw new Error(`Invalid Jalali month: ${month}`);
    }
    const maxDays = JalaliDate.daysInMonth(year, month);
    if (day < 1 || day > maxDays) {
      throw new Error(`Invalid Jalali day ${day} for ${year}/${month}`);
    }
    this.year = year;
    this.month = month;
    this.day = day;
  }

  get key(): string {
    return `${String(this.year).padStart(4, '0')}-${String(this.month).padStart(2, '0')}-${String(this.day).padStart(2, '0')}`;
  }

  get monthName(): string {
    return JALALI_MONTH_NAMES[this.month - 1];
  }

  /**
   * Returns Persian weekday index: 0 = Saturday (شنبه) ... 6 = Friday (جمعه)
   */
  persianDayOfWeek(): number {
    const jdn = this.toJulianDayNumber();
    return (((jdn + 2) % 7) + 7) % 7;
  }

  weekdayName(): string {
    return JALALI_WEEKDAY_NAMES[this.persianDayOfWeek()];
  }

  weekdayShortName(): string {
    return JALALI_WEEKDAY_SHORT_NAMES[this.persianDayOfWeek()];
  }

  format(format: JalaliDateFormat = JalaliDateFormat.NUMERIC_SLASH): string {
    const y = PersianFormatters.toPersianDigits(String(this.year).padStart(4, '0'));
    const m = PersianFormatters.toPersianDigits(String(this.month).padStart(2, '0'));
    const d = PersianFormatters.toPersianDigits(String(this.day).padStart(2, '0'));
    const dayNoPad = PersianFormatters.toPersianDigits(String(this.day));
    switch (format) {
      case JalaliDateFormat.NUMERIC_SLASH:
        return `${y}/${m}/${d}`;
      case JalaliDateFormat.FULL_TEXT:
        return `${dayNoPad} ${this.monthName} ${y}`;
      case JalaliDateFormat.WEEKDAY_FULL:
        return `${this.weekdayName()}، ${dayNoPad} ${this.monthName} ${y}`;
    }
  }

  plusDays(days: number): JalaliDate {
    return JalaliDate.fromJulianDayNumber(this.toJulianDayNumber() + days);
  }

  plusMonths(months: number): JalaliDate {
    const totalMonths = this.year * 12 + (this.month - 1) + months;
    const newYear = Math.floor(totalMonths / 12);
    const newMonth = (((totalMonths % 12) + 12) % 12) + 1;
    const clampedDay = Math.min(this.day, JalaliDate.daysInMonth(newYear, newMonth));
    return new JalaliDate(newYear, newMonth, clampedDay);
  }

  toJulianDayNumber(): number {
    const { gy, march } = jalCal(this.year);
    return (
      gregorianToJulianDay(gy, 3, march) +
      (this.month - 1) * 31 -
      div(this.month, 7) * (this.month - 7) +
      this.day -
      1
    );
  }

  toGregorianTriple(): [number, number, number] {
    return julianDayToGregorian(this.toJulianDayNumber());
  }

  compareTo(other: JalaliDate): number {
    if (this.year !== other.year) return this.year - other.year;
    if (this.month !== other.month) return this.month - other.month;
    return this.day - other.day;
  }

  equals(other: JalaliDate | null | undefined): boolean {
    if (!other) return false;
    return this.year === other.year && this.month === other.month && this.day === other.day;
  }

  static isLeapYear(year: number): boolean {
    return jalCal(year).leap === 0;
  }

  static daysInMonth(year: number, month: number): number {
    if (month >= 1 && month <= 6) return 31;
    if (month >= 7 && month <= 11) return 30;
    if (month === 12) return JalaliDate.isLeapYear(year) ? 30 : 29;
    throw new Error(`Invalid Jalali month: ${month}`);
  }

  static fromGregorian(gYear: number, gMonth: number, gDay: number): JalaliDate {
    const jdn = gregorianToJulianDay(gYear, gMonth, gDay);
    return JalaliDate.fromJulianDayNumber(jdn);
  }

  static fromJulianDayNumber(jdn: number): JalaliDate {
    const [gy] = julianDayToGregorian(jdn);
    let jy = gy - 621;
    const { leap, march } = jalCal(jy);
    const jdn1f = gregorianToJulianDay(gy, 3, march);
    let k = jdn - jdn1f;

    if (k >= 0) {
      if (k <= 185) {
        const jm = 1 + div(k, 31);
        const jd = (k % 31) + 1;
        return new JalaliDate(jy, jm, jd);
      } else {
        k -= 186;
      }
    } else {
      jy -= 1;
      k += 179;
      if (leap === 1) k += 1;
    }
    const jm = 7 + div(k, 30);
    const jd = (k % 30) + 1;
    return new JalaliDate(jy, jm, jd);
  }

  static today(): JalaliDate {
    const now = new Date();
    return JalaliDate.fromGregorian(now.getFullYear(), now.getMonth() + 1, now.getDate());
  }

  static parseKey(key: string): JalaliDate | null {
    const parts = key.trim().split('-');
    if (parts.length !== 3) return null;
    const y = Number.parseInt(parts[0], 10);
    const m = Number.parseInt(parts[1], 10);
    const d = Number.parseInt(parts[2], 10);
    if (!Number.isFinite(y) || !Number.isFinite(m) || !Number.isFinite(d)) return null;
    try {
      return new JalaliDate(y, m, d);
    } catch {
      return null;
    }
  }
}
