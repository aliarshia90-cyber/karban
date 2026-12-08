import { JalaliDate } from '../../domain/jalali/jalaliDate';
import {
  AttendanceRecord,
  CustomAlarm,
  CustomHoliday,
  DailyPrayerTimes,
  DEFAULT_PRO_ENTITLEMENT,
  DEFAULT_WORK_SETTINGS,
  isNonWorkingDay,
  PrayerCalculationMethod,
  PrayerSettings,
  ProEntitlement,
  RecordType,
  WorkSettings,
} from '../../domain/model/models';
import { WorkCalculator } from '../../domain/calculation/workCalculator';
import { PrayerTimesCalculator } from '../../domain/prayer/prayerTimesCalculator';

const KEYS = {
  RECORDS: 'karban_web_records_v1',
  HOLIDAYS: 'karban_web_holidays_v1',
  ALARMS: 'karban_web_alarms_v1',
  SETTINGS: 'karban_web_settings_v1',
  PRO: 'karban_web_pro_entitlement_v1',
  PRAYER_CACHE: 'karban_web_prayer_cache_v1',
  NEXT_ID: 'karban_web_next_id_v1',
} as const;

interface SerializedAttendanceRecord extends Omit<AttendanceRecord, 'date'> {
  dateKey: string;
}

function nextId(): number {
  try {
    const raw = localStorage.getItem(KEYS.NEXT_ID);
    const current = raw ? Number.parseInt(raw, 10) : 100;
    const next = Number.isFinite(current) && current > 0 ? current + 1 : Date.now();
    localStorage.setItem(KEYS.NEXT_ID, String(next));
    return next;
  } catch {
    return Date.now() + Math.floor(Math.random() * 1000);
  }
}

function readJson<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function writeJson<T>(key: string, value: T): void {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Ignore storage quota errors cleanly
  }
}

function serializeRecord(r: AttendanceRecord): SerializedAttendanceRecord {
  const { date, ...rest } = r;
  return { ...rest, dateKey: date.key };
}

function deserializeRecord(raw: SerializedAttendanceRecord): AttendanceRecord | null {
  const date = JalaliDate.parseKey(raw.dateKey);
  if (!date) return null;
  return {
    id: raw.id,
    date,
    recordType: raw.recordType ?? RecordType.WORK,
    arrivalMinutes: raw.arrivalMinutes ?? null,
    departureMinutes: raw.departureMinutes ?? null,
    breakMinutes: raw.breakMinutes ?? 0,
    isOvernight: Boolean(raw.isOvernight),
    leaveMinutes: raw.leaveMinutes ?? 0,
    netMinutes: raw.netMinutes ?? 0,
    overtimeMinutes: raw.overtimeMinutes ?? 0,
    shortageMinutes: raw.shortageMinutes ?? 0,
    isManualOverride: Boolean(raw.isManualOverride),
    notes: raw.notes ?? '',
    isDemoData: Boolean(raw.isDemoData),
    createdAt: raw.createdAt ?? Date.now(),
    updatedAt: raw.updatedAt ?? Date.now(),
  };
}

function mergeSettings(raw: Partial<WorkSettings> | null | undefined): WorkSettings {
  if (!raw) return structuredClone(DEFAULT_WORK_SETTINGS);
  return {
    ...DEFAULT_WORK_SETTINGS,
    ...raw,
    customScheduleMinutes: {
      ...DEFAULT_WORK_SETTINGS.customScheduleMinutes,
      ...(raw.customScheduleMinutes ?? {}),
    },
    audio: {
      ...DEFAULT_WORK_SETTINGS.audio,
      ...(raw.audio ?? {}),
    },
    reminders: {
      ...DEFAULT_WORK_SETTINGS.reminders,
      ...(raw.reminders ?? {}),
    },
    prayer: {
      ...DEFAULT_WORK_SETTINGS.prayer,
      ...(raw.prayer ?? {}),
    },
    appLock: {
      ...DEFAULT_WORK_SETTINGS.appLock,
      ...(raw.appLock ?? {}),
    },
    updateState: {
      ...DEFAULT_WORK_SETTINGS.updateState,
      ...(raw.updateState ?? {}),
    },
  };
}

function sortRecords(list: AttendanceRecord[]): AttendanceRecord[] {
  return [...list].sort((a, b) => {
    const cmp = b.date.compareTo(a.date);
    return cmp !== 0 ? cmp : b.id - a.id;
  });
}

export const AttendanceRepository = {
  getAllRecords(): AttendanceRecord[] {
    const rawList = readJson<SerializedAttendanceRecord[]>(KEYS.RECORDS, []);
    const hydrated: AttendanceRecord[] = [];
    for (const item of rawList) {
      const parsed = deserializeRecord(item);
      if (parsed) hydrated.push(parsed);
    }
    return sortRecords(hydrated);
  },

  saveAllRecords(records: AttendanceRecord[]): void {
    writeJson(KEYS.RECORDS, records.map(serializeRecord));
  },

  getRecordById(id: number): AttendanceRecord | null {
    return this.getAllRecords().find((r) => r.id === id) ?? null;
  },

  saveRecord(record: AttendanceRecord): AttendanceRecord {
    const now = Date.now();
    const list = this.getAllRecords();
    const isNew = !record.id || record.id <= 0;
    const saved: AttendanceRecord = {
      ...record,
      id: isNew ? nextId() : record.id,
      createdAt: isNew ? now : record.createdAt || now,
      updatedAt: now,
    };
    const idx = list.findIndex((r) => r.id === saved.id);
    if (idx >= 0) {
      list[idx] = saved;
    } else {
      list.push(saved);
    }
    this.saveAllRecords(list);
    return saved;
  },

  deleteRecord(id: number): void {
    const filtered = this.getAllRecords().filter((r) => r.id !== id);
    this.saveAllRecords(filtered);
  },

  getCustomHolidays(): CustomHoliday[] {
    return readJson<CustomHoliday[]>(KEYS.HOLIDAYS, []);
  },

  setCustomHoliday(dateKey: string, title: string): CustomHoliday[] {
    const list = this.getCustomHolidays().filter((h) => h.dateKey !== dateKey);
    const updated = [...list, { dateKey, title: title.trim() || 'تعطیل رسمی' }];
    writeJson(KEYS.HOLIDAYS, updated);
    return updated;
  },

  removeCustomHoliday(dateKey: string): CustomHoliday[] {
    const updated = this.getCustomHolidays().filter((h) => h.dateKey !== dateKey);
    writeJson(KEYS.HOLIDAYS, updated);
    return updated;
  },

  getCustomAlarms(): CustomAlarm[] {
    return readJson<CustomAlarm[]>(KEYS.ALARMS, []).sort((a, b) => a.minutesOfDay - b.minutesOfDay);
  },

  saveCustomAlarm(alarm: CustomAlarm): CustomAlarm {
    const list = this.getCustomAlarms();
    const isNew = !alarm.id || alarm.id <= 0;
    const saved: CustomAlarm = {
      ...alarm,
      id: isNew ? nextId() : alarm.id,
      createdAt: isNew ? Date.now() : alarm.createdAt || Date.now(),
    };
    const idx = list.findIndex((a) => a.id === saved.id);
    if (idx >= 0) {
      list[idx] = saved;
    } else {
      list.push(saved);
    }
    writeJson(KEYS.ALARMS, list);
    return saved;
  },

  deleteCustomAlarm(id: number): void {
    const filtered = this.getCustomAlarms().filter((a) => a.id !== id);
    writeJson(KEYS.ALARMS, filtered);
  },

  getSettings(): WorkSettings {
    const raw = readJson<Partial<WorkSettings> | null>(KEYS.SETTINGS, null);
    return mergeSettings(raw);
  },

  saveSettings(settings: WorkSettings): WorkSettings {
    const merged = mergeSettings(settings);
    writeJson(KEYS.SETTINGS, merged);
    return merged;
  },

  updateSettings(transform: (prev: WorkSettings) => WorkSettings): WorkSettings {
    const next = transform(this.getSettings());
    return this.saveSettings(next);
  },

  getProEntitlement(): ProEntitlement {
    const raw = readJson<Partial<ProEntitlement> | null>(KEYS.PRO, null);
    if (!raw) return { ...DEFAULT_PRO_ENTITLEMENT };
    return { ...DEFAULT_PRO_ENTITLEMENT, ...raw };
  },

  saveProEntitlement(entitlement: ProEntitlement): ProEntitlement {
    writeJson(KEYS.PRO, entitlement);
    return entitlement;
  },

  clearProEntitlement(): ProEntitlement {
    writeJson(KEYS.PRO, DEFAULT_PRO_ENTITLEMENT);
    return { ...DEFAULT_PRO_ENTITLEMENT };
  },

  getOrCalculatePrayerTimes(date: JalaliDate, prayerSettings: PrayerSettings): DailyPrayerTimes {
    const cacheKey = `${date.key}|${prayerSettings.cityId}|${prayerSettings.method}`;
    const cache = readJson<Record<string, DailyPrayerTimes>>(KEYS.PRAYER_CACHE, {});
    const cached = cache[cacheKey];
    if (
      cached &&
      cached.cityName === prayerSettings.cityName &&
      cached.dateKey === date.key &&
      cached.method === prayerSettings.method
    ) {
      return { ...cached, isFromCache: true };
    }
    const calculated = PrayerTimesCalculator.calculateForDate({
      date,
      cityId: prayerSettings.cityId,
      cityName: prayerSettings.cityName,
      latitude: prayerSettings.latitude,
      longitude: prayerSettings.longitude,
      method: prayerSettings.method ?? PrayerCalculationMethod.TEHRAN,
    });
    cache[cacheKey] = calculated;
    // Keep cache bounded
    const keys = Object.keys(cache);
    if (keys.length > 90) {
      for (const oldKey of keys.slice(0, keys.length - 90)) {
        delete cache[oldKey];
      }
    }
    writeJson(KEYS.PRAYER_CACHE, cache);
    return calculated;
  },

  restoreBackup(params: {
    records: AttendanceRecord[];
    holidays: CustomHoliday[];
    settings: WorkSettings | null;
    customAlarms?: CustomAlarm[];
  }): void {
    const now = Date.now();
    const withIds = params.records.map((r) => ({
      ...r,
      id: nextId(),
      createdAt: r.createdAt || now,
      updatedAt: r.updatedAt || now,
    }));
    this.saveAllRecords(withIds);
    writeJson(KEYS.HOLIDAYS, params.holidays);

    if (params.customAlarms && params.customAlarms.length > 0) {
      const alarmsWithIds = params.customAlarms.map((a) => ({
        ...a,
        id: nextId(),
        createdAt: a.createdAt || now,
      }));
      writeJson(KEYS.ALARMS, alarmsWithIds);
    }

    if (params.settings) {
      const current = this.getSettings();
      this.saveSettings({
        ...params.settings,
        themeMode: current.themeMode,
        appThemeOption: current.appThemeOption,
        cornerStyle: current.cornerStyle,
        compactCards: current.compactCards,
        hasSeenIntro: current.hasSeenIntro,
        audio: current.audio,
        reminders: current.reminders,
        prayer: current.prayer,
        appLock: current.appLock,
        updateState: current.updateState,
      });
    }
  },

  importReportRecords(records: AttendanceRecord[]): void {
    if (records.length === 0) return;
    const now = Date.now();
    const existing = this.getAllRecords();
    const imported = records.map((r) => ({
      ...r,
      id: nextId(),
      createdAt: now,
      updatedAt: now,
    }));
    this.saveAllRecords([...existing, ...imported]);
  },

  deleteAllUserData(): void {
    this.saveAllRecords([]);
    writeJson(KEYS.HOLIDAYS, []);
    this.updateSettings((prev) => ({ ...prev, isDemoModeEnabled: false }));
  },

  setDemoMode(enabled: boolean, referenceToday: JalaliDate): void {
    const nonDemo = this.getAllRecords().filter((r) => !r.isDemoData);
    if (enabled) {
      const settings = this.getSettings();
      const samples = generateSampleMonthRecords(referenceToday, settings);
      this.saveAllRecords([...nonDemo, ...samples]);
      this.updateSettings((prev) => ({ ...prev, isDemoModeEnabled: true }));
    } else {
      this.saveAllRecords(nonDemo);
      this.updateSettings((prev) => ({ ...prev, isDemoModeEnabled: false }));
    }
  },
};

function generateSampleMonthRecords(today: JalaliDate, settings: WorkSettings): AttendanceRecord[] {
  const list: AttendanceRecord[] = [];
  const maxDay = Math.max(1, today.day);
  let workCount = 0;
  const now = Date.now();

  for (let d = 1; d <= maxDay; d++) {
    const date = new JalaliDate(today.year, today.month, d);
    if (isNonWorkingDay(settings, date, false)) continue;
    workCount++;
    if (workCount === 3) {
      list.push({
        id: nextId(),
        date,
        recordType: RecordType.ANNUAL_LEAVE,
        arrivalMinutes: null,
        departureMinutes: null,
        breakMinutes: 0,
        isOvernight: false,
        leaveMinutes: 0,
        netMinutes: 0,
        overtimeMinutes: 0,
        shortageMinutes: 0,
        isManualOverride: false,
        notes: 'مرخصی روزانه (داده آزمایشی)',
        isDemoData: true,
        createdAt: now,
        updatedAt: now,
      });
    } else if (workCount === 5) {
      const calc = WorkCalculator.calculateWorkMetrics({
        date,
        arrivalMinutes: 8 * 60 + 30,
        departureMinutes: 15 * 60,
        breakMinutes: 30,
        isOvernight: false,
        isCustomHoliday: false,
        settings,
      });
      list.push({
        id: nextId(),
        date,
        recordType: RecordType.WORK,
        arrivalMinutes: 8 * 60 + 30,
        departureMinutes: 15 * 60,
        breakMinutes: 30,
        isOvernight: false,
        leaveMinutes: 0,
        netMinutes: calc.netMinutes,
        overtimeMinutes: calc.overtimeMinutes,
        shortageMinutes: calc.shortageMinutes,
        isManualOverride: false,
        notes: 'خروج زودتر با مرخصی ساعتی',
        isDemoData: true,
        createdAt: now,
        updatedAt: now,
      });
      list.push({
        id: nextId(),
        date,
        recordType: RecordType.HOURLY_LEAVE,
        arrivalMinutes: null,
        departureMinutes: null,
        breakMinutes: 0,
        isOvernight: false,
        leaveMinutes: 120,
        netMinutes: 0,
        overtimeMinutes: 0,
        shortageMinutes: 0,
        isManualOverride: false,
        notes: '۲ ساعت مرخصی امور شخصی',
        isDemoData: true,
        createdAt: now,
        updatedAt: now,
      });
    } else if (workCount === 7) {
      list.push({
        id: nextId(),
        date,
        recordType: RecordType.BUSINESS_TRIP,
        arrivalMinutes: null,
        departureMinutes: null,
        breakMinutes: 0,
        isOvernight: false,
        leaveMinutes: 0,
        netMinutes: 0,
        overtimeMinutes: 0,
        shortageMinutes: 0,
        isManualOverride: false,
        notes: 'ماموریت بازدید پروژه',
        isDemoData: true,
        createdAt: now,
        updatedAt: now,
      });
    } else if (workCount === 8) {
      const calc = WorkCalculator.calculateWorkMetrics({
        date,
        arrivalMinutes: 20 * 60,
        departureMinutes: 5 * 60 + 30,
        breakMinutes: 45,
        isOvernight: true,
        isCustomHoliday: false,
        settings,
      });
      list.push({
        id: nextId(),
        date,
        recordType: RecordType.WORK,
        arrivalMinutes: 20 * 60,
        departureMinutes: 5 * 60 + 30,
        breakMinutes: 45,
        isOvernight: true,
        leaveMinutes: 0,
        netMinutes: calc.netMinutes,
        overtimeMinutes: calc.overtimeMinutes,
        shortageMinutes: calc.shortageMinutes,
        isManualOverride: false,
        notes: 'شیفت شبانه نگهداری سیستم',
        isDemoData: true,
        createdAt: now,
        updatedAt: now,
      });
    } else if (workCount === 10) {
      list.push({
        id: nextId(),
        date,
        recordType: RecordType.AUTHORIZED_ABSENCE,
        arrivalMinutes: null,
        departureMinutes: null,
        breakMinutes: 0,
        isOvernight: false,
        leaveMinutes: 0,
        netMinutes: 0,
        overtimeMinutes: 0,
        shortageMinutes: 0,
        isManualOverride: false,
        notes: 'غیبت با هماهنگی قبلی',
        isDemoData: true,
        createdAt: now,
        updatedAt: now,
      });
    } else {
      const departureMin = workCount % 2 === 0 ? 17 * 60 + 45 : 16 * 60 + 30;
      const calc = WorkCalculator.calculateWorkMetrics({
        date,
        arrivalMinutes: 8 * 60,
        departureMinutes: departureMin,
        breakMinutes: 30,
        isOvernight: false,
        isCustomHoliday: false,
        settings,
      });
      list.push({
        id: nextId(),
        date,
        recordType: RecordType.WORK,
        arrivalMinutes: 8 * 60,
        departureMinutes: departureMin,
        breakMinutes: 30,
        isOvernight: false,
        leaveMinutes: 0,
        netMinutes: calc.netMinutes,
        overtimeMinutes: calc.overtimeMinutes,
        shortageMinutes: calc.shortageMinutes,
        isManualOverride: false,
        notes: workCount === 1 ? 'روز عادی کاری' : '',
        isDemoData: true,
        createdAt: now,
        updatedAt: now,
      });
    }
  }
  return list;
}
