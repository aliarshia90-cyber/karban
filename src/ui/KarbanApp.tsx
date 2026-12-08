import React, { useEffect, useRef, useState } from 'react';
import {
  Award,
  BarChart3,
  Calendar,
  Check,
  Home,
  Info,
  MonitorCog,
  Moon,
  Music,
  VolumeX,
  Plus,
  Settings,
  Sun,
} from 'lucide-react';
import { KarbanAudioManager } from '../audio/karbanAudioManager';
import {
  downloadTextFile,
  IMPORT_SOURCE_KIND_LABELS,
  KarbanBackupPayload,
  KarbanImportPreview,
} from '../data/export/backupAndExportManager';
import { PdfReportExporter } from '../data/export/pdfReportExporter';
import { JalaliDate, PersianFormatters } from '../domain/jalali/jalaliDate';
import {
  APP_VERSION_NAME,
  AttendanceRecord,
  hasPinConfigured,
  THEME_MODE_LABELS,
  ThemeMode,
} from '../domain/model/models';
import { WebAlarmScheduler } from '../notifications/webAlarmScheduler';
import { UpdateChecker } from '../update/updateChecker';
import { AppLockGate } from './components/AppLockGate';
import { ConfirmActionDialog } from './components/CommonComponents';
import { AboutScreen } from './screens/AboutScreen';
import { CalendarScreen } from './screens/CalendarScreen';
import { DashboardScreen } from './screens/DashboardScreen';
import { PrayerTimesScreen } from './screens/PrayerTimesScreen';
import { ProUpgradeScreen } from './screens/ProUpgradeScreen';
import { RecordEditorScreen } from './screens/RecordEditorScreen';
import { ReportsScreen } from './screens/ReportsScreen';
import { SettingsScreen } from './screens/SettingsScreen';
import { SplashIntroScreen } from './screens/SplashIntroScreen';
import { useKarbanApp } from './state/useKarbanApp';
import { KarbanThemeProvider, useKarbanTheme } from './theme/karbanTheme';

type KarbanTab = 'DASHBOARD' | 'CALENDAR' | 'REPORTS' | 'SETTINGS';
type SecondaryRoute = 'NONE' | 'PRAYER_TIMES' | 'ABOUT' | 'PRO_UPGRADE' | 'INTRO_REPLAY';

interface EditorSession {
  record: AttendanceRecord | null;
  initialDate: JalaliDate;
  isLeaveMode: boolean;
}

const TABS: Array<{ id: KarbanTab; label: string; icon: React.ReactNode }> = [
  { id: 'DASHBOARD', label: 'خانه', icon: <Home className="w-5 h-5" /> },
  { id: 'CALENDAR', label: 'تقویم', icon: <Calendar className="w-5 h-5" /> },
  { id: 'REPORTS', label: 'گزارش‌ها', icon: <BarChart3 className="w-5 h-5" /> },
  { id: 'SETTINGS', label: 'تنظیمات', icon: <Settings className="w-5 h-5" /> },
];

export const KarbanApp: React.FC = () => {
  const app = useKarbanApp();

  return (
    <KarbanThemeProvider
      themeMode={app.settings.themeMode}
      appThemeOption={app.settings.appThemeOption}
      cornerStyle={app.settings.cornerStyle}
      compactCards={app.settings.compactCards}
      isProUnlocked={app.isProUnlocked}
    >
      <KarbanShell />
    </KarbanThemeProvider>
  );
};

const KarbanShell: React.FC = () => {
  const app = useKarbanApp();
  const { colors } = useKarbanTheme();

  const [currentTab, setCurrentTab] = useState<KarbanTab>('DASHBOARD');
  const [secondaryRoute, setSecondaryRoute] = useState<SecondaryRoute>('NONE');
  const [editorSession, setEditorSession] = useState<EditorSession | null>(null);
  const [showThemeMenu, setShowThemeMenu] = useState(false);
  const [isCheckingUpdate, setIsCheckingUpdate] = useState(false);
  const [hasNotificationPermission, setHasNotificationPermission] = useState<boolean>(() =>
    WebAlarmScheduler.hasNotificationPermission()
  );

  const [pendingRestorePayload, setPendingRestorePayload] = useState<KarbanBackupPayload | null>(
    null
  );
  const [pendingImportPreview, setPendingImportPreview] = useState<KarbanImportPreview | null>(
    null
  );

  const restoreInputRef = useRef<HTMLInputElement | null>(null);
  const importInputRef = useRef<HTMLInputElement | null>(null);
  const audioInputRef = useRef<HTMLInputElement | null>(null);
  const themeMenuRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    app.refreshToday();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (!showThemeMenu) return;
    const onDown = (e: MouseEvent) => {
      if (themeMenuRef.current && !themeMenuRef.current.contains(e.target as Node)) {
        setShowThemeMenu(false);
      }
    };
    document.addEventListener('mousedown', onDown);
    return () => document.removeEventListener('mousedown', onDown);
  }, [showThemeMenu]);

  const requestNotificationPermission = async () => {
    const status = await WebAlarmScheduler.requestPermission();
    setHasNotificationPermission(status === 'granted');
    if (status === 'granted') {
      KarbanAudioManager.playSuccess();
      app.showSnackbar('مجوز نمایش اعلان مرورگر فعال شد.');
    } else if (status === 'denied') {
      KarbanAudioManager.playWarning();
      app.showSnackbar('مجوز اعلان توسط مرورگر مسدود شده است.');
    } else if (status === 'unsupported') {
      app.showSnackbar('مرورگر فعلی از اعلان سیستم پشتیبانی نمی‌کند؛ هشدار درون‌برنامه‌ای فعال است.');
    }
  };

  const handleRestoreFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const text = String(reader.result ?? '');
        const payload = app.parseBackupJson(text);
        setPendingRestorePayload(payload);
      } catch {
        KarbanAudioManager.playWarning();
        app.showSnackbar('ساختار فایل پشتیبان معتبر نیست.');
      }
    };
    reader.onerror = () => {
      KarbanAudioManager.playWarning();
      app.showSnackbar('خطا در خواندن فایل انتخاب‌شده.');
    };
    reader.readAsText(file, 'utf-8');
  };

  const handleImportFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const text = String(reader.result ?? '');
        const preview = app.parseImportedFile(text);
        setPendingImportPreview(preview);
      } catch (err) {
        KarbanAudioManager.playWarning();
        app.showSnackbar(
          err instanceof Error && err.message ? err.message : 'فایل انتخاب‌شده معتبر نیست.'
        );
      }
    };
    reader.onerror = () => {
      KarbanAudioManager.playWarning();
      app.showSnackbar('خطا در خواندن فایل انتخاب‌شده.');
    };
    reader.readAsText(file, 'utf-8');
  };

  const handleCustomAudioChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    const displayName = file.name || 'فایل صوتی انتخابی';
    // Persist small/medium audio files cleanly in localStorage via DataURL (up to 3MB)
    if (file.size <= 3 * 1024 * 1024) {
      const reader = new FileReader();
      reader.onload = () => {
        const dataUrl = String(reader.result ?? '');
        KarbanAudioManager.clearAudioError();
        app.setCustomAudio(dataUrl, displayName);
        KarbanAudioManager.playSuccess();
        app.showSnackbar(`موسیقی انتخابی «${displayName}» تنظیم شد.`);
      };
      reader.readAsDataURL(file);
    } else {
      const objectUrl = URL.createObjectURL(file);
      KarbanAudioManager.clearAudioError();
      app.setCustomAudio(objectUrl, displayName);
      KarbanAudioManager.playSuccess();
      app.showSnackbar(`موسیقی انتخابی «${displayName}» برای این نشست تنظیم شد.`);
    }
  };

  // App Lock Gate
  if (
    app.isProUnlocked &&
    app.isAppLocked &&
    app.settings.appLock.isEnabled &&
    hasPinConfigured(app.settings.appLock)
  ) {
    return (
      <AppLockGate
        appLockSettings={app.settings.appLock}
        onUnlockSuccess={app.unlockApp}
        onResetPinWithRecovery={(creds) => {
          app.setNewAppLockPin(creds);
          KarbanAudioManager.playSuccess();
        }}
      />
    );
  }

  // First-launch Splash or Replay
  if (app.showSplashIntro || secondaryRoute === 'INTRO_REPLAY') {
    const isReplay = secondaryRoute === 'INTRO_REPLAY';
    return (
      <SplashIntroScreen
        autoAdvanceOnFirstLaunch={!isReplay}
        onContinue={() => {
          KarbanAudioManager.playClick();
          if (app.showSplashIntro) app.finishSplashIntro();
          setSecondaryRoute('NONE');
        }}
      />
    );
  }

  const activeTabLabel = TABS.find((t) => t.id === currentTab)?.label ?? 'خانه';

  return (
    <div
      className="min-h-screen w-full flex flex-col"
      style={{ backgroundColor: 'var(--kb-bg)', color: 'var(--kb-on-bg)' }}
    >
      {/* Hidden File Pickers */}
      <input
        ref={restoreInputRef}
        type="file"
        accept=".json,application/json"
        className="hidden"
        onChange={handleRestoreFileChange}
      />
      <input
        ref={importInputRef}
        type="file"
        accept=".json,.csv,.xls,.xml,.txt,application/json,text/csv,application/vnd.ms-excel,text/xml"
        className="hidden"
        onChange={handleImportFileChange}
      />
      <input
        ref={audioInputRef}
        type="file"
        accept="audio/*"
        className="hidden"
        onChange={handleCustomAudioChange}
      />

      {/* Restore Confirmation Dialog */}
      {pendingRestorePayload && (
        <ConfirmActionDialog
          title="تایید بازیابی پشتیبان"
          message={`با بازیابی این فایل، داده‌های فعلی جایگزین می‌شوند (${PersianFormatters.toPersianDigits(
            pendingRestorePayload.records.length
          )} رکورد). آیا ادامه می‌دهید؟`}
          confirmText="بازیابی اطلاعات"
          isDestructive={false}
          onConfirm={() => {
            const payload = pendingRestorePayload;
            setPendingRestorePayload(null);
            app.applyBackup(payload);
            KarbanAudioManager.playSuccess();
            app.showSnackbar('بازیابی اطلاعات با موفقیت انجام شد.');
          }}
          onDismiss={() => setPendingRestorePayload(null)}
        />
      )}

      {/* Import Confirmation Dialog */}
      {pendingImportPreview && (
        <ConfirmActionDialog
          title="تایید وارد کردن فایل"
          message={
            pendingImportPreview.replacesAllExistingData
              ? `این فایل از نوع «${IMPORT_SOURCE_KIND_LABELS[pendingImportPreview.kind]}» است و با تایید شما، داده‌های فعلی جایگزین ${PersianFormatters.toPersianDigits(
                  pendingImportPreview.records.length
                )} رکورد خواهند شد.`
              : `این فایل از نوع «${IMPORT_SOURCE_KIND_LABELS[pendingImportPreview.kind]}» است و ${PersianFormatters.toPersianDigits(
                  pendingImportPreview.records.length
                )} رکورد معتبر از آن خوانده شد. آیا به سوابق شما اضافه شوند؟`
          }
          confirmText="وارد کردن داده‌ها"
          isDestructive={false}
          onConfirm={() => {
            const preview = pendingImportPreview;
            setPendingImportPreview(null);
            app.applyImportPreview(preview);
            KarbanAudioManager.playSuccess();
            app.showSnackbar('اطلاعات فایل با موفقیت وارد شدند.');
          }}
          onDismiss={() => setPendingImportPreview(null)}
        />
      )}

      {/* Remote Update Dialog */}
      {app.availableUpdate && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50"
          onClick={() => {
            if (!app.availableUpdate?.forceUpdate) app.dismissUpdateDialog();
          }}
        >
          <div
            className="w-full max-w-md p-5 shadow-xl border space-y-3"
            style={{
              backgroundColor: 'var(--kb-surface)',
              borderColor: 'var(--kb-outline-variant)',
              borderRadius: '24px',
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <h3 className="text-base font-bold">
              نسخه جدید کاربان منتشر شد (
              {PersianFormatters.toPersianDigits(app.availableUpdate.latestVersionName)})
            </h3>
            <p className="text-sm leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
              {app.availableUpdate.changelogFa ||
                'بهبودهای عملکردی و امکانات جدید در این نسخه اضافه شده است.'}
            </p>
            <div className="flex justify-end gap-2 pt-2">
              {!app.availableUpdate.forceUpdate && (
                <button
                  type="button"
                  onClick={app.dismissUpdateDialog}
                  className="px-3.5 py-2 text-sm font-semibold rounded-xl cursor-pointer"
                  style={{ color: 'var(--kb-primary)' }}
                >
                  بعداً
                </button>
              )}
              {UpdateChecker.isBazaarStoreLinkConfigured && (
                <a
                  href={UpdateChecker.bazaarStoreUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="px-4 py-2 text-sm font-bold rounded-xl no-underline"
                  style={{ backgroundColor: 'var(--kb-primary)', color: 'var(--kb-on-primary)' }}
                >
                  دریافت نسخه جدید
                </a>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Record Editor Overlay */}
      {editorSession && (
        <RecordEditorScreen
          existingRecord={editorSession.record}
          initialDate={editorSession.initialDate}
          initialIsLeaveMode={editorSession.isLeaveMode}
          settings={app.settings}
          customHolidays={app.customHolidays}
          onSave={(rec) => {
            app.saveRecord(rec);
            KarbanAudioManager.playSuccess();
            setEditorSession(null);
            app.showSnackbar('رکورد با موفقیت ذخیره شد.');
          }}
          onDelete={(id) => {
            app.deleteRecord(id);
            KarbanAudioManager.playWarning();
            setEditorSession(null);
            app.showSnackbar('رکورد حذف شد.');
          }}
          onBack={() => {
            KarbanAudioManager.playClick();
            setEditorSession(null);
          }}
        />
      )}

      {/* Secondary Routes */}
      {secondaryRoute === 'PRAYER_TIMES' && (
        <PrayerTimesScreen
          today={app.today}
          dateFormat={app.settings.dateFormat}
          prayerTimes={app.todayPrayerTimes}
          settings={app.settings.prayer}
          hasNotificationPermission={hasNotificationPermission}
          onRequestNotificationPermission={requestNotificationPermission}
          onUpdateSettings={(transform) => {
            KarbanAudioManager.playClick();
            app.updatePrayerSettings(transform);
          }}
          onPreviewSound={(opt, vol) => KarbanAudioManager.playAlertPreview(opt, vol)}
          onBack={() => {
            KarbanAudioManager.playClick();
            KarbanAudioManager.stopPreview();
            setSecondaryRoute('NONE');
          }}
        />
      )}

      {secondaryRoute === 'ABOUT' && (
        <AboutScreen
          onReplayIntro={() => {
            KarbanAudioManager.playClick();
            setSecondaryRoute('INTRO_REPLAY');
          }}
          onBack={() => {
            KarbanAudioManager.playClick();
            setSecondaryRoute('NONE');
          }}
        />
      )}

      {secondaryRoute === 'PRO_UPGRADE' && (
        <ProUpgradeScreen
          entitlement={app.proEntitlement}
          isProUnlocked={app.isProUnlocked}
          billingState={app.billingUiState}
          onPurchaseClick={() => {
            KarbanAudioManager.playClick();
            app.purchasePro();
          }}
          onRestoreClick={() => {
            KarbanAudioManager.playClick();
            app.restoreProPurchase();
          }}
          onBack={() => {
            KarbanAudioManager.playClick();
            app.clearBillingFeedback();
            setSecondaryRoute('NONE');
          }}
        />
      )}

      {/* Top App Bar */}
      <header
        className="sticky top-0 z-30 border-b px-3 sm:px-5 py-2 flex items-center justify-between gap-2"
        style={{
          backgroundColor: 'var(--kb-surface)',
          borderColor: 'var(--kb-outline-variant)',
        }}
      >
        <div className="flex items-center gap-2.5 min-w-0">
          <img
            src="/images/karban-logo.jpg"
            alt=""
            className="w-8 h-8 rounded-lg object-cover shrink-0"
          />
          <div className="min-w-0">
            <div className="flex items-center gap-1.5 flex-wrap">
              <h1 className="text-sm sm:text-base font-bold truncate">
                کاربان • {activeTabLabel}
              </h1>
              <span
                className="px-1.5 py-0.5 rounded-md text-[11px] font-semibold tabular-nums whitespace-nowrap shrink-0"
                style={{
                  backgroundColor: 'var(--kb-secondary-container)',
                  color: 'var(--kb-on-secondary-container)',
                }}
              >
                نسخه {PersianFormatters.toPersianDigits(APP_VERSION_NAME)}
              </span>
            </div>
            <p className="text-[11px] truncate" style={{ color: 'var(--kb-on-surface-variant)' }}>
              سازنده: جابر وجدانی
            </p>
          </div>
        </div>

        <div className="flex items-center gap-0.5 shrink-0">
          <button
            type="button"
            onClick={() => {
              KarbanAudioManager.playClick();
              setSecondaryRoute('PRO_UPGRADE');
            }}
            aria-label={app.isProUnlocked ? 'نسخه حرفه‌ای فعال' : 'ارتقا به نسخه حرفه‌ای'}
            className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-80 cursor-pointer"
            style={{ color: colors.proGold }}
          >
            <Award className="w-5 h-5" />
          </button>

          <button
            type="button"
            onClick={() => {
              KarbanAudioManager.playClick();
              app.toggleAmbientAudio();
            }}
            aria-label={
              app.settings.audio.ambientEnabled ? 'قطع موسیقی پس‌زمینه' : 'پخش موسیقی پس‌زمینه'
            }
            className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-80 cursor-pointer"
            style={{
              color: app.settings.audio.ambientEnabled
                ? 'var(--kb-secondary)'
                : 'var(--kb-on-surface-variant)',
            }}
          >
            {app.settings.audio.ambientEnabled ? (
              <Music className="w-5 h-5" />
            ) : (
              <VolumeX className="w-5 h-5" />
            )}
          </button>

          <div ref={themeMenuRef} className="relative">
            <button
              type="button"
              onClick={() => {
                KarbanAudioManager.playClick();
                setShowThemeMenu((prev) => !prev);
              }}
              aria-label={`تغییر پوسته (${THEME_MODE_LABELS[app.settings.themeMode]})`}
              className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-80 cursor-pointer"
            >
              {app.settings.themeMode === ThemeMode.LIGHT ? (
                <Sun className="w-5 h-5" />
              ) : app.settings.themeMode === ThemeMode.DARK ? (
                <Moon className="w-5 h-5" />
              ) : (
                <MonitorCog className="w-5 h-5" />
              )}
            </button>

            {showThemeMenu && (
              <div
                className="absolute left-0 mt-1.5 w-44 rounded-2xl border shadow-lg py-1 z-40"
                style={{
                  backgroundColor: 'var(--kb-surface)',
                  borderColor: 'var(--kb-outline-variant)',
                }}
              >
                {(Object.values(ThemeMode) as ThemeMode[]).map((mode) => (
                  <button
                    key={mode}
                    type="button"
                    onClick={() => {
                      KarbanAudioManager.playClick();
                      app.setThemeMode(mode);
                      setShowThemeMenu(false);
                    }}
                    className="w-full px-3 py-2.5 flex items-center justify-between text-xs font-medium hover:opacity-80 cursor-pointer"
                  >
                    <span className="flex items-center gap-2">
                      {mode === ThemeMode.LIGHT ? (
                        <Sun className="w-4 h-4" />
                      ) : mode === ThemeMode.DARK ? (
                        <Moon className="w-4 h-4" />
                      ) : (
                        <MonitorCog className="w-4 h-4" />
                      )}
                      <span>{THEME_MODE_LABELS[mode]}</span>
                    </span>
                    {app.settings.themeMode === mode && (
                      <Check className="w-4 h-4" style={{ color: 'var(--kb-secondary)' }} />
                    )}
                  </button>
                ))}
              </div>
            )}
          </div>

          <button
            type="button"
            onClick={() => {
              KarbanAudioManager.playClick();
              setSecondaryRoute('ABOUT');
            }}
            aria-label="درباره کاربان"
            className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-80 cursor-pointer"
          >
            <Info className="w-5 h-5" />
          </button>
        </div>
      </header>

      {/* Main Layout: Desktop Navigation Rail + Centered Content */}
      <div className="flex-1 flex min-h-0">
        <aside
          className="hidden md:flex flex-col w-24 shrink-0 border-l pt-4 pb-6 items-center gap-2 sticky top-[57px] h-[calc(100vh-57px)]"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
          }}
        >
          {TABS.map((tab) => {
            const active = currentTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => {
                  KarbanAudioManager.playClick();
                  setCurrentTab(tab.id);
                }}
                className="w-20 py-2.5 rounded-2xl flex flex-col items-center gap-1 text-xs font-semibold cursor-pointer transition"
                style={{
                  backgroundColor: active ? 'var(--kb-secondary-container)' : 'transparent',
                  color: active ? 'var(--kb-on-secondary-container)' : 'var(--kb-on-surface-variant)',
                }}
              >
                {tab.icon}
                <span className="whitespace-nowrap">{tab.label}</span>
              </button>
            );
          })}
        </aside>

        <main className="flex-1 min-w-0 flex justify-center">
          <div className="w-full max-w-[760px] p-4">
            {currentTab === 'DASHBOARD' && (
              <DashboardScreen
                uiState={app.dashboardUiState}
                isProUnlocked={app.isProUnlocked}
                onQuickAddAttendance={(date) => {
                  KarbanAudioManager.playClick();
                  setEditorSession({ record: null, initialDate: date, isLeaveMode: false });
                }}
                onQuickAddLeave={(date) => {
                  KarbanAudioManager.playClick();
                  setEditorSession({ record: null, initialDate: date, isLeaveMode: true });
                }}
                onEditRecord={(record) => {
                  KarbanAudioManager.playClick();
                  setEditorSession({
                    record,
                    initialDate: record.date,
                    isLeaveMode: record.recordType !== 'WORK',
                  });
                }}
                onDeleteRecord={(id) => {
                  app.deleteRecord(id);
                  KarbanAudioManager.playWarning();
                  app.showSnackbar('رکورد حذف شد.');
                }}
                onEnableDemoMode={() => {
                  app.setDemoMode(true);
                  KarbanAudioManager.playSuccess();
                  app.showSnackbar('داده‌های آزمایشی برای ماه جاری اضافه شدند.');
                }}
                onOpenCalendar={() => {
                  KarbanAudioManager.playClick();
                  setCurrentTab('CALENDAR');
                }}
                onOpenPrayerTimes={() => {
                  KarbanAudioManager.playClick();
                  setSecondaryRoute('PRAYER_TIMES');
                }}
                onOpenReports={() => {
                  KarbanAudioManager.playClick();
                  setCurrentTab('REPORTS');
                }}
                onOpenProUpgrade={() => {
                  KarbanAudioManager.playClick();
                  setSecondaryRoute('PRO_UPGRADE');
                }}
              />
            )}

            {currentTab === 'CALENDAR' && (
              <CalendarScreen
                uiState={app.calendarUiState}
                onPrevMonth={() => {
                  KarbanAudioManager.playClick();
                  app.changeCalendarMonth(-1);
                }}
                onNextMonth={() => {
                  KarbanAudioManager.playClick();
                  app.changeCalendarMonth(1);
                }}
                onGoToday={() => {
                  KarbanAudioManager.playClick();
                  app.goToTodayInCalendar();
                }}
                onSelectDate={(date) => {
                  KarbanAudioManager.playClick();
                  app.selectCalendarDate(date);
                }}
                onToggleCustomHoliday={(date) => {
                  KarbanAudioManager.playClick();
                  app.toggleCustomHoliday(date);
                }}
                onAddAttendanceForDate={(date) => {
                  KarbanAudioManager.playClick();
                  setEditorSession({ record: null, initialDate: date, isLeaveMode: false });
                }}
                onAddLeaveForDate={(date) => {
                  KarbanAudioManager.playClick();
                  setEditorSession({ record: null, initialDate: date, isLeaveMode: true });
                }}
                onEditRecord={(record) => {
                  KarbanAudioManager.playClick();
                  setEditorSession({
                    record,
                    initialDate: record.date,
                    isLeaveMode: record.recordType !== 'WORK',
                  });
                }}
                onDeleteRecord={(id) => {
                  app.deleteRecord(id);
                  KarbanAudioManager.playWarning();
                  app.showSnackbar('رکورد حذف شد.');
                }}
              />
            )}

            {currentTab === 'REPORTS' && (
              <ReportsScreen
                uiState={app.reportsUiState}
                isProUnlocked={app.isProUnlocked}
                onPrevMonth={() => {
                  KarbanAudioManager.playClick();
                  app.changeReportMonth(-1);
                }}
                onNextMonth={() => {
                  KarbanAudioManager.playClick();
                  app.changeReportMonth(1);
                }}
                onGoCurrentMonth={() => {
                  KarbanAudioManager.playClick();
                  app.goToCurrentMonthReport();
                }}
                onExportCsv={(summary) => {
                  KarbanAudioManager.playClick();
                  const csv = app.buildMonthlyCsv(summary, app.settings.dateFormat, app.settings);
                  const filename = `karban_report_${summary.year}_${String(summary.month).padStart(
                    2,
                    '0'
                  )}.csv`;
                  downloadTextFile(filename, csv, 'text/csv;charset=utf-8');
                  KarbanAudioManager.playSuccess();
                  app.showSnackbar('فایل CSV گزارش ماهانه دانلود شد.');
                }}
                onExportPdf={async (summary, periodTitle) => {
                  KarbanAudioManager.playClick();
                  if (!app.isProUnlocked) {
                    setSecondaryRoute('PRO_UPGRADE');
                    return;
                  }
                  try {
                    const filename = `karban_report_${summary.year}_${String(
                      summary.month
                    ).padStart(2, '0')}.pdf`;
                    await PdfReportExporter.exportMonthlyPdf({
                      filename,
                      summary,
                      periodTitle,
                      dateFormat: app.settings.dateFormat,
                      settings: app.settings,
                    });
                    KarbanAudioManager.playSuccess();
                    app.showSnackbar('فایل PDF فارسی با موفقیت ایجاد شد.');
                  } catch {
                    KarbanAudioManager.playWarning();
                    app.showSnackbar('خطا در تولید فایل PDF.');
                  }
                }}
                onExportExcel={(summary, periodTitle) => {
                  KarbanAudioManager.playClick();
                  if (!app.isProUnlocked) {
                    setSecondaryRoute('PRO_UPGRADE');
                    return;
                  }
                  const xml = app.buildMonthlyExcelXml(
                    summary,
                    periodTitle,
                    app.settings.dateFormat,
                    app.settings
                  );
                  const filename = `karban_report_${summary.year}_${String(summary.month).padStart(
                    2,
                    '0'
                  )}.xls`;
                  downloadTextFile(filename, xml, 'application/vnd.ms-excel;charset=utf-8');
                  KarbanAudioManager.playSuccess();
                  app.showSnackbar('فایل اکسل گزارش ماهانه دانلود شد.');
                }}
                onRequestImportFile={() => {
                  KarbanAudioManager.playClick();
                  if (!app.isProUnlocked) {
                    setSecondaryRoute('PRO_UPGRADE');
                  } else {
                    importInputRef.current?.click();
                  }
                }}
                onOpenProUpgrade={() => {
                  KarbanAudioManager.playClick();
                  setSecondaryRoute('PRO_UPGRADE');
                }}
                onEditRecord={(record) => {
                  KarbanAudioManager.playClick();
                  setEditorSession({
                    record,
                    initialDate: record.date,
                    isLeaveMode: record.recordType !== 'WORK',
                  });
                }}
                onDeleteRecord={(id) => {
                  app.deleteRecord(id);
                  KarbanAudioManager.playWarning();
                  app.showSnackbar('رکورد حذف شد.');
                }}
              />
            )}

            {currentTab === 'SETTINGS' && (
              <SettingsScreen
                settings={app.settings}
                today={app.today}
                isProUnlocked={app.isProUnlocked}
                customAlarms={app.customAlarms}
                canUseBiometric={false}
                isAmbientPlaying={app.isAmbientPlaying}
                audioErrorMessage={app.audioErrorMessage}
                isCheckingUpdate={isCheckingUpdate}
                hasNotificationPermission={hasNotificationPermission}
                onRequestNotificationPermission={requestNotificationPermission}
                onSelectTheme={(mode) => {
                  KarbanAudioManager.playClick();
                  app.setThemeMode(mode);
                }}
                onSelectAppTheme={(opt) => {
                  KarbanAudioManager.playClick();
                  app.setAppThemeOption(opt);
                }}
                onSelectCornerStyle={(style) => {
                  KarbanAudioManager.playClick();
                  app.setCornerStyle(style);
                }}
                onToggleCompactCards={(compact) => {
                  KarbanAudioManager.playClick();
                  app.setCompactCards(compact);
                }}
                onUpdateAudio={app.updateAudioSettings}
                onPickCustomAudio={() => {
                  KarbanAudioManager.playClick();
                  audioInputRef.current?.click();
                }}
                onClearCustomAudio={() => {
                  KarbanAudioManager.playClick();
                  KarbanAudioManager.clearAudioError();
                  app.setCustomAudio(null, null);
                }}
                onPlayPauseAmbient={() => {
                  KarbanAudioManager.playClick();
                  if (app.isAmbientPlaying) KarbanAudioManager.pauseAmbient();
                  else KarbanAudioManager.playAmbient();
                }}
                onStopAmbient={() => {
                  KarbanAudioManager.playClick();
                  KarbanAudioManager.stopAmbient();
                }}
                onUpdateReminders={app.updateReminderSettings}
                onSaveCustomAlarm={(alarm) => {
                  app.saveCustomAlarm(alarm);
                  KarbanAudioManager.playSuccess();
                }}
                onDeleteCustomAlarm={(id) => {
                  app.deleteCustomAlarm(id);
                  KarbanAudioManager.playWarning();
                }}
                onPreviewSound={(opt, vol) => KarbanAudioManager.playAlertPreview(opt, vol)}
                onSetNewPin={(creds) => {
                  app.setNewAppLockPin(creds);
                  KarbanAudioManager.playSuccess();
                }}
                onToggleLockEnabled={app.setAppLockEnabled}
                onToggleBiometric={app.setAppLockBiometric}
                onUpdateLockTimeout={app.setAppLockTimeout}
                onOpenProUpgrade={() => {
                  KarbanAudioManager.playClick();
                  setSecondaryRoute('PRO_UPGRADE');
                }}
                onCheckForUpdate={async () => {
                  KarbanAudioManager.playClick();
                  setIsCheckingUpdate(true);
                  await app.checkForUpdatesManually();
                  setIsCheckingUpdate(false);
                }}
                onOpenPrayerTimes={() => {
                  KarbanAudioManager.playClick();
                  setSecondaryRoute('PRAYER_TIMES');
                }}
                onOpenAbout={() => {
                  KarbanAudioManager.playClick();
                  setSecondaryRoute('ABOUT');
                }}
                onReplayIntro={() => {
                  KarbanAudioManager.playClick();
                  setSecondaryRoute('INTRO_REPLAY');
                }}
                onUpdateDailyRequiredMinutes={app.updateDailyRequiredMinutes}
                onUpdateExpectedStartMinutes={app.updateExpectedStartMinutes}
                onToggleWorkingDay={app.toggleWorkingDay}
                onToggleWeekendDay={app.toggleWeekendDay}
                onSetUseCustomSchedule={app.setUseCustomSchedule}
                onUpdateCustomScheduleDay={app.updateCustomScheduleDay}
                onUpdateOvertimeRule={app.updateOvertimeRule}
                onUpdateOvertimeThreshold={app.updateOvertimeThreshold}
                onSetCountHolidayAsOvertime={app.setCountHolidayAsOvertime}
                onUpdateAnnualLeaveQuota={app.updateAnnualLeaveQuota}
                onUpdateDateFormat={app.updateDateFormat}
                onExportJsonBackup={() => {
                  KarbanAudioManager.playClick();
                  const json = app.buildJsonBackup();
                  downloadTextFile(
                    `karban_backup_${app.today.key}.json`,
                    json,
                    'application/json;charset=utf-8'
                  );
                  KarbanAudioManager.playSuccess();
                  app.showSnackbar('فایل پشتیبان کامل JSON دانلود شد.');
                }}
                onRequestJsonRestore={() => {
                  KarbanAudioManager.playClick();
                  restoreInputRef.current?.click();
                }}
                onRequestImportFile={() => {
                  KarbanAudioManager.playClick();
                  if (!app.isProUnlocked) {
                    setSecondaryRoute('PRO_UPGRADE');
                  } else {
                    importInputRef.current?.click();
                  }
                }}
                onToggleDemoMode={(enabled) => {
                  app.setDemoMode(enabled);
                  if (enabled) KarbanAudioManager.playSuccess();
                  else KarbanAudioManager.playWarning();
                  app.showSnackbar(
                    enabled ? 'حالت آزمایشی فعال شد.' : 'داده‌های آزمایشی حذف شدند.'
                  );
                }}
                onDeleteAllData={() => {
                  app.deleteAllData();
                  KarbanAudioManager.playWarning();
                  app.showSnackbar('تمام اطلاعات با موفقیت پاکسازی شد.');
                }}
              />
            )}
          </div>
        </main>
      </div>

      {/* Floating Action Button */}
      {(currentTab === 'DASHBOARD' || currentTab === 'CALENDAR') && !editorSession && secondaryRoute === 'NONE' && (
        <button
          type="button"
          onClick={() => {
            KarbanAudioManager.playClick();
            const targetDate =
              currentTab === 'CALENDAR' ? app.calendarUiState.selectedDate : app.today;
            setEditorSession({ record: null, initialDate: targetDate, isLeaveMode: false });
          }}
          aria-label="ثبت تردد جدید"
          className="fixed bottom-20 md:bottom-6 left-5 z-30 w-14 h-14 rounded-2xl shadow-lg flex items-center justify-center cursor-pointer transition hover:scale-105 active:scale-95"
          style={{
            backgroundColor: 'var(--kb-secondary)',
            color: 'var(--kb-on-secondary)',
          }}
        >
          <Plus className="w-6 h-6" />
        </button>
      )}

      {/* Mobile Bottom Navigation */}
      <nav
        className="md:hidden sticky bottom-0 z-30 border-t grid grid-cols-4 py-1.5"
        style={{
          backgroundColor: 'var(--kb-surface)',
          borderColor: 'var(--kb-outline-variant)',
        }}
      >
        {TABS.map((tab) => {
          const active = currentTab === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => {
                KarbanAudioManager.playClick();
                setCurrentTab(tab.id);
              }}
              className="flex flex-col items-center justify-center py-1 gap-0.5 text-xs font-semibold cursor-pointer"
              style={{
                color: active ? 'var(--kb-primary)' : 'var(--kb-on-surface-variant)',
              }}
            >
              <span
                className="px-3.5 py-1 rounded-full"
                style={{
                  backgroundColor: active ? 'var(--kb-secondary-container)' : 'transparent',
                  color: active
                    ? 'var(--kb-on-secondary-container)'
                    : 'var(--kb-on-surface-variant)',
                }}
              >
                {tab.icon}
              </span>
              <span className="whitespace-nowrap">{tab.label}</span>
            </button>
          );
        })}
      </nav>

      {/* Global Snackbar */}
      {app.snackbarMessage && (
        <div
          role="status"
          onClick={app.clearSnackbar}
          className="fixed bottom-20 md:bottom-6 right-5 z-50 max-w-sm px-4 py-3 rounded-2xl shadow-lg text-xs sm:text-sm font-semibold cursor-pointer"
          style={{
            backgroundColor: 'var(--kb-primary)',
            color: 'var(--kb-on-primary)',
          }}
        >
          {app.snackbarMessage}
        </div>
      )}
    </div>
  );
};
