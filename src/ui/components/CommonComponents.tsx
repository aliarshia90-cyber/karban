import React, { useState } from 'react';
import {
  Briefcase,
  CalendarX2,
  ChevronLeft,
  ChevronRight,
  Clock,
  Moon,
  Palmtree,
  Pencil,
  PlaneTakeoff,
  Stethoscope,
  Trash2,
} from 'lucide-react';
import {
  JALALI_MONTH_NAMES,
  JALALI_WEEKDAY_SHORT_NAMES,
  JalaliDate,
  JalaliDateFormat,
  PersianFormatters,
} from '../../domain/jalali/jalaliDate';
import { AttendanceRecord, RECORD_TYPE_META, RecordType } from '../../domain/model/models';
import { SEMANTIC_COLORS } from '../theme/karbanTheme';

export function getRecordAccentColor(recordType: RecordType): string {
  switch (recordType) {
    case RecordType.WORK:
      return SEMANTIC_COLORS.work;
    case RecordType.ANNUAL_LEAVE:
    case RecordType.MEDICAL_LEAVE:
    case RecordType.HOURLY_LEAVE:
      return SEMANTIC_COLORS.leave;
    case RecordType.AUTHORIZED_ABSENCE:
    case RecordType.UNAUTHORIZED_ABSENCE:
      return SEMANTIC_COLORS.absence;
    case RecordType.BUSINESS_TRIP:
      return SEMANTIC_COLORS.mission;
  }
}

export function RecordTypeIcon({
  recordType,
  className = 'w-3.5 h-3.5',
}: {
  recordType: RecordType;
  className?: string;
}) {
  switch (recordType) {
    case RecordType.WORK:
      return <Briefcase className={className} />;
    case RecordType.ANNUAL_LEAVE:
      return <Palmtree className={className} />;
    case RecordType.MEDICAL_LEAVE:
      return <Stethoscope className={className} />;
    case RecordType.HOURLY_LEAVE:
      return <Clock className={className} />;
    case RecordType.AUTHORIZED_ABSENCE:
    case RecordType.UNAUTHORIZED_ABSENCE:
      return <CalendarX2 className={className} />;
    case RecordType.BUSINESS_TRIP:
      return <PlaneTakeoff className={className} />;
  }
}

export const RecordTypeBadge: React.FC<{ recordType: RecordType }> = ({ recordType }) => {
  const color = getRecordAccentColor(recordType);
  return (
    <span
      className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-xs font-semibold whitespace-nowrap shrink-0"
      style={{ backgroundColor: `${color}20`, color }}
    >
      <RecordTypeIcon recordType={recordType} className="w-3.5 h-3.5" />
      <span>{RECORD_TYPE_META[recordType].titleFa}</span>
    </span>
  );
};

export const MiniMetricChip: React.FC<{ label: string; color: string }> = ({ label, color }) => (
  <span
    className="inline-flex items-center px-2 py-0.5 rounded-lg text-xs font-semibold tabular-nums whitespace-nowrap shrink-0"
    style={{ backgroundColor: `${color}1F`, color }}
  >
    {label}
  </span>
);

export const AttendanceRecordCard: React.FC<{
  record: AttendanceRecord;
  dateFormat: JalaliDateFormat;
  onEdit: () => void;
  onDeleteRequest: () => void;
  showDateHeader?: boolean;
}> = ({ record, dateFormat, onEdit, onDeleteRequest, showDateHeader = true }) => {
  const accent = getRecordAccentColor(record.recordType);
  const arr =
    record.arrivalMinutes !== null ? PersianFormatters.formatTimeOfDay(record.arrivalMinutes) : '--:--';
  const dep =
    record.departureMinutes !== null
      ? PersianFormatters.formatTimeOfDay(record.departureMinutes)
      : '--:--';

  const extras: string[] = [];
  if (record.breakMinutes > 0) {
    extras.push(`استراحت: ${PersianFormatters.toPersianDigits(record.breakMinutes)} دقیقه`);
  }
  if (record.isManualOverride) {
    extras.push('اصلاح دستی');
  }

  return (
    <div
      className="w-full shadow-xs border transition-colors"
      style={{
        backgroundColor: 'var(--kb-surface)',
        borderColor: 'var(--kb-outline-variant)',
        borderRadius: 'var(--kb-card-radius)',
        padding: '14px',
      }}
    >
      <div className="flex items-start gap-3">
        <div
          className="w-1 h-14 rounded-full shrink-0 mt-0.5"
          style={{ backgroundColor: accent }}
        />

        <div className="flex-1 min-w-0">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <RecordTypeBadge recordType={record.recordType} />
            {record.isDemoData && (
              <span
                className="px-2 py-0.5 rounded-md text-[11px] font-medium whitespace-nowrap"
                style={{
                  backgroundColor: 'var(--kb-tertiary-container)',
                  color: 'var(--kb-on-tertiary-container)',
                }}
              >
                آزمایشی
              </span>
            )}
          </div>

          {showDateHeader && (
            <div
              className="mt-1.5 text-sm font-bold"
              style={{ color: 'var(--kb-on-surface)' }}
            >
              {record.date.format(dateFormat)}
            </div>
          )}

          <div className="mt-1.5">
            {record.recordType === RecordType.WORK ? (
              <>
                <div
                  className="flex items-center gap-2 text-sm tabular-nums"
                  style={{ color: 'var(--kb-on-surface-variant)' }}
                >
                  <span>
                    ورود {arr} • خروج {dep}
                  </span>
                  {record.isOvernight && (
                    <Moon
                      className="w-4 h-4 shrink-0"
                      style={{ color: 'var(--kb-secondary)' }}
                      aria-label="شیفت شبانه"
                    />
                  )}
                </div>
                <div className="mt-2 flex flex-wrap items-center gap-1.5">
                  <MiniMetricChip
                    label={`کارکرد ${PersianFormatters.formatDurationCompact(record.netMinutes)}`}
                    color={SEMANTIC_COLORS.work}
                  />
                  {record.overtimeMinutes > 0 && (
                    <MiniMetricChip
                      label={`اضافه ${PersianFormatters.formatDurationCompact(record.overtimeMinutes)}`}
                      color={SEMANTIC_COLORS.overtime}
                    />
                  )}
                  {record.shortageMinutes > 0 && (
                    <MiniMetricChip
                      label={`کسری ${PersianFormatters.formatDurationCompact(record.shortageMinutes)}`}
                      color={SEMANTIC_COLORS.shortage}
                    />
                  )}
                </div>
                {extras.length > 0 && (
                  <p className="mt-1.5 text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                    {extras.join('  •  ')}
                  </p>
                )}
              </>
            ) : record.recordType === RecordType.HOURLY_LEAVE ? (
              <p className="text-sm" style={{ color: 'var(--kb-on-surface-variant)' }}>
                مدت مرخصی ساعتی: {PersianFormatters.formatDurationWords(record.leaveMinutes)}
              </p>
            ) : (
              <p className="text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                ثبت روزانه بدون احتساب در ساعات کارکرد واقعی
              </p>
            )}

            {record.notes.trim().length > 0 && (
              <p
                className="mt-1.5 text-xs line-clamp-2"
                style={{ color: 'var(--kb-on-surface-variant)' }}
              >
                {record.notes}
              </p>
            )}
          </div>
        </div>

        <div className="flex flex-col items-center gap-1 shrink-0">
          <button
            type="button"
            onClick={onEdit}
            aria-label="ویرایش رکورد"
            className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-80 transition cursor-pointer"
            style={{ color: 'var(--kb-primary)' }}
          >
            <Pencil className="w-4 h-4" />
          </button>
          <button
            type="button"
            onClick={onDeleteRequest}
            aria-label="حذف رکورد"
            className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-80 transition cursor-pointer"
            style={{ color: 'var(--kb-error)' }}
          >
            <Trash2 className="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>
  );
};

export const ConfirmActionDialog: React.FC<{
  title: string;
  message: string;
  confirmText?: string;
  dismissText?: string;
  isDestructive?: boolean;
  onConfirm: () => void;
  onDismiss: () => void;
}> = ({
  title,
  message,
  confirmText = 'تایید و حذف',
  dismissText = 'انصراف',
  isDestructive = true,
  onConfirm,
  onDismiss,
}) => (
  <div
    className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-[1px]"
    onClick={onDismiss}
  >
    <div
      className="w-full max-w-md p-5 shadow-xl border"
      style={{
        backgroundColor: 'var(--kb-surface)',
        borderColor: 'var(--kb-outline-variant)',
        borderRadius: '24px',
        color: 'var(--kb-on-surface)',
      }}
      onClick={(e) => e.stopPropagation()}
    >
      <h3 className="text-base font-bold">{title}</h3>
      <p className="mt-2.5 text-sm leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
        {message}
      </p>
      <div className="mt-5 flex items-center justify-end gap-2">
        <button
          type="button"
          onClick={onDismiss}
          className="px-4 py-2 text-sm font-semibold rounded-xl hover:opacity-80 cursor-pointer"
          style={{ color: 'var(--kb-primary)' }}
        >
          {dismissText}
        </button>
        <button
          type="button"
          onClick={onConfirm}
          className="px-4 py-2 text-sm font-bold text-white rounded-xl cursor-pointer"
          style={{
            backgroundColor: isDestructive ? 'var(--kb-error)' : 'var(--kb-primary)',
            borderRadius: 'var(--kb-button-radius)',
          }}
        >
          {confirmText}
        </button>
      </div>
    </div>
  </div>
);

export const PersianTimePickerDialog: React.FC<{
  title: string;
  initialMinutes: number;
  onConfirm: (minutes: number) => void;
  onDismiss: () => void;
}> = ({ title, initialMinutes, onConfirm, onDismiss }) => {
  const safe = ((Math.trunc(initialMinutes) % 1440) + 1440) % 1440;
  const [hour, setHour] = useState<number>(Math.floor(safe / 60));
  const [minute, setMinute] = useState<number>(safe % 60);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-[1px]"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-sm p-5 shadow-xl border"
        style={{
          backgroundColor: 'var(--kb-surface)',
          borderColor: 'var(--kb-outline-variant)',
          borderRadius: '24px',
          color: 'var(--kb-on-surface)',
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <h3 className="text-base font-bold">{title}</h3>

        <div dir="ltr" className="mt-5 flex items-center justify-center gap-3">
          <div className="flex flex-col items-center gap-2">
            <span className="text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
              ساعت
            </span>
            <select
              aria-label="ساعت"
              value={hour}
              onChange={(e) => setHour(Number(e.target.value))}
              className="w-24 h-14 text-center text-2xl font-bold rounded-2xl border tabular-nums outline-none"
              style={{
                backgroundColor: 'var(--kb-surface-variant)',
                borderColor: 'var(--kb-outline)',
                color: 'var(--kb-on-surface)',
              }}
            >
              {Array.from({ length: 24 }, (_, h) => (
                <option key={h} value={h}>
                  {PersianFormatters.toPersianDigits(String(h).padStart(2, '0'))}
                </option>
              ))}
            </select>
          </div>

          <span className="text-3xl font-bold mt-6">:</span>

          <div className="flex flex-col items-center gap-2">
            <span className="text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
              دقیقه
            </span>
            <select
              aria-label="دقیقه"
              value={minute}
              onChange={(e) => setMinute(Number(e.target.value))}
              className="w-24 h-14 text-center text-2xl font-bold rounded-2xl border tabular-nums outline-none"
              style={{
                backgroundColor: 'var(--kb-surface-variant)',
                borderColor: 'var(--kb-outline)',
                color: 'var(--kb-on-surface)',
              }}
            >
              {Array.from({ length: 60 }, (_, m) => (
                <option key={m} value={m}>
                  {PersianFormatters.toPersianDigits(String(m).padStart(2, '0'))}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="mt-4 flex flex-wrap justify-center gap-1.5">
          {[
            { label: '۰۷:۳۰', m: 7 * 60 + 30 },
            { label: '۰۸:۰۰', m: 8 * 60 },
            { label: '۰۸:۳۰', m: 8 * 60 + 30 },
            { label: '۱۶:۳۰', m: 16 * 60 + 30 },
            { label: '۱۷:۰۰', m: 17 * 60 },
          ].map((preset) => (
            <button
              key={preset.label}
              type="button"
              onClick={() => {
                setHour(Math.floor(preset.m / 60));
                setMinute(preset.m % 60);
              }}
              className="px-2.5 py-1 rounded-lg text-xs font-semibold tabular-nums cursor-pointer"
              style={{
                backgroundColor: 'var(--kb-primary-container)',
                color: 'var(--kb-on-primary-container)',
              }}
            >
              {preset.label}
            </button>
          ))}
        </div>

        <div className="mt-5 flex items-center justify-end gap-2">
          <button
            type="button"
            onClick={onDismiss}
            className="px-4 py-2 text-sm font-semibold rounded-xl cursor-pointer"
            style={{ color: 'var(--kb-primary)' }}
          >
            انصراف
          </button>
          <button
            type="button"
            onClick={() => onConfirm(hour * 60 + minute)}
            className="px-5 py-2 text-sm font-bold rounded-xl cursor-pointer"
            style={{
              backgroundColor: 'var(--kb-primary)',
              color: 'var(--kb-on-primary)',
              borderRadius: 'var(--kb-button-radius)',
            }}
          >
            تایید
          </button>
        </div>
      </div>
    </div>
  );
};

export const JalaliDatePickerDialog: React.FC<{
  initialDate: JalaliDate;
  onConfirm: (date: JalaliDate) => void;
  onDismiss: () => void;
}> = ({ initialDate, onConfirm, onDismiss }) => {
  const [displayYear, setDisplayYear] = useState(initialDate.year);
  const [displayMonth, setDisplayMonth] = useState(initialDate.month);
  const [selectedDay, setSelectedDay] = useState(initialDate.day);

  const daysCount = JalaliDate.daysInMonth(displayYear, displayMonth);
  const clampedDay = Math.min(selectedDay, daysCount);
  const firstDayOfWeek = new JalaliDate(displayYear, displayMonth, 1).persianDayOfWeek();
  const totalCells = firstDayOfWeek + daysCount;
  const rows = Math.ceil(totalCells / 7);

  const shiftMonth = (delta: number) => {
    const shifted = new JalaliDate(displayYear, displayMonth, 1).plusMonths(delta);
    setDisplayYear(shifted.year);
    setDisplayMonth(shifted.month);
    setSelectedDay((prev) => Math.min(prev, JalaliDate.daysInMonth(shifted.year, shifted.month)));
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-[1px]"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-sm p-5 shadow-xl border"
        style={{
          backgroundColor: 'var(--kb-surface)',
          borderColor: 'var(--kb-outline-variant)',
          borderRadius: '24px',
          color: 'var(--kb-on-surface)',
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <h3 className="text-base font-bold">انتخاب تاریخ شمسی</h3>

        <div className="mt-3 flex items-center justify-between">
          <button
            type="button"
            onClick={() => shiftMonth(-1)}
            aria-label="ماه قبل"
            className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer"
          >
            <ChevronRight className="w-5 h-5" />
          </button>
          <span className="text-sm font-bold">
            {JALALI_MONTH_NAMES[displayMonth - 1]} {PersianFormatters.toPersianDigits(displayYear)}
          </span>
          <button
            type="button"
            onClick={() => shiftMonth(1)}
            aria-label="ماه بعد"
            className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer"
          >
            <ChevronLeft className="w-5 h-5" />
          </button>
        </div>

        <div className="mt-2 grid grid-cols-7 text-center">
          {JALALI_WEEKDAY_SHORT_NAMES.map((name) => (
            <span
              key={name}
              className="text-xs py-1 font-medium"
              style={{ color: 'var(--kb-on-surface-variant)' }}
            >
              {name}
            </span>
          ))}
        </div>

        <div className="mt-1 space-y-1">
          {Array.from({ length: rows }, (_, r) => (
            <div key={r} className="grid grid-cols-7 gap-1">
              {Array.from({ length: 7 }, (_, c) => {
                const cellIndex = r * 7 + c;
                const dayNum = cellIndex - firstDayOfWeek + 1;
                if (dayNum < 1 || dayNum > daysCount) {
                  return <div key={c} />;
                }
                const isSelected = dayNum === clampedDay;
                return (
                  <button
                    key={c}
                    type="button"
                    onClick={() => setSelectedDay(dayNum)}
                    className="aspect-square rounded-full flex items-center justify-center text-sm tabular-nums cursor-pointer transition"
                    style={{
                      backgroundColor: isSelected ? 'var(--kb-secondary)' : 'transparent',
                      color: isSelected ? 'var(--kb-on-secondary)' : 'var(--kb-on-surface)',
                      fontWeight: isSelected ? 700 : 400,
                    }}
                  >
                    {PersianFormatters.toPersianDigits(dayNum)}
                  </button>
                );
              })}
            </div>
          ))}
        </div>

        <div className="mt-4 flex items-center justify-between">
          <button
            type="button"
            onClick={() => {
              const t = JalaliDate.today();
              setDisplayYear(t.year);
              setDisplayMonth(t.month);
              setSelectedDay(t.day);
            }}
            className="px-3 py-1.5 text-sm font-semibold rounded-xl cursor-pointer"
            style={{ color: 'var(--kb-secondary)' }}
          >
            امروز
          </button>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onDismiss}
              className="px-3 py-1.5 text-sm font-semibold rounded-xl cursor-pointer"
              style={{ color: 'var(--kb-primary)' }}
            >
              انصراف
            </button>
            <button
              type="button"
              onClick={() => onConfirm(new JalaliDate(displayYear, displayMonth, clampedDay))}
              className="px-4 py-1.5 text-sm font-bold rounded-xl cursor-pointer"
              style={{
                backgroundColor: 'var(--kb-primary)',
                color: 'var(--kb-on-primary)',
                borderRadius: 'var(--kb-button-radius)',
              }}
            >
              تایید
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
