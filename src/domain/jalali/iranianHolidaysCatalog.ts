import { JalaliDate } from './jalaliDate';

export enum OccasionCategory {
  OFFICIAL_SOLAR_HOLIDAY = 'OFFICIAL_SOLAR_HOLIDAY',
  OFFICIAL_LUNAR_HOLIDAY = 'OFFICIAL_LUNAR_HOLIDAY',
  NATIONAL_CULTURAL_OCCASION = 'NATIONAL_CULTURAL_OCCASION',
  RELIGIOUS_OCCASION = 'RELIGIOUS_OCCASION',
  USER_CUSTOM_HOLIDAY = 'USER_CUSTOM_HOLIDAY',
}

export const OCCASION_CATEGORY_LABELS: Record<OccasionCategory, string> = {
  [OccasionCategory.OFFICIAL_SOLAR_HOLIDAY]: 'تعطیل رسمی (تقویم شمسی)',
  [OccasionCategory.OFFICIAL_LUNAR_HOLIDAY]: 'تعطیل رسمی (مناسبت قمری)',
  [OccasionCategory.NATIONAL_CULTURAL_OCCASION]: 'مناسبت ملی و فرهنگی',
  [OccasionCategory.RELIGIOUS_OCCASION]: 'مناسبت مذهبی',
  [OccasionCategory.USER_CUSTOM_HOLIDAY]: 'تعطیل ثبت‌شده توسط شما',
};

export interface CalendarOccasion {
  title: string;
  category: OccasionCategory;
  isPublicHoliday: boolean;
  isLunarCalendarDerived: boolean;
}

export interface DayHolidayStatus {
  date: JalaliDate;
  isFriday: boolean;
  isOfficialHoliday: boolean;
  isCustomHoliday: boolean;
  occasions: CalendarOccasion[];
  isHolidayOverall: boolean;
}

interface FixedSolarEntry {
  month: number;
  day: number;
  title: string;
  isPublicHoliday: boolean;
}

interface FixedLunarEntry {
  month: number;
  day: number;
  title: string;
  isPublicHoliday: boolean;
}

const FIXED_SOLAR_ENTRIES: FixedSolarEntry[] = [
  { month: 1, day: 1, title: 'جشن نوروز (آغاز سال نو)', isPublicHoliday: true },
  { month: 1, day: 2, title: 'عید نوروز', isPublicHoliday: true },
  { month: 1, day: 3, title: 'عید نوروز', isPublicHoliday: true },
  { month: 1, day: 4, title: 'عید نوروز', isPublicHoliday: true },
  { month: 1, day: 12, title: 'روز جمهوری اسلامی ایران', isPublicHoliday: true },
  { month: 1, day: 13, title: 'روز طبیعت (سیزده‌بدر)', isPublicHoliday: true },
  { month: 3, day: 14, title: 'رحلت حضرت امام خمینی (ره)', isPublicHoliday: true },
  { month: 3, day: 15, title: 'قیام خونین ۱۵ خرداد', isPublicHoliday: true },
  { month: 11, day: 22, title: 'پیروزی انقلاب اسلامی ایران', isPublicHoliday: true },
  { month: 12, day: 29, title: 'روز ملی شدن صنعت نفت ایران', isPublicHoliday: true },

  { month: 1, day: 6, title: 'زادروز اشوزرتشت / روز امید', isPublicHoliday: false },
  { month: 2, day: 10, title: 'روز ملی خلیج فارس', isPublicHoliday: false },
  {
    month: 2,
    day: 25,
    title: 'روز بزرگداشت حکیم ابوالقاسم فردوسی و پاسداشت زبان فارسی',
    isPublicHoliday: false,
  },
  { month: 7, day: 1, title: 'آغاز پاییز / جشن مهرگان', isPublicHoliday: false },
  { month: 9, day: 16, title: 'روز دانشجو', isPublicHoliday: false },
  { month: 9, day: 30, title: 'شب یلدا (چله)', isPublicHoliday: false },
  { month: 11, day: 10, title: 'جشن سده', isPublicHoliday: false },
  {
    month: 12,
    day: 5,
    title: 'روز مهندس / بزرگداشت خواجه نصیرالدین طوسی',
    isPublicHoliday: false,
  },
];

const FIXED_LUNAR_ENTRIES: FixedLunarEntry[] = [
  { month: 1, day: 9, title: 'تاسوعای حسینی', isPublicHoliday: true },
  { month: 1, day: 10, title: 'عاشورای حسینی', isPublicHoliday: true },
  { month: 2, day: 20, title: 'اربعین حسینی', isPublicHoliday: true },
  {
    month: 2,
    day: 28,
    title: 'رحلت حضرت رسول اکرم (ص) و شهادت امام حسن مجتبی (ع)',
    isPublicHoliday: true,
  },
  {
    month: 2,
    day: 30,
    title: 'شهادت امام رضا (ع) (در ماه ۳۰ روزه صفر)',
    isPublicHoliday: true,
  },
  { month: 3, day: 8, title: 'شهادت امام حسن عسکری (ع)', isPublicHoliday: true },
  {
    month: 3,
    day: 17,
    title: 'میلاد حضرت رسول اکرم (ص) و امام جعفر صادق (ع)',
    isPublicHoliday: true,
  },
  { month: 6, day: 3, title: 'شهادت حضرت فاطمه زهرا (س)', isPublicHoliday: true },
  { month: 7, day: 13, title: 'ولادت امام علی (ع) و روز پدر', isPublicHoliday: true },
  { month: 7, day: 27, title: 'مبعث حضرت رسول اکرم (ص)', isPublicHoliday: true },
  { month: 8, day: 15, title: 'ولادت حضرت مهدی (عج) / نیمه شعبان', isPublicHoliday: true },
  { month: 9, day: 21, title: 'شهادت حضرت علی (ع)', isPublicHoliday: true },
  { month: 10, day: 1, title: 'عید سعید فطر', isPublicHoliday: true },
  { month: 10, day: 2, title: 'تعطیل عید سعید فطر', isPublicHoliday: true },
  { month: 10, day: 25, title: 'شهادت امام جعفر صادق (ع)', isPublicHoliday: true },
  { month: 12, day: 10, title: 'عید سعید قربان', isPublicHoliday: true },
  { month: 12, day: 18, title: 'عید سعید غدیر خم', isPublicHoliday: true },
];

function isIslamicLeapYear(year: number): boolean {
  return (11 * year + 14) % 30 < 11;
}

function islamicMonthDays(year: number, month: number): number {
  if (month === 12 && isIslamicLeapYear(year)) return 30;
  return month % 2 === 1 ? 30 : 29;
}

export function julianDayToIslamic(jdn: number): [number, number, number] {
  const l = jdn - 1948440 + 10632;
  const n = Math.trunc((l - 1) / 10631);
  const l1 = l - 10631 * n + 354;
  const j =
    Math.trunc((10985 - l1) / 5316) * Math.trunc((50 * l1) / 17719) +
    Math.trunc(l1 / 5670) * Math.trunc((43 * l1) / 15238);
  const l2 =
    l1 -
    Math.trunc((30 - j) / 15) * Math.trunc((17719 * j) / 50) -
    Math.trunc(j / 16) * Math.trunc((15238 * j) / 43) +
    29;
  const month = Math.trunc((24 * l2) / 709);
  const day = l2 - Math.trunc((709 * month) / 24);
  const year = 30 * n + j - 30;
  return [year, month, day];
}

export const IranianHolidaysCatalog = {
  evaluateDay(date: JalaliDate, customHolidayTitle: string | null): DayHolidayStatus {
    const occasions: CalendarOccasion[] = [];

    for (const entry of FIXED_SOLAR_ENTRIES) {
      if (entry.month === date.month && entry.day === date.day) {
        occasions.push({
          title: entry.title,
          category: entry.isPublicHoliday
            ? OccasionCategory.OFFICIAL_SOLAR_HOLIDAY
            : OccasionCategory.NATIONAL_CULTURAL_OCCASION,
          isPublicHoliday: entry.isPublicHoliday,
          isLunarCalendarDerived: false,
        });
      }
    }

    const [lYear, lMonth, lDay] = julianDayToIslamic(date.toJulianDayNumber());
    const lunarMonthDays = islamicMonthDays(lYear, lMonth);
    for (const entry of FIXED_LUNAR_ENTRIES) {
      const matched =
        (entry.month === lMonth && entry.day === lDay) ||
        (entry.month === 2 &&
          entry.day === 30 &&
          lMonth === 2 &&
          lunarMonthDays === 29 &&
          lDay === 29);
      if (matched) {
        occasions.push({
          title: entry.title,
          category: entry.isPublicHoliday
            ? OccasionCategory.OFFICIAL_LUNAR_HOLIDAY
            : OccasionCategory.RELIGIOUS_OCCASION,
          isPublicHoliday: entry.isPublicHoliday,
          isLunarCalendarDerived: true,
        });
      }
    }

    if (customHolidayTitle !== null) {
      occasions.push({
        title: customHolidayTitle,
        category: OccasionCategory.USER_CUSTOM_HOLIDAY,
        isPublicHoliday: true,
        isLunarCalendarDerived: false,
      });
    }

    const isFriday = date.persianDayOfWeek() === 6;
    const isOfficialHoliday = occasions.some((o) => o.isPublicHoliday);
    const isCustomHoliday = customHolidayTitle !== null;

    return {
      date,
      isFriday,
      isOfficialHoliday,
      isCustomHoliday,
      occasions,
      isHolidayOverall: isOfficialHoliday || isCustomHoliday,
    };
  },
};
