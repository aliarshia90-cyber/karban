import { JalaliDate } from '../jalali/jalaliDate';
import {
  DailyPrayerTimes,
  PRAYER_METHOD_META,
  PrayerCalculationMethod,
  PrayerCity,
} from '../model/models';

const IRAN_STANDARD_TIMEZONE_HOURS = 3.5;

export const PRESET_PRAYER_CITIES: PrayerCity[] = [
  { id: 'amol', nameFa: 'آمل', provinceFa: 'مازندران', latitude: 36.4696, longitude: 52.3507 },
  { id: 'tehran', nameFa: 'تهران', provinceFa: 'تهران', latitude: 35.6892, longitude: 51.389 },
  { id: 'sari', nameFa: 'ساری', provinceFa: 'مازندران', latitude: 36.5633, longitude: 53.0601 },
  { id: 'mashhad', nameFa: 'مشهد', provinceFa: 'خراسان رضوی', latitude: 36.2605, longitude: 59.6168 },
  { id: 'isfahan', nameFa: 'اصفهان', provinceFa: 'اصفهان', latitude: 32.6546, longitude: 51.668 },
  { id: 'shiraz', nameFa: 'شیراز', provinceFa: 'فارس', latitude: 29.5918, longitude: 52.5837 },
  { id: 'tabriz', nameFa: 'تبریز', provinceFa: 'آذربایجان شرقی', latitude: 38.0962, longitude: 46.2738 },
  { id: 'qom', nameFa: 'قم', provinceFa: 'قم', latitude: 34.6416, longitude: 50.8746 },
  { id: 'rasht', nameFa: 'رشت', provinceFa: 'گیلان', latitude: 37.2808, longitude: 49.5832 },
  { id: 'ahvaz', nameFa: 'اهواز', provinceFa: 'خوزستان', latitude: 31.3183, longitude: 48.6706 },
  { id: 'karaj', nameFa: 'کرج', provinceFa: 'البرز', latitude: 35.84, longitude: 50.9391 },
];

function degToRad(d: number): number {
  return (d * Math.PI) / 180.0;
}

function radToDeg(r: number): number {
  return (r * 180.0) / Math.PI;
}

function sinDeg(d: number): number {
  return Math.sin(degToRad(d));
}

function cosDeg(d: number): number {
  return Math.cos(degToRad(d));
}

function fixAngle(a: number): number {
  return a - 360.0 * Math.floor(a / 360.0);
}

function fixHour(h: number): number {
  return h - 24.0 * Math.floor(h / 24.0);
}

function sunPosition(jd: number): [number, number] {
  const d = jd - 2451545.0;
  const g = fixAngle(357.529 + 0.98560028 * d);
  const q = fixAngle(280.459 + 0.98564736 * d);
  const l = fixAngle(q + 1.915 * sinDeg(g) + 0.02 * sinDeg(2.0 * g));
  const e = 23.439 - 0.00000036 * d;

  const ra = radToDeg(Math.atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0;
  const decl = radToDeg(Math.asin(sinDeg(e) * sinDeg(l)));
  const eqTime = q / 15.0 - fixHour(ra);
  return [decl, eqTime];
}

function hourAngle(angleDeg: number, latitude: number, declinationDeg: number): number {
  const num = -sinDeg(angleDeg) - sinDeg(latitude) * sinDeg(declinationDeg);
  const den = cosDeg(latitude) * cosDeg(declinationDeg);
  const cosVal = Math.max(-1.0, Math.min(1.0, num / den));
  return radToDeg(Math.acos(cosVal)) / 15.0;
}

function computeAngleTime(params: {
  jdn: number;
  baseTimeHours: number;
  angleDeg: number;
  latitude: number;
  longitude: number;
  timeZoneHours: number;
  isMorning: boolean;
}): number {
  const { jdn, baseTimeHours, angleDeg, latitude, longitude, timeZoneHours, isMorning } = params;
  let t = baseTimeHours / 24.0;
  for (let i = 0; i < 2; i++) {
    const [decl, eqTime] = sunPosition(jdn + t);
    const noon = fixHour(12.0 - eqTime);
    const ha = hourAngle(angleDeg, latitude, decl);
    const solarHour = isMorning ? noon - ha : noon + ha;
    t = solarHour / 24.0;
  }
  const [decl, eqTime] = sunPosition(jdn + t);
  const noon = fixHour(12.0 - eqTime);
  const ha = hourAngle(angleDeg, latitude, decl);
  const solarHour = isMorning ? noon - ha : noon + ha;
  return solarHour + timeZoneHours - longitude / 15.0;
}

function hoursToMinutes(hours: number): number {
  const norm = fixHour(hours);
  return Math.max(0, Math.min(1439, Math.round(norm * 60.0)));
}

export const PrayerTimesCalculator = {
  PRESET_CITIES: PRESET_PRAYER_CITIES,

  calculateForDate(params: {
    date: JalaliDate;
    cityId: string;
    cityName: string;
    latitude: number;
    longitude: number;
    method: PrayerCalculationMethod;
    timeZoneHours?: number;
  }): DailyPrayerTimes {
    const {
      date,
      cityId,
      cityName,
      latitude,
      longitude,
      method,
      timeZoneHours = IRAN_STANDARD_TIMEZONE_HOURS,
    } = params;

    const methodMeta = PRAYER_METHOD_META[method];
    const jdn = date.toJulianDayNumber() - 0.5 - longitude / 360.0;
    const [, eqTime0] = sunPosition(jdn);
    const dhuhrHours = fixHour(12.0 - eqTime0) + timeZoneHours - longitude / 15.0;

    const fajrHours = computeAngleTime({
      jdn,
      baseTimeHours: 5.0,
      angleDeg: methodMeta.fajrAngle,
      latitude,
      longitude,
      timeZoneHours,
      isMorning: true,
    });

    const sunriseHours = computeAngleTime({
      jdn,
      baseTimeHours: 6.0,
      angleDeg: 0.833,
      latitude,
      longitude,
      timeZoneHours,
      isMorning: true,
    });

    const [, eqT] = sunPosition(jdn + (dhuhrHours - timeZoneHours) / 24.0);
    const refinedDhuhr = fixHour(12.0 - eqT) + timeZoneHours - longitude / 15.0;

    const sunsetHours = computeAngleTime({
      jdn,
      baseTimeHours: 18.0,
      angleDeg: 0.833,
      latitude,
      longitude,
      timeZoneHours,
      isMorning: false,
    });

    const maghribHours =
      methodMeta.maghribAngle !== null
        ? computeAngleTime({
            jdn,
            baseTimeHours: 18.5,
            angleDeg: methodMeta.maghribAngle,
            latitude,
            longitude,
            timeZoneHours,
            isMorning: false,
          })
        : sunsetHours;

    return {
      dateKey: date.key,
      cityId,
      cityName,
      method,
      fajrMinutes: hoursToMinutes(fajrHours),
      sunriseMinutes: hoursToMinutes(sunriseHours),
      dhuhrMinutes: hoursToMinutes(refinedDhuhr),
      sunsetMinutes: hoursToMinutes(sunsetHours),
      maghribMinutes: hoursToMinutes(maghribHours),
      isFromCache: false,
    };
  },
};
