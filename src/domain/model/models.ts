import { JalaliDate, JalaliDateFormat } from '../jalali/jalaliDate';

export const APP_VERSION_NAME = '1.1.0';
export const APP_VERSION_CODE = 3;

export enum ThemeMode {
  SYSTEM = 'SYSTEM',
  LIGHT = 'LIGHT',
  DARK = 'DARK',
}

export const THEME_MODE_LABELS: Record<ThemeMode, string> = {
  [ThemeMode.SYSTEM]: 'خودکار سیستم',
  [ThemeMode.LIGHT]: 'روشن',
  [ThemeMode.DARK]: 'تیره',
};

export enum AppThemeOption {
  CLASSIC_NAVY_TURQUOISE = 'CLASSIC_NAVY_TURQUOISE',
  PRO_BLUE = 'PRO_BLUE',
  PRO_MODERN_DARK = 'PRO_MODERN_DARK',
  PRO_ELEGANT_PURPLE = 'PRO_ELEGANT_PURPLE',
}

export const APP_THEME_META: Record<
  AppThemeOption,
  { titleFa: string; descriptionFa: string; requiresPro: boolean }
> = {
  [AppThemeOption.CLASSIC_NAVY_TURQUOISE]: {
    titleFa: 'کاربان کلاسیک (سرمه‌ای و فیروزه‌ای)',
    descriptionFa: 'پوسته پیش‌فرض نسخه رایگان با پشتیبانی از حالت روشن، تیره و سیستم',
    requiresPro: false,
  },
  [AppThemeOption.PRO_BLUE]: {
    titleFa: 'آبی حرفه‌ای',
    descriptionFa: 'طراحی روشن، شفاف و اداری با طیف آبی مدرن و کنتراست بالا',
    requiresPro: true,
  },
  [AppThemeOption.PRO_MODERN_DARK]: {
    titleFa: 'تیره مدرن',
    descriptionFa: 'پس‌زمینه تیره چشم‌نواز با کارت‌های برجسته و نمودارهای درخشان',
    requiresPro: true,
  },
  [AppThemeOption.PRO_ELEGANT_PURPLE]: {
    titleFa: 'بنفش شیک',
    descriptionFa: 'پالت بنفش و یاسی مدرن با هماهنگی کامل کارت‌ها، دکمه‌ها و نمودارها',
    requiresPro: true,
  },
};

export enum AppearanceCornerStyle {
  ROUNDED = 'ROUNDED',
  SOFT_PILL = 'SOFT_PILL',
  SHARP = 'SHARP',
}

export const CORNER_STYLE_META: Record<
  AppearanceCornerStyle,
  { titleFa: string; cardCornerPx: number; buttonCornerPx: number }
> = {
  [AppearanceCornerStyle.ROUNDED]: { titleFa: 'گرد استاندارد', cardCornerPx: 20, buttonCornerPx: 14 },
  [AppearanceCornerStyle.SOFT_PILL]: { titleFa: 'نرم و کپسولی', cardCornerPx: 26, buttonCornerPx: 20 },
  [AppearanceCornerStyle.SHARP]: { titleFa: 'زاویه‌دار اداری', cardCornerPx: 10, buttonCornerPx: 8 },
};

export enum ProFeature {
  THREE_PRO_THEMES = 'THREE_PRO_THEMES',
  APPEARANCE_CUSTOMIZATION = 'APPEARANCE_CUSTOMIZATION',
  CUSTOM_STORAGE_MUSIC = 'CUSTOM_STORAGE_MUSIC',
  ADVANCED_MULTI_ALARMS = 'ADVANCED_MULTI_ALARMS',
  PRO_DASHBOARD = 'PRO_DASHBOARD',
  DAILY_WEEKLY_MONTHLY_STATS = 'DAILY_WEEKLY_MONTHLY_STATS',
  ADVANCED_REPORTS = 'ADVANCED_REPORTS',
  PDF_EXPORT = 'PDF_EXPORT',
  EXCEL_EXPORT = 'EXCEL_EXPORT',
  IMPORT_REPORTS_AND_BACKUPS = 'IMPORT_REPORTS_AND_BACKUPS',
  FULL_BACKUP_RESTORE = 'FULL_BACKUP_RESTORE',
  APP_LOCK_PIN = 'APP_LOCK_PIN',
  APP_LOCK_BIOMETRIC = 'APP_LOCK_BIOMETRIC',
}

export const PRO_FEATURES_LIST: Array<{
  feature: ProFeature;
  titleFa: string;
  descriptionFa: string;
}> = [
  {
    feature: ProFeature.THREE_PRO_THEMES,
    titleFa: 'سه پوسته کامل حرفه‌ای',
    descriptionFa: 'پوسته‌های آبی حرفه‌ای، تیره مدرن و بنفش شیک',
  },
  {
    feature: ProFeature.APPEARANCE_CUSTOMIZATION,
    titleFa: 'شخصی‌سازی پیشرفته ظاهر',
    descriptionFa: 'تغییر انحنای کارت‌ها و فشردگی نمایش عناصر',
  },
  {
    feature: ProFeature.CUSTOM_STORAGE_MUSIC,
    titleFa: 'انتخاب موسیقی از حافظه دستگاه',
    descriptionFa: 'انتخاب فایل صوتی دلخواه با پخش، توقف و شروع خودکار',
  },
  {
    feature: ProFeature.ADVANCED_MULTI_ALARMS,
    titleFa: 'زنگ‌ها و هشدارهای متعدد پیشرفته',
    descriptionFa: 'ایجاد چندین یادآور با نام، روزها و صدای اختصاصی',
  },
  {
    feature: ProFeature.PRO_DASHBOARD,
    titleFa: 'داشبورد حرفه‌ای',
    descriptionFa: 'نمای تحلیلی جامع همراه با شاخص‌های عملکرد',
  },
  {
    feature: ProFeature.DAILY_WEEKLY_MONTHLY_STATS,
    titleFa: 'آمار روزانه، هفتگی و ماهانه',
    descriptionFa: 'نمودارها و تحلیل روند کارکرد، اضافه‌کاری و تاخیر',
  },
  {
    feature: ProFeature.ADVANCED_REPORTS,
    titleFa: 'گزارش‌های پیشرفته حضور و غیاب',
    descriptionFa: 'تحلیل تاخیر ورود، کسری کار و سوابق کامل',
  },
  {
    feature: ProFeature.PDF_EXPORT,
    titleFa: 'خروجی PDF فارسی',
    descriptionFa: 'ساخت فایل PDF رسمی و آماده چاپ از گزارش‌ها',
  },
  {
    feature: ProFeature.EXCEL_EXPORT,
    titleFa: 'خروجی سازگار با اکسل',
    descriptionFa: 'ساخت فایل جدولی سازگار با Microsoft Excel',
  },
  {
    feature: ProFeature.IMPORT_REPORTS_AND_BACKUPS,
    titleFa: 'وارد کردن گزارش‌ها و پشتیبان‌ها',
    descriptionFa: 'خواندن فایل‌های پشتیبان و گزارش از حافظه دستگاه',
  },
  {
    feature: ProFeature.FULL_BACKUP_RESTORE,
    titleFa: 'پشتیبان‌گیری و بازیابی کامل',
    descriptionFa: 'انتقال امن تمام رکوردها، تعطیلات و تنظیمات',
  },
  {
    feature: ProFeature.APP_LOCK_PIN,
    titleFa: 'قفل برنامه با پین اختصاصی',
    descriptionFa: 'محافظت از اطلاعات شخصی با کد پین و قفل خودکار',
  },
  {
    feature: ProFeature.APP_LOCK_BIOMETRIC,
    titleFa: 'ورود با اثر انگشت / بیومتریک',
    descriptionFa: 'بازگشایی سریع و امن در دستگاه‌های پشتیبانی‌شده',
  },
];

export interface ProEntitlement {
  isProUnlocked: boolean;
  productId: string;
  orderId: string;
  purchaseToken: string;
  purchasedAtMillis: number;
  source: string;
  verificationDigest: string;
}

export const DEFAULT_PRO_ENTITLEMENT: ProEntitlement = {
  isProUnlocked: false,
  productId: '',
  orderId: '',
  purchaseToken: '',
  purchasedAtMillis: 0,
  source: '',
  verificationDigest: '',
};

export enum AlertSoundOption {
  SOFT_CHIME = 'SOFT_CHIME',
  ADHAN_CHIME = 'ADHAN_CHIME',
  SYSTEM_DEFAULT = 'SYSTEM_DEFAULT',
  SILENT = 'SILENT',
}

export const ALERT_SOUND_LABELS: Record<AlertSoundOption, string> = {
  [AlertSoundOption.SOFT_CHIME]: 'آوای ملایم',
  [AlertSoundOption.ADHAN_CHIME]: 'ندای آرام معنوی',
  [AlertSoundOption.SYSTEM_DEFAULT]: 'صدای اعلان سیستم',
  [AlertSoundOption.SILENT]: 'بی‌صدا',
};

export interface CustomAlarm {
  id: number;
  label: string;
  minutesOfDay: number;
  activeWeekdays: number[];
  isEnabled: boolean;
  sound: AlertSoundOption;
  volume: number;
  createdAt: number;
}

export interface AppLockSettings {
  isEnabled: boolean;
  pinHash: string;
  pinSalt: string;
  recoveryHash: string;
  recoverySalt: string;
  biometricEnabled: boolean;
  lockTimeoutSeconds: number;
}

export function hasPinConfigured(lock: AppLockSettings): boolean {
  return lock.pinHash.trim().length > 0 && lock.pinSalt.trim().length > 0;
}

export interface UpdateSettings {
  lastCheckMillis: number;
  dismissedVersionCode: number;
}

export enum PrayerCalculationMethod {
  TEHRAN = 'TEHRAN',
  QOM_JAFARI = 'QOM_JAFARI',
  MWL = 'MWL',
  ISNA = 'ISNA',
}

export const PRAYER_METHOD_META: Record<
  PrayerCalculationMethod,
  { titleFa: string; descriptionFa: string; fajrAngle: number; maghribAngle: number | null }
> = {
  [PrayerCalculationMethod.TEHRAN]: {
    titleFa: 'مؤسسه ژئوفیزیک دانشگاه تهران',
    descriptionFa: 'روش رسمی رایج در ایران (زاویه فجر ۱۷٫۷° و مغرب ۴٫۵°)',
    fajrAngle: 17.7,
    maghribAngle: 4.5,
  },
  [PrayerCalculationMethod.QOM_JAFARI]: {
    titleFa: 'مرکز تحقیقات لوا (قم)',
    descriptionFa: 'روش فقه جعفری (زاویه فجر ۱۶° و مغرب ۴°)',
    fajrAngle: 16.0,
    maghribAngle: 4.0,
  },
  [PrayerCalculationMethod.MWL]: {
    titleFa: 'اتحادیه جهانی اسلام (MWL)',
    descriptionFa: 'زاویه فجر ۱۸° و مغرب هم‌زمان با غروب آفتاب',
    fajrAngle: 18.0,
    maghribAngle: null,
  },
  [PrayerCalculationMethod.ISNA]: {
    titleFa: 'انجمن اسلامی آمریکای شمالی (ISNA)',
    descriptionFa: 'زاویه فجر ۱۵° و مغرب هم‌زمان با غروب آفتاب',
    fajrAngle: 15.0,
    maghribAngle: null,
  },
};

export enum PrayerKey {
  FAJR = 'FAJR',
  SUNRISE = 'SUNRISE',
  DHUHR = 'DHUHR',
  SUNSET = 'SUNSET',
  MAGHRIB = 'MAGHRIB',
}

export const PRAYER_KEY_LABELS: Record<PrayerKey, string> = {
  [PrayerKey.FAJR]: 'اذان صبح',
  [PrayerKey.SUNRISE]: 'طلوع آفتاب',
  [PrayerKey.DHUHR]: 'اذان ظهر',
  [PrayerKey.SUNSET]: 'غروب آفتاب',
  [PrayerKey.MAGHRIB]: 'اذان مغرب',
};

export interface PrayerCity {
  id: string;
  nameFa: string;
  provinceFa: string;
  latitude: number;
  longitude: number;
}

export function prayerCityFullName(city: PrayerCity): string {
  return city.provinceFa.trim() ? `${city.nameFa}، ${city.provinceFa}` : city.nameFa;
}

export interface DailyPrayerTimes {
  dateKey: string;
  cityId: string;
  cityName: string;
  method: PrayerCalculationMethod;
  fajrMinutes: number;
  sunriseMinutes: number;
  dhuhrMinutes: number;
  sunsetMinutes: number;
  maghribMinutes: number;
  isFromCache?: boolean;
}

export function getPrayerMinutes(pt: DailyPrayerTimes, key: PrayerKey): number {
  switch (key) {
    case PrayerKey.FAJR:
      return pt.fajrMinutes;
    case PrayerKey.SUNRISE:
      return pt.sunriseMinutes;
    case PrayerKey.DHUHR:
      return pt.dhuhrMinutes;
    case PrayerKey.SUNSET:
      return pt.sunsetMinutes;
    case PrayerKey.MAGHRIB:
      return pt.maghribMinutes;
  }
}

export enum RecordType {
  WORK = 'WORK',
  ANNUAL_LEAVE = 'ANNUAL_LEAVE',
  MEDICAL_LEAVE = 'MEDICAL_LEAVE',
  HOURLY_LEAVE = 'HOURLY_LEAVE',
  AUTHORIZED_ABSENCE = 'AUTHORIZED_ABSENCE',
  UNAUTHORIZED_ABSENCE = 'UNAUTHORIZED_ABSENCE',
  BUSINESS_TRIP = 'BUSINESS_TRIP',
}

export const RECORD_TYPE_META: Record<
  RecordType,
  {
    titleFa: string;
    shortLabelFa: string;
    countsAsWorkHours: boolean;
    countsAsAbsenceDay: boolean;
    isLeaveType: boolean;
  }
> = {
  [RecordType.WORK]: {
    titleFa: 'حضور کاری',
    shortLabelFa: 'حضور',
    countsAsWorkHours: true,
    countsAsAbsenceDay: false,
    isLeaveType: false,
  },
  [RecordType.ANNUAL_LEAVE]: {
    titleFa: 'مرخصی استحقاقی',
    shortLabelFa: 'استحقاقی',
    countsAsWorkHours: false,
    countsAsAbsenceDay: false,
    isLeaveType: true,
  },
  [RecordType.MEDICAL_LEAVE]: {
    titleFa: 'مرخصی استعلاجی',
    shortLabelFa: 'استعلاجی',
    countsAsWorkHours: false,
    countsAsAbsenceDay: false,
    isLeaveType: true,
  },
  [RecordType.HOURLY_LEAVE]: {
    titleFa: 'مرخصی ساعتی',
    shortLabelFa: 'ساعتی',
    countsAsWorkHours: false,
    countsAsAbsenceDay: false,
    isLeaveType: true,
  },
  [RecordType.AUTHORIZED_ABSENCE]: {
    titleFa: 'غیبت موجه',
    shortLabelFa: 'غیبت موجه',
    countsAsWorkHours: false,
    countsAsAbsenceDay: true,
    isLeaveType: false,
  },
  [RecordType.UNAUTHORIZED_ABSENCE]: {
    titleFa: 'غیبت غیرموجه',
    shortLabelFa: 'غیبت غیرموجه',
    countsAsWorkHours: false,
    countsAsAbsenceDay: true,
    isLeaveType: false,
  },
  [RecordType.BUSINESS_TRIP]: {
    titleFa: 'ماموریت کاری',
    shortLabelFa: 'ماموریت',
    countsAsWorkHours: false,
    countsAsAbsenceDay: false,
    isLeaveType: false,
  },
};

export enum OvertimeRule {
  STANDARD_EXCESS = 'STANDARD_EXCESS',
  THRESHOLD_EXCESS = 'THRESHOLD_EXCESS',
  MANUAL_ONLY = 'MANUAL_ONLY',
}

export const OVERTIME_RULE_META: Record<
  OvertimeRule,
  { titleFa: string; descriptionFa: string }
> = {
  [OvertimeRule.STANDARD_EXCESS]: {
    titleFa: 'مازاد بر ساعت موظف',
    descriptionFa: 'هر مقدار کارکرد بیشتر از ساعت موظف روزانه به عنوان اضافه‌کاری محاسبه می‌شود.',
  },
  [OvertimeRule.THRESHOLD_EXCESS]: {
    titleFa: 'با آستانه حداقل اضافه‌کاری',
    descriptionFa:
      'اضافه‌کاری تنها در صورتی ثبت می‌شود که مازاد کارکرد حداقل به آستانه تعیین‌شده برسد.',
  },
  [OvertimeRule.MANUAL_ONLY]: {
    titleFa: 'محاسبه نشدن خودکار اضافه‌کاری',
    descriptionFa: 'اضافه‌کاری به صورت خودکار ۰ در نظر گرفته می‌شود و فقط در اصلاح دستی ثبت می‌گردد.',
  },
};

export interface AudioSettings {
  ambientEnabled: boolean;
  ambientVolume: number;
  sfxEnabled: boolean;
  clickSfxEnabled: boolean;
  successSfxEnabled: boolean;
  warningSfxEnabled: boolean;
  sfxVolume: number;
  customAudioUri: string | null;
  customAudioName: string | null;
  autoStartMusic: boolean;
}

export interface ReminderSettings {
  masterEnabled: boolean;
  arrivalEnabled: boolean;
  arrivalMinutes: number;
  departureEnabled: boolean;
  departureMinutes: number;
  activeWeekdays: number[];
  sound: AlertSoundOption;
  volume: number;
}

export interface PrayerSettings {
  cityId: string;
  cityName: string;
  latitude: number;
  longitude: number;
  method: PrayerCalculationMethod;
  adhanMasterEnabled: boolean;
  fajrEnabled: boolean;
  sunriseEnabled: boolean;
  dhuhrEnabled: boolean;
  sunsetEnabled: boolean;
  maghribEnabled: boolean;
  sound: AlertSoundOption;
  volume: number;
}

export function isPrayerKeyEnabled(prayer: PrayerSettings, key: PrayerKey): boolean {
  switch (key) {
    case PrayerKey.FAJR:
      return prayer.fajrEnabled;
    case PrayerKey.SUNRISE:
      return prayer.sunriseEnabled;
    case PrayerKey.DHUHR:
      return prayer.dhuhrEnabled;
    case PrayerKey.SUNSET:
      return prayer.sunsetEnabled;
    case PrayerKey.MAGHRIB:
      return prayer.maghribEnabled;
  }
}

export interface WorkSettings {
  dailyRequiredMinutes: number;
  expectedStartMinutes: number;
  workingDays: number[];
  weekendDays: number[];
  useCustomSchedule: boolean;
  customScheduleMinutes: Record<number, number>;
  overtimeRule: OvertimeRule;
  overtimeThresholdMinutes: number;
  countHolidayWorkAsOvertime: boolean;
  annualLeaveQuotaDays: number;
  dateFormat: JalaliDateFormat;
  isDemoModeEnabled: boolean;
  themeMode: ThemeMode;
  appThemeOption: AppThemeOption;
  cornerStyle: AppearanceCornerStyle;
  compactCards: boolean;
  hasSeenIntro: boolean;
  audio: AudioSettings;
  reminders: ReminderSettings;
  prayer: PrayerSettings;
  appLock: AppLockSettings;
  updateState: UpdateSettings;
}

export const DEFAULT_WORK_SETTINGS: WorkSettings = {
  dailyRequiredMinutes: 480,
  expectedStartMinutes: 8 * 60,
  workingDays: [0, 1, 2, 3, 4],
  weekendDays: [5, 6],
  useCustomSchedule: false,
  customScheduleMinutes: {
    0: 480,
    1: 480,
    2: 480,
    3: 480,
    4: 480,
    5: 240,
    6: 0,
  },
  overtimeRule: OvertimeRule.STANDARD_EXCESS,
  overtimeThresholdMinutes: 15,
  countHolidayWorkAsOvertime: true,
  annualLeaveQuotaDays: 26,
  dateFormat: JalaliDateFormat.WEEKDAY_FULL,
  isDemoModeEnabled: false,
  themeMode: ThemeMode.SYSTEM,
  appThemeOption: AppThemeOption.CLASSIC_NAVY_TURQUOISE,
  cornerStyle: AppearanceCornerStyle.ROUNDED,
  compactCards: false,
  hasSeenIntro: false,
  audio: {
    ambientEnabled: false,
    ambientVolume: 0.35,
    sfxEnabled: true,
    clickSfxEnabled: true,
    successSfxEnabled: true,
    warningSfxEnabled: true,
    sfxVolume: 0.7,
    customAudioUri: null,
    customAudioName: null,
    autoStartMusic: false,
  },
  reminders: {
    masterEnabled: false,
    arrivalEnabled: false,
    arrivalMinutes: 8 * 60,
    departureEnabled: false,
    departureMinutes: 17 * 60,
    activeWeekdays: [0, 1, 2, 3, 4],
    sound: AlertSoundOption.SOFT_CHIME,
    volume: 0.8,
  },
  prayer: {
    cityId: 'amol',
    cityName: 'آمل، مازندران',
    latitude: 36.4696,
    longitude: 52.3507,
    method: PrayerCalculationMethod.TEHRAN,
    adhanMasterEnabled: false,
    fajrEnabled: true,
    sunriseEnabled: false,
    dhuhrEnabled: true,
    sunsetEnabled: false,
    maghribEnabled: true,
    sound: AlertSoundOption.ADHAN_CHIME,
    volume: 0.85,
  },
  appLock: {
    isEnabled: false,
    pinHash: '',
    pinSalt: '',
    recoveryHash: '',
    recoverySalt: '',
    biometricEnabled: false,
    lockTimeoutSeconds: 0,
  },
  updateState: {
    lastCheckMillis: 0,
    dismissedVersionCode: 0,
  },
};

export function requiredMinutesForDay(
  settings: WorkSettings,
  date: JalaliDate,
  isOfficialOrCustomHoliday: boolean
): number {
  if (isOfficialOrCustomHoliday) return 0;
  const dow = date.persianDayOfWeek();
  if (settings.weekendDays.includes(dow) || !settings.workingDays.includes(dow)) return 0;
  if (settings.useCustomSchedule) {
    return Math.max(0, settings.customScheduleMinutes[dow] ?? settings.dailyRequiredMinutes);
  }
  return Math.max(0, settings.dailyRequiredMinutes);
}

export function isNonWorkingDay(
  settings: WorkSettings,
  date: JalaliDate,
  isOfficialOrCustomHoliday: boolean
): boolean {
  const dow = date.persianDayOfWeek();
  return (
    isOfficialOrCustomHoliday ||
    settings.weekendDays.includes(dow) ||
    !settings.workingDays.includes(dow)
  );
}

export interface AttendanceRecord {
  id: number;
  date: JalaliDate;
  recordType: RecordType;
  arrivalMinutes: number | null;
  departureMinutes: number | null;
  breakMinutes: number;
  isOvernight: boolean;
  leaveMinutes: number;
  netMinutes: number;
  overtimeMinutes: number;
  shortageMinutes: number;
  isManualOverride: boolean;
  notes: string;
  isDemoData: boolean;
  createdAt: number;
  updatedAt: number;
}

export interface CustomHoliday {
  dateKey: string;
  title: string;
}

export interface MonthlyReportSummary {
  year: number;
  month: number;
  totalWorkMinutes: number;
  totalOvertimeMinutes: number;
  totalShortageMinutes: number;
  attendanceDays: number;
  authorizedAbsenceDays: number;
  unauthorizedAbsenceDays: number;
  annualLeaveDays: number;
  medicalLeaveDays: number;
  hourlyLeaveMinutes: number;
  businessTripDays: number;
  records: AttendanceRecord[];
  totalLatenessMinutes: number;
}

export interface PeriodStatsSummary {
  label: string;
  totalWorkMinutes: number;
  totalOvertimeMinutes: number;
  totalShortageMinutes: number;
  totalLatenessMinutes: number;
  attendanceDays: number;
  absenceDays: number;
  leaveDays: number;
  hourlyLeaveMinutes: number;
  businessTripDays: number;
  records: AttendanceRecord[];
}

export interface DailyTrendPoint {
  day: number;
  workMinutes: number;
  overtimeMinutes: number;
  shortageMinutes: number;
  latenessMinutes: number;
}
