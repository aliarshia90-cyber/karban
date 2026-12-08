import React, { useMemo, useState } from 'react';
import {
  Award,
  BarChart3,
  Briefcase,
  Calendar,
  CalendarCheck2,
  CalendarX2,
  CheckCircle2,
  Clock,
  FlaskConical,
  Hourglass,
  Landmark,
  Palmtree,
  PlusCircle,
  TrendingUp,
} from 'lucide-react';
import { WorkCalculator } from '../../domain/calculation/workCalculator';
import { IranianHolidaysCatalog } from '../../domain/jalali/iranianHolidaysCatalog';
import { JALALI_MONTH_NAMES, JalaliDate, PersianFormatters } from '../../domain/jalali/jalaliDate';
import {
  AttendanceRecord,
  getPrayerMinutes,
  PRAYER_KEY_LABELS,
  PRAYER_METHOD_META,
  PrayerKey,
} from '../../domain/model/models';
import { getTotalAbsenceDays } from '../../data/export/backupAndExportManager';
import { AttendanceRecordCard, ConfirmActionDialog } from '../components/CommonComponents';
import { ProBadgeChip, ProFeatureLockedCard, WorkTrendBarChart } from '../components/ProChartsAndBadges';
import { DashboardUiState } from '../state/useKarbanApp';
import { useKarbanTheme } from '../theme/karbanTheme';

interface DashboardScreenProps {
  uiState: DashboardUiState;
  isProUnlocked: boolean;
  onQuickAddAttendance: (date: JalaliDate) => void;
  onQuickAddLeave: (date: JalaliDate) => void;
  onEditRecord: (record: AttendanceRecord) => void;
  onDeleteRecord: (id: number) => void;
  onEnableDemoMode: () => void;
  onOpenCalendar: () => void;
  onOpenPrayerTimes: () => void;
  onOpenReports: () => void;
  onOpenProUpgrade: () => void;
}

interface KpiItem {
  title: string;
  value: string;
  subtitle: string;
  accent: string;
  icon: React.ReactNode;
}

export const DashboardScreen: React.FC<DashboardScreenProps> = ({
  uiState,
  isProUnlocked,
  onQuickAddAttendance,
  onQuickAddLeave,
  onEditRecord,
  onDeleteRecord,
  onEnableDemoMode,
  onOpenCalendar,
  onOpenPrayerTimes,
  onOpenReports,
  onOpenProUpgrade,
}) => {
  const { colors, appearance } = useKarbanTheme();
  const [pendingDelete, setPendingDelete] = useState<AttendanceRecord | null>(null);

  const summary = uiState.currentMonthSummary;
  const monthTitle = `${JALALI_MONTH_NAMES[uiState.today.month - 1]} ${PersianFormatters.toPersianDigits(
    uiState.today.year
  )}`;

  const todayHolidayInfo = useMemo(
    () => IranianHolidaysCatalog.evaluateDay(uiState.today, null),
    [uiState.today]
  );

  const weeklyBreakdown = useMemo(
    () =>
      WorkCalculator.summarizeWeeklyForMonth(
        uiState.today.year,
        uiState.today.month,
        summary.records,
        uiState.settings
      ),
    [summary.records, uiState.today.year, uiState.today.month, uiState.settings]
  );

  const recentRecords = useMemo(
    () =>
      [...summary.records]
        .sort((a, b) => {
          const cmp = b.date.compareTo(a.date);
          return cmp !== 0 ? cmp : b.id - a.id;
        })
        .slice(0, 10),
    [summary.records]
  );

  const kpis: KpiItem[] = [
    {
      title: 'مجموع کارکرد ماه',
      value: PersianFormatters.formatDurationCompact(summary.totalWorkMinutes),
      subtitle: PersianFormatters.formatDurationWords(summary.totalWorkMinutes),
      accent: colors.chartWork,
      icon: <Briefcase className="w-4 h-4" />,
    },
    {
      title: 'اضافه‌کاری',
      value: PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes),
      subtitle: PersianFormatters.formatDurationWords(summary.totalOvertimeMinutes),
      accent: colors.chartOvertime,
      icon: <TrendingUp className="w-4 h-4" />,
    },
    {
      title: 'کسری کار',
      value: PersianFormatters.formatDurationCompact(summary.totalShortageMinutes),
      subtitle: PersianFormatters.formatDurationWords(summary.totalShortageMinutes),
      accent: colors.chartShortage,
      icon: <Hourglass className="w-4 h-4" />,
    },
    {
      title: 'تاخیر ورود',
      value: PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes),
      subtitle: `شروع استاندارد ${PersianFormatters.formatTimeOfDay(
        uiState.settings.expectedStartMinutes
      )}`,
      accent: colors.chartLateness,
      icon: <Clock className="w-4 h-4" />,
    },
    {
      title: 'روزهای غیبت',
      value: `${PersianFormatters.toPersianDigits(getTotalAbsenceDays(summary))} روز`,
      subtitle: `${PersianFormatters.toPersianDigits(
        summary.authorizedAbsenceDays
      )} موجه • ${PersianFormatters.toPersianDigits(summary.unauthorizedAbsenceDays)} غیرموجه`,
      accent: colors.chartAbsence,
      icon: <CalendarX2 className="w-4 h-4" />,
    },
    {
      title: 'مانده مرخصی سالانه',
      value: `${PersianFormatters.formatDecimalDays(uiState.remainingAnnualLeaveDays)} روز`,
      subtitle: `از سقف ${PersianFormatters.toPersianDigits(
        uiState.settings.annualLeaveQuotaDays
      )} روز`,
      accent: colors.chartLeave,
      icon: <Palmtree className="w-4 h-4" />,
    },
    {
      title: 'حضور و ماموریت',
      value: `${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز`,
      subtitle: `ماموریت: ${PersianFormatters.toPersianDigits(summary.businessTripDays)} روز`,
      accent: colors.chartMission,
      icon: <CalendarCheck2 className="w-4 h-4" />,
    },
  ];

  const avgDailyMins =
    summary.attendanceDays > 0 ? Math.floor(summary.totalWorkMinutes / summary.attendanceDays) : 0;
  const targetRatio =
    uiState.settings.dailyRequiredMinutes > 0
      ? Math.min(1.3, Math.max(0, avgDailyMins / uiState.settings.dailyRequiredMinutes))
      : 0;

  return (
    <div
      className="w-full flex flex-col pb-24"
      style={{ gap: appearance.compactCards ? '12px' : '16px' }}
    >
      {pendingDelete && (
        <ConfirmActionDialog
          title="حذف رکورد"
          message={`آیا از حذف ثبت تاریخ ${pendingDelete.date.format(
            uiState.settings.dateFormat
          )} مطمئن هستید؟ این عملیات قابل بازگشت نیست.`}
          onConfirm={() => {
            onDeleteRecord(pendingDelete.id);
            setPendingDelete(null);
          }}
          onDismiss={() => setPendingDelete(null)}
        />
      )}

      {/* Hero Card */}
      <section
        className="w-full p-5 text-white shadow-sm"
        style={{
          borderRadius: 'var(--kb-card-radius)',
          background: `linear-gradient(135deg, ${colors.heroGradientStart}, ${colors.heroGradientMid}, ${colors.heroGradientEnd})`,
        }}
      >
        <div className="flex flex-col gap-3">
          <div className="flex items-start justify-between gap-2">
            <div>
              <div className="flex items-center gap-2 flex-wrap">
                <h2 className="text-2xl font-bold text-white">کاربان</h2>
                {isProUnlocked && <ProBadgeChip label="حرفه‌ای" />}
              </div>
              <p className="text-xs text-white/80 mt-0.5">مدیریت شخصی حضور و ساعات کاری</p>
            </div>

            {uiState.settings.isDemoModeEnabled ? (
              <span className="px-2.5 py-1 rounded-[10px] text-xs font-semibold bg-white/20 text-white whitespace-nowrap shrink-0">
                حالت آزمایشی
              </span>
            ) : !isProUnlocked ? (
              <button
                type="button"
                onClick={onOpenProUpgrade}
                className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-[10px] text-xs font-bold whitespace-nowrap shrink-0 cursor-pointer transition hover:opacity-90"
                style={{ backgroundColor: colors.proGoldContainer, color: colors.proGold }}
              >
                <Award className="w-3.5 h-3.5" />
                <span>نسخه حرفه‌ای</span>
              </button>
            ) : null}
          </div>

          <div className="rounded-[14px] px-3.5 py-3 bg-white/12 space-y-1.5">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2.5 min-w-0">
                <Calendar className="w-5 h-5 text-white/90 shrink-0" />
                <div className="min-w-0">
                  <span className="block text-[11px] text-white/75">امروز</span>
                  <span className="block text-sm sm:text-base font-bold text-white truncate">
                    {uiState.today.format(uiState.settings.dateFormat)}
                  </span>
                </div>
              </div>
              <button
                type="button"
                onClick={onOpenCalendar}
                className="px-3 py-1.5 rounded-lg text-xs font-semibold text-white hover:bg-white/10 transition whitespace-nowrap shrink-0 cursor-pointer"
              >
                تقویم
              </button>
            </div>
            {todayHolidayInfo.occasions.length > 0 && (
              <p className="text-xs text-white/90 leading-relaxed">
                {todayHolidayInfo.occasions.map((o) => o.title).join(' • ')}
              </p>
            )}
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            <button
              type="button"
              onClick={() => onQuickAddAttendance(uiState.today)}
              className="h-12 px-3 flex items-center justify-center gap-1.5 font-bold text-sm cursor-pointer transition hover:opacity-95 whitespace-nowrap"
              style={{
                backgroundColor: 'var(--kb-secondary)',
                color: 'var(--kb-on-secondary)',
                borderRadius: 'var(--kb-button-radius)',
              }}
            >
              <PlusCircle className="w-4 h-4 shrink-0" />
              <span>ثبت حضور امروز</span>
            </button>
            <button
              type="button"
              onClick={() => onQuickAddLeave(uiState.today)}
              className="h-12 px-3 flex items-center justify-center font-semibold text-sm text-white border border-white/45 hover:bg-white/10 transition cursor-pointer whitespace-nowrap"
              style={{ borderRadius: 'var(--kb-button-radius)' }}
            >
              مرخصی / غیبت
            </button>
          </div>
        </div>
      </section>

      {/* Pro Analytical Dashboard or Teaser */}
      {isProUnlocked ? (
        <section
          className="w-full border shadow-xs space-y-3"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: 'var(--kb-card-radius)',
            padding: 'var(--kb-card-padding)',
          }}
        >
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 flex-wrap">
              <BarChart3 className="w-5 h-5" style={{ color: colors.chartOvertime }} />
              <h3 className="text-base font-bold" style={{ color: 'var(--kb-on-surface)' }}>
                داشبورد تحلیلی حرفه‌ای
              </h3>
              <ProBadgeChip label="Pro" />
            </div>
            <button
              type="button"
              onClick={onOpenReports}
              className="px-2.5 py-1.5 text-xs font-semibold rounded-lg hover:opacity-80 cursor-pointer whitespace-nowrap shrink-0"
              style={{ color: 'var(--kb-primary)' }}
            >
              گزارش کامل
            </button>
          </div>

          <div className="flex items-center justify-between gap-4">
            <div>
              <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                میانگین کارکرد روزانه
              </span>
              <span
                className="text-sm font-bold tabular-nums"
                style={{ color: colors.chartWork }}
              >
                {PersianFormatters.formatDurationWords(avgDailyMins)}
              </span>
            </div>
            <div className="text-left">
              <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                تحقق ساعت موظف
              </span>
              <span
                className="text-sm font-bold tabular-nums"
                style={{ color: colors.chartOvertime }}
              >
                {PersianFormatters.toPersianDigits(Math.round(targetRatio * 100))}٪
              </span>
            </div>
          </div>

          <div
            className="w-full h-2 rounded-full overflow-hidden"
            style={{ backgroundColor: 'var(--kb-surface-variant)' }}
          >
            <div
              className="h-full rounded-full transition-all duration-300"
              style={{
                width: `${Math.min(100, Math.max(0, targetRatio * 100))}%`,
                backgroundColor: colors.chartWork,
              }}
            />
          </div>

          <WorkTrendBarChart
            entries={weeklyBreakdown.map((w, idx) => ({
              label: `هفته ${idx + 1}`,
              primaryMinutes: w.totalWorkMinutes,
              secondaryMinutes: w.totalOvertimeMinutes,
            }))}
            primaryColor={colors.chartWork}
            secondaryColor={colors.chartOvertime}
            primaryLegend="کارکرد هفتگی"
            secondaryLegend="اضافه‌کاری"
          />
        </section>
      ) : (
        <ProFeatureLockedCard
          title="داشبورد تحلیلی و آمار هفتگی"
          description="مشاهده روند هفتگی، شاخص بهره‌وری و تحلیل جامع حضور با ارتقا به نسخه حرفه‌ای"
          onUpgradeClick={onOpenProUpgrade}
        />
      )}

      {/* Today's Prayer Times Card */}
      {uiState.todayPrayerTimes && (
        <section
          onClick={onOpenPrayerTimes}
          role="button"
          tabIndex={0}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              onOpenPrayerTimes();
            }
          }}
          className="w-full border shadow-xs cursor-pointer transition hover:opacity-95"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: 'var(--kb-card-radius)',
            padding: 'var(--kb-card-padding)',
          }}
        >
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 min-w-0">
              <Landmark className="w-5 h-5 shrink-0" style={{ color: 'var(--kb-secondary)' }} />
              <div className="min-w-0">
                <h3 className="text-sm font-bold truncate" style={{ color: 'var(--kb-on-surface)' }}>
                  اوقات شرعی امروز — {uiState.todayPrayerTimes.cityName}
                </h3>
                <p className="text-xs truncate" style={{ color: 'var(--kb-on-surface-variant)' }}>
                  روش: {PRAYER_METHOD_META[uiState.todayPrayerTimes.method].titleFa}
                </p>
              </div>
            </div>
            <span
              className="text-xs font-semibold whitespace-nowrap shrink-0"
              style={{ color: 'var(--kb-secondary)' }}
            >
              تنظیمات
            </span>
          </div>

          <div className="mt-3 grid grid-cols-5 gap-1.5">
            {(Object.values(PrayerKey) as PrayerKey[]).map((key) => {
              const shortLabel = PRAYER_KEY_LABELS[key]
                .replace('اذان ', '')
                .replace(' آفتاب', '');
              const mins = getPrayerMinutes(uiState.todayPrayerTimes!, key);
              return (
                <div
                  key={key}
                  className="rounded-[10px] py-1.5 px-1 flex flex-col items-center text-center"
                  style={{ backgroundColor: 'var(--kb-surface-variant)' }}
                >
                  <span
                    className="text-[11px]"
                    style={{ color: 'var(--kb-on-surface-variant)' }}
                  >
                    {shortLabel}
                  </span>
                  <span
                    className="text-xs sm:text-sm font-bold tabular-nums mt-0.5"
                    style={{ color: 'var(--kb-primary)' }}
                  >
                    {PersianFormatters.formatTimeOfDay(mins)}
                  </span>
                </div>
              );
            })}
          </div>
        </section>
      )}

      {/* Monthly KPI Section Header */}
      <div className="flex items-center justify-between gap-2 pt-1">
        <h3 className="text-base font-bold" style={{ color: 'var(--kb-on-surface)' }}>
          خلاصه عملکرد {monthTitle}
        </h3>
        <span
          className="text-xs font-semibold tabular-nums"
          style={{ color: 'var(--kb-secondary)' }}
        >
          {PersianFormatters.toPersianDigits(summary.attendanceDays)} روز حضور
        </span>
      </div>

      {/* Responsive KPI Grid */}
      <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
        {kpis.map((item) => (
          <div
            key={item.title}
            className="border shadow-xs flex flex-col justify-between"
            style={{
              backgroundColor: 'var(--kb-surface)',
              borderColor: 'var(--kb-outline-variant)',
              borderRadius: 'var(--kb-card-radius)',
              padding: 'var(--kb-card-padding)',
              gap: appearance.compactCards ? '5px' : '8px',
            }}
          >
            <div className="flex items-center justify-between gap-1.5">
              <span
                className="text-xs font-medium truncate"
                style={{ color: 'var(--kb-on-surface-variant)' }}
              >
                {item.title}
              </span>
              <span
                className="w-7 h-7 rounded-[10px] flex items-center justify-center shrink-0"
                style={{ backgroundColor: `${item.accent}24`, color: item.accent }}
              >
                {item.icon}
              </span>
            </div>
            <div
              className="text-lg sm:text-xl font-bold tabular-nums"
              style={{ color: 'var(--kb-on-surface)' }}
            >
              {item.value}
            </div>
            <div
              className="text-xs truncate"
              style={{ color: 'var(--kb-on-surface-variant)' }}
            >
              {item.subtitle}
            </div>
          </div>
        ))}
      </div>

      {/* Empty State or Recent Records */}
      {uiState.totalRecordCount === 0 ? (
        <section
          className="w-full border shadow-xs p-5 flex flex-col items-center text-center gap-3"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: 'var(--kb-card-radius)',
          }}
        >
          <div
            className="w-14 h-14 rounded-full flex items-center justify-center"
            style={{ backgroundColor: 'var(--kb-secondary-container)', color: 'var(--kb-secondary)' }}
          >
            <CheckCircle2 className="w-7 h-7" />
          </div>
          <h4 className="text-base font-bold" style={{ color: 'var(--kb-on-surface)' }}>
            هنوز ترددی ثبت نشده است
          </h4>
          <p className="text-xs leading-relaxed max-w-md" style={{ color: 'var(--kb-on-surface-variant)' }}>
            برای شروع می‌توانید حضور امروز را ثبت کنید یا برای بررسی امکانات، داده‌های آزمایشی را فعال نمایید.
          </p>
          <div className="flex items-center justify-center gap-2.5 flex-wrap pt-1">
            <button
              type="button"
              onClick={() => onQuickAddAttendance(uiState.today)}
              className="h-11 px-4 text-sm font-bold cursor-pointer whitespace-nowrap"
              style={{
                backgroundColor: 'var(--kb-primary)',
                color: 'var(--kb-on-primary)',
                borderRadius: 'var(--kb-button-radius)',
              }}
            >
              ثبت اولین تردد
            </button>
            <button
              type="button"
              onClick={onEnableDemoMode}
              className="h-11 px-4 text-sm font-semibold border inline-flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
              style={{
                borderColor: 'var(--kb-outline)',
                color: 'var(--kb-primary)',
                borderRadius: 'var(--kb-button-radius)',
              }}
            >
              <FlaskConical className="w-4 h-4" />
              <span>داده‌های آزمایشی</span>
            </button>
          </div>
        </section>
      ) : (
        <div className="space-y-2.5">
          <h3 className="text-base font-bold" style={{ color: 'var(--kb-on-surface)' }}>
            ثبت‌های اخیر این ماه
          </h3>
          {recentRecords.length === 0 ? (
            <div
              className="p-4 border text-sm"
              style={{
                backgroundColor: 'var(--kb-surface)',
                borderColor: 'var(--kb-outline-variant)',
                borderRadius: 'var(--kb-card-radius)',
                color: 'var(--kb-on-surface-variant)',
              }}
            >
              در ماه جاری هنوز موردی ثبت نشده است.
            </div>
          ) : (
            <div className="space-y-2.5">
              {recentRecords.map((record) => (
                <AttendanceRecordCard
                  key={record.id}
                  record={record}
                  dateFormat={uiState.settings.dateFormat}
                  onEdit={() => onEditRecord(record)}
                  onDeleteRequest={() => setPendingDelete(record)}
                />
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
};
