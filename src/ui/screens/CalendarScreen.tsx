import React, { useMemo, useState } from 'react';
import { CalendarHeart, ChevronLeft, ChevronRight, FileText, Plus } from 'lucide-react';
import {
  DayHolidayStatus,
  IranianHolidaysCatalog,
  OCCASION_CATEGORY_LABELS,
} from '../../domain/jalali/iranianHolidaysCatalog';
import {
  JALALI_MONTH_NAMES,
  JALALI_WEEKDAY_SHORT_NAMES,
  JalaliDate,
  PersianFormatters,
} from '../../domain/jalali/jalaliDate';
import {
  AttendanceRecord,
  isNonWorkingDay,
  RECORD_TYPE_META,
  RecordType,
  requiredMinutesForDay,
} from '../../domain/model/models';
import {
  AttendanceRecordCard,
  ConfirmActionDialog,
  getRecordAccentColor,
} from '../components/CommonComponents';
import { CalendarUiState } from '../state/useKarbanApp';
import { SEMANTIC_COLORS, useKarbanTheme } from '../theme/karbanTheme';

interface CalendarScreenProps {
  uiState: CalendarUiState;
  onPrevMonth: () => void;
  onNextMonth: () => void;
  onGoToday: () => void;
  onSelectDate: (date: JalaliDate) => void;
  onToggleCustomHoliday: (date: JalaliDate) => void;
  onAddAttendanceForDate: (date: JalaliDate) => void;
  onAddLeaveForDate: (date: JalaliDate) => void;
  onEditRecord: (record: AttendanceRecord) => void;
  onDeleteRecord: (id: number) => void;
}

export const CalendarScreen: React.FC<CalendarScreenProps> = ({
  uiState,
  onPrevMonth,
  onNextMonth,
  onGoToday,
  onSelectDate,
  onToggleCustomHoliday,
  onAddAttendanceForDate,
  onAddLeaveForDate,
  onEditRecord,
  onDeleteRecord,
}) => {
  const { appearance } = useKarbanTheme();
  const [pendingDelete, setPendingDelete] = useState<AttendanceRecord | null>(null);

  const recordsByDate = useMemo(() => {
    const map: Record<string, AttendanceRecord[]> = {};
    for (const r of uiState.monthRecords) {
      if (!map[r.date.key]) map[r.date.key] = [];
      map[r.date.key].push(r);
    }
    return map;
  }, [uiState.monthRecords]);

  const daysCount = JalaliDate.daysInMonth(uiState.year, uiState.month);
  const firstDayOfWeek = new JalaliDate(uiState.year, uiState.month, 1).persianDayOfWeek();

  const monthHolidaysMap = useMemo(() => {
    const map: Record<number, DayHolidayStatus> = {};
    for (let dayNum = 1; dayNum <= daysCount; dayNum++) {
      const d = new JalaliDate(uiState.year, uiState.month, dayNum);
      const customTitle = uiState.customHolidays[d.key]?.title ?? null;
      map[dayNum] = IranianHolidaysCatalog.evaluateDay(d, customTitle);
    }
    return map;
  }, [uiState.year, uiState.month, uiState.customHolidays, daysCount]);

  const selectedDayRecords = recordsByDate[uiState.selectedDate.key] ?? [];
  const selectedCustomHoliday = uiState.customHolidays[uiState.selectedDate.key] ?? null;
  const selectedHolidayStatus = useMemo(
    () =>
      IranianHolidaysCatalog.evaluateDay(
        uiState.selectedDate,
        selectedCustomHoliday?.title ?? null
      ),
    [uiState.selectedDate, selectedCustomHoliday]
  );

  const isSelectedNonWorking = isNonWorkingDay(
    uiState.settings,
    uiState.selectedDate,
    selectedHolidayStatus.isHolidayOverall
  );

  const reqMins = requiredMinutesForDay(
    uiState.settings,
    uiState.selectedDate,
    selectedHolidayStatus.isHolidayOverall
  );

  const statusText = selectedHolidayStatus.isOfficialHoliday
    ? 'تعطیل رسمی تقویم ایران'
    : selectedCustomHoliday
      ? `تعطیل ثبت‌شده (${selectedCustomHoliday.title})`
      : selectedHolidayStatus.isFriday
        ? 'جمعه (تعطیل پایان هفته)'
        : isSelectedNonWorking
          ? 'روز تعطیل پایان هفته'
          : `روز کاری عادی • ساعت موظف: ${PersianFormatters.formatDurationWords(reqMins)}`;

  const totalCells = firstDayOfWeek + daysCount;
  const rows = Math.ceil(totalCells / 7);

  return (
    <div
      className="w-full flex flex-col pb-24"
      style={{ gap: appearance.compactCards ? '10px' : '14px' }}
    >
      {pendingDelete && (
        <ConfirmActionDialog
          title="حذف رکورد"
          message={`آیا از حذف این مورد در تاریخ ${pendingDelete.date.format(
            uiState.settings.dateFormat
          )} مطمئن هستید؟`}
          onConfirm={() => {
            onDeleteRecord(pendingDelete.id);
            setPendingDelete(null);
          }}
          onDismiss={() => setPendingDelete(null)}
        />
      )}

      {/* Month Switcher & Jalali Grid Card */}
      <section
        className="w-full border shadow-xs"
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
              {JALALI_MONTH_NAMES[uiState.month - 1]} {PersianFormatters.toPersianDigits(uiState.year)}
            </h2>
            <button
              type="button"
              onClick={onGoToday}
              className="px-2 py-0.5 text-xs font-semibold cursor-pointer hover:opacity-80"
              style={{ color: 'var(--kb-primary)' }}
            >
              بازگشت به امروز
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

        {/* Weekday Headers */}
        <div className="mt-3 grid grid-cols-7 text-center">
          {JALALI_WEEKDAY_SHORT_NAMES.map((label, idx) => {
            const isWeekendHeader = idx === 6 || uiState.settings.weekendDays.includes(idx);
            return (
              <span
                key={label}
                className="text-xs font-bold py-1"
                style={{
                  color: isWeekendHeader
                    ? SEMANTIC_COLORS.holiday
                    : 'var(--kb-on-surface-variant)',
                }}
              >
                {label}
              </span>
            );
          })}
        </div>

        {/* Calendar Grid */}
        <div className="mt-2 space-y-1">
          {Array.from({ length: rows }, (_, row) => (
            <div key={row} className="grid grid-cols-7 gap-1">
              {Array.from({ length: 7 }, (_, col) => {
                const cellIndex = row * 7 + col;
                const dayNum = cellIndex - firstDayOfWeek + 1;
                if (dayNum < 1 || dayNum > daysCount) {
                  return <div key={col} />;
                }

                const date = new JalaliDate(uiState.year, uiState.month, dayNum);
                const dayRecords = recordsByDate[date.key] ?? [];
                const holidayStatus =
                  monthHolidaysMap[dayNum] ?? IranianHolidaysCatalog.evaluateDay(date, null);
                const isConfiguredNonWorking = isNonWorkingDay(
                  uiState.settings,
                  date,
                  holidayStatus.isHolidayOverall
                );
                const isSelected = date.equals(uiState.selectedDate);
                const isToday = date.equals(uiState.today);

                const isHolidayVisual =
                  holidayStatus.isFriday ||
                  holidayStatus.isHolidayOverall ||
                  isConfiguredNonWorking;
                const hasOccasionOnly =
                  !isHolidayVisual && holidayStatus.occasions.length > 0;

                const bgColor = isSelected
                  ? 'var(--kb-primary)'
                  : dayRecords.some((r) => r.recordType === RecordType.WORK)
                    ? `${SEMANTIC_COLORS.work}24`
                    : dayRecords.some((r) => RECORD_TYPE_META[r.recordType].countsAsAbsenceDay)
                      ? `${SEMANTIC_COLORS.absence}24`
                      : dayRecords.some((r) => RECORD_TYPE_META[r.recordType].isLeaveType)
                        ? `${SEMANTIC_COLORS.leave}24`
                        : dayRecords.some((r) => r.recordType === RecordType.BUSINESS_TRIP)
                          ? `${SEMANTIC_COLORS.mission}24`
                          : holidayStatus.isOfficialHoliday || holidayStatus.isCustomHoliday
                            ? `${SEMANTIC_COLORS.holiday}26`
                            : holidayStatus.isFriday || isConfiguredNonWorking
                              ? `${SEMANTIC_COLORS.holiday}14`
                              : hasOccasionOnly
                                ? `${SEMANTIC_COLORS.shortage}17`
                                : 'transparent';

                const textColor = isSelected
                  ? 'var(--kb-on-primary)'
                  : isHolidayVisual
                    ? SEMANTIC_COLORS.holiday
                    : 'var(--kb-on-surface)';

                const borderStyle =
                  isToday && !isSelected
                    ? '1.6px solid var(--kb-secondary)'
                    : (holidayStatus.isOfficialHoliday || holidayStatus.isCustomHoliday) &&
                        !isSelected
                      ? `1px solid ${SEMANTIC_COLORS.holiday}66`
                      : 'none';

                const distinctTypes = Array.from(
                  new Set(dayRecords.map((r) => r.recordType))
                ).slice(0, 2);

                return (
                  <button
                    key={col}
                    type="button"
                    onClick={() => onSelectDate(date)}
                    className="aspect-[0.95] rounded-xl flex flex-col items-center justify-center py-1 cursor-pointer transition hover:opacity-90"
                    style={{
                      backgroundColor: bgColor,
                      color: textColor,
                      border: borderStyle,
                    }}
                  >
                    <span
                      className={`text-sm tabular-nums ${
                        isSelected || isToday || holidayStatus.isOfficialHoliday
                          ? 'font-bold'
                          : 'font-medium'
                      }`}
                    >
                      {PersianFormatters.toPersianDigits(dayNum)}
                    </span>
                    <div className="mt-0.5 h-1.5 flex items-center gap-0.5">
                      {distinctTypes.map((rt) => (
                        <span
                          key={rt}
                          className="w-1.5 h-1.5 rounded-full"
                          style={{
                            backgroundColor: isSelected ? '#FFFFFF' : getRecordAccentColor(rt),
                          }}
                        />
                      ))}
                      {holidayStatus.occasions.length > 0 && distinctTypes.length < 2 && (
                        <span
                          className="w-1.5 h-1.5 rounded-full"
                          style={{
                            backgroundColor: isSelected
                              ? '#FFFFFF'
                              : holidayStatus.isOfficialHoliday
                                ? SEMANTIC_COLORS.holiday
                                : SEMANTIC_COLORS.shortage,
                          }}
                        />
                      )}
                    </div>
                  </button>
                );
              })}
            </div>
          ))}
        </div>

        {/* Legend Row */}
        <div className="mt-3 flex flex-wrap items-center justify-around gap-2">
          {[
            { label: 'حضور', color: SEMANTIC_COLORS.work },
            { label: 'مرخصی', color: SEMANTIC_COLORS.leave },
            { label: 'غیبت', color: SEMANTIC_COLORS.absence },
            { label: 'ماموریت', color: SEMANTIC_COLORS.mission },
            { label: 'جمعه / تعطیل رسمی', color: SEMANTIC_COLORS.holiday },
            { label: 'مناسبت', color: SEMANTIC_COLORS.shortage },
          ].map((item) => (
            <div key={item.label} className="inline-flex items-center gap-1">
              <span
                className="w-2 h-2 rounded-full shrink-0"
                style={{ backgroundColor: item.color }}
              />
              <span
                className="text-[11px] whitespace-nowrap"
                style={{ color: 'var(--kb-on-surface-variant)' }}
              >
                {item.label}
              </span>
            </div>
          ))}
        </div>
      </section>

      {/* Selected Date Panel */}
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
          <div className="min-w-0 flex-1">
            <h3 className="text-base font-bold" style={{ color: 'var(--kb-on-surface)' }}>
              {uiState.selectedDate.format(uiState.settings.dateFormat)}
            </h3>
            <p
              className="text-xs mt-0.5"
              style={{
                color:
                  isSelectedNonWorking || selectedHolidayStatus.isFriday
                    ? SEMANTIC_COLORS.holiday
                    : 'var(--kb-on-surface-variant)',
              }}
            >
              {statusText}
            </p>
          </div>
          <button
            type="button"
            onClick={() => onToggleCustomHoliday(uiState.selectedDate)}
            className="h-9 px-3 border inline-flex items-center gap-1 text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer"
            style={{
              borderColor: 'var(--kb-outline)',
              color: 'var(--kb-primary)',
              borderRadius: 'var(--kb-button-radius)',
            }}
          >
            <CalendarHeart className="w-4 h-4" />
            <span>{selectedCustomHoliday ? 'لغو تعطیلی' : 'ثبت تعطیلی'}</span>
          </button>
        </div>

        {/* Occasions */}
        {selectedHolidayStatus.occasions.length > 0 && (
          <div
            className="rounded-[14px] p-3 space-y-1.5"
            style={{
              backgroundColor: selectedHolidayStatus.isOfficialHoliday
                ? `${SEMANTIC_COLORS.holiday}17`
                : 'var(--kb-surface-variant)',
            }}
          >
            <div className="flex items-center gap-1.5">
              <FileText
                className="w-4 h-4 shrink-0"
                style={{
                  color: selectedHolidayStatus.isOfficialHoliday
                    ? SEMANTIC_COLORS.holiday
                    : SEMANTIC_COLORS.shortage,
                }}
              />
              <span className="text-xs font-bold" style={{ color: 'var(--kb-on-surface)' }}>
                مناسبت‌های این روز
              </span>
            </div>
            {selectedHolidayStatus.occasions.map((occ, idx) => (
              <div key={idx}>
                <p
                  className="text-xs font-semibold"
                  style={{
                    color: occ.isPublicHoliday ? SEMANTIC_COLORS.holiday : 'var(--kb-on-surface)',
                  }}
                >
                  • {occ.title}
                </p>
                <p className="text-[11px]" style={{ color: 'var(--kb-on-surface-variant)' }}>
                  {OCCASION_CATEGORY_LABELS[occ.category]}
                  {occ.isLunarCalendarDerived ? ' — تطبیق تقویم قمری' : ''}
                </p>
              </div>
            ))}
          </div>
        )}

        <div className="grid grid-cols-2 gap-2.5">
          <button
            type="button"
            onClick={() => onAddAttendanceForDate(uiState.selectedDate)}
            className="h-12 px-3 flex items-center justify-center gap-1 text-sm font-bold cursor-pointer whitespace-nowrap"
            style={{
              backgroundColor: 'var(--kb-primary)',
              color: 'var(--kb-on-primary)',
              borderRadius: 'var(--kb-button-radius)',
            }}
          >
            <Plus className="w-4 h-4 shrink-0" />
            <span>ثبت حضور</span>
          </button>
          <button
            type="button"
            onClick={() => onAddLeaveForDate(uiState.selectedDate)}
            className="h-12 px-3 flex items-center justify-center border text-sm font-semibold cursor-pointer whitespace-nowrap"
            style={{
              borderColor: 'var(--kb-outline)',
              color: 'var(--kb-primary)',
              borderRadius: 'var(--kb-button-radius)',
            }}
          >
            مرخصی / غیبت
          </button>
        </div>
      </section>

      {/* Selected Day Records */}
      {selectedDayRecords.length === 0 ? (
        <div
          className="p-4 border text-sm"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: 'var(--kb-card-radius)',
            color: 'var(--kb-on-surface-variant)',
          }}
        >
          برای این تاریخ رکوردی ثبت نشده است.
        </div>
      ) : (
        <div className="space-y-2.5">
          {selectedDayRecords.map((record) => (
            <AttendanceRecordCard
              key={record.id}
              record={record}
              dateFormat={uiState.settings.dateFormat}
              showDateHeader={false}
              onEdit={() => onEditRecord(record)}
              onDeleteRequest={() => setPendingDelete(record)}
            />
          ))}
        </div>
      )}
    </div>
  );
};
