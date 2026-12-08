import { JalaliDate, PersianFormatters } from '../domain/jalali/jalaliDate';
import {
  AlertSoundOption,
  CustomAlarm,
  DailyPrayerTimes,
  getPrayerMinutes,
  PRAYER_KEY_LABELS,
  PrayerKey,
  WorkSettings,
  isPrayerKeyEnabled,
} from '../domain/model/models';
import { KarbanAudioManager } from '../audio/karbanAudioManager';

export type NotificationPermissionStatus = 'granted' | 'denied' | 'default' | 'unsupported';

export interface FiredAlertEvent {
  title: string;
  body: string;
}

class WebAlarmSchedulerImpl {
  private firedKeys = new Set<string>();

  getPermissionStatus(): NotificationPermissionStatus {
    if (typeof window === 'undefined' || typeof Notification === 'undefined') {
      return 'unsupported';
    }
    return Notification.permission;
  }

  hasNotificationPermission(): boolean {
    return this.getPermissionStatus() === 'granted';
  }

  async requestPermission(): Promise<NotificationPermissionStatus> {
    if (typeof window === 'undefined' || typeof Notification === 'undefined') {
      return 'unsupported';
    }
    try {
      return await Notification.requestPermission();
    } catch {
      return Notification.permission;
    }
  }

  private triggerAlert(
    dedupeKey: string,
    title: string,
    body: string,
    sound: AlertSoundOption,
    volume: number,
    onInAppAlert?: (event: FiredAlertEvent) => void
  ): void {
    if (this.firedKeys.has(dedupeKey)) return;
    this.firedKeys.add(dedupeKey);
    if (this.firedKeys.size > 200) {
      const oldest = this.firedKeys.values().next().value;
      if (oldest) this.firedKeys.delete(oldest);
    }

    if (typeof Notification !== 'undefined' && Notification.permission === 'granted') {
      try {
        new Notification(title, {
          body,
          icon: '/images/karban-logo.jpg',
          dir: 'rtl',
          lang: 'fa',
        });
      } catch {
        // Ignore browser notification failure
      }
    }

    KarbanAudioManager.playAlertPreview(sound, volume);
    onInAppAlert?.({ title, body });
  }

  evaluateTick(params: {
    settings: WorkSettings;
    customAlarms: CustomAlarm[];
    isProUnlocked: boolean;
    todayPrayerTimes: DailyPrayerTimes | null;
    onInAppAlert?: (event: FiredAlertEvent) => void;
  }): void {
    const { settings, customAlarms, isProUnlocked, todayPrayerTimes, onInAppAlert } = params;
    const now = new Date();
    const today = JalaliDate.today();
    const dow = today.persianDayOfWeek();
    const minutesOfDay = now.getHours() * 60 + now.getMinutes();

    // 1. Attendance Reminders
    const rem = settings.reminders;
    if (rem.masterEnabled && rem.activeWeekdays.includes(dow)) {
      if (rem.arrivalEnabled && rem.arrivalMinutes === minutesOfDay) {
        this.triggerAlert(
          `rem-arr-${today.key}-${minutesOfDay}`,
          'یادآور ثبت ورود — کاربان',
          'زمان ثبت ساعت ورود کاری شما فرا رسیده است.',
          rem.sound,
          rem.volume,
          onInAppAlert
        );
      }
      if (rem.departureEnabled && rem.departureMinutes === minutesOfDay) {
        this.triggerAlert(
          `rem-dep-${today.key}-${minutesOfDay}`,
          'یادآور ثبت خروج — کاربان',
          'زمان ثبت ساعت خروج و پایان کار روزانه است.',
          rem.sound,
          rem.volume,
          onInAppAlert
        );
      }
    }

    // 2. Pro Custom Alarms
    if (isProUnlocked) {
      for (const alarm of customAlarms) {
        if (alarm.isEnabled && alarm.activeWeekdays.includes(dow) && alarm.minutesOfDay === minutesOfDay) {
          const timeText = PersianFormatters.formatTimeOfDay(alarm.minutesOfDay);
          this.triggerAlert(
            `custom-${alarm.id}-${today.key}-${minutesOfDay}`,
            alarm.label.trim() || 'یادآور کاربان',
            `زنگ سفارشی ساعت ${timeText} فرا رسید.`,
            alarm.sound,
            alarm.volume,
            onInAppAlert
          );
        }
      }
    }

    // 3. Prayer Times
    const prayer = settings.prayer;
    if (prayer.adhanMasterEnabled && todayPrayerTimes) {
      const keys = [
        PrayerKey.FAJR,
        PrayerKey.SUNRISE,
        PrayerKey.DHUHR,
        PrayerKey.SUNSET,
        PrayerKey.MAGHRIB,
      ];
      for (const pk of keys) {
        if (isPrayerKeyEnabled(prayer, pk) && getPrayerMinutes(todayPrayerTimes, pk) === minutesOfDay) {
          this.triggerAlert(
            `prayer-${pk}-${today.key}-${minutesOfDay}`,
            `${PRAYER_KEY_LABELS[pk]} — ${prayer.cityName}`,
            `وقت ${PRAYER_KEY_LABELS[pk]} به افق ${prayer.cityName} فرا رسید.`,
            prayer.sound,
            prayer.volume,
            onInAppAlert
          );
        }
      }
    }
  }
}

export const WebAlarmScheduler = new WebAlarmSchedulerImpl();
