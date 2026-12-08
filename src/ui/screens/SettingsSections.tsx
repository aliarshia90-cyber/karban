import React, { useState } from 'react';
import {
  AlarmClock,
  BellRing,
  FileAudio,
  Info,
  Landmark,
  MoonStar,
  Music,
  Pause,
  Play,
  Square,
  Volume2,
  X,
} from 'lucide-react';
import { JALALI_WEEKDAY_NAMES, PersianFormatters } from '../../domain/jalali/jalaliDate';
import {
  ALERT_SOUND_LABELS,
  AlertSoundOption,
  AudioSettings,
  PRAYER_METHOD_META,
  PrayerSettings,
  ReminderSettings,
  THEME_MODE_LABELS,
  ThemeMode,
} from '../../domain/model/models';
import { PersianTimePickerDialog } from '../components/CommonComponents';
import { ProBadgeChip } from '../components/ProChartsAndBadges';

export const ThemeSettingsSection: React.FC<{
  themeMode: ThemeMode;
  onSelectTheme: (mode: ThemeMode) => void;
}> = ({ themeMode, onSelectTheme }) => (
  <SettingsSectionCard title="حالت روشنایی پوسته" icon={<MoonStar className="w-5 h-5" />}>
    <div className="space-y-1.5">
      {(Object.values(ThemeMode) as ThemeMode[]).map((mode) => (
        <label key={mode} className="flex items-center gap-2.5 py-1 cursor-pointer">
          <input
            type="radio"
            name="karban_theme_mode"
            checked={themeMode === mode}
            onChange={() => onSelectTheme(mode)}
            className="accent-[var(--kb-primary)] cursor-pointer"
          />
          <span className={`text-sm ${themeMode === mode ? 'font-bold' : 'font-normal'}`}>
            {THEME_MODE_LABELS[mode]}
          </span>
        </label>
      ))}
    </div>
  </SettingsSectionCard>
);

export const AudioSettingsSection: React.FC<{
  audio: AudioSettings;
  isProUnlocked: boolean;
  isAmbientPlaying: boolean;
  audioErrorMessage: string | null;
  onUpdateAudio: (transform: (prev: AudioSettings) => AudioSettings) => void;
  onPickCustomAudio: () => void;
  onClearCustomAudio: () => void;
  onPlayPauseAmbient: () => void;
  onStopAmbient: () => void;
  onOpenProUpgrade: () => void;
}> = ({
  audio,
  isProUnlocked,
  isAmbientPlaying,
  audioErrorMessage,
  onUpdateAudio,
  onPickCustomAudio,
  onClearCustomAudio,
  onPlayPauseAmbient,
  onStopAmbient,
  onOpenProUpgrade,
}) => {
  const fileLabel =
    audio.customAudioName && audio.customAudioName.trim()
      ? audio.customAudioName
      : 'آهنگ پیش‌فرض کاربان (فعال)';

  return (
    <SettingsSectionCard
      title="موسیقی پس‌زمینه و افکت‌های صوتی"
      icon={<Music className="w-5 h-5" />}
    >
      <SwitchRow
        title="موسیقی آرام پس‌زمینه"
        subtitle="پخش ملایم هنگام باز بودن برنامه و توقف خودکار در پس‌زمینه"
        checked={audio.ambientEnabled}
        onChange={(enabled) => onUpdateAudio((prev) => ({ ...prev, ambientEnabled: enabled }))}
      />

      {audio.ambientEnabled && (
        <div className="space-y-2.5">
          <span
            className="block text-xs tabular-nums"
            style={{ color: 'var(--kb-on-surface-variant)' }}
          >
            بلندی موسیقی پس‌زمینه:{' '}
            {PersianFormatters.toPersianDigits(Math.round(audio.ambientVolume * 100))}٪
          </span>
          <input
            type="range"
            min={0}
            max={1}
            step={0.05}
            value={audio.ambientVolume}
            onChange={(e) =>
              onUpdateAudio((prev) => ({ ...prev, ambientVolume: Number(e.target.value) }))
            }
            className="w-full accent-[var(--kb-primary)] cursor-pointer"
            aria-label="بلندی موسیقی پس‌زمینه"
          />

          <div className="grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={onPlayPauseAmbient}
              className="h-10 border flex items-center justify-center gap-1.5 text-xs font-semibold cursor-pointer whitespace-nowrap"
              style={{
                borderColor: 'var(--kb-outline)',
                color: 'var(--kb-primary)',
                borderRadius: 'var(--kb-button-radius)',
              }}
            >
              {isAmbientPlaying ? (
                <Pause className="w-4 h-4 shrink-0" />
              ) : (
                <Play className="w-4 h-4 shrink-0" />
              )}
              <span>{isAmbientPlaying ? 'توقف موقت' : 'پخش'}</span>
            </button>

            <button
              type="button"
              onClick={onStopAmbient}
              className="h-10 border flex items-center justify-center gap-1.5 text-xs font-semibold cursor-pointer whitespace-nowrap"
              style={{
                borderColor: 'var(--kb-outline)',
                color: 'var(--kb-primary)',
                borderRadius: 'var(--kb-button-radius)',
              }}
            >
              <Square className="w-3.5 h-3.5 shrink-0" />
              <span>توقف کامل</span>
            </button>
          </div>
        </div>
      )}

      {audioErrorMessage && (
        <div
          className="rounded-xl p-2.5 text-xs"
          style={{
            backgroundColor: 'var(--kb-error-container)',
            color: 'var(--kb-on-error-container)',
          }}
        >
          {audioErrorMessage}
        </div>
      )}

      {/* Pro: Custom Audio File */}
      <div
        className="rounded-[14px] p-3 space-y-2.5"
        style={{ backgroundColor: 'var(--kb-surface-variant)' }}
      >
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-1.5 min-w-0">
            <FileAudio className="w-4 h-4 shrink-0" style={{ color: 'var(--kb-secondary)' }} />
            <span className="text-sm font-semibold truncate">انتخاب موسیقی از حافظه دستگاه</span>
          </div>
          <ProBadgeChip label={isProUnlocked ? 'Pro' : 'نسخه حرفه‌ای'} />
        </div>

        {isProUnlocked ? (
          <>
            <p className="text-xs truncate" style={{ color: 'var(--kb-on-surface-variant)' }}>
              فایل انتخاب‌شده: {fileLabel}
            </p>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={onPickCustomAudio}
                className="flex-1 h-10 px-3 text-xs font-bold cursor-pointer whitespace-nowrap"
                style={{
                  backgroundColor: 'var(--kb-primary)',
                  color: 'var(--kb-on-primary)',
                  borderRadius: 'var(--kb-button-radius)',
                }}
              >
                انتخاب فایل صوتی
              </button>
              {audio.customAudioUri && (
                <button
                  type="button"
                  onClick={onClearCustomAudio}
                  aria-label="بازگشت به موسیقی پیش‌فرض"
                  className="w-10 h-10 rounded-xl border flex items-center justify-center cursor-pointer"
                  style={{ borderColor: 'var(--kb-outline)' }}
                >
                  <X className="w-4 h-4" />
                </button>
              )}
            </div>
            <SwitchRow
              title="شروع خودکار موسیقی هنگام باز شدن"
              subtitle="در صورت فعال بودن موسیقی پس‌زمینه"
              checked={audio.autoStartMusic}
              onChange={(auto) => onUpdateAudio((prev) => ({ ...prev, autoStartMusic: auto }))}
            />
          </>
        ) : (
          <>
            <p className="text-xs leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
              در نسخه رایگان موسیقی آرام پیش‌فرض در دسترس است. برای انتخاب فایل صوتی دلخواه از حافظه دستگاه به نسخه حرفه‌ای ارتقا دهید.
            </p>
            <button
              type="button"
              onClick={onOpenProUpgrade}
              className="w-full h-10 border text-xs font-semibold cursor-pointer"
              style={{
                borderColor: 'var(--kb-outline)',
                color: 'var(--kb-primary)',
                borderRadius: 'var(--kb-button-radius)',
              }}
            >
              باز کردن با نسخه حرفه‌ای
            </button>
          </>
        )}
      </div>

      <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

      <SwitchRow
        title="افکت‌های صوتی برنامه"
        subtitle="پخش صداهای تعاملی دکمه‌ها و اعلان‌های درون‌برنامه‌ای"
        checked={audio.sfxEnabled}
        onChange={(enabled) => onUpdateAudio((prev) => ({ ...prev, sfxEnabled: enabled }))}
      />

      {audio.sfxEnabled && (
        <div className="space-y-2.5">
          <SwitchRow
            title="صدای کلیک دکمه‌ها"
            checked={audio.clickSfxEnabled}
            onChange={(v) => onUpdateAudio((prev) => ({ ...prev, clickSfxEnabled: v }))}
          />
          <SwitchRow
            title="صدای ثبت موفق تردد"
            checked={audio.successSfxEnabled}
            onChange={(v) => onUpdateAudio((prev) => ({ ...prev, successSfxEnabled: v }))}
          />
          <SwitchRow
            title="صدای هشدار و خطا"
            checked={audio.warningSfxEnabled}
            onChange={(v) => onUpdateAudio((prev) => ({ ...prev, warningSfxEnabled: v }))}
          />
          <span
            className="block text-xs tabular-nums"
            style={{ color: 'var(--kb-on-surface-variant)' }}
          >
            بلندی افکت‌های صوتی:{' '}
            {PersianFormatters.toPersianDigits(Math.round(audio.sfxVolume * 100))}٪
          </span>
          <input
            type="range"
            min={0}
            max={1}
            step={0.05}
            value={audio.sfxVolume}
            onChange={(e) =>
              onUpdateAudio((prev) => ({ ...prev, sfxVolume: Number(e.target.value) }))
            }
            className="w-full accent-[var(--kb-primary)] cursor-pointer"
            aria-label="بلندی افکت‌های صوتی"
          />
        </div>
      )}
    </SettingsSectionCard>
  );
};

export const RemindersSettingsSection: React.FC<{
  reminders: ReminderSettings;
  hasNotificationPermission: boolean;
  onRequestNotificationPermission: () => void;
  onUpdateReminders: (transform: (prev: ReminderSettings) => ReminderSettings) => void;
  onPreviewSound: (option: AlertSoundOption, volume: number) => void;
}> = ({
  reminders,
  hasNotificationPermission,
  onRequestNotificationPermission,
  onUpdateReminders,
  onPreviewSound,
}) => {
  const [showArrivalPicker, setShowArrivalPicker] = useState(false);
  const [showDeparturePicker, setShowDeparturePicker] = useState(false);

  return (
    <SettingsSectionCard
      title="یادآورها و اعلان‌های روزانه"
      icon={<BellRing className="w-5 h-5" />}
    >
      {showArrivalPicker && (
        <PersianTimePickerDialog
          title="زمان یادآور ورود"
          initialMinutes={reminders.arrivalMinutes}
          onConfirm={(mins) => {
            onUpdateReminders((prev) => ({ ...prev, arrivalMinutes: mins }));
            setShowArrivalPicker(false);
          }}
          onDismiss={() => setShowArrivalPicker(false)}
        />
      )}
      {showDeparturePicker && (
        <PersianTimePickerDialog
          title="زمان یادآور خروج"
          initialMinutes={reminders.departureMinutes}
          onConfirm={(mins) => {
            onUpdateReminders((prev) => ({ ...prev, departureMinutes: mins }));
            setShowDeparturePicker(false);
          }}
          onDismiss={() => setShowDeparturePicker(false)}
        />
      )}

      {!hasNotificationPermission && (
        <div
          className="rounded-xl p-3 space-y-2"
          style={{
            backgroundColor: 'var(--kb-secondary-container)',
            color: 'var(--kb-on-secondary-container)',
          }}
        >
          <p className="text-xs leading-relaxed">
            برای نمایش یادآورها و زنگ‌های هشدار در زمان باز بودن برنامه، مجوز اعلان مرورگر توصیه می‌شود.
          </p>
          <button
            type="button"
            onClick={onRequestNotificationPermission}
            className="w-full h-9 rounded-lg text-xs font-bold cursor-pointer"
            style={{ backgroundColor: 'var(--kb-primary)', color: 'var(--kb-on-primary)' }}
          >
            اعطای مجوز اعلان
          </button>
        </div>
      )}

      <SwitchRow
        title="فعال‌سازی یادآورهای حضور"
        subtitle="کلید اصلی خاموش/روشن کردن همه یادآورهای ورود و خروج"
        checked={reminders.masterEnabled}
        onChange={(enabled) => {
          if (enabled && !hasNotificationPermission) onRequestNotificationPermission();
          onUpdateReminders((prev) => ({ ...prev, masterEnabled: enabled }));
        }}
      />

      <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

      {/* Arrival */}
      <div className="flex items-center justify-between gap-2">
        <div>
          <span className="block text-sm font-semibold">یادآور ساعت ورود</span>
          <button
            type="button"
            disabled={!reminders.masterEnabled}
            onClick={() => setShowArrivalPicker(true)}
            className="mt-1 inline-flex items-center gap-1 text-xs font-semibold tabular-nums cursor-pointer disabled:opacity-45"
            style={{ color: 'var(--kb-primary)' }}
          >
            <AlarmClock className="w-3.5 h-3.5" />
            <span>ساعت: {PersianFormatters.formatTimeOfDay(reminders.arrivalMinutes)}</span>
          </button>
        </div>
        <input
          type="checkbox"
          disabled={!reminders.masterEnabled}
          checked={reminders.arrivalEnabled}
          onChange={(e) =>
            onUpdateReminders((prev) => ({ ...prev, arrivalEnabled: e.target.checked }))
          }
          className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer disabled:opacity-45"
          aria-label="یادآور ساعت ورود"
        />
      </div>

      {/* Departure */}
      <div className="flex items-center justify-between gap-2">
        <div>
          <span className="block text-sm font-semibold">یادآور ساعت خروج</span>
          <button
            type="button"
            disabled={!reminders.masterEnabled}
            onClick={() => setShowDeparturePicker(true)}
            className="mt-1 inline-flex items-center gap-1 text-xs font-semibold tabular-nums cursor-pointer disabled:opacity-45"
            style={{ color: 'var(--kb-primary)' }}
          >
            <AlarmClock className="w-3.5 h-3.5" />
            <span>ساعت: {PersianFormatters.formatTimeOfDay(reminders.departureMinutes)}</span>
          </button>
        </div>
        <input
          type="checkbox"
          disabled={!reminders.masterEnabled}
          checked={reminders.departureEnabled}
          onChange={(e) =>
            onUpdateReminders((prev) => ({ ...prev, departureEnabled: e.target.checked }))
          }
          className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer disabled:opacity-45"
          aria-label="یادآور ساعت خروج"
        />
      </div>

      <span className="block text-sm font-semibold">روزهای فعال یادآور</span>
      <div className="flex flex-wrap gap-1.5">
        {JALALI_WEEKDAY_NAMES.map((name, idx) => {
          const selected = reminders.activeWeekdays.includes(idx);
          return (
            <button
              key={name}
              type="button"
              disabled={!reminders.masterEnabled}
              onClick={() =>
                onUpdateReminders((curr) => {
                  const set = new Set(curr.activeWeekdays);
                  if (set.has(idx)) set.delete(idx);
                  else set.add(idx);
                  return { ...curr, activeWeekdays: Array.from(set).sort((a, b) => a - b) };
                })
              }
              className="h-8 px-2.5 rounded-lg border text-xs font-medium cursor-pointer disabled:opacity-45 whitespace-nowrap"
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

      <span className="block text-sm font-semibold">صدای یادآور</span>
      <div className="flex flex-wrap gap-1.5">
        {(Object.values(AlertSoundOption) as AlertSoundOption[]).map((opt) => {
          const selected = reminders.sound === opt;
          return (
            <button
              key={opt}
              type="button"
              onClick={() => onUpdateReminders((prev) => ({ ...prev, sound: opt }))}
              className="h-8 px-2.5 rounded-lg border text-xs font-medium cursor-pointer whitespace-nowrap"
              style={{
                backgroundColor: selected
                  ? 'var(--kb-primary-container)'
                  : 'var(--kb-surface-variant)',
                borderColor: selected ? 'var(--kb-primary)' : 'transparent',
                color: selected ? 'var(--kb-on-primary-container)' : 'var(--kb-on-surface)',
              }}
            >
              {ALERT_SOUND_LABELS[opt]}
            </button>
          );
        })}
      </div>

      <div className="flex items-center justify-between pt-1">
        <div className="flex items-center gap-1.5 text-xs">
          <Volume2 className="w-4 h-4" />
          <span className="tabular-nums">
            بلندی صدا: {PersianFormatters.toPersianDigits(Math.round(reminders.volume * 100))}٪
          </span>
        </div>
        <button
          type="button"
          onClick={() => onPreviewSound(reminders.sound, reminders.volume)}
          className="inline-flex items-center gap-1 text-xs font-semibold cursor-pointer"
          style={{ color: 'var(--kb-primary)' }}
        >
          <Play className="w-3.5 h-3.5" />
          <span>تست صدا</span>
        </button>
      </div>
      <input
        type="range"
        min={0}
        max={1}
        step={0.05}
        value={reminders.volume}
        onChange={(e) =>
          onUpdateReminders((prev) => ({ ...prev, volume: Number(e.target.value) }))
        }
        className="w-full accent-[var(--kb-primary)] cursor-pointer"
        aria-label="بلندی صدای یادآور"
      />
    </SettingsSectionCard>
  );
};

export const PrayerAndAboutLinksSection: React.FC<{
  prayerSettings: PrayerSettings;
  onOpenPrayerTimes: () => void;
  onOpenAbout: () => void;
  onReplayIntro: () => void;
}> = ({ prayerSettings, onOpenPrayerTimes, onOpenAbout, onReplayIntro }) => (
  <SettingsSectionCard title="اوقات شرعی و معرفی برنامه" icon={<Landmark className="w-5 h-5" />}>
    <p className="text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
      شهر فعلی: {prayerSettings.cityName} • روش: {PRAYER_METHOD_META[prayerSettings.method].titleFa}
    </p>
    <button
      type="button"
      onClick={onOpenPrayerTimes}
      className="w-full h-11 px-4 flex items-center justify-center gap-2 text-sm font-bold cursor-pointer"
      style={{
        backgroundColor: 'var(--kb-primary)',
        color: 'var(--kb-on-primary)',
        borderRadius: 'var(--kb-button-radius)',
      }}
    >
      <Landmark className="w-4 h-4 shrink-0" />
      <span>تنظیمات اوقات شرعی و اعلان اذان</span>
    </button>

    <div className="grid grid-cols-2 gap-2">
      <button
        type="button"
        onClick={onOpenAbout}
        className="h-10 border flex items-center justify-center gap-1.5 text-xs sm:text-sm font-semibold cursor-pointer whitespace-nowrap"
        style={{
          borderColor: 'var(--kb-outline)',
          color: 'var(--kb-primary)',
          borderRadius: 'var(--kb-button-radius)',
        }}
      >
        <Info className="w-4 h-4 shrink-0" />
        <span>درباره کاربان</span>
      </button>
      <button
        type="button"
        onClick={onReplayIntro}
        className="h-10 border flex items-center justify-center text-xs sm:text-sm font-semibold cursor-pointer whitespace-nowrap"
        style={{
          borderColor: 'var(--kb-outline)',
          color: 'var(--kb-primary)',
          borderRadius: 'var(--kb-button-radius)',
        }}
      >
        معرفی برنامه
      </button>
    </div>
  </SettingsSectionCard>
);

export const SettingsSectionCard: React.FC<{
  title: string;
  icon: React.ReactNode;
  children: React.ReactNode;
}> = ({ title, icon, children }) => (
  <section
    className="w-full border shadow-xs space-y-3"
    style={{
      backgroundColor: 'var(--kb-surface)',
      borderColor: 'var(--kb-outline-variant)',
      borderRadius: 'var(--kb-card-radius)',
      padding: 'var(--kb-card-padding)',
    }}
  >
    <div className="flex items-center gap-2" style={{ color: 'var(--kb-primary)' }}>
      <span style={{ color: 'var(--kb-secondary)' }}>{icon}</span>
      <h3 className="text-base font-bold">{title}</h3>
    </div>
    {children}
  </section>
);

const SwitchRow: React.FC<{
  title: string;
  subtitle?: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
}> = ({ title, subtitle, checked, onChange }) => (
  <div className="flex items-center justify-between gap-3">
    <div className="flex-1 min-w-0">
      <span className="block text-sm font-semibold">{title}</span>
      {subtitle && (
        <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
          {subtitle}
        </span>
      )}
    </div>
    <input
      type="checkbox"
      checked={checked}
      onChange={(e) => onChange(e.target.checked)}
      className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer shrink-0"
      aria-label={title}
    />
  </div>
);
