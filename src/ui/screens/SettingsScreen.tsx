import React, { useState } from 'react';
import {
  Clock,
  Download,
  Minus,
  Plus,
  RotateCcw,
  Trash2,
  Upload,
} from 'lucide-react';
import {
  JALALI_DATE_FORMAT_META,
  JALALI_WEEKDAY_NAMES,
  JalaliDate,
  JalaliDateFormat,
  PersianFormatters,
} from '../../domain/jalali/jalaliDate';
import {
  AlertSoundOption,
  APP_VERSION_NAME,
  AppearanceCornerStyle,
  AppThemeOption,
  AudioSettings,
  CustomAlarm,
  OVERTIME_RULE_META,
  OvertimeRule,
  ReminderSettings,
  ThemeMode,
  WorkSettings,
} from '../../domain/model/models';
import { GeneratedPinCredentials } from '../../security/appLockManager';
import { ConfirmActionDialog, PersianTimePickerDialog } from '../components/CommonComponents';
import { ProBadgeChip } from '../components/ProChartsAndBadges';
import { useKarbanTheme } from '../theme/karbanTheme';
import {
  AppLockProSection,
  CustomAlarmsProSection,
  ProThemeAndAppearanceSection,
  UpdateAndProStatusSection,
} from './SettingsProSections';
import {
  AudioSettingsSection,
  PrayerAndAboutLinksSection,
  RemindersSettingsSection,
  ThemeSettingsSection,
} from './SettingsSections';

interface SettingsScreenProps {
  settings: WorkSettings;
  today: JalaliDate;
  isProUnlocked: boolean;
  customAlarms: CustomAlarm[];
  canUseBiometric: boolean;
  isAmbientPlaying: boolean;
  audioErrorMessage: string | null;
  isCheckingUpdate: boolean;
  hasNotificationPermission: boolean;
  onRequestNotificationPermission: () => void;
  onSelectTheme: (mode: ThemeMode) => void;
  onSelectAppTheme: (option: AppThemeOption) => void;
  onSelectCornerStyle: (style: AppearanceCornerStyle) => void;
  onToggleCompactCards: (compact: boolean) => void;
  onUpdateAudio: (transform: (prev: AudioSettings) => AudioSettings) => void;
  onPickCustomAudio: () => void;
  onClearCustomAudio: () => void;
  onPlayPauseAmbient: () => void;
  onStopAmbient: () => void;
  onUpdateReminders: (transform: (prev: ReminderSettings) => ReminderSettings) => void;
  onSaveCustomAlarm: (alarm: CustomAlarm) => void;
  onDeleteCustomAlarm: (id: number) => void;
  onPreviewSound: (option: AlertSoundOption, volume: number) => void;
  onSetNewPin: (creds: GeneratedPinCredentials) => void;
  onToggleLockEnabled: (enabled: boolean) => void;
  onToggleBiometric: (enabled: boolean) => void;
  onUpdateLockTimeout: (seconds: number) => void;
  onOpenProUpgrade: () => void;
  onCheckForUpdate: () => void;
  onOpenPrayerTimes: () => void;
  onOpenAbout: () => void;
  onReplayIntro: () => void;
  onUpdateDailyRequiredMinutes: (minutes: number) => void;
  onUpdateExpectedStartMinutes: (minutes: number) => void;
  onToggleWorkingDay: (dayIndex: number) => void;
  onToggleWeekendDay: (dayIndex: number) => void;
  onSetUseCustomSchedule: (enabled: boolean) => void;
  onUpdateCustomScheduleDay: (dayIndex: number, minutes: number) => void;
  onUpdateOvertimeRule: (rule: OvertimeRule) => void;
  onUpdateOvertimeThreshold: (minutes: number) => void;
  onSetCountHolidayAsOvertime: (enabled: boolean) => void;
  onUpdateAnnualLeaveQuota: (days: number) => void;
  onUpdateDateFormat: (format: JalaliDateFormat) => void;
  onExportJsonBackup: () => void;
  onRequestJsonRestore: () => void;
  onRequestImportFile: () => void;
  onToggleDemoMode: (enabled: boolean) => void;
  onDeleteAllData: () => void;
}

export const SettingsScreen: React.FC<SettingsScreenProps> = (props) => {
  const { settings, today, isProUnlocked } = props;
  const { appearance } = useKarbanTheme();
  const [showDisableDemoConfirm, setShowDisableDemoConfirm] = useState(false);
  const [showDeleteAllConfirm, setShowDeleteAllConfirm] = useState(false);
  const [showExpectedStartPicker, setShowExpectedStartPicker] = useState(false);

  return (
    <div
      className="w-full flex flex-col pb-24"
      style={{ gap: appearance.compactCards ? '10px' : '14px' }}
    >
      {showExpectedStartPicker && (
        <PersianTimePickerDialog
          title="ساعت شروع استاندارد شیفت"
          initialMinutes={settings.expectedStartMinutes}
          onConfirm={(mins) => {
            props.onUpdateExpectedStartMinutes(mins);
            setShowExpectedStartPicker(false);
          }}
          onDismiss={() => setShowExpectedStartPicker(false)}
        />
      )}

      {showDisableDemoConfirm && (
        <ConfirmActionDialog
          title="خروج از حالت آزمایشی"
          message="با غیرفعال کردن حالت آزمایشی، فقط رکوردهای نمونه حذف می‌شوند و اطلاعات شخصی شما دست‌نخورده باقی می‌ماند. ادامه می‌دهید؟"
          confirmText="حذف داده‌های نمونه"
          onConfirm={() => {
            setShowDisableDemoConfirm(false);
            props.onToggleDemoMode(false);
          }}
          onDismiss={() => setShowDisableDemoConfirm(false)}
        />
      )}

      {showDeleteAllConfirm && (
        <ConfirmActionDialog
          title="حذف کامل تمام اطلاعات"
          message="تمام رکوردهای حضور، مرخصی‌ها و تعطیلات ثبت‌شده برای همیشه پاک می‌شوند. آیا مطمئن هستید؟"
          confirmText="حذف کامل"
          onConfirm={() => {
            setShowDeleteAllConfirm(false);
            props.onDeleteAllData();
          }}
          onDismiss={() => setShowDeleteAllConfirm(false)}
        />
      )}

      {/* Header + Version Badge */}
      <div className="flex items-center justify-between gap-2">
        <h2 className="text-xl font-bold" style={{ color: 'var(--kb-on-surface)' }}>
          تنظیمات کاربان
        </h2>
        <span
          className="px-3 py-1 rounded-xl text-xs font-bold tabular-nums whitespace-nowrap"
          style={{
            backgroundColor: 'var(--kb-secondary-container)',
            color: 'var(--kb-on-secondary-container)',
          }}
        >
          نسخه {PersianFormatters.toPersianDigits(APP_VERSION_NAME)}
        </span>
      </div>

      <UpdateAndProStatusSection
        isProUnlocked={isProUnlocked}
        isCheckingUpdate={props.isCheckingUpdate}
        onOpenProUpgrade={props.onOpenProUpgrade}
        onCheckForUpdate={props.onCheckForUpdate}
      />

      <ThemeSettingsSection themeMode={settings.themeMode} onSelectTheme={props.onSelectTheme} />

      <ProThemeAndAppearanceSection
        selectedThemeOption={settings.appThemeOption}
        cornerStyle={settings.cornerStyle}
        compactCards={settings.compactCards}
        isProUnlocked={isProUnlocked}
        onSelectAppTheme={props.onSelectAppTheme}
        onSelectCornerStyle={props.onSelectCornerStyle}
        onToggleCompactCards={props.onToggleCompactCards}
        onOpenProUpgrade={props.onOpenProUpgrade}
      />

      <AudioSettingsSection
        audio={settings.audio}
        isProUnlocked={isProUnlocked}
        isAmbientPlaying={props.isAmbientPlaying}
        audioErrorMessage={props.audioErrorMessage}
        onUpdateAudio={props.onUpdateAudio}
        onPickCustomAudio={props.onPickCustomAudio}
        onClearCustomAudio={props.onClearCustomAudio}
        onPlayPauseAmbient={props.onPlayPauseAmbient}
        onStopAmbient={props.onStopAmbient}
        onOpenProUpgrade={props.onOpenProUpgrade}
      />

      <RemindersSettingsSection
        reminders={settings.reminders}
        hasNotificationPermission={props.hasNotificationPermission}
        onRequestNotificationPermission={props.onRequestNotificationPermission}
        onUpdateReminders={props.onUpdateReminders}
        onPreviewSound={props.onPreviewSound}
      />

      <CustomAlarmsProSection
        alarms={props.customAlarms}
        isProUnlocked={isProUnlocked}
        hasNotificationPermission={props.hasNotificationPermission}
        onRequestNotificationPermission={props.onRequestNotificationPermission}
        onSaveAlarm={props.onSaveCustomAlarm}
        onDeleteAlarm={props.onDeleteCustomAlarm}
        onPreviewSound={props.onPreviewSound}
        onOpenProUpgrade={props.onOpenProUpgrade}
      />

      <AppLockProSection
        appLock={settings.appLock}
        isProUnlocked={isProUnlocked}
        canUseBiometric={props.canUseBiometric}
        onSetNewPin={props.onSetNewPin}
        onToggleLockEnabled={props.onToggleLockEnabled}
        onToggleBiometric={props.onToggleBiometric}
        onUpdateLockTimeout={props.onUpdateLockTimeout}
        onOpenProUpgrade={props.onOpenProUpgrade}
      />

      <PrayerAndAboutLinksSection
        prayerSettings={settings.prayer}
        onOpenPrayerTimes={props.onOpenPrayerTimes}
        onOpenAbout={props.onOpenAbout}
        onReplayIntro={props.onReplayIntro}
      />

      {/* Work Hours, Expected Start & Schedule */}
      <SettingsCard title="ساعات موظف و برنامه کاری">
        <StepperRow
          label="ساعت موظف روزانه"
          valueText={PersianFormatters.formatDurationWords(settings.dailyRequiredMinutes)}
          onDecrement={() =>
            props.onUpdateDailyRequiredMinutes(settings.dailyRequiredMinutes - 15)
          }
          onIncrement={() =>
            props.onUpdateDailyRequiredMinutes(settings.dailyRequiredMinutes + 15)
          }
        />

        <div className="flex items-center justify-between gap-2">
          <div className="min-w-0 flex-1">
            <span className="block text-sm font-medium">ساعت شروع استاندارد شیفت (مبنای تاخیر)</span>
            <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
              ورود بعد از این ساعت به عنوان تاخیر محاسبه می‌شود
            </span>
          </div>
          <button
            type="button"
            onClick={() => setShowExpectedStartPicker(true)}
            className="h-9 px-3 rounded-[10px] border inline-flex items-center gap-1.5 text-xs font-bold tabular-nums cursor-pointer shrink-0"
            style={{ borderColor: 'var(--kb-outline)', color: 'var(--kb-primary)' }}
          >
            <Clock className="w-4 h-4" />
            <span>{PersianFormatters.formatTimeOfDay(settings.expectedStartMinutes)}</span>
          </button>
        </div>

        <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

        <div className="space-y-1.5">
          <span className="block text-sm font-semibold">روزهای کاری هفته</span>
          <div className="flex flex-wrap gap-1.5">
            {JALALI_WEEKDAY_NAMES.map((name, idx) => {
              const selected = settings.workingDays.includes(idx);
              return (
                <button
                  key={name}
                  type="button"
                  onClick={() => props.onToggleWorkingDay(idx)}
                  className="h-8 px-2.5 rounded-lg border text-xs font-medium cursor-pointer"
                  style={{
                    backgroundColor: selected
                      ? 'var(--kb-primary-container)'
                      : 'var(--kb-surface-variant)',
                    borderColor: selected ? 'var(--kb-primary)' : 'transparent',
                    color: selected ? 'var(--kb-on-primary-container)' : 'var(--kb-on-surface)',
                  }}
                >
                  {name}
                </button>
              );
            })}
          </div>
        </div>

        <div className="space-y-1.5">
          <span className="block text-sm font-semibold">روزهای تعطیل پایان هفته</span>
          <div className="flex flex-wrap gap-1.5">
            {JALALI_WEEKDAY_NAMES.map((name, idx) => {
              const selected = settings.weekendDays.includes(idx);
              return (
                <button
                  key={name}
                  type="button"
                  onClick={() => props.onToggleWeekendDay(idx)}
                  className="h-8 px-2.5 rounded-lg border text-xs font-medium cursor-pointer"
                  style={{
                    backgroundColor: selected
                      ? 'var(--kb-primary-container)'
                      : 'var(--kb-surface-variant)',
                    borderColor: selected ? 'var(--kb-primary)' : 'transparent',
                    color: selected ? 'var(--kb-on-primary-container)' : 'var(--kb-on-surface)',
                  }}
                >
                  {name}
                </button>
              );
            })}
          </div>
        </div>

        <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

        <div className="flex items-center justify-between gap-3">
          <div className="flex-1 min-w-0">
            <span className="block text-sm font-semibold">برنامه ساعتی سفارشی روزهای هفته</span>
            <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
              تعیین ساعت موظف متفاوت برای هر روز (مثلاً پنج‌شنبه ۴ ساعت)
            </span>
          </div>
          <input
            type="checkbox"
            checked={settings.useCustomSchedule}
            onChange={(e) => props.onSetUseCustomSchedule(e.target.checked)}
            className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer shrink-0"
            aria-label="برنامه ساعتی سفارشی روزهای هفته"
          />
        </div>

        {settings.useCustomSchedule && (
          <div className="space-y-2 pt-1">
            {[...settings.workingDays]
              .sort((a, b) => a - b)
              .map((dayIdx) => {
                const mins =
                  settings.customScheduleMinutes[dayIdx] ?? settings.dailyRequiredMinutes;
                return (
                  <StepperRow
                    key={dayIdx}
                    label={JALALI_WEEKDAY_NAMES[dayIdx]}
                    valueText={PersianFormatters.formatDurationCompact(mins)}
                    onDecrement={() => props.onUpdateCustomScheduleDay(dayIdx, mins - 30)}
                    onIncrement={() => props.onUpdateCustomScheduleDay(dayIdx, mins + 30)}
                  />
                );
              })}
          </div>
        )}
      </SettingsCard>

      {/* Overtime Rules */}
      <SettingsCard title="قوانین محاسبه اضافه‌کاری">
        <div className="space-y-2">
          {(Object.values(OvertimeRule) as OvertimeRule[]).map((rule) => {
            const meta = OVERTIME_RULE_META[rule];
            return (
              <label key={rule} className="flex items-start gap-2.5 py-1 cursor-pointer">
                <input
                  type="radio"
                  name="overtime_rule"
                  checked={settings.overtimeRule === rule}
                  onChange={() => props.onUpdateOvertimeRule(rule)}
                  className="mt-1 accent-[var(--kb-primary)] cursor-pointer"
                />
                <div>
                  <span className="block text-sm font-semibold">{meta.titleFa}</span>
                  <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                    {meta.descriptionFa}
                  </span>
                </div>
              </label>
            );
          })}
        </div>

        {settings.overtimeRule === OvertimeRule.THRESHOLD_EXCESS && (
          <StepperRow
            label="آستانه حداقل اضافه‌کاری"
            valueText={`${PersianFormatters.toPersianDigits(
              settings.overtimeThresholdMinutes
            )} دقیقه`}
            onDecrement={() =>
              props.onUpdateOvertimeThreshold(settings.overtimeThresholdMinutes - 5)
            }
            onIncrement={() =>
              props.onUpdateOvertimeThreshold(settings.overtimeThresholdMinutes + 5)
            }
          />
        )}

        <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

        <div className="flex items-center justify-between gap-3">
          <div className="flex-1 min-w-0">
            <span className="block text-sm font-semibold">کارکرد در تعطیلات = اضافه‌کاری</span>
            <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
              تمام ساعات کارکرد در روزهای تعطیل و آخر هفته به عنوان اضافه‌کاری ثبت شود
            </span>
          </div>
          <input
            type="checkbox"
            checked={settings.countHolidayWorkAsOvertime}
            onChange={(e) => props.onSetCountHolidayAsOvertime(e.target.checked)}
            className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer shrink-0"
            aria-label="کارکرد در تعطیلات مساوی اضافه‌کاری"
          />
        </div>
      </SettingsCard>

      {/* Leave Quota & Jalali Format */}
      <SettingsCard title="سهمیه مرخصی و قالب تاریخ">
        <StepperRow
          label="سقف مرخصی استحقاقی سالانه"
          valueText={`${PersianFormatters.toPersianDigits(settings.annualLeaveQuotaDays)} روز`}
          onDecrement={() => props.onUpdateAnnualLeaveQuota(settings.annualLeaveQuotaDays - 1)}
          onIncrement={() => props.onUpdateAnnualLeaveQuota(settings.annualLeaveQuotaDays + 1)}
        />

        <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

        <span className="block text-sm font-semibold">قالب نمایش تاریخ جلالی</span>
        <div className="space-y-1.5">
          {(Object.values(JalaliDateFormat) as JalaliDateFormat[]).map((fmt) => (
            <label key={fmt} className="flex items-center gap-2.5 py-1 cursor-pointer">
              <input
                type="radio"
                name="jalali_date_format"
                checked={settings.dateFormat === fmt}
                onChange={() => props.onUpdateDateFormat(fmt)}
                className="accent-[var(--kb-primary)] cursor-pointer"
              />
              <div>
                <span className="block text-sm font-medium">
                  {JALALI_DATE_FORMAT_META[fmt].label}
                </span>
                <span className="block text-xs" style={{ color: 'var(--kb-secondary)' }}>
                  {today.format(fmt)}
                </span>
              </div>
            </label>
          ))}
        </div>
      </SettingsCard>

      {/* Backup, Restore, Import & Demo Mode */}
      <SettingsCard title="پشتیبان‌گیری، وارد کردن فایل و داده‌ها">
        <p className="text-xs leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
          تمام اطلاعات به صورت آفلاین در حافظه مرورگر نگهداری می‌شوند. می‌توانید نسخه پشتیبان کامل JSON تهیه یا بازیابی کنید.
        </p>

        <div className="grid grid-cols-2 gap-2.5">
          <button
            type="button"
            onClick={props.onExportJsonBackup}
            className="h-11 px-3 flex items-center justify-center gap-1.5 text-sm font-bold cursor-pointer whitespace-nowrap"
            style={{
              backgroundColor: 'var(--kb-primary)',
              color: 'var(--kb-on-primary)',
              borderRadius: 'var(--kb-button-radius)',
            }}
          >
            <Download className="w-4 h-4 shrink-0" />
            <span>پشتیبان کامل</span>
          </button>

          <button
            type="button"
            onClick={props.onRequestJsonRestore}
            className="h-11 px-3 border flex items-center justify-center gap-1.5 text-sm font-semibold cursor-pointer whitespace-nowrap"
            style={{
              borderColor: 'var(--kb-outline)',
              color: 'var(--kb-primary)',
              borderRadius: 'var(--kb-button-radius)',
            }}
          >
            <RotateCcw className="w-4 h-4 shrink-0" />
            <span>بازیابی JSON</span>
          </button>
        </div>

        <button
          type="button"
          onClick={() => (isProUnlocked ? props.onRequestImportFile() : props.onOpenProUpgrade())}
          className="w-full h-11 px-3 border flex items-center justify-center gap-2 text-xs sm:text-sm font-semibold cursor-pointer"
          style={{
            borderColor: 'var(--kb-outline)',
            color: 'var(--kb-primary)',
            borderRadius: 'var(--kb-button-radius)',
          }}
        >
          <Upload className="w-4 h-4 shrink-0" />
          <span>وارد کردن گزارش یا پشتیبان (CSV / XLS / JSON)</span>
          {!isProUnlocked && <ProBadgeChip label="Pro" />}
        </button>

        <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

        <div className="flex items-center justify-between gap-3">
          <div className="flex-1 min-w-0">
            <span className="block text-sm font-semibold">حالت آزمایشی (داده‌های نمونه)</span>
            <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
              افزودن رکوردهای نمونه برای مشاهده گزارش‌ها و تقویم
            </span>
          </div>
          <input
            type="checkbox"
            checked={settings.isDemoModeEnabled}
            onChange={(e) => {
              if (e.target.checked) props.onToggleDemoMode(true);
              else setShowDisableDemoConfirm(true);
            }}
            className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer shrink-0"
            aria-label="حالت آزمایشی"
          />
        </div>

        <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

        <button
          type="button"
          onClick={() => setShowDeleteAllConfirm(true)}
          className="w-full h-11 px-3 border flex items-center justify-center gap-1.5 text-sm font-semibold cursor-pointer"
          style={{
            borderColor: 'var(--kb-error)',
            color: 'var(--kb-error)',
            borderRadius: 'var(--kb-button-radius)',
          }}
        >
          <Trash2 className="w-4 h-4 shrink-0" />
          <span>پاکسازی کامل تمام اطلاعات</span>
        </button>
      </SettingsCard>

      {/* Developer Credit Footer */}
      <section
        className="w-full p-4 text-center space-y-1"
        style={{
          backgroundColor: 'var(--kb-surface-variant)',
          borderRadius: 'var(--kb-card-radius)',
        }}
      >
        <p className="text-sm font-semibold tabular-nums">
          کاربان • نسخه {PersianFormatters.toPersianDigits(APP_VERSION_NAME)}
        </p>
        <p className="text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
          سازنده: جابر وجدانی
        </p>
      </section>
    </div>
  );
};

const SettingsCard: React.FC<{ title: string; children: React.ReactNode }> = ({
  title,
  children,
}) => (
  <section
    className="w-full border shadow-xs space-y-3"
    style={{
      backgroundColor: 'var(--kb-surface)',
      borderColor: 'var(--kb-outline-variant)',
      borderRadius: 'var(--kb-card-radius)',
      padding: 'var(--kb-card-padding)',
    }}
  >
    <h3 className="text-base font-bold" style={{ color: 'var(--kb-primary)' }}>
      {title}
    </h3>
    {children}
  </section>
);

const StepperRow: React.FC<{
  label: string;
  valueText: string;
  onDecrement: () => void;
  onIncrement: () => void;
}> = ({ label, valueText, onDecrement, onIncrement }) => (
  <div className="flex items-center justify-between gap-2">
    <div className="min-w-0 flex-1">
      <span className="block text-sm font-medium">{label}</span>
      <span
        className="block text-sm font-bold tabular-nums"
        style={{ color: 'var(--kb-secondary)' }}
      >
        {valueText}
      </span>
    </div>
    <div className="flex items-center gap-1 shrink-0">
      <button
        type="button"
        onClick={onDecrement}
        aria-label={`کاهش ${label}`}
        className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer"
        style={{ backgroundColor: 'var(--kb-surface-variant)' }}
      >
        <Minus className="w-4 h-4" />
      </button>
      <button
        type="button"
        onClick={onIncrement}
        aria-label={`افزایش ${label}`}
        className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer"
        style={{ backgroundColor: 'var(--kb-surface-variant)' }}
      >
        <Plus className="w-4 h-4" />
      </button>
    </div>
  </div>
);
