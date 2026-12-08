import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { KarbanAudioManager } from '../../audio/karbanAudioManager';
import { BazaarBillingUiState, INITIAL_BILLING_UI_STATE, WebBillingManager } from '../../billing/billingManager';
import {
  BackupAndExportManager,
  KarbanBackupPayload,
  KarbanImportPreview,
} from '../../data/export/backupAndExportManager';
import { AttendanceRepository } from '../../data/storage/attendanceRepository';
import { WorkCalculator } from '../../domain/calculation/workCalculator';
import { JalaliDate, JalaliDateFormat } from '../../domain/jalali/jalaliDate';
import {
  AppearanceCornerStyle,
  AppThemeOption,
  AttendanceRecord,
  AudioSettings,
  CustomAlarm,
  CustomHoliday,
  DailyPrayerTimes,
  hasPinConfigured,
  MonthlyReportSummary,
  OvertimeRule,
  PrayerSettings,
  ProEntitlement,
  ReminderSettings,
  ThemeMode,
  WorkSettings,
} from '../../domain/model/models';
import { ProEntitlementVerifier } from '../../domain/pro/proEntitlementVerifier';
import { WebAlarmScheduler } from '../../notifications/webAlarmScheduler';
import { AppLockManager, GeneratedPinCredentials } from '../../security/appLockManager';
import { RemoteUpdateInfo, UpdateChecker } from '../../update/updateChecker';

export interface DashboardUiState {
  today: JalaliDate;
  settings: WorkSettings;
  currentMonthSummary: MonthlyReportSummary;
  remainingAnnualLeaveDays: number;
  totalRecordCount: number;
  todayPrayerTimes: DailyPrayerTimes | null;
}

export interface CalendarUiState {
  today: JalaliDate;
  year: number;
  month: number;
  selectedDate: JalaliDate;
  monthRecords: AttendanceRecord[];
  customHolidays: Record<string, CustomHoliday>;
  settings: WorkSettings;
}

export interface ReportsUiState {
  year: number;
  month: number;
  summary: MonthlyReportSummary;
  settings: WorkSettings;
}

interface KarbanContextValue {
  today: JalaliDate;
  settings: WorkSettings;
  proEntitlement: ProEntitlement;
  isProUnlocked: boolean;
  customAlarms: CustomAlarm[];
  customHolidays: Record<string, CustomHoliday>;
  todayPrayerTimes: DailyPrayerTimes | null;
  dashboardUiState: DashboardUiState;
  calendarUiState: CalendarUiState;
  reportsUiState: ReportsUiState;
  isAmbientPlaying: boolean;
  audioErrorMessage: string | null;
  billingUiState: BazaarBillingUiState;
  availableUpdate: RemoteUpdateInfo | null;
  snackbarMessage: string | null;
  isAppLocked: boolean;
  showSplashIntro: boolean;

  showSnackbar: (msg: string) => void;
  clearSnackbar: () => void;
  unlockApp: () => void;
  finishSplashIntro: () => void;
  replaySplashIntro: () => void;

  refreshToday: () => void;
  changeCalendarMonth: (deltaMonths: number) => void;
  goToTodayInCalendar: () => void;
  selectCalendarDate: (date: JalaliDate) => void;
  changeReportMonth: (deltaMonths: number) => void;
  goToCurrentMonthReport: () => void;

  getRecordById: (id: number) => AttendanceRecord | null;
  saveRecord: (record: AttendanceRecord) => void;
  deleteRecord: (id: number) => void;
  toggleCustomHoliday: (date: JalaliDate, title?: string) => void;

  setThemeMode: (mode: ThemeMode) => void;
  setAppThemeOption: (option: AppThemeOption) => void;
  setCornerStyle: (style: AppearanceCornerStyle) => void;
  setCompactCards: (compact: boolean) => void;
  toggleAmbientAudio: () => void;
  updateAudioSettings: (transform: (prev: AudioSettings) => AudioSettings) => void;
  setCustomAudio: (uri: string | null, displayName: string | null) => void;
  updateReminderSettings: (transform: (prev: ReminderSettings) => ReminderSettings) => void;
  saveCustomAlarm: (alarm: CustomAlarm) => void;
  deleteCustomAlarm: (id: number) => void;
  updatePrayerSettings: (transform: (prev: PrayerSettings) => PrayerSettings) => void;

  updateDailyRequiredMinutes: (minutes: number) => void;
  updateExpectedStartMinutes: (minutes: number) => void;
  toggleWorkingDay: (dayIndex: number) => void;
  toggleWeekendDay: (dayIndex: number) => void;
  setUseCustomSchedule: (enabled: boolean) => void;
  updateCustomScheduleDay: (dayIndex: number, minutes: number) => void;
  updateOvertimeRule: (rule: OvertimeRule) => void;
  updateOvertimeThreshold: (minutes: number) => void;
  setCountHolidayAsOvertime: (enabled: boolean) => void;
  updateAnnualLeaveQuota: (days: number) => void;
  updateDateFormat: (format: JalaliDateFormat) => void;

  setNewAppLockPin: (creds: GeneratedPinCredentials) => void;
  setAppLockEnabled: (enabled: boolean) => void;
  setAppLockBiometric: (enabled: boolean) => void;
  setAppLockTimeout: (seconds: number) => void;

  setDemoMode: (enabled: boolean) => void;
  buildJsonBackup: () => string;
  parseBackupJson: (json: string) => KarbanBackupPayload;
  parseImportedFile: (content: string) => KarbanImportPreview;
  applyBackup: (payload: KarbanBackupPayload) => void;
  applyImportPreview: (preview: KarbanImportPreview) => void;
  buildMonthlyCsv: (summary: MonthlyReportSummary, dateFormat: JalaliDateFormat, workSettings: WorkSettings) => string;
  buildMonthlyExcelXml: (summary: MonthlyReportSummary, periodTitle: string, dateFormat: JalaliDateFormat, workSettings: WorkSettings) => string;
  deleteAllData: () => void;

  purchasePro: () => void;
  restoreProPurchase: () => void;
  clearBillingFeedback: () => void;
  checkForUpdatesManually: () => Promise<void>;
  dismissUpdateDialog: () => void;
}

const KarbanContext = createContext<KarbanContextValue | null>(null);

export const KarbanProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [today, setToday] = useState<JalaliDate>(() => JalaliDate.today());
  const [settings, setSettings] = useState<WorkSettings>(() => AttendanceRepository.getSettings());
  const [records, setRecords] = useState<AttendanceRecord[]>(() => AttendanceRepository.getAllRecords());
  const [holidaysList, setHolidaysList] = useState<CustomHoliday[]>(() =>
    AttendanceRepository.getCustomHolidays()
  );
  const [customAlarms, setCustomAlarms] = useState<CustomAlarm[]>(() =>
    AttendanceRepository.getCustomAlarms()
  );
  const [proEntitlement, setProEntitlement] = useState<ProEntitlement>(() =>
    AttendanceRepository.getProEntitlement()
  );

  const [calendarYm, setCalendarYm] = useState<{ year: number; month: number }>(() => ({
    year: today.year,
    month: today.month,
  }));
  const [selectedCalendarDate, setSelectedCalendarDate] = useState<JalaliDate>(today);
  const [reportYm, setReportYm] = useState<{ year: number; month: number }>(() => ({
    year: today.year,
    month: today.month,
  }));

  const [isAmbientPlaying, setIsAmbientPlaying] = useState<boolean>(KarbanAudioManager.isAmbientPlaying);
  const [audioErrorMessage, setAudioErrorMessage] = useState<string | null>(
    KarbanAudioManager.audioErrorMessage
  );
  const [billingUiState, setBillingUiState] = useState<BazaarBillingUiState>(INITIAL_BILLING_UI_STATE);
  const [availableUpdate, setAvailableUpdate] = useState<RemoteUpdateInfo | null>(null);
  const [snackbarMessage, setSnackbarMessage] = useState<string | null>(null);

  const isProUnlocked = useMemo(
    () => ProEntitlementVerifier.isEntitlementValid(proEntitlement),
    [proEntitlement]
  );

  const [isAppLocked, setIsAppLocked] = useState<boolean>(() => {
    const s = AttendanceRepository.getSettings();
    const pro = ProEntitlementVerifier.isEntitlementValid(AttendanceRepository.getProEntitlement());
    return pro && s.appLock.isEnabled && hasPinConfigured(s.appLock);
  });

  const [showSplashIntro, setShowSplashIntro] = useState<boolean>(
    () => !AttendanceRepository.getSettings().hasSeenIntro
  );

  const showSnackbar = useCallback((msg: string) => {
    setSnackbarMessage(msg);
  }, []);

  const clearSnackbar = useCallback(() => {
    setSnackbarMessage(null);
  }, []);

  useEffect(() => {
    if (!snackbarMessage) return;
    const timer = window.setTimeout(() => setSnackbarMessage(null), 4000);
    return () => window.clearTimeout(timer);
  }, [snackbarMessage]);

  // Sync audio manager with settings and pro state
  useEffect(() => {
    KarbanAudioManager.updateSettings(settings.audio, isProUnlocked);
  }, [settings.audio, isProUnlocked]);

  useEffect(() => {
    return KarbanAudioManager.subscribe(() => {
      setIsAmbientPlaying(KarbanAudioManager.isAmbientPlaying);
      setAudioErrorMessage(KarbanAudioManager.audioErrorMessage);
    });
  }, []);

  useEffect(() => {
    if (audioErrorMessage) {
      showSnackbar(audioErrorMessage);
      KarbanAudioManager.clearAudioError();
    }
  }, [audioErrorMessage, showSnackbar]);

  // Handle App Lock on visibility change
  useEffect(() => {
    let lastBackgroundAt = 0;
    const onVisChange = () => {
      if (document.hidden) {
        lastBackgroundAt = Date.now();
      } else if (
        isProUnlocked &&
        AppLockManager.shouldLockOnResume(lastBackgroundAt, Date.now(), settings.appLock)
      ) {
        setIsAppLocked(true);
      }
    };
    document.addEventListener('visibilitychange', onVisChange);
    return () => document.removeEventListener('visibilitychange', onVisChange);
  }, [isProUnlocked, settings.appLock]);

  const customHolidays = useMemo(() => {
    const map: Record<string, CustomHoliday> = {};
    for (const h of holidaysList) {
      map[h.dateKey] = h;
    }
    return map;
  }, [holidaysList]);

  const todayPrayerTimes = useMemo(
    () => AttendanceRepository.getOrCalculatePrayerTimes(today, settings.prayer),
    [today, settings.prayer]
  );

  // Periodic alarm & reminder evaluator (20s interval)
  useEffect(() => {
    const tick = () => {
      WebAlarmScheduler.evaluateTick({
        settings,
        customAlarms,
        isProUnlocked,
        todayPrayerTimes,
        onInAppAlert: (evt) => {
          showSnackbar(`${evt.title}: ${evt.body}`);
        },
      });
    };
    const id = window.setInterval(tick, 20_000);
    return () => window.clearInterval(id);
  }, [settings, customAlarms, isProUnlocked, todayPrayerTimes, showSnackbar]);

  const dashboardUiState = useMemo<DashboardUiState>(() => {
    const monthRecords = records.filter(
      (r) => r.date.year === today.year && r.date.month === today.month
    );
    const yearRecords = records.filter((r) => r.date.year === today.year);
    const summary = WorkCalculator.summarizeMonth(today.year, today.month, monthRecords, settings);
    const remaining = WorkCalculator.remainingAnnualLeaveDays(yearRecords, settings);
    return {
      today,
      settings,
      currentMonthSummary: summary,
      remainingAnnualLeaveDays: remaining,
      totalRecordCount: records.length,
      todayPrayerTimes,
    };
  }, [today, settings, records, todayPrayerTimes]);

  const calendarUiState = useMemo<CalendarUiState>(() => {
    const monthRecords = records.filter(
      (r) => r.date.year === calendarYm.year && r.date.month === calendarYm.month
    );
    return {
      today,
      year: calendarYm.year,
      month: calendarYm.month,
      selectedDate: selectedCalendarDate,
      monthRecords,
      customHolidays,
      settings,
    };
  }, [today, calendarYm, selectedCalendarDate, records, customHolidays, settings]);

  const reportsUiState = useMemo<ReportsUiState>(() => {
    const monthRecords = records.filter(
      (r) => r.date.year === reportYm.year && r.date.month === reportYm.month
    );
    return {
      year: reportYm.year,
      month: reportYm.month,
      summary: WorkCalculator.summarizeMonth(reportYm.year, reportYm.month, monthRecords, settings),
      settings,
    };
  }, [reportYm, records, settings]);

  const mutateSettings = useCallback((transform: (prev: WorkSettings) => WorkSettings) => {
    const updated = AttendanceRepository.updateSettings(transform);
    setSettings(updated);
  }, []);

  const refreshToday = useCallback(() => {
    setToday(JalaliDate.today());
  }, []);

  const changeCalendarMonth = useCallback(
    (deltaMonths: number) => {
      const shifted = new JalaliDate(calendarYm.year, calendarYm.month, 1).plusMonths(deltaMonths);
      setCalendarYm({ year: shifted.year, month: shifted.month });
      const clampedDay = Math.min(
        selectedCalendarDate.day,
        JalaliDate.daysInMonth(shifted.year, shifted.month)
      );
      setSelectedCalendarDate(new JalaliDate(shifted.year, shifted.month, clampedDay));
    },
    [calendarYm, selectedCalendarDate]
  );

  const goToTodayInCalendar = useCallback(() => {
    const t = JalaliDate.today();
    setToday(t);
    setCalendarYm({ year: t.year, month: t.month });
    setSelectedCalendarDate(t);
  }, []);

  const selectCalendarDate = useCallback((date: JalaliDate) => {
    setCalendarYm({ year: date.year, month: date.month });
    setSelectedCalendarDate(date);
  }, []);

  const changeReportMonth = useCallback(
    (deltaMonths: number) => {
      const shifted = new JalaliDate(reportYm.year, reportYm.month, 1).plusMonths(deltaMonths);
      setReportYm({ year: shifted.year, month: shifted.month });
    },
    [reportYm]
  );

  const goToCurrentMonthReport = useCallback(() => {
    const t = JalaliDate.today();
    setReportYm({ year: t.year, month: t.month });
  }, []);

  const getRecordById = useCallback((id: number) => AttendanceRepository.getRecordById(id), []);

  const saveRecord = useCallback((record: AttendanceRecord) => {
    AttendanceRepository.saveRecord(record);
    setRecords(AttendanceRepository.getAllRecords());
  }, []);

  const deleteRecord = useCallback((id: number) => {
    AttendanceRepository.deleteRecord(id);
    setRecords(AttendanceRepository.getAllRecords());
  }, []);

  const toggleCustomHoliday = useCallback(
    (date: JalaliDate, title = 'تعطیل ثبت‌شده') => {
      if (customHolidays[date.key]) {
        setHolidaysList(AttendanceRepository.removeCustomHoliday(date.key));
      } else {
        setHolidaysList(AttendanceRepository.setCustomHoliday(date.key, title));
      }
    },
    [customHolidays]
  );

  const setThemeMode = useCallback(
    (mode: ThemeMode) => mutateSettings((s) => ({ ...s, themeMode: mode })),
    [mutateSettings]
  );

  const setAppThemeOption = useCallback(
    (option: AppThemeOption) => mutateSettings((s) => ({ ...s, appThemeOption: option })),
    [mutateSettings]
  );

  const setCornerStyle = useCallback(
    (style: AppearanceCornerStyle) => mutateSettings((s) => ({ ...s, cornerStyle: style })),
    [mutateSettings]
  );

  const setCompactCards = useCallback(
    (compact: boolean) => mutateSettings((s) => ({ ...s, compactCards: compact })),
    [mutateSettings]
  );

  const toggleAmbientAudio = useCallback(
    () =>
      mutateSettings((s) => ({
        ...s,
        audio: { ...s.audio, ambientEnabled: !s.audio.ambientEnabled },
      })),
    [mutateSettings]
  );

  const updateAudioSettings = useCallback(
    (transform: (prev: AudioSettings) => AudioSettings) =>
      mutateSettings((s) => ({ ...s, audio: transform(s.audio) })),
    [mutateSettings]
  );

  const setCustomAudio = useCallback(
    (uri: string | null, displayName: string | null) =>
      mutateSettings((s) => ({
        ...s,
        audio: {
          ...s.audio,
          customAudioUri: uri,
          customAudioName: displayName,
          ambientEnabled: uri !== null ? true : s.audio.ambientEnabled,
        },
      })),
    [mutateSettings]
  );

  const updateReminderSettings = useCallback(
    (transform: (prev: ReminderSettings) => ReminderSettings) =>
      mutateSettings((s) => ({ ...s, reminders: transform(s.reminders) })),
    [mutateSettings]
  );

  const saveCustomAlarm = useCallback((alarm: CustomAlarm) => {
    AttendanceRepository.saveCustomAlarm(alarm);
    setCustomAlarms(AttendanceRepository.getCustomAlarms());
  }, []);

  const deleteCustomAlarm = useCallback((id: number) => {
    AttendanceRepository.deleteCustomAlarm(id);
    setCustomAlarms(AttendanceRepository.getCustomAlarms());
  }, []);

  const updatePrayerSettings = useCallback(
    (transform: (prev: PrayerSettings) => PrayerSettings) =>
      mutateSettings((s) => ({ ...s, prayer: transform(s.prayer) })),
    [mutateSettings]
  );

  const updateDailyRequiredMinutes = useCallback(
    (minutes: number) =>
      mutateSettings((s) => ({
        ...s,
        dailyRequiredMinutes: Math.min(960, Math.max(60, minutes)),
      })),
    [mutateSettings]
  );

  const updateExpectedStartMinutes = useCallback(
    (minutes: number) =>
      mutateSettings((s) => ({
        ...s,
        expectedStartMinutes: Math.min(1439, Math.max(0, minutes)),
      })),
    [mutateSettings]
  );

  const toggleWorkingDay = useCallback(
    (dayIndex: number) =>
      mutateSettings((s) => {
        const newWorking = new Set(s.workingDays);
        const newWeekend = new Set(s.weekendDays);
        if (newWorking.has(dayIndex)) {
          if (newWorking.size > 1) {
            newWorking.delete(dayIndex);
            newWeekend.add(dayIndex);
          }
        } else {
          newWorking.add(dayIndex);
          newWeekend.delete(dayIndex);
        }
        return {
          ...s,
          workingDays: Array.from(newWorking).sort((a, b) => a - b),
          weekendDays: Array.from(newWeekend).sort((a, b) => a - b),
        };
      }),
    [mutateSettings]
  );

  const toggleWeekendDay = useCallback(
    (dayIndex: number) =>
      mutateSettings((s) => {
        const newWeekend = new Set(s.weekendDays);
        const newWorking = new Set(s.workingDays);
        if (newWeekend.has(dayIndex)) {
          newWeekend.delete(dayIndex);
          newWorking.add(dayIndex);
        } else if (newWorking.size > 1 || !newWorking.has(dayIndex)) {
          newWeekend.add(dayIndex);
          newWorking.delete(dayIndex);
        }
        return {
          ...s,
          workingDays: Array.from(newWorking).sort((a, b) => a - b),
          weekendDays: Array.from(newWeekend).sort((a, b) => a - b),
        };
      }),
    [mutateSettings]
  );

  const setUseCustomSchedule = useCallback(
    (enabled: boolean) => mutateSettings((s) => ({ ...s, useCustomSchedule: enabled })),
    [mutateSettings]
  );

  const updateCustomScheduleDay = useCallback(
    (dayIndex: number, minutes: number) =>
      mutateSettings((s) => ({
        ...s,
        customScheduleMinutes: {
          ...s.customScheduleMinutes,
          [dayIndex]: Math.min(960, Math.max(0, minutes)),
        },
      })),
    [mutateSettings]
  );

  const updateOvertimeRule = useCallback(
    (rule: OvertimeRule) => mutateSettings((s) => ({ ...s, overtimeRule: rule })),
    [mutateSettings]
  );

  const updateOvertimeThreshold = useCallback(
    (minutes: number) =>
      mutateSettings((s) => ({
        ...s,
        overtimeThresholdMinutes: Math.min(240, Math.max(0, minutes)),
      })),
    [mutateSettings]
  );

  const setCountHolidayAsOvertime = useCallback(
    (enabled: boolean) =>
      mutateSettings((s) => ({ ...s, countHolidayWorkAsOvertime: enabled })),
    [mutateSettings]
  );

  const updateAnnualLeaveQuota = useCallback(
    (days: number) =>
      mutateSettings((s) => ({
        ...s,
        annualLeaveQuotaDays: Math.min(120, Math.max(0, days)),
      })),
    [mutateSettings]
  );

  const updateDateFormat = useCallback(
    (format: JalaliDateFormat) => mutateSettings((s) => ({ ...s, dateFormat: format })),
    [mutateSettings]
  );

  const setNewAppLockPin = useCallback(
    (creds: GeneratedPinCredentials) =>
      mutateSettings((s) => ({
        ...s,
        appLock: {
          ...s.appLock,
          isEnabled: true,
          pinHash: creds.pinHash,
          pinSalt: creds.pinSalt,
          recoveryHash: creds.recoveryHash,
          recoverySalt: creds.recoverySalt,
        },
      })),
    [mutateSettings]
  );

  const setAppLockEnabled = useCallback(
    (enabled: boolean) =>
      mutateSettings((s) => ({ ...s, appLock: { ...s.appLock, isEnabled: enabled } })),
    [mutateSettings]
  );

  const setAppLockBiometric = useCallback(
    (enabled: boolean) =>
      mutateSettings((s) => ({ ...s, appLock: { ...s.appLock, biometricEnabled: enabled } })),
    [mutateSettings]
  );

  const setAppLockTimeout = useCallback(
    (seconds: number) =>
      mutateSettings((s) => ({
        ...s,
        appLock: { ...s.appLock, lockTimeoutSeconds: Math.max(0, seconds) },
      })),
    [mutateSettings]
  );

  const setDemoMode = useCallback(
    (enabled: boolean) => {
      AttendanceRepository.setDemoMode(enabled, today);
      setRecords(AttendanceRepository.getAllRecords());
      setSettings(AttendanceRepository.getSettings());
    },
    [today]
  );

  const buildJsonBackup = useCallback(() => {
    return BackupAndExportManager.exportToJson(records, holidaysList, settings, customAlarms);
  }, [records, holidaysList, settings, customAlarms]);

  const parseBackupJson = useCallback((json: string) => BackupAndExportManager.parseFromJson(json), []);

  const parseImportedFile = useCallback(
    (content: string) => BackupAndExportManager.parseImportedFile(content),
    []
  );

  const applyBackup = useCallback((payload: KarbanBackupPayload) => {
    AttendanceRepository.restoreBackup({
      records: payload.records,
      holidays: payload.holidays,
      settings: payload.settings,
      customAlarms: payload.customAlarms,
    });
    setRecords(AttendanceRepository.getAllRecords());
    setHolidaysList(AttendanceRepository.getCustomHolidays());
    setCustomAlarms(AttendanceRepository.getCustomAlarms());
    setSettings(AttendanceRepository.getSettings());
  }, []);

  const applyImportPreview = useCallback((preview: KarbanImportPreview) => {
    if (preview.replacesAllExistingData) {
      AttendanceRepository.restoreBackup({
        records: preview.records,
        holidays: preview.holidays,
        settings: preview.settings,
        customAlarms: preview.customAlarms,
      });
      setHolidaysList(AttendanceRepository.getCustomHolidays());
      setCustomAlarms(AttendanceRepository.getCustomAlarms());
      setSettings(AttendanceRepository.getSettings());
    } else {
      AttendanceRepository.importReportRecords(preview.records);
    }
    setRecords(AttendanceRepository.getAllRecords());
  }, []);

  const buildMonthlyCsv = useCallback(
    (summary: MonthlyReportSummary, dateFormat: JalaliDateFormat, workSettings: WorkSettings) =>
      BackupAndExportManager.exportMonthlyReportCsv(summary, dateFormat, workSettings),
    []
  );

  const buildMonthlyExcelXml = useCallback(
    (
      summary: MonthlyReportSummary,
      periodTitle: string,
      dateFormat: JalaliDateFormat,
      workSettings: WorkSettings
    ) => BackupAndExportManager.exportExcelXml(summary, periodTitle, dateFormat, workSettings),
    []
  );

  const deleteAllData = useCallback(() => {
    AttendanceRepository.deleteAllUserData();
    setRecords(AttendanceRepository.getAllRecords());
    setHolidaysList(AttendanceRepository.getCustomHolidays());
    setSettings(AttendanceRepository.getSettings());
  }, []);

  const purchasePro = useCallback(() => {
    setBillingUiState(WebBillingManager.getUnconfiguredPurchaseState());
  }, []);

  const restoreProPurchase = useCallback(() => {
    setBillingUiState(WebBillingManager.getUnconfiguredRestoreState());
  }, []);

  const clearBillingFeedback = useCallback(() => {
    setBillingUiState(INITIAL_BILLING_UI_STATE);
  }, []);

  const checkForUpdatesManually = useCallback(async () => {
    const res = await UpdateChecker.checkForUpdates({ forceManualCheck: true });
    mutateSettings((s) => ({
      ...s,
      updateState: { ...s.updateState, lastCheckMillis: Date.now() },
    }));
    switch (res.type) {
      case 'disabled':
        showSnackbar('بررسی خودکار نسخه جدید هنوز به سرور انتشار متصل نشده است.');
        break;
      case 'up_to_date':
        showSnackbar('شما از آخرین نسخه کاربان استفاده می‌کنید.');
        break;
      case 'update_available':
        setAvailableUpdate(res.info);
        break;
      case 'failed':
        showSnackbar(res.messageFa);
        break;
      case 'skipped_cooldown':
        break;
    }
  }, [mutateSettings, showSnackbar]);

  const dismissUpdateDialog = useCallback(() => {
    if (availableUpdate) {
      mutateSettings((s) => ({
        ...s,
        updateState: {
          ...s.updateState,
          dismissedVersionCode: availableUpdate.latestVersionCode,
          lastCheckMillis: Date.now(),
        },
      }));
    }
    setAvailableUpdate(null);
  }, [availableUpdate, mutateSettings]);

  const finishSplashIntro = useCallback(() => {
    mutateSettings((s) => ({ ...s, hasSeenIntro: true }));
    setShowSplashIntro(false);
  }, [mutateSettings]);

  const replaySplashIntro = useCallback(() => {
    setShowSplashIntro(true);
  }, []);

  const unlockApp = useCallback(() => {
    setIsAppLocked(false);
  }, []);

  return (
    <KarbanContext.Provider
      value={{
        today,
        settings,
        proEntitlement,
        isProUnlocked,
        customAlarms,
        customHolidays,
        todayPrayerTimes,
        dashboardUiState,
        calendarUiState,
        reportsUiState,
        isAmbientPlaying,
        audioErrorMessage,
        billingUiState,
        availableUpdate,
        snackbarMessage,
        isAppLocked,
        showSplashIntro,
        showSnackbar,
        clearSnackbar,
        unlockApp,
        finishSplashIntro,
        replaySplashIntro,
        refreshToday,
        changeCalendarMonth,
        goToTodayInCalendar,
        selectCalendarDate,
        changeReportMonth,
        goToCurrentMonthReport,
        getRecordById,
        saveRecord,
        deleteRecord,
        toggleCustomHoliday,
        setThemeMode,
        setAppThemeOption,
        setCornerStyle,
        setCompactCards,
        toggleAmbientAudio,
        updateAudioSettings,
        setCustomAudio,
        updateReminderSettings,
        saveCustomAlarm,
        deleteCustomAlarm,
        updatePrayerSettings,
        updateDailyRequiredMinutes,
        updateExpectedStartMinutes,
        toggleWorkingDay,
        toggleWeekendDay,
        setUseCustomSchedule,
        updateCustomScheduleDay,
        updateOvertimeRule,
        updateOvertimeThreshold,
        setCountHolidayAsOvertime,
        updateAnnualLeaveQuota,
        updateDateFormat,
        setNewAppLockPin,
        setAppLockEnabled,
        setAppLockBiometric,
        setAppLockTimeout,
        setDemoMode,
        buildJsonBackup,
        parseBackupJson,
        parseImportedFile,
        applyBackup,
        applyImportPreview,
        buildMonthlyCsv,
        buildMonthlyExcelXml,
        deleteAllData,
        purchasePro,
        restoreProPurchase,
        clearBillingFeedback,
        checkForUpdatesManually,
        dismissUpdateDialog,
      }}
    >
      {children}
    </KarbanContext.Provider>
  );
};

export function useKarbanApp(): KarbanContextValue {
  const ctx = useContext(KarbanContext);
  if (!ctx) throw new Error('useKarbanApp must be used inside KarbanProvider');
  return ctx;
}
