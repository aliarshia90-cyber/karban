import React, { useState } from 'react';
import {
  ArrowRight,
  BadgeCheck,
  BellRing,
  MapPin,
  Play,
  Sunrise,
  Volume2,
} from 'lucide-react';
import { JalaliDate, JalaliDateFormat, PersianFormatters } from '../../domain/jalali/jalaliDate';
import {
  ALERT_SOUND_LABELS,
  AlertSoundOption,
  DailyPrayerTimes,
  getPrayerMinutes,
  isPrayerKeyEnabled,
  PRAYER_KEY_LABELS,
  PRAYER_METHOD_META,
  PrayerCalculationMethod,
  prayerCityFullName,
  PrayerKey,
  PrayerSettings,
} from '../../domain/model/models';
import { PRESET_PRAYER_CITIES } from '../../domain/prayer/prayerTimesCalculator';

interface PrayerTimesScreenProps {
  today: JalaliDate;
  dateFormat: JalaliDateFormat;
  prayerTimes: DailyPrayerTimes | null;
  settings: PrayerSettings;
  hasNotificationPermission: boolean;
  onRequestNotificationPermission: () => void;
  onUpdateSettings: (transform: (prev: PrayerSettings) => PrayerSettings) => void;
  onPreviewSound: (option: AlertSoundOption, volume: number) => void;
  onBack: () => void;
}

export const PrayerTimesScreen: React.FC<PrayerTimesScreenProps> = ({
  today,
  dateFormat,
  prayerTimes,
  settings,
  hasNotificationPermission,
  onRequestNotificationPermission,
  onUpdateSettings,
  onPreviewSound,
  onBack,
}) => {
  const [showCustomCityDialog, setShowCustomCityDialog] = useState(false);

  return (
    <div
      className="fixed inset-0 z-40 flex flex-col overflow-y-auto"
      style={{ backgroundColor: 'var(--kb-bg)', color: 'var(--kb-on-bg)' }}
    >
      {showCustomCityDialog && (
        <CustomCityDialog
          initialName={settings.cityName}
          initialLat={settings.latitude}
          initialLon={settings.longitude}
          onConfirm={(name, lat, lon) => {
            onUpdateSettings((prev) => ({
              ...prev,
              cityId: `custom_${name}`,
              cityName: name,
              latitude: lat,
              longitude: lon,
            }));
            setShowCustomCityDialog(false);
          }}
          onDismiss={() => setShowCustomCityDialog(false)}
        />
      )}

      {/* Top Bar */}
      <header
        className="sticky top-0 z-10 border-b px-3 py-2.5 flex items-center gap-2"
        style={{
          backgroundColor: 'var(--kb-surface)',
          borderColor: 'var(--kb-outline-variant)',
        }}
      >
        <button
          type="button"
          onClick={onBack}
          aria-label="بازگشت"
          className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer"
        >
          <ArrowRight className="w-5 h-5" />
        </button>
        <h1 className="text-lg font-bold">اوقات شرعی و اعلان اذان</h1>
      </header>

      <div className="w-full max-w-[760px] mx-auto p-4 space-y-3.5 pb-12">
        {/* Header Gradient Card */}
        <section
          className="rounded-3xl p-5 text-white space-y-3 shadow-sm"
          style={{
            background: 'linear-gradient(135deg, #071426 0%, #0F2744 45%, #163A5F 75%, #0D9488 100%)',
          }}
        >
          <div className="flex items-start justify-between gap-2">
            <div className="flex items-center gap-2">
              <MapPin className="w-5 h-5 text-[#2DD4BF] shrink-0" />
              <div>
                <h2 className="text-lg font-bold">{settings.cityName}</h2>
                <p className="text-xs text-white/80">{today.format(dateFormat)}</p>
              </div>
            </div>
            <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-[10px] bg-white/15 text-xs text-white whitespace-nowrap shrink-0">
              <BadgeCheck className="w-3.5 h-3.5 text-[#2DD4BF]" />
              <span>{prayerTimes?.isFromCache ? 'ذخیره محلی' : 'محاسبه نجومی'}</span>
            </span>
          </div>

          {prayerTimes && (
            <div className="grid grid-cols-5 gap-1.5 text-center pt-1">
              {(Object.values(PrayerKey) as PrayerKey[]).map((key) => (
                <div key={key}>
                  <span className="block text-[11px] text-white/80">
                    {PRAYER_KEY_LABELS[key].replace('اذان ', '').replace(' آفتاب', '')}
                  </span>
                  <span className="block mt-1 text-sm sm:text-base font-bold tabular-nums">
                    {PersianFormatters.formatTimeOfDay(getPrayerMinutes(prayerTimes, key))}
                  </span>
                </div>
              ))}
            </div>
          )}

          <div className="rounded-[10px] px-3 py-1.5 bg-white/10 text-xs text-white/90">
            روش محاسبه: {PRAYER_METHOD_META[settings.method].titleFa}
          </div>
        </section>

        {/* Browser Notification Permission */}
        {!hasNotificationPermission && (
          <section
            className="rounded-[18px] p-3.5 space-y-2"
            style={{
              backgroundColor: 'var(--kb-secondary-container)',
              color: 'var(--kb-on-secondary-container)',
            }}
          >
            <p className="text-sm font-bold">مجوز لازم برای نمایش اعلان اوقات شرعی</p>
            <p className="text-xs opacity-90">
              اعلان‌های مرورگر در زمان باز بودن برنامه یا تب فعال کاربان در پس‌زمینه پخش می‌شوند.
            </p>
            <button
              type="button"
              onClick={onRequestNotificationPermission}
              className="w-full h-10 rounded-xl text-sm font-bold cursor-pointer"
              style={{
                backgroundColor: 'var(--kb-primary)',
                color: 'var(--kb-on-primary)',
              }}
            >
              فعال‌سازی مجوز نمایش اعلان
            </button>
          </section>
        )}

        {/* Adhan Notification Toggles */}
        <section
          className="border shadow-xs p-4 space-y-3"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: '20px',
          }}
        >
          <div className="flex items-center justify-between gap-3">
            <div className="flex items-center gap-2.5 flex-1">
              <BellRing className="w-5 h-5 shrink-0" style={{ color: 'var(--kb-secondary)' }} />
              <div>
                <h3 className="text-sm font-bold">اعلان اوقات شرعی و اذان</h3>
                <p className="text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                  کلید اصلی فعال‌سازی یا غیرفعال‌سازی اعلان‌ها
                </p>
              </div>
            </div>
            <input
              type="checkbox"
              checked={settings.adhanMasterEnabled}
              onChange={(e) => {
                const enabled = e.target.checked;
                if (enabled && !hasNotificationPermission) {
                  onRequestNotificationPermission();
                }
                onUpdateSettings((prev) => ({ ...prev, adhanMasterEnabled: enabled }));
              }}
              className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer"
              aria-label="اعلان اوقات شرعی و اذان"
            />
          </div>

          <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

          <div className="space-y-2.5">
            {(Object.values(PrayerKey) as PrayerKey[]).map((key) => {
              const enabled = isPrayerKeyEnabled(settings, key);
              const timeText = prayerTimes
                ? PersianFormatters.formatTimeOfDay(getPrayerMinutes(prayerTimes, key))
                : '--:--';
              return (
                <div key={key} className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Sunrise className="w-4 h-4 shrink-0" style={{ color: 'var(--kb-primary)' }} />
                    <span className="text-sm font-medium tabular-nums">
                      {PRAYER_KEY_LABELS[key]} ({timeText})
                    </span>
                  </div>
                  <input
                    type="checkbox"
                    disabled={!settings.adhanMasterEnabled}
                    checked={enabled}
                    onChange={(e) => {
                      const checked = e.target.checked;
                      onUpdateSettings((curr) => {
                        switch (key) {
                          case PrayerKey.FAJR:
                            return { ...curr, fajrEnabled: checked };
                          case PrayerKey.SUNRISE:
                            return { ...curr, sunriseEnabled: checked };
                          case PrayerKey.DHUHR:
                            return { ...curr, dhuhrEnabled: checked };
                          case PrayerKey.SUNSET:
                            return { ...curr, sunsetEnabled: checked };
                          case PrayerKey.MAGHRIB:
                            return { ...curr, maghribEnabled: checked };
                        }
                      });
                    }}
                    className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer disabled:opacity-45"
                    aria-label={PRAYER_KEY_LABELS[key]}
                  />
                </div>
              );
            })}
          </div>

          <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

          <div className="space-y-2">
            <span className="block text-sm font-semibold">صدای اعلان اذان</span>
            <div className="flex flex-wrap gap-2">
              {(Object.values(AlertSoundOption) as AlertSoundOption[]).map((opt) => {
                const active = settings.sound === opt;
                return (
                  <button
                    key={opt}
                    type="button"
                    onClick={() => onUpdateSettings((prev) => ({ ...prev, sound: opt }))}
                    className="h-9 px-3 rounded-xl border text-xs font-semibold cursor-pointer whitespace-nowrap"
                    style={{
                      backgroundColor: active
                        ? 'var(--kb-primary-container)'
                        : 'var(--kb-surface-variant)',
                      borderColor: active ? 'var(--kb-primary)' : 'transparent',
                      color: active ? 'var(--kb-on-primary-container)' : 'var(--kb-on-surface)',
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
                  بلندی صدا: {PersianFormatters.toPersianDigits(Math.round(settings.volume * 100))}٪
                </span>
              </div>
              <button
                type="button"
                onClick={() => onPreviewSound(settings.sound, settings.volume)}
                className="inline-flex items-center gap-1 text-xs font-semibold cursor-pointer"
                style={{ color: 'var(--kb-primary)' }}
              >
                <Play className="w-3.5 h-3.5" />
                <span>پیش‌نمایش صدا</span>
              </button>
            </div>

            <input
              type="range"
              min={0}
              max={1}
              step={0.05}
              value={settings.volume}
              onChange={(e) =>
                onUpdateSettings((prev) => ({ ...prev, volume: Number(e.target.value) }))
              }
              className="w-full accent-[var(--kb-primary)] cursor-pointer"
              aria-label="بلندی صدای اذان"
            />
          </div>
        </section>

        {/* City Selection */}
        <section
          className="border shadow-xs p-4 space-y-3"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: '20px',
          }}
        >
          <div className="flex items-center justify-between">
            <h3 className="text-base font-bold">انتخاب شهر</h3>
            <button
              type="button"
              onClick={() => setShowCustomCityDialog(true)}
              className="text-xs font-semibold cursor-pointer"
              style={{ color: 'var(--kb-primary)' }}
            >
              مختصات دلخواه
            </button>
          </div>
          <div className="flex flex-wrap gap-2">
            {PRESET_PRAYER_CITIES.map((city) => {
              const active = settings.cityId === city.id;
              return (
                <button
                  key={city.id}
                  type="button"
                  onClick={() =>
                    onUpdateSettings((prev) => ({
                      ...prev,
                      cityId: city.id,
                      cityName: prayerCityFullName(city),
                      latitude: city.latitude,
                      longitude: city.longitude,
                    }))
                  }
                  className="h-9 px-3 rounded-xl border text-xs font-semibold cursor-pointer whitespace-nowrap"
                  style={{
                    backgroundColor: active
                      ? 'var(--kb-primary-container)'
                      : 'var(--kb-surface-variant)',
                    borderColor: active ? 'var(--kb-primary)' : 'transparent',
                    color: active ? 'var(--kb-on-primary-container)' : 'var(--kb-on-surface)',
                  }}
                >
                  {city.nameFa}
                </button>
              );
            })}
          </div>
        </section>

        {/* Calculation Method Selection */}
        <section
          className="border shadow-xs p-4 space-y-2.5"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: '20px',
          }}
        >
          <h3 className="text-base font-bold">روش محاسبه اوقات شرعی</h3>
          {(Object.values(PrayerCalculationMethod) as PrayerCalculationMethod[]).map((method) => {
            const meta = PRAYER_METHOD_META[method];
            const selected = settings.method === method;
            return (
              <label
                key={method}
                className="flex items-start gap-2.5 py-1.5 cursor-pointer"
              >
                <input
                  type="radio"
                  name="prayer_method"
                  checked={selected}
                  onChange={() => onUpdateSettings((prev) => ({ ...prev, method }))}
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
        </section>
      </div>
    </div>
  );
};

const CustomCityDialog: React.FC<{
  initialName: string;
  initialLat: number;
  initialLon: number;
  onConfirm: (name: string, lat: number, lon: number) => void;
  onDismiss: () => void;
}> = ({ initialName, initialLat, initialLon, onConfirm, onDismiss }) => {
  const [name, setName] = useState(initialName);
  const [latText, setLatText] = useState(String(initialLat));
  const [lonText, setLonText] = useState(String(initialLon));

  const parsedLat = Number.parseFloat(PersianFormatters.toLatinDigits(latText));
  const parsedLon = Number.parseFloat(PersianFormatters.toLatinDigits(lonText));
  const valid =
    name.trim().length > 0 &&
    Number.isFinite(parsedLat) &&
    Number.isFinite(parsedLon) &&
    parsedLat >= -90 &&
    parsedLat <= 90 &&
    parsedLon >= -180 &&
    parsedLon <= 180;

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
        <h3 className="text-base font-bold">تنظیم شهر و مختصات دلخواه</h3>
        <input
          type="text"
          value={name}
          onChange={(e) => setName(e.target.value)}
          placeholder="نام شهر"
          className="w-full px-3 py-2.5 rounded-xl border text-sm outline-none"
          style={{
            backgroundColor: 'var(--kb-surface-variant)',
            borderColor: 'var(--kb-outline)',
          }}
        />
        <input
          type="text"
          dir="ltr"
          value={latText}
          onChange={(e) => setLatText(e.target.value)}
          placeholder="Latitude"
          className="w-full px-3 py-2.5 rounded-xl border text-sm outline-none"
          style={{
            backgroundColor: 'var(--kb-surface-variant)',
            borderColor: 'var(--kb-outline)',
          }}
        />
        <input
          type="text"
          dir="ltr"
          value={lonText}
          onChange={(e) => setLonText(e.target.value)}
          placeholder="Longitude"
          className="w-full px-3 py-2.5 rounded-xl border text-sm outline-none"
          style={{
            backgroundColor: 'var(--kb-surface-variant)',
            borderColor: 'var(--kb-outline)',
          }}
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
            disabled={!valid}
            onClick={() => onConfirm(name.trim(), parsedLat, parsedLon)}
            className="px-4 py-2 text-sm font-bold rounded-xl cursor-pointer disabled:opacity-45"
            style={{
              backgroundColor: 'var(--kb-primary)',
              color: 'var(--kb-on-primary)',
            }}
          >
            ذخیره
          </button>
        </div>
      </div>
    </div>
  );
};
