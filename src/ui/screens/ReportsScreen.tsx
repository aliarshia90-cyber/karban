import React, { useMemo, useState } from 'react';
import {
  ChevronLeft,
  ChevronRight,
  Download,
  FileSpreadsheet,
  FileText,
  Lock,
  Upload,
} from 'lucide-react';
import { getTotalAbsenceDays } from '../../data/export/backupAndExportManager';
import { WorkCalculator } from '../../domain/calculation/workCalculator';
import { JALALI_MONTH_NAMES, PersianFormatters } from '../../domain/jalali/jalaliDate';
import {
  AttendanceRecord,
  MonthlyReportSummary,
  RECORD_TYPE_META,
  RecordType,
} from '../../domain/model/models';
import { AttendanceRecordCard, ConfirmActionDialog } from '../components/CommonComponents';
import {
  ChartBarEntry,
  ProBadgeChip,
  ProFeatureLockedCard,
  WorkTrendBarChart,
} from '../components/ProChartsAndBadges';
import { ReportsUiState } from '../state/useKarbanApp';
import { useKarbanTheme } from '../theme/karbanTheme';

interface ReportsScreenProps {
  uiState: ReportsUiState;
  isProUnlocked: boolean;
  onPrevMonth: () => void;
  onNextMonth: () => void;
  onGoCurrentMonth: () => void;
  onExportCsv: (summary: MonthlyReportSummary) => void;
  onExportPdf: (summary: MonthlyReportSummary, periodTitle: string) => void;
  onExportExcel: (summary: MonthlyReportSummary, periodTitle: string) => void;
  onRequestImportFile: () => void;
  onOpenProUpgrade: () => void;
  onEditRecord: (record: AttendanceRecord) => void;
  onDeleteRecord: (id: number) => void;
}

type ReportFilter = 'ALL' | 'WORK' | 'LEAVE' | 'ABSENCE' | 'MISSION';
type ReportPeriodView = 'MONTHLY' | 'WEEKLY' | 'DAILY';

const FILTER_OPTIONS: Array<{ id: ReportFilter; label: string }> = [
  { id: 'ALL', label: 'همه' },
  { id: 'WORK', label: 'حضور' },
  { id: 'LEAVE', label: 'مرخصی' },
  { id: 'ABSENCE', label: 'غیبت' },
  { id: 'MISSION', label: 'ماموریت' },
];

const PERIOD_VIEWS: Array<{ id: ReportPeriodView; label: string }> = [
  { id: 'MONTHLY', label: 'ماهانه' },
  { id: 'WEEKLY', label: 'هفتگی' },
  { id: 'DAILY', label: 'روزانه' },
];

export const ReportsScreen: React.FC<ReportsScreenProps> = ({
  uiState,
  isProUnlocked,
  onPrevMonth,
  onNextMonth,
  onGoCurrentMonth,
  onExportCsv,
  onExportPdf,
  onExportExcel,
  onRequestImportFile,
  onOpenProUpgrade,
  onEditRecord,
  onDeleteRecord,
}) => {
  const { colors, appearance } = useKarbanTheme();
  const [activeFilter, setActiveFilter] = useState<ReportFilter>('ALL');
  const [periodView, setPeriodView] = useState<ReportPeriodView>('MONTHLY');
  const [pendingDelete, setPendingDelete] = useState<AttendanceRecord | null>(null);

  const summary = uiState.summary;
  const periodTitle = `${JALALI_MONTH_NAMES[uiState.month - 1]} ${PersianFormatters.toPersianDigits(
    uiState.year
  )}`;

  const filteredRecords = useMemo(() => {
    switch (activeFilter) {
      case 'ALL':
        return summary.records;
      case 'WORK':
        return summary.records.filter((r) => r.recordType === RecordType.WORK);
      case 'LEAVE':
        return summary.records.filter((r) => RECORD_TYPE_META[r.recordType].isLeaveType);
      case 'ABSENCE':
        return summary.records.filter((r) => RECORD_TYPE_META[r.recordType].countsAsAbsenceDay);
      case 'MISSION':
        return summary.records.filter((r) => r.recordType === RecordType.BUSINESS_TRIP);
    }
  }, [summary.records, activeFilter]);

  const weeklyStats = useMemo(
    () =>
      WorkCalculator.summarizeWeeklyForMonth(
        uiState.year,
        uiState.month,
        summary.records,
        uiState.settings
      ),
    [summary.records, uiState.year, uiState.month, uiState.settings]
  );

  const dailyTrend = useMemo(
    () =>
      WorkCalculator.dailyTrendForMonth(
        uiState.year,
        uiState.month,
        summary.records,
        uiState.settings
      ),
    [summary.records, uiState.year, uiState.month, uiState.settings]
  );

  const totalBar = Math.max(
    1,
    summary.totalWorkMinutes + summary.totalOvertimeMinutes + summary.totalShortageMinutes
  );
  const hasBarValues =
    summary.totalWorkMinutes + summary.totalOvertimeMinutes + summary.totalShortageMinutes > 0;
  const workPct = (summary.totalWorkMinutes / totalBar) * 100;
  const otPct = (summary.totalOvertimeMinutes / totalBar) * 100;
  const shPct = (summary.totalShortageMinutes / totalBar) * 100;

  return (
    <div
      className="w-full flex flex-col pb-24"
      style={{ gap: appearance.compactCards ? '10px' : '14px' }}
    >
      {pendingDelete && (
        <ConfirmActionDialog
          title="حذف رکورد"
          message={`آیا از حذف ثبت تاریخ ${pendingDelete.date.format(
            uiState.settings.dateFormat
          )} مطمئن هستید؟`}
          onConfirm={() => {
            onDeleteRecord(pendingDelete.id);
            setPendingDelete(null);
          }}
          onDismiss={() => setPendingDelete(null)}
        />
      )}

      {/* Month Switcher + Exports & Import */}
      <section
        className="w-full border shadow-xs space-y-3"
        style={{
          backgroundColor: 'var(--kb-surface)',
          borderColor: 'var(--kb-outline-variant)',
          borderRadius: 'var(--kb-card-radius)',
          padding: 'var(--kb-card-padding)',
        }}
      >
        <div className="flex items-center justify-between">
          <button
            type="button"
            onClick={onPrevMonth}
            aria-label="ماه قبل"
            className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer"
          >
            <ChevronRight className="w-5 h-5" />
          </button>
          <div className="flex flex-col items-center">
            <h2 className="text-lg font-bold" style={{ color: 'var(--kb-on-surface)' }}>
              گزارش {periodTitle}
            </h2>
            <button
              type="button"
              onClick={onGoCurrentMonth}
              className="px-2 py-0.5 text-xs font-semibold cursor-pointer hover:opacity-80"
              style={{ color: 'var(--kb-primary)' }}
            >
              ماه جاری
            </button>
          </div>
          <button
            type="button"
            onClick={onNextMonth}
            aria-label="ماه بعد"
            className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer"
          >
            <ChevronLeft className="w-5 h-5" />
          </button>
        </div>

        {/* Free CSV Export */}
        <button
          type="button"
          onClick={() => onExportCsv(summary)}
          className="w-full h-12 px-4 flex items-center justify-center gap-2 text-sm font-bold cursor-pointer transition hover:opacity-95"
          style={{
            backgroundColor: 'var(--kb-primary)',
            color: 'var(--kb-on-primary)',
            borderRadius: 'var(--kb-button-radius)',
          }}
        >
          <Download className="w-4 h-4 shrink-0" />
          <span>خروجی گزارش ماهانه (CSV)</span>
        </button>

        {/* Pro Export & Import Row */}
        <div className="grid grid-cols-3 gap-2">
          <button
            type="button"
            onClick={() => onExportPdf(summary, periodTitle)}
            className="h-11 px-2 border flex items-center justify-center gap-1.5 text-xs sm:text-sm font-semibold cursor-pointer whitespace-nowrap"
            style={{
              borderColor: 'var(--kb-outline)',
              color: 'var(--kb-on-surface)',
              borderRadius: 'var(--kb-button-radius)',
            }}
          >
            {isProUnlocked ? (
              <FileText className="w-4 h-4 shrink-0" style={{ color: 'var(--kb-primary)' }} />
            ) : (
              <Lock className="w-4 h-4 shrink-0" style={{ color: colors.proGold }} />
            )}
            <span>PDF</span>
          </button>

          <button
            type="button"
            onClick={() => onExportExcel(summary, periodTitle)}
            className="h-11 px-2 border flex items-center justify-center gap-1.5 text-xs sm:text-sm font-semibold cursor-pointer whitespace-nowrap"
            style={{
              borderColor: 'var(--kb-outline)',
              color: 'var(--kb-on-surface)',
              borderRadius: 'var(--kb-button-radius)',
            }}
          >
            {isProUnlocked ? (
              <FileSpreadsheet
                className="w-4 h-4 shrink-0"
                style={{ color: 'var(--kb-primary)' }}
              />
            ) : (
              <Lock className="w-4 h-4 shrink-0" style={{ color: colors.proGold }} />
            )}
            <span>اکسل</span>
          </button>

          <button
            type="button"
            onClick={onRequestImportFile}
            className="h-11 px-2 border flex items-center justify-center gap-1.5 text-xs sm:text-sm font-semibold cursor-pointer whitespace-nowrap"
            style={{
              borderColor: 'var(--kb-outline)',
              color: 'var(--kb-on-surface)',
              borderRadius: 'var(--kb-button-radius)',
            }}
          >
            {isProUnlocked ? (
              <Upload className="w-4 h-4 shrink-0" style={{ color: 'var(--kb-primary)' }} />
            ) : (
              <Lock className="w-4 h-4 shrink-0" style={{ color: colors.proGold }} />
            )}
            <span>وارد کردن</span>
          </button>
        </div>

        {!isProUnlocked && (
          <p className="text-xs leading-relaxed" style={{ color: colors.proGold }}>
            خروجی PDF فارسی، فایل اکسل و وارد کردن گزارش‌ها با فعال‌سازی نسخه حرفه‌ای باز می‌شوند.
          </p>
        )}
      </section>

      {/* Pro Segmented Daily / Weekly / Monthly Analytics */}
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
          <h3 className="text-sm sm:text-base font-bold" style={{ color: 'var(--kb-on-surface)' }}>
            آمار و نمودار تحلیلی (هفتگی و ماهانه)
          </h3>
          <ProBadgeChip label={isProUnlocked ? 'فعال' : 'Pro'} />
        </div>

        <div
          className="grid grid-cols-3 p-1 rounded-xl border"
          style={{
            backgroundColor: 'var(--kb-surface-variant)',
            borderColor: 'var(--kb-outline-variant)',
          }}
        >
          {PERIOD_VIEWS.map((pv) => {
            const active = periodView === pv.id;
            return (
              <button
                key={pv.id}
                type="button"
                onClick={() => setPeriodView(pv.id)}
                className="h-9 rounded-lg text-xs sm:text-sm font-semibold cursor-pointer transition whitespace-nowrap"
                style={{
                  backgroundColor: active ? 'var(--kb-primary)' : 'transparent',
                  color: active ? 'var(--kb-on-primary)' : 'var(--kb-on-surface-variant)',
                }}
              >
                {pv.label}
              </button>
            );
          })}
        </div>

        {!isProUnlocked ? (
          <ProFeatureLockedCard
            title={
              periodView === 'MONTHLY'
                ? 'نمودار مقایسه‌ای کارکرد، اضافه‌کاری، کسری و تاخیر ماهانه'
                : periodView === 'WEEKLY'
                  ? 'نمودار و تفکیک هفتگی حضور، کارکرد و اضافه‌کاری'
                  : 'نمودار روند روزانه ساعات کاری در طول ماه'
            }
            description="برای مشاهده نمودارهای هفتگی و ماهانه، خروجی PDF فارسی، اکسل و بازیابی فایل‌ها به نسخه حرفه‌ای ارتقا دهید."
            onUpgradeClick={onOpenProUpgrade}
          />
        ) : periodView === 'DAILY' ? (
          <WorkTrendBarChart
            entries={dailyTrend.map((pt) => ({
              label: String(pt.day),
              primaryMinutes: pt.workMinutes,
              secondaryMinutes: pt.overtimeMinutes,
            }))}
            primaryColor={colors.chartWork}
            secondaryColor={colors.chartOvertime}
            primaryLegend="کارکرد روزانه"
            secondaryLegend="اضافه‌کاری"
          />
        ) : periodView === 'WEEKLY' ? (
          <div className="space-y-3">
            <WorkTrendBarChart
              entries={weeklyStats.map((w, i) => ({
                label: `هفته ${i + 1}`,
                primaryMinutes: w.totalWorkMinutes,
                secondaryMinutes: w.totalOvertimeMinutes,
              }))}
              primaryColor={colors.chartWork}
              secondaryColor={colors.chartOvertime}
              primaryLegend="کارکرد هفتگی"
              secondaryLegend="اضافه‌کاری"
            />
            <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />
            <div className="space-y-2">
              {weeklyStats.map((week) => (
                <div
                  key={week.label}
                  className="rounded-xl px-3 py-2.5 flex items-center justify-between gap-2"
                  style={{ backgroundColor: 'var(--kb-surface-variant)' }}
                >
                  <div>
                    <p className="text-sm font-bold" style={{ color: 'var(--kb-on-surface)' }}>
                      {week.label}
                    </p>
                    <p className="text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                      حضور: {PersianFormatters.toPersianDigits(week.attendanceDays)} روز • تاخیر:{' '}
                      {PersianFormatters.formatDurationCompact(week.totalLatenessMinutes)}
                    </p>
                  </div>
                  <div className="text-left">
                    <span
                      className="block text-sm font-bold tabular-nums"
                      style={{ color: colors.chartWork }}
                    >
                      {PersianFormatters.formatDurationCompact(week.totalWorkMinutes)}
                    </span>
                    {week.totalOvertimeMinutes > 0 && (
                      <span
                        className="block text-xs tabular-nums"
                        style={{ color: colors.chartOvertime }}
                      >
                        +{PersianFormatters.formatDurationCompact(week.totalOvertimeMinutes)}
                      </span>
                    )}
                  </div>
                </div>
              ))}
            </div>
          </div>
        ) : (
          <WorkTrendBarChart
            entries={
              [
                { label: 'کارکرد', primaryMinutes: summary.totalWorkMinutes },
                { label: 'اضافه', primaryMinutes: summary.totalOvertimeMinutes },
                { label: 'کسری', primaryMinutes: summary.totalShortageMinutes },
                { label: 'تاخیر', primaryMinutes: summary.totalLatenessMinutes },
              ] satisfies ChartBarEntry[]
            }
            primaryColor={colors.chartWork}
            secondaryColor={colors.chartOvertime}
            primaryLegend="مقایسه ساعت‌های ماه"
            secondaryLegend="اضافه‌کاری"
          />
        )}
      </section>

      {/* Monthly Aggregate Stats */}
      <section
        className="w-full border shadow-xs space-y-3"
        style={{
          backgroundColor: 'var(--kb-surface)',
          borderColor: 'var(--kb-outline-variant)',
          borderRadius: 'var(--kb-card-radius)',
          padding: 'var(--kb-card-padding)',
        }}
      >
        <h3 className="text-base font-bold" style={{ color: 'var(--kb-on-surface)' }}>
          آمار تجمیعی ماه
        </h3>

        <div className="grid grid-cols-3 gap-2 text-center">
          <div>
            <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
              مجموع کارکرد
            </span>
            <span
              className="block mt-1 text-lg font-bold tabular-nums"
              style={{ color: colors.chartWork }}
            >
              {PersianFormatters.formatDurationCompact(summary.totalWorkMinutes)}
            </span>
          </div>
          <div>
            <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
              اضافه‌کاری
            </span>
            <span
              className="block mt-1 text-lg font-bold tabular-nums"
              style={{ color: colors.chartOvertime }}
            >
              {PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes)}
            </span>
          </div>
          <div>
            <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
              کسری کار
            </span>
            <span
              className="block mt-1 text-lg font-bold tabular-nums"
              style={{ color: colors.chartShortage }}
            >
              {PersianFormatters.formatDurationCompact(summary.totalShortageMinutes)}
            </span>
          </div>
        </div>

        {/* Proportion Bar */}
        <div
          className="w-full h-3 rounded-full overflow-hidden flex"
          style={{ backgroundColor: 'var(--kb-surface-variant)' }}
        >
          {hasBarValues && (
            <>
              {workPct > 0 && (
                <div style={{ width: `${workPct}%`, backgroundColor: colors.chartWork }} />
              )}
              {otPct > 0 && (
                <div style={{ width: `${otPct}%`, backgroundColor: colors.chartOvertime }} />
              )}
              {shPct > 0 && (
                <div style={{ width: `${shPct}%`, backgroundColor: colors.chartShortage }} />
              )}
            </>
          )}
        </div>

        <hr style={{ borderColor: 'var(--kb-outline-variant)' }} />

        <div className="space-y-2.5 text-sm">
          <KeyValueRow
            label="مجموع تاخیر ورود"
            value={PersianFormatters.formatDurationWords(summary.totalLatenessMinutes)}
            accent={colors.chartLateness}
          />
          <KeyValueRow
            label="روزهای حضور کاری"
            value={`${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز`}
            accent={colors.chartWork}
          />
          <KeyValueRow
            label="روزهای غیبت (موجه / غیرموجه)"
            value={`${PersianFormatters.toPersianDigits(
              getTotalAbsenceDays(summary)
            )} روز (${PersianFormatters.toPersianDigits(
              summary.authorizedAbsenceDays
            )} / ${PersianFormatters.toPersianDigits(summary.unauthorizedAbsenceDays)})`}
            accent={colors.chartAbsence}
          />
          <KeyValueRow
            label="مرخصی استحقاقی"
            value={`${PersianFormatters.toPersianDigits(summary.annualLeaveDays)} روز`}
            accent={colors.chartLeave}
          />
          <KeyValueRow
            label="مرخصی استعلاجی"
            value={`${PersianFormatters.toPersianDigits(summary.medicalLeaveDays)} روز`}
            accent={colors.chartLeave}
          />
          <KeyValueRow
            label="مجموع مرخصی ساعتی"
            value={PersianFormatters.formatDurationWords(summary.hourlyLeaveMinutes)}
            accent={colors.chartLeave}
          />
          <KeyValueRow
            label="ماموریت کاری"
            value={`${PersianFormatters.toPersianDigits(summary.businessTripDays)} روز`}
            accent={colors.chartMission}
          />
        </div>
      </section>

      {/* Filter Chips & Records List */}
      <div className="space-y-2">
        <h3 className="text-base font-bold" style={{ color: 'var(--kb-on-surface)' }}>
          جزئیات ثبت‌های روزانه
        </h3>
        <div className="flex flex-wrap gap-2">
          {FILTER_OPTIONS.map((opt) => {
            const active = activeFilter === opt.id;
            return (
              <button
                key={opt.id}
                type="button"
                onClick={() => setActiveFilter(opt.id)}
                className="h-9 px-3.5 rounded-xl border text-xs font-semibold whitespace-nowrap cursor-pointer transition"
                style={{
                  backgroundColor: active ? 'var(--kb-primary-container)' : 'var(--kb-surface)',
                  borderColor: active ? 'var(--kb-primary)' : 'var(--kb-outline-variant)',
                  color: active ? 'var(--kb-on-primary-container)' : 'var(--kb-on-surface)',
                }}
              >
                {opt.label}
              </button>
            );
          })}
        </div>
      </div>

      {filteredRecords.length === 0 ? (
        <div
          className="p-4 border flex items-center gap-2 text-sm"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: 'var(--kb-card-radius)',
            color: 'var(--kb-on-surface-variant)',
          }}
        >
          <FileText className="w-4 h-4 shrink-0" />
          <span>در این ماه رکوردی مطابق فیلتر انتخاب‌شده وجود ندارد.</span>
        </div>
      ) : (
        <div className="space-y-2.5">
          {filteredRecords.map((record) => (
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
  );
};

const KeyValueRow: React.FC<{ label: string; value: string; accent: string }> = ({
  label,
  value,
  accent,
}) => (
  <div className="flex items-center justify-between gap-3">
    <span style={{ color: 'var(--kb-on-surface-variant)' }}>{label}</span>
    <span className="font-bold tabular-nums" style={{ color: accent }}>
      {value}
    </span>
  </div>
);
