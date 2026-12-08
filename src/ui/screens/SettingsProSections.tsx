import React, { useState } from 'react';
import {
  AlarmClock,
  AlarmPlus,
  Award,
  BadgeCheck,
  Edit3,
  Fingerprint,
  Lock,
  Palette,
  Play,
  RefreshCw,
  Trash2,
} from 'lucide-react';
import { JALALI_WEEKDAY_SHORT_NAMES, PersianFormatters } from '../../domain/jalali/jalaliDate';
import {
  ALERT_SOUND_LABELS,
  AlertSoundOption,
  APP_THEME_META,
  APP_VERSION_CODE,
  APP_VERSION_NAME,
  AppearanceCornerStyle,
  AppLockSettings,
  AppThemeOption,
  CORNER_STYLE_META,
  CustomAlarm,
  hasPinConfigured,
} from '../../domain/model/models';
import { AppLockManager, GeneratedPinCredentials } from '../../security/appLockManager';
import { UpdateChecker } from '../../update/updateChecker';
import { ConfirmActionDialog, PersianTimePickerDialog } from '../components/CommonComponents';
import { ProBadgeChip, ProFeatureLockedCard } from '../components/ProChartsAndBadges';
import { useKarbanTheme } from '../theme/karbanTheme';

export const ProThemeAndAppearanceSection: React.FC<{
  selectedThemeOption: AppThemeOption;
  cornerStyle: AppearanceCornerStyle;
  compactCards: boolean;
  isProUnlocked: boolean;
  onSelectAppTheme: (option: AppThemeOption) => void;
  onSelectCornerStyle: (style: AppearanceCornerStyle) => void;
  onToggleCompactCards: (compact: boolean) => void;
  onOpenProUpgrade: () => void;
}> = ({
  selectedThemeOption,
  cornerStyle,
  compactCards,
  isProUnlocked,
  onSelectAppTheme,
  onSelectCornerStyle,
  onToggleCompactCards,
  onOpenProUpgrade,
}) => {
  const { colors } = useKarbanTheme();

  return (
    <section
      className="w-full border shadow-xs space-y-3"
      style={{
        backgroundColor: 'var(--kb-surface)',
        borderColor: 'var(--kb-outline-variant)',
        borderRadius: 'var(--kb-card-radius)',
        padding: 'var(--kb-card-padding)',
      }}
    >
      <div className="flex items-center gap-2">
        <Palette className="w-5 h-5" style={{ color: 'var(--kb-secondary)' }} />
        <h3 className="text-base font-bold" style={{ color: 'var(--kb-primary)' }}>
          انتخاب پوسته و شخصی‌سازی ظاهر
        </h3>
      </div>

      <div className="space-y-2">
        {(Object.values(AppThemeOption) as AppThemeOption[]).map((option) => {
          const meta = APP_THEME_META[option];
          const locked = meta.requiresPro && !isProUnlocked;
          const selected = selectedThemeOption === option && (!meta.requiresPro || isProUnlocked);

          const swatchPrimary =
            option === AppThemeOption.CLASSIC_NAVY_TURQUOISE
              ? '#0F2744'
              : option === AppThemeOption.PRO_BLUE
                ? '#155EEF'
                : option === AppThemeOption.PRO_MODERN_DARK
                  ? '#111827'
                  : '#6D28D9';

          const swatchAccent =
            option === AppThemeOption.CLASSIC_NAVY_TURQUOISE
              ? '#14B8A6'
              : option === AppThemeOption.PRO_BLUE
                ? '#0EA5E9'
                : option === AppThemeOption.PRO_MODERN_DARK
                  ? '#22D3EE'
                  : '#DB2777';

          return (
            <button
              key={option}
              type="button"
              onClick={() => (locked ? onOpenProUpgrade() : onSelectAppTheme(option))}
              className="w-full rounded-[14px] p-3 flex items-center gap-2.5 text-right cursor-pointer transition"
              style={{
                backgroundColor: selected
                  ? 'var(--kb-primary-container)'
                  : 'var(--kb-surface-variant)',
                color: selected ? 'var(--kb-on-primary-container)' : 'var(--kb-on-surface)',
              }}
            >
              <input
                type="radio"
                readOnly
                checked={selected}
                className="accent-[var(--kb-primary)] shrink-0"
                tabIndex={-1}
              />
              <div className="flex items-center -space-x-1.5 space-x-reverse shrink-0">
                <span
                  className="w-5 h-5 rounded-full border border-white"
                  style={{ backgroundColor: swatchPrimary }}
                />
                <span
                  className="w-5 h-5 rounded-full border border-white"
                  style={{ backgroundColor: swatchAccent }}
                />
              </div>
              <div className="flex-1 min-w-0">
                <div className="flex items-center gap-1.5 flex-wrap">
                  <span className="text-sm font-bold">{meta.titleFa}</span>
                  {meta.requiresPro && (
                    <>
                      {locked && (
                        <Lock className="w-3.5 h-3.5 shrink-0" style={{ color: colors.proGold }} />
                      )}
                      <ProBadgeChip label={isProUnlocked ? 'فعال' : 'Pro'} />
                    </>
                  )}
                </div>
                <p
                  className="text-xs mt-0.5 leading-relaxed"
                  style={{ color: 'var(--kb-on-surface-variant)' }}
                >
                  {meta.descriptionFa}
                </p>
              </div>
            </button>
          );
        })}
      </div>

      <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

      <div className="flex items-center gap-2">
        <span className="text-sm font-semibold">انحنای کارت‌ها و دکمه‌ها</span>
        <ProBadgeChip label={isProUnlocked ? 'فعال' : 'Pro'} />
      </div>

      <div className="flex flex-wrap gap-2">
        {(Object.values(AppearanceCornerStyle) as AppearanceCornerStyle[]).map((style) => {
          const selected = isProUnlocked
            ? cornerStyle === style
            : style === AppearanceCornerStyle.ROUNDED;
          return (
            <button
              key={style}
              type="button"
              onClick={() => (isProUnlocked ? onSelectCornerStyle(style) : onOpenProUpgrade())}
              className="h-9 px-3 rounded-xl border inline-flex items-center gap-1.5 text-xs font-semibold cursor-pointer whitespace-nowrap"
              style={{
                backgroundColor: selected
                  ? 'var(--kb-primary-container)'
                  : 'var(--kb-surface-variant)',
                borderColor: selected ? 'var(--kb-primary)' : 'transparent',
                color: selected ? 'var(--kb-on-primary-container)' : 'var(--kb-on-surface)',
              }}
            >
              {!isProUnlocked && <Lock className="w-3.5 h-3.5" style={{ color: colors.proGold }} />}
              <span>{CORNER_STYLE_META[style].titleFa}</span>
            </button>
          );
        })}
      </div>

      <div className="flex items-center justify-between gap-3 pt-1">
        <div
          className="flex-1 min-w-0 cursor-pointer"
          onClick={() => {
            if (!isProUnlocked) onOpenProUpgrade();
          }}
        >
          <div className="flex items-center gap-1.5">
            <span className="text-sm font-semibold">حالت فشرده کارت‌ها</span>
            {!isProUnlocked && <Lock className="w-3.5 h-3.5" style={{ color: colors.proGold }} />}
          </div>
          <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
            نمایش اطلاعات بیشتر در صفحه با فاصله‌بندی کمتر
          </span>
        </div>
        <input
          type="checkbox"
          checked={isProUnlocked && compactCards}
          onChange={(e) => {
            if (isProUnlocked) onToggleCompactCards(e.target.checked);
            else onOpenProUpgrade();
          }}
          className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer shrink-0"
          aria-label="حالت فشرده کارت‌ها"
        />
      </div>

      {!isProUnlocked && (
        <button
          type="button"
          onClick={onOpenProUpgrade}
          className="text-right text-xs font-medium cursor-pointer hover:underline"
          style={{ color: colors.proGold }}
        >
          برای فعال‌سازی پوسته‌های اختصاصی، تغییر انحنای کارت‌ها و حالت فشرده به نسخه حرفه‌ای ارتقا دهید.
        </button>
      )}
    </section>
  );
};

export const CustomAlarmsProSection: React.FC<{
  alarms: CustomAlarm[];
  isProUnlocked: boolean;
  hasNotificationPermission: boolean;
  onRequestNotificationPermission: () => void;
  onSaveAlarm: (alarm: CustomAlarm) => void;
  onDeleteAlarm: (id: number) => void;
  onPreviewSound: (option: AlertSoundOption, volume: number) => void;
  onOpenProUpgrade: () => void;
}> = ({
  alarms,
  isProUnlocked,
  hasNotificationPermission,
  onRequestNotificationPermission,
  onSaveAlarm,
  onDeleteAlarm,
  onPreviewSound,
  onOpenProUpgrade,
}) => {
  const [editingAlarm, setEditingAlarm] = useState<CustomAlarm | null>(null);
  const [isEditorOpen, setIsEditorOpen] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<CustomAlarm | null>(null);

  if (!isProUnlocked) {
    return (
      <ProFeatureLockedCard
        title="زنگ‌ها و هشدارهای متعدد پیشرفته"
        description="افزودن چندین زنگ نام‌گذاری‌شده با صدای اختصاصی، روزهای هفته و حجم صدا"
        onUpgradeClick={onOpenProUpgrade}
      />
    );
  }

  return (
    <section
      className="w-full border shadow-xs space-y-3"
      style={{
        backgroundColor: 'var(--kb-surface)',
        borderColor: 'var(--kb-outline-variant)',
        borderRadius: 'var(--kb-card-radius)',
        padding: 'var(--kb-card-padding)',
      }}
    >
      {isEditorOpen && (
        <CustomAlarmEditorDialog
          initialAlarm={editingAlarm}
          onPreviewSound={onPreviewSound}
          onSave={(alarm) => {
            if (!hasNotificationPermission) onRequestNotificationPermission();
            onSaveAlarm(alarm);
            setIsEditorOpen(false);
            setEditingAlarm(null);
          }}
          onDismiss={() => {
            setIsEditorOpen(false);
            setEditingAlarm(null);
          }}
        />
      )}

      {pendingDelete && (
        <ConfirmActionDialog
          title="حذف زنگ سفارشی"
          message={`آیا از حذف زنگ «${pendingDelete.label}» مطمئن هستید؟`}
          onConfirm={() => {
            onDeleteAlarm(pendingDelete.id);
            setPendingDelete(null);
          }}
          onDismiss={() => setPendingDelete(null)}
        />
      )}

      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2 flex-wrap">
          <AlarmClock className="w-5 h-5" style={{ color: 'var(--kb-secondary)' }} />
          <h3 className="text-base font-bold" style={{ color: 'var(--kb-primary)' }}>
            زنگ‌های متعدد سفارشی
          </h3>
          <ProBadgeChip label="Pro" />
        </div>
        <button
          type="button"
          onClick={() => {
            setEditingAlarm(null);
            setIsEditorOpen(true);
          }}
          className="h-9 px-3 border inline-flex items-center gap-1 text-xs font-semibold rounded-[10px] cursor-pointer whitespace-nowrap shrink-0"
          style={{ borderColor: 'var(--kb-outline)', color: 'var(--kb-primary)' }}
        >
          <AlarmPlus className="w-4 h-4" />
          <span>زنگ جدید</span>
        </button>
      </div>

      {alarms.length === 0 ? (
        <p className="text-xs leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
          هنوز زنگ سفارشی ثبت نشده است. می‌توانید برای استراحت، ثبت گزارش روزانه یا جلسات کاری زنگ بسازید.
        </p>
      ) : (
        <div className="space-y-2">
          {alarms.map((alarm) => {
            const daysText = [...alarm.activeWeekdays]
              .sort((a, b) => a - b)
              .map((idx) => JALALI_WEEKDAY_SHORT_NAMES[idx])
              .filter(Boolean)
              .join('، ');
            return (
              <div
                key={alarm.id}
                className="rounded-[14px] px-3 py-2.5 flex items-center justify-between gap-2"
                style={{ backgroundColor: 'var(--kb-surface-variant)' }}
              >
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-bold truncate tabular-nums">
                    {alarm.label} • {PersianFormatters.formatTimeOfDay(alarm.minutesOfDay)}
                  </p>
                  <p className="text-xs truncate" style={{ color: 'var(--kb-on-surface-variant)' }}>
                    {ALERT_SOUND_LABELS[alarm.sound]} • {daysText}
                  </p>
                </div>
                <div className="flex items-center gap-1 shrink-0">
                  <button
                    type="button"
                    aria-label="ویرایش زنگ"
                    onClick={() => {
                      setEditingAlarm(alarm);
                      setIsEditorOpen(true);
                    }}
                    className="w-9 h-9 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer"
                  >
                    <Edit3 className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    aria-label="حذف زنگ"
                    onClick={() => setPendingDelete(alarm)}
                    className="w-9 h-9 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer"
                    style={{ color: 'var(--kb-error)' }}
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                  <input
                    type="checkbox"
                    checked={alarm.isEnabled}
                    onChange={(e) => onSaveAlarm({ ...alarm, isEnabled: e.target.checked })}
                    className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer"
                    aria-label={`فعال کردن ${alarm.label}`}
                  />
                </div>
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
};

const CustomAlarmEditorDialog: React.FC<{
  initialAlarm: CustomAlarm | null;
  onPreviewSound: (option: AlertSoundOption, volume: number) => void;
  onSave: (alarm: CustomAlarm) => void;
  onDismiss: () => void;
}> = ({ initialAlarm, onPreviewSound, onSave, onDismiss }) => {
  const [label, setLabel] = useState(initialAlarm?.label ?? 'یادآور کاری');
  const [minutes, setMinutes] = useState(initialAlarm?.minutesOfDay ?? 12 * 60);
  const [weekdays, setWeekdays] = useState<number[]>(
    initialAlarm?.activeWeekdays ?? [0, 1, 2, 3, 4]
  );
  const [sound, setSound] = useState(initialAlarm?.sound ?? AlertSoundOption.SOFT_CHIME);
  const [volume, setVolume] = useState(initialAlarm?.volume ?? 0.85);
  const [showTimePicker, setShowTimePicker] = useState(false);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50"
      onClick={onDismiss}
    >
      {showTimePicker && (
        <PersianTimePickerDialog
          title="ساعت زنگ سفارشی"
          initialMinutes={minutes}
          onConfirm={(m) => {
            setMinutes(m);
            setShowTimePicker(false);
          }}
          onDismiss={() => setShowTimePicker(false)}
        />
      )}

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
          {initialAlarm === null ? 'افزودن زنگ جدید' : 'ویرایش زنگ'}
        </h3>

        <input
          type="text"
          value={label}
          onChange={(e) => setLabel(e.target.value.slice(0, 40))}
          placeholder="عنوان زنگ"
          className="w-full px-3 py-2.5 rounded-xl border text-sm outline-none"
          style={{
            backgroundColor: 'var(--kb-surface-variant)',
            borderColor: 'var(--kb-outline)',
          }}
        />

        <button
          type="button"
          onClick={() => setShowTimePicker(true)}
          className="w-full h-10 rounded-xl border flex items-center justify-center gap-1.5 text-sm font-semibold tabular-nums cursor-pointer"
          style={{ borderColor: 'var(--kb-outline)', color: 'var(--kb-primary)' }}
        >
          <AlarmClock className="w-4 h-4" />
          <span>ساعت: {PersianFormatters.formatTimeOfDay(minutes)}</span>
        </button>

        <div className="space-y-1.5">
          <span className="block text-xs font-semibold">روزهای هفته</span>
          <div className="flex flex-wrap gap-1.5">
            {JALALI_WEEKDAY_SHORT_NAMES.map((name, idx) => {
              const selected = weekdays.includes(idx);
              return (
                <button
                  key={name}
                  type="button"
                  onClick={() => {
                    setWeekdays((curr) => {
                      const set = new Set(curr);
                      if (set.has(idx) && set.size > 1) set.delete(idx);
                      else set.add(idx);
                      return Array.from(set).sort((a, b) => a - b);
                    });
                  }}
                  className="h-8 px-2.5 rounded-lg border text-xs font-medium cursor-pointer"
                  style={{
                    backgroundColor: selected
                      ? 'var(--kb-primary-container)'
                      : 'var(--kb-surface-variant)',
                    borderColor: selected ? 'var(--kb-primary)' : 'transparent',
                  }}
                >
                  {name}
                </button>
              );
            })}
          </div>
        </div>

        <div className="space-y-1.5">
          <span className="block text-xs font-semibold">صدا</span>
          <div className="flex flex-wrap gap-1.5">
            {(Object.values(AlertSoundOption) as AlertSoundOption[]).map((opt) => (
              <button
                key={opt}
                type="button"
                onClick={() => setSound(opt)}
                className="h-8 px-2.5 rounded-lg border text-xs font-medium cursor-pointer"
                style={{
                  backgroundColor:
                    sound === opt ? 'var(--kb-primary-container)' : 'var(--kb-surface-variant)',
                  borderColor: sound === opt ? 'var(--kb-primary)' : 'transparent',
                }}
              >
                {ALERT_SOUND_LABELS[opt]}
              </button>
            ))}
          </div>
        </div>

        <div className="flex items-center justify-between text-xs">
          <span className="tabular-nums">
            بلندی: {PersianFormatters.toPersianDigits(Math.round(volume * 100))}٪
          </span>
          <button
            type="button"
            onClick={() => onPreviewSound(sound, volume)}
            className="inline-flex items-center gap-1 font-semibold cursor-pointer"
            style={{ color: 'var(--kb-primary)' }}
          >
            <Play className="w-3.5 h-3.5" />
            <span>تست</span>
          </button>
        </div>
        <input
          type="range"
          min={0}
          max={1}
          step={0.05}
          value={volume}
          onChange={(e) => setVolume(Number(e.target.value))}
          className="w-full accent-[var(--kb-primary)] cursor-pointer"
        />

        <div className="flex justify-end gap-2 pt-1">
          <button
            type="button"
            onClick={onDismiss}
            className="px-3.5 py-2 text-sm font-semibold rounded-xl cursor-pointer"
            style={{ color: 'var(--kb-primary)' }}
          >
            انصراف
          </button>
          <button
            type="button"
            onClick={() =>
              onSave({
                id: initialAlarm?.id ?? 0,
                label: label.trim() || 'یادآور سفارشی',
                minutesOfDay: minutes,
                activeWeekdays: weekdays,
                isEnabled: initialAlarm?.isEnabled ?? true,
                sound,
                volume,
                createdAt: initialAlarm?.createdAt ?? Date.now(),
              })
            }
            className="px-4 py-2 text-sm font-bold rounded-xl cursor-pointer"
            style={{ backgroundColor: 'var(--kb-primary)', color: 'var(--kb-on-primary)' }}
          >
            ذخیره
          </button>
        </div>
      </div>
    </div>
  );
};

export const AppLockProSection: React.FC<{
  appLock: AppLockSettings;
  isProUnlocked: boolean;
  canUseBiometric: boolean;
  onSetNewPin: (creds: GeneratedPinCredentials) => void;
  onToggleLockEnabled: (enabled: boolean) => void;
  onToggleBiometric: (enabled: boolean) => void;
  onUpdateLockTimeout: (seconds: number) => void;
  onOpenProUpgrade: () => void;
}> = ({
  appLock,
  isProUnlocked,
  canUseBiometric,
  onSetNewPin,
  onToggleLockEnabled,
  onToggleBiometric,
  onUpdateLockTimeout,
  onOpenProUpgrade,
}) => {
  const [showPinSetupDialog, setShowPinSetupDialog] = useState(false);
  const [generatedRecoveryToShow, setGeneratedRecoveryToShow] = useState<string | null>(null);

  if (!isProUnlocked) {
    return (
      <ProFeatureLockedCard
        title="قفل برنامه با پین و اثر انگشت"
        description="محافظت از سوابق کاری با کد پین امن، کد بازیابی یک‌بارمصرف و بیومتریک"
        onUpgradeClick={onOpenProUpgrade}
      />
    );
  }

  const configured = hasPinConfigured(appLock);

  return (
    <section
      className="w-full border shadow-xs space-y-3"
      style={{
        backgroundColor: 'var(--kb-surface)',
        borderColor: 'var(--kb-outline-variant)',
        borderRadius: 'var(--kb-card-radius)',
        padding: 'var(--kb-card-padding)',
      }}
    >
      {showPinSetupDialog && (
        <SetupPinDialog
          isChangeMode={configured}
          onPinCreated={(creds) => {
            setShowPinSetupDialog(false);
            onSetNewPin(creds);
            setGeneratedRecoveryToShow(creds.recoveryCodePlain);
          }}
          onDismiss={() => setShowPinSetupDialog(false)}
        />
      )}

      {generatedRecoveryToShow && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50">
          <div
            className="w-full max-w-md p-5 shadow-xl border space-y-3"
            style={{
              backgroundColor: 'var(--kb-surface)',
              borderColor: 'var(--kb-outline-variant)',
              borderRadius: '24px',
            }}
          >
            <h3 className="text-base font-bold">کد بازیابی یک‌بارمصرف</h3>
            <p className="text-xs leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
              قفل برنامه با موفقیت تنظیم شد. در صورت فراموشی پین، فقط با این کد یک‌بارمصرف می‌توانید پین خود را بازیابی کنید. لطفاً آن را در جای امن نگهداری کنید:
            </p>
            <div
              dir="ltr"
              className="p-3.5 rounded-xl text-center text-lg font-bold tracking-wider"
              style={{
                backgroundColor: 'var(--kb-secondary-container)',
                color: 'var(--kb-on-secondary-container)',
              }}
            >
              {generatedRecoveryToShow}
            </div>
            <div className="flex justify-end pt-1">
              <button
                type="button"
                onClick={() => setGeneratedRecoveryToShow(null)}
                className="px-4 py-2 text-sm font-bold rounded-xl cursor-pointer"
                style={{ backgroundColor: 'var(--kb-primary)', color: 'var(--kb-on-primary)' }}
              >
                یادداشت کردم
              </button>
            </div>
          </div>
        </div>
      )}

      <div className="flex items-center gap-2 flex-wrap">
        <Lock className="w-5 h-5" style={{ color: 'var(--kb-secondary)' }} />
        <h3 className="text-base font-bold" style={{ color: 'var(--kb-primary)' }}>
          قفل امنیتی و حریم خصوصی
        </h3>
        <ProBadgeChip label="Pro" />
      </div>

      <div className="flex items-center justify-between gap-3">
        <div>
          <span className="block text-sm font-semibold">فعال‌سازی قفل برنامه با پین</span>
          <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
            {configured ? 'پین امنیتی تنظیم شده است' : 'ابتدا یک کد پین ۴ تا ۸ رقمی بسازید'}
          </span>
        </div>
        <input
          type="checkbox"
          checked={appLock.isEnabled && configured}
          onChange={(e) => {
            if (e.target.checked && !configured) setShowPinSetupDialog(true);
            else onToggleLockEnabled(e.target.checked);
          }}
          className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer"
          aria-label="فعال‌سازی قفل برنامه با پین"
        />
      </div>

      <button
        type="button"
        onClick={() => setShowPinSetupDialog(true)}
        className="w-full h-10 border text-xs sm:text-sm font-semibold cursor-pointer"
        style={{
          borderColor: 'var(--kb-outline)',
          color: 'var(--kb-primary)',
          borderRadius: 'var(--kb-button-radius)',
        }}
      >
        {configured ? 'تغییر کد پین و دریافت کد بازیابی جدید' : 'ساخت کد پین جدید'}
      </button>

      {configured && (
        <>
          <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />
          <div className="flex items-center justify-between gap-3">
            <div className="flex items-center gap-2 flex-1">
              <Fingerprint className="w-5 h-5 shrink-0" style={{ color: 'var(--kb-secondary)' }} />
              <div>
                <span className="block text-sm font-semibold">ورود با اثر انگشت / بیومتریک</span>
                <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                  {canUseBiometric
                    ? 'بازگشایی سریع هنگام ورود به برنامه'
                    : 'سنسور بیومتریک سیستم‌عامل در محیط وب در دسترس نیست'}
                </span>
              </div>
            </div>
            <input
              type="checkbox"
              disabled={!canUseBiometric}
              checked={appLock.biometricEnabled && canUseBiometric}
              onChange={(e) => onToggleBiometric(e.target.checked)}
              className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer disabled:opacity-45"
              aria-label="ورود با اثر انگشت"
            />
          </div>

          <span className="block text-sm font-semibold">زمان قفل خودکار در پس‌زمینه</span>
          <div className="flex flex-wrap gap-1.5">
            {[
              { secs: 0, label: 'فوری' },
              { secs: 30, label: '۳۰ ثانیه' },
              { secs: 60, label: '۱ دقیقه' },
              { secs: 300, label: '۵ دقیقه' },
            ].map((opt) => (
              <button
                key={opt.secs}
                type="button"
                onClick={() => onUpdateLockTimeout(opt.secs)}
                className="h-8 px-3 rounded-lg border text-xs font-medium cursor-pointer"
                style={{
                  backgroundColor:
                    appLock.lockTimeoutSeconds === opt.secs
                      ? 'var(--kb-primary-container)'
                      : 'var(--kb-surface-variant)',
                  borderColor:
                    appLock.lockTimeoutSeconds === opt.secs ? 'var(--kb-primary)' : 'transparent',
                }}
              >
                {opt.label}
              </button>
            ))}
          </div>
        </>
      )}
    </section>
  );
};

const SetupPinDialog: React.FC<{
  isChangeMode: boolean;
  onPinCreated: (creds: GeneratedPinCredentials) => void;
  onDismiss: () => void;
}> = ({ isChangeMode, onPinCreated, onDismiss }) => {
  const [pin, setPin] = useState('');
  const [confirmPin, setConfirmPin] = useState('');
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async () => {
    const p1 = PersianFormatters.toLatinDigits(pin.trim());
    const p2 = PersianFormatters.toLatinDigits(confirmPin.trim());
    if (!AppLockManager.isValidPinFormat(p1)) {
      setError('کد پین باید ۴ تا ۸ رقم عددی باشد.');
      return;
    }
    if (p1 !== p2) {
      setError('تکرار کد پین مطابقت ندارد.');
      return;
    }
    const creds = await AppLockManager.createPinCredentials(p1);
    onPinCreated(creds);
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-sm p-5 shadow-xl border space-y-3"
        style={{
          backgroundColor: 'var(--kb-surface)',
          borderColor: 'var(--kb-outline-variant)',
          borderRadius: '24px',
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <h3 className="text-base font-bold">
          {isChangeMode ? 'تغییر کد پین' : 'تنظیم کد پین جدید'}
        </h3>
        <p className="text-xs leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
          یک کد پین عددی بین ۴ تا ۸ رقم وارد کنید. پس از ثبت، یک کد بازیابی یک‌بارمصرف ساخته می‌شود.
        </p>
        <input
          type="password"
          inputMode="numeric"
          maxLength={8}
          value={pin}
          onChange={(e) => {
            setPin(e.target.value.slice(0, 8));
            setError(null);
          }}
          placeholder="کد پین (۴ تا ۸ رقم)"
          className="w-full px-3 py-2.5 rounded-xl border text-sm outline-none"
          style={{ backgroundColor: 'var(--kb-surface-variant)', borderColor: 'var(--kb-outline)' }}
        />
        <input
          type="password"
          inputMode="numeric"
          maxLength={8}
          value={confirmPin}
          onChange={(e) => {
            setConfirmPin(e.target.value.slice(0, 8));
            setError(null);
          }}
          placeholder="تکرار کد پین"
          className="w-full px-3 py-2.5 rounded-xl border text-sm outline-none"
          style={{ backgroundColor: 'var(--kb-surface-variant)', borderColor: 'var(--kb-outline)' }}
        />
        {error && (
          <p className="text-xs font-semibold" style={{ color: 'var(--kb-error)' }}>
            {error}
          </p>
        )}
        <div className="flex justify-end gap-2 pt-1">
          <button
            type="button"
            onClick={onDismiss}
            className="px-3.5 py-2 text-sm font-semibold rounded-xl cursor-pointer"
            style={{ color: 'var(--kb-primary)' }}
          >
            انصراف
          </button>
          <button
            type="button"
            onClick={handleSubmit}
            className="px-4 py-2 text-sm font-bold rounded-xl cursor-pointer"
            style={{ backgroundColor: 'var(--kb-primary)', color: 'var(--kb-on-primary)' }}
          >
            ثبت پین
          </button>
        </div>
      </div>
    </div>
  );
};

export const UpdateAndProStatusSection: React.FC<{
  isProUnlocked: boolean;
  isCheckingUpdate: boolean;
  onOpenProUpgrade: () => void;
  onCheckForUpdate: () => void;
}> = ({ isProUnlocked, isCheckingUpdate, onOpenProUpgrade, onCheckForUpdate }) => {
  const { colors } = useKarbanTheme();

  return (
    <section
      className="w-full border shadow-xs space-y-3"
      style={{
        backgroundColor: 'var(--kb-surface)',
        borderColor: 'var(--kb-outline-variant)',
        borderRadius: 'var(--kb-card-radius)',
        padding: 'var(--kb-card-padding)',
      }}
    >
      <div className="flex items-center gap-2">
        {isProUnlocked ? (
          <BadgeCheck className="w-5 h-5" style={{ color: colors.proGold }} />
        ) : (
          <Award className="w-5 h-5" style={{ color: colors.proGold }} />
        )}
        <h3 className="text-base font-bold">
          {isProUnlocked ? 'نسخه حرفه‌ای کاربان فعال است' : 'ارتقا به کاربان حرفه‌ای (Pro)'}
        </h3>
      </div>

      <p className="text-xs leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
        {isProUnlocked
          ? 'شما به تمامی پوسته‌ها، گزارش‌های PDF و اکسل، قفل امنیتی، موسیقی سفارشی و زنگ‌های متعدد دسترسی دارید.'
          : 'با پرداخت یک‌باره و دائمی از کافه‌بازار در نسخه اندروید، تمام ۱۳ قابلیت پیشرفته کاربان باز می‌شوند.'}
      </p>

      <button
        type="button"
        onClick={onOpenProUpgrade}
        className="w-full h-11 px-4 flex items-center justify-center gap-2 text-sm font-bold text-white cursor-pointer"
        style={{
          backgroundColor: isProUnlocked ? 'var(--kb-primary)' : colors.proGold,
          borderRadius: 'var(--kb-button-radius)',
        }}
      >
        <Award className="w-4 h-4 shrink-0" />
        <span>
          {isProUnlocked ? 'مدیریت وضعیت نسخه حرفه‌ای' : 'مشاهده و خرید نسخه حرفه‌ای'}
        </span>
      </button>

      <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

      <div className="flex items-center gap-2.5">
        <RefreshCw className="w-5 h-5 shrink-0" style={{ color: 'var(--kb-secondary)' }} />
        <div>
          <span className="block text-sm font-bold">بررسی به‌روزرسانی برنامه</span>
          <span className="block text-xs tabular-nums" style={{ color: 'var(--kb-on-surface-variant)' }}>
            نسخه فعلی: {PersianFormatters.toPersianDigits(APP_VERSION_NAME)} (
            {PersianFormatters.toPersianDigits(APP_VERSION_CODE)})
          </span>
        </div>
      </div>

      {!UpdateChecker.isRemoteUpdateConfigured ? (
        <p className="text-xs leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
          نشانی بررسی نسخه جدید هنوز در پیکربندی انتشار ثبت نشده است؛ کاربان به‌صورت کامل آفلاین کار می‌کند.
        </p>
      ) : (
        <button
          type="button"
          disabled={isCheckingUpdate}
          onClick={onCheckForUpdate}
          className="w-full h-10 border text-sm font-semibold cursor-pointer disabled:opacity-50"
          style={{
            borderColor: 'var(--kb-outline)',
            color: 'var(--kb-primary)',
            borderRadius: 'var(--kb-button-radius)',
          }}
        >
          {isCheckingUpdate ? 'در حال بررسی...' : 'بررسی نسخه جدید'}
        </button>
      )}
    </section>
  );
};
