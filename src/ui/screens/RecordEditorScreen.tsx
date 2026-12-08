import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  ArrowRight,
  CalendarDays,
  Clock,
  Moon,
  NotebookPen,
  Save,
  Trash2,
} from 'lucide-react';
import { WorkCalculator } from '../../domain/calculation/workCalculator';
import { IranianHolidaysCatalog } from '../../domain/jalali/iranianHolidaysCatalog';
import { JalaliDate, PersianFormatters } from '../../domain/jalali/jalaliDate';
import {
  AttendanceRecord,
  CustomHoliday,
  RECORD_TYPE_META,
  RecordType,
  WorkSettings,
} from '../../domain/model/models';
import {
  ConfirmActionDialog,
  getRecordAccentColor,
  JalaliDatePickerDialog,
  PersianTimePickerDialog,
  RecordTypeIcon,
} from '../components/CommonComponents';
import { SEMANTIC_COLORS } from '../theme/karbanTheme';

interface RecordEditorScreenProps {
  existingRecord: AttendanceRecord | null;
  initialDate: JalaliDate;
  initialIsLeaveMode: boolean;
  settings: WorkSettings;
  customHolidays: Record<string, CustomHoliday>;
  onSave: (record: AttendanceRecord) => void;
  onDelete: (id: number) => void;
  onBack: () => void;
}

const LEAVE_AND_OTHER_TYPES: RecordType[] = [
  RecordType.ANNUAL_LEAVE,
  RecordType.MEDICAL_LEAVE,
  RecordType.HOURLY_LEAVE,
  RecordType.AUTHORIZED_ABSENCE,
  RecordType.UNAUTHORIZED_ABSENCE,
  RecordType.BUSINESS_TRIP,
];

export const RecordEditorScreen: React.FC<RecordEditorScreenProps> = ({
  existingRecord,
  initialDate,
  initialIsLeaveMode,
  settings,
  customHolidays,
  onSave,
  onDelete,
  onBack,
}) => {
  const [selectedDate, setSelectedDate] = useState<JalaliDate>(
    () => existingRecord?.date ?? initialDate
  );
  const [selectedType, setSelectedType] = useState<RecordType>(
    () =>
      existingRecord?.recordType ??
      (initialIsLeaveMode ? RecordType.ANNUAL_LEAVE : RecordType.WORK)
  );
  const [arrivalMinutes, setArrivalMinutes] = useState<number>(
    () => existingRecord?.arrivalMinutes ?? 8 * 60
  );
  const [departureMinutes, setDepartureMinutes] = useState<number>(
    () => existingRecord?.departureMinutes ?? 16 * 60 + 30
  );
  const [breakMinutesText, setBreakMinutesText] = useState<string>(() =>
    String(existingRecord?.breakMinutes ?? 30)
  );
  const [isOvernight, setIsOvernight] = useState<boolean>(
    () => existingRecord?.isOvernight ?? false
  );
  const [leaveHoursText, setLeaveHoursText] = useState<string>(() =>
    String(Math.floor((existingRecord?.leaveMinutes ?? 120) / 60))
  );
  const [leaveMinsText, setLeaveMinsText] = useState<string>(() =>
    String((existingRecord?.leaveMinutes ?? 120) % 60)
  );
  const [isManualOverride, setIsManualOverride] = useState<boolean>(
    () => existingRecord?.isManualOverride ?? false
  );
  const [manualNetText, setManualNetText] = useState<string>(() =>
    String(existingRecord?.netMinutes ?? 480)
  );
  const [manualOvertimeText, setManualOvertimeText] = useState<string>(() =>
    String(existingRecord?.overtimeMinutes ?? 0)
  );
  const [manualShortageText, setManualShortageText] = useState<string>(() =>
    String(existingRecord?.shortageMinutes ?? 0)
  );
  const [notes, setNotes] = useState<string>(() => existingRecord?.notes ?? '');

  const [showDatePicker, setShowDatePicker] = useState(false);
  const [showArrivalPicker, setShowArrivalPicker] = useState(false);
  const [showDeparturePicker, setShowDeparturePicker] = useState(false);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);

  const holidayStatus = useMemo(
    () =>
      IranianHolidaysCatalog.evaluateDay(
        selectedDate,
        customHolidays[selectedDate.key]?.title ?? null
      ),
    [selectedDate, customHolidays]
  );

  const breakParsed = Number.parseInt(PersianFormatters.toLatinDigits(breakMinutesText), 10);
  const breakMinutes = Number.isFinite(breakParsed) ? breakParsed : -1;

  const calc = useMemo(
    () =>
      WorkCalculator.calculateWorkMetrics({
        date: selectedDate,
        arrivalMinutes,
        departureMinutes,
        breakMinutes,
        isOvernight,
        isCustomHoliday: holidayStatus.isHolidayOverall,
        settings,
      }),
    [
      selectedDate,
      arrivalMinutes,
      departureMinutes,
      breakMinutes,
      isOvernight,
      holidayStatus.isHolidayOverall,
      settings,
    ]
  );

  useEffect(() => {
    if (!isManualOverride && calc.isValid) {
      setManualNetText(String(calc.netMinutes));
      setManualOvertimeText(String(calc.overtimeMinutes));
      setManualShortageText(String(calc.shortageMinutes));
    }
  }, [calc.netMinutes, calc.overtimeMinutes, calc.shortageMinutes, calc.isValid, isManualOverride]);

  const isWorkTab = selectedType === RecordType.WORK;
  const leaveH = Number.parseInt(PersianFormatters.toLatinDigits(leaveHoursText), 10) || 0;
  const leaveM = Number.parseInt(PersianFormatters.toLatinDigits(leaveMinsText), 10) || 0;
  const hourlyLeaveTotalMins = leaveH * 60 + leaveM;

  const parseNonNeg = (val: string): number | null => {
    const trimmed = PersianFormatters.toLatinDigits(val).trim();
    if (!trimmed || !/^\d+$/.test(trimmed)) return null;
    return Number.parseInt(trimmed, 10);
  };

  const canSave = useMemo(() => {
    if (selectedType === RecordType.WORK) {
      if (isManualOverride) {
        const n = parseNonNeg(manualNetText);
        const o = parseNonNeg(manualOvertimeText);
        const s = parseNonNeg(manualShortageText);
        return n !== null && o !== null && s !== null && breakMinutes >= 0;
      }
      return calc.isValid;
    }
    if (selectedType === RecordType.HOURLY_LEAVE) {
      return hourlyLeaveTotalMins >= 1 && hourlyLeaveTotalMins <= 1440;
    }
    return true;
  }, [
    selectedType,
    isManualOverride,
    manualNetText,
    manualOvertimeText,
    manualShortageText,
    breakMinutes,
    calc.isValid,
    hourlyLeaveTotalMins,
  ]);

  const handleSave = () => {
    const now = Date.now();
    if (selectedType === RecordType.WORK) {
      const finalNet = isManualOverride ? (parseNonNeg(manualNetText) ?? calc.netMinutes) : calc.netMinutes;
      const finalOt = isManualOverride
        ? (parseNonNeg(manualOvertimeText) ?? calc.overtimeMinutes)
        : calc.overtimeMinutes;
      const finalSh = isManualOverride
        ? (parseNonNeg(manualShortageText) ?? calc.shortageMinutes)
        : calc.shortageMinutes;

      onSave({
        id: existingRecord?.id ?? 0,
        date: selectedDate,
        recordType: RecordType.WORK,
        arrivalMinutes,
        departureMinutes,
        breakMinutes: Math.max(0, breakMinutes),
        isOvernight,
        leaveMinutes: 0,
        netMinutes: Math.max(0, finalNet),
        overtimeMinutes: Math.max(0, finalOt),
        shortageMinutes: Math.max(0, finalSh),
        isManualOverride,
        notes: notes.trim(),
        isDemoData: existingRecord?.isDemoData ?? false,
        createdAt: existingRecord?.createdAt ?? now,
        updatedAt: now,
      });
    } else {
      onSave({
        id: existingRecord?.id ?? 0,
        date: selectedDate,
        recordType: selectedType,
        arrivalMinutes: null,
        departureMinutes: null,
        breakMinutes: 0,
        isOvernight: false,
        leaveMinutes: selectedType === RecordType.HOURLY_LEAVE ? hourlyLeaveTotalMins : 0,
        netMinutes: 0,
        overtimeMinutes: 0,
        shortageMinutes: 0,
        isManualOverride: false,
        notes: notes.trim(),
        isDemoData: existingRecord?.isDemoData ?? false,
        createdAt: existingRecord?.createdAt ?? now,
        updatedAt: now,
      });
    }
  };

  return (
    <div
      className="fixed inset-0 z-40 flex flex-col overflow-y-auto"
      style={{ backgroundColor: 'var(--kb-bg)', color: 'var(--kb-on-bg)' }}
    >
      {showDatePicker && (
        <JalaliDatePickerDialog
          initialDate={selectedDate}
          onConfirm={(d) => {
            setSelectedDate(d);
            setShowDatePicker(false);
          }}
          onDismiss={() => setShowDatePicker(false)}
        />
      )}
      {showArrivalPicker && (
        <PersianTimePickerDialog
          title="ساعت ورود"
          initialMinutes={arrivalMinutes}
          onConfirm={(m) => {
            setArrivalMinutes(m);
            setShowArrivalPicker(false);
          }}
          onDismiss={() => setShowArrivalPicker(false)}
        />
      )}
      {showDeparturePicker && (
        <PersianTimePickerDialog
          title="ساعت خروج"
          initialMinutes={departureMinutes}
          onConfirm={(m) => {
            setDepartureMinutes(m);
            setShowDeparturePicker(false);
          }}
          onDismiss={() => setShowDeparturePicker(false)}
        />
      )}
      {showDeleteConfirm && existingRecord && (
        <ConfirmActionDialog
          title="حذف رکورد"
          message="آیا از حذف این رکورد مطمئن هستید؟"
          onConfirm={() => {
            setShowDeleteConfirm(false);
            onDelete(existingRecord.id);
          }}
          onDismiss={() => setShowDeleteConfirm(false)}
        />
      )}

      {/* Top Bar */}
      <header
        className="sticky top-0 z-10 border-b px-3 py-2.5 flex items-center justify-between"
        style={{
          backgroundColor: 'var(--kb-surface)',
          borderColor: 'var(--kb-outline-variant)',
        }}
      >
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={onBack}
            aria-label="بازگشت"
            className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer"
          >
            <ArrowRight className="w-5 h-5" />
          </button>
          <h1 className="text-lg font-bold">
            {existingRecord === null ? 'ثبت جدید' : 'ویرایش رکورد'}
          </h1>
        </div>

        {existingRecord !== null && (
          <button
            type="button"
            onClick={() => setShowDeleteConfirm(true)}
            aria-label="حذف رکورد"
            className="w-10 h-10 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer"
            style={{ color: 'var(--kb-error)' }}
          >
            <Trash2 className="w-5 h-5" />
          </button>
        )}
      </header>

      <div className="w-full max-w-[760px] mx-auto p-4 space-y-3.5 pb-12">
        {/* Jalali Date Selector */}
        <button
          type="button"
          onClick={() => setShowDatePicker(true)}
          className="w-full border shadow-xs p-4 flex items-center justify-between text-right cursor-pointer hover:opacity-95"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: '18px',
          }}
        >
          <div className="flex items-center gap-3">
            <CalendarDays className="w-5 h-5 shrink-0" style={{ color: 'var(--kb-secondary)' }} />
            <div>
              <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                تاریخ شمسی
              </span>
              <span className="block text-base font-bold">
                {selectedDate.format(settings.dateFormat)}
              </span>
            </div>
          </div>
          <span className="text-sm font-semibold" style={{ color: 'var(--kb-secondary)' }}>
            تغییر تاریخ
          </span>
        </button>

        {/* Work vs Leave/Absence/Mission Segmented Control */}
        <div
          className="grid grid-cols-2 p-1 rounded-xl border"
          style={{
            backgroundColor: 'var(--kb-surface-variant)',
            borderColor: 'var(--kb-outline-variant)',
          }}
        >
          <button
            type="button"
            onClick={() => setSelectedType(RecordType.WORK)}
            className="h-10 rounded-lg text-sm font-semibold cursor-pointer transition"
            style={{
              backgroundColor: isWorkTab ? 'var(--kb-primary)' : 'transparent',
              color: isWorkTab ? 'var(--kb-on-primary)' : 'var(--kb-on-surface-variant)',
            }}
          >
            حضور کاری
          </button>
          <button
            type="button"
            onClick={() => {
              if (selectedType === RecordType.WORK) {
                setSelectedType(RecordType.ANNUAL_LEAVE);
              }
            }}
            className="h-10 rounded-lg text-sm font-semibold cursor-pointer transition"
            style={{
              backgroundColor: !isWorkTab ? 'var(--kb-primary)' : 'transparent',
              color: !isWorkTab ? 'var(--kb-on-primary)' : 'var(--kb-on-surface-variant)',
            }}
          >
            مرخصی / غیبت / ماموریت
          </button>
        </div>

        {isWorkTab ? (
          <>
            {/* Time Pickers & Break */}
            <section
              className="border shadow-xs p-4 space-y-3.5"
              style={{
                backgroundColor: 'var(--kb-surface)',
                borderColor: 'var(--kb-outline-variant)',
                borderRadius: '18px',
              }}
            >
              <div className="grid grid-cols-2 gap-2.5">
                <button
                  type="button"
                  onClick={() => setShowArrivalPicker(true)}
                  className="p-3.5 rounded-[14px] flex items-center justify-between text-right cursor-pointer hover:opacity-90"
                  style={{ backgroundColor: 'var(--kb-surface-variant)' }}
                >
                  <div>
                    <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                      ساعت ورود
                    </span>
                    <span className="block mt-0.5 text-xl font-bold tabular-nums">
                      {PersianFormatters.formatTimeOfDay(arrivalMinutes)}
                    </span>
                  </div>
                  <Clock className="w-5 h-5 shrink-0" style={{ color: 'var(--kb-secondary)' }} />
                </button>

                <button
                  type="button"
                  onClick={() => setShowDeparturePicker(true)}
                  className="p-3.5 rounded-[14px] flex items-center justify-between text-right cursor-pointer hover:opacity-90"
                  style={{ backgroundColor: 'var(--kb-surface-variant)' }}
                >
                  <div>
                    <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                      ساعت خروج
                    </span>
                    <span className="block mt-0.5 text-xl font-bold tabular-nums">
                      {PersianFormatters.formatTimeOfDay(departureMinutes)}
                    </span>
                  </div>
                  <Clock className="w-5 h-5 shrink-0" style={{ color: 'var(--kb-secondary)' }} />
                </button>
              </div>

              {/* Overnight Switch */}
              <div className="flex items-center justify-between gap-3 pt-1">
                <div className="flex items-center gap-2.5">
                  <Moon className="w-5 h-5 shrink-0" style={{ color: 'var(--kb-secondary)' }} />
                  <div>
                    <span className="block text-sm font-semibold">شیفت شبانه (عبور از نیمه‌شب)</span>
                    <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
                      ساعت خروج مربوط به بامداد روز بعد است
                    </span>
                  </div>
                </div>
                <input
                  type="checkbox"
                  checked={isOvernight}
                  onChange={(e) => setIsOvernight(e.target.checked)}
                  className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer"
                  aria-label="شیفت شبانه"
                />
              </div>

              <div className="space-y-2">
                <span className="block text-sm font-semibold">مدت استراحت (دقیقه)</span>
                <div className="flex flex-wrap gap-2">
                  {[0, 15, 30, 45, 60].map((preset) => {
                    const active = breakMinutes === preset;
                    return (
                      <button
                        key={preset}
                        type="button"
                        onClick={() => setBreakMinutesText(String(preset))}
                        className="h-9 px-3 rounded-xl border text-xs font-semibold tabular-nums cursor-pointer"
                        style={{
                          backgroundColor: active
                            ? 'var(--kb-primary-container)'
                            : 'var(--kb-surface-variant)',
                          borderColor: active ? 'var(--kb-primary)' : 'transparent',
                          color: active ? 'var(--kb-on-primary-container)' : 'var(--kb-on-surface)',
                        }}
                      >
                        {PersianFormatters.toPersianDigits(preset)} دق
                      </button>
                    );
                  })}
                </div>
                <input
                  type="number"
                  min={0}
                  max={600}
                  value={breakMinutesText}
                  onChange={(e) => setBreakMinutesText(e.target.value.slice(0, 3))}
                  placeholder="مدت استراحت به دقیقه"
                  aria-label="مدت استراحت به دقیقه"
                  className="w-full px-3 py-2.5 rounded-xl border text-sm tabular-nums outline-none"
                  style={{
                    backgroundColor: 'var(--kb-surface-variant)',
                    borderColor: 'var(--kb-outline)',
                    color: 'var(--kb-on-surface)',
                  }}
                />
              </div>
            </section>

            {/* Live Calculation Preview */}
            <section
              className="border shadow-xs p-4 space-y-3"
              style={{
                backgroundColor: calc.isValid ? 'var(--kb-surface)' : 'var(--kb-error-container)',
                borderColor: 'var(--kb-outline-variant)',
                borderRadius: '18px',
              }}
            >
              {!calc.isValid ? (
                <div className="flex items-center gap-2">
                  <AlertCircle className="w-5 h-5 shrink-0" style={{ color: 'var(--kb-error)' }} />
                  <span
                    className="text-sm font-semibold"
                    style={{ color: 'var(--kb-on-error-container)' }}
                  >
                    {calc.errorMessage ?? 'مقادیر نامعتبر'}
                  </span>
                </div>
              ) : (
                <>
                  <h3 className="text-sm font-bold">محاسبه خودکار ساعات کاری</h3>
                  <div className="grid grid-cols-4 gap-2 text-center">
                    <CalcStat
                      label="موظف روز"
                      value={PersianFormatters.formatDurationCompact(calc.requiredMinutes)}
                      color="var(--kb-primary)"
                    />
                    <CalcStat
                      label="کارکرد خالص"
                      value={PersianFormatters.formatDurationCompact(calc.netMinutes)}
                      color={SEMANTIC_COLORS.work}
                    />
                    <CalcStat
                      label="اضافه‌کاری"
                      value={PersianFormatters.formatDurationCompact(calc.overtimeMinutes)}
                      color={SEMANTIC_COLORS.overtime}
                    />
                    <CalcStat
                      label="کسری کار"
                      value={PersianFormatters.formatDurationCompact(calc.shortageMinutes)}
                      color={SEMANTIC_COLORS.shortage}
                    />
                  </div>
                </>
              )}

              <div className="flex items-center justify-between gap-2 pt-1">
                <div className="flex items-center gap-2">
                  <NotebookPen className="w-4 h-4" style={{ color: 'var(--kb-primary)' }} />
                  <span className="text-sm font-medium">اصلاح دستی مقادیر (به دقیقه)</span>
                </div>
                <input
                  type="checkbox"
                  checked={isManualOverride}
                  onChange={(e) => setIsManualOverride(e.target.checked)}
                  className="w-5 h-5 accent-[var(--kb-primary)] cursor-pointer"
                  aria-label="اصلاح دستی مقادیر"
                />
              </div>

              {isManualOverride && (
                <div className="grid grid-cols-3 gap-2">
                  <label className="text-xs space-y-1">
                    <span>کارکرد (دق)</span>
                    <input
                      type="number"
                      min={0}
                      value={manualNetText}
                      onChange={(e) => setManualNetText(e.target.value.slice(0, 4))}
                      className="w-full px-2.5 py-2 rounded-xl border text-sm tabular-nums outline-none"
                      style={{
                        backgroundColor: 'var(--kb-surface-variant)',
                        borderColor: 'var(--kb-outline)',
                      }}
                    />
                  </label>
                  <label className="text-xs space-y-1">
                    <span>اضافه (دق)</span>
                    <input
                      type="number"
                      min={0}
                      value={manualOvertimeText}
                      onChange={(e) => setManualOvertimeText(e.target.value.slice(0, 4))}
                      className="w-full px-2.5 py-2 rounded-xl border text-sm tabular-nums outline-none"
                      style={{
                        backgroundColor: 'var(--kb-surface-variant)',
                        borderColor: 'var(--kb-outline)',
                      }}
                    />
                  </label>
                  <label className="text-xs space-y-1">
                    <span>کسری (دق)</span>
                    <input
                      type="number"
                      min={0}
                      value={manualShortageText}
                      onChange={(e) => setManualShortageText(e.target.value.slice(0, 4))}
                      className="w-full px-2.5 py-2 rounded-xl border text-sm tabular-nums outline-none"
                      style={{
                        backgroundColor: 'var(--kb-surface-variant)',
                        borderColor: 'var(--kb-outline)',
                      }}
                    />
                  </label>
                </div>
              )}
            </section>
          </>
        ) : (
          /* Leave / Absence / Business Trip */
          <section
            className="border shadow-xs p-4 space-y-3"
            style={{
              backgroundColor: 'var(--kb-surface)',
              borderColor: 'var(--kb-outline-variant)',
              borderRadius: '18px',
            }}
          >
            <h3 className="text-sm font-bold">انتخاب نوع مرخصی، غیبت یا ماموریت</h3>
            <div className="flex flex-wrap gap-2">
              {LEAVE_AND_OTHER_TYPES.map((rt) => {
                const active = selectedType === rt;
                const accent = getRecordAccentColor(rt);
                return (
                  <button
                    key={rt}
                    type="button"
                    onClick={() => setSelectedType(rt)}
                    className="h-10 px-3 rounded-xl border inline-flex items-center gap-1.5 text-xs font-semibold cursor-pointer whitespace-nowrap"
                    style={{
                      backgroundColor: active ? `${accent}20` : 'var(--kb-surface-variant)',
                      borderColor: active ? accent : 'transparent',
                      color: active ? accent : 'var(--kb-on-surface)',
                    }}
                  >
                    <RecordTypeIcon recordType={rt} className="w-4 h-4" />
                    <span>{RECORD_TYPE_META[rt].titleFa}</span>
                  </button>
                );
              })}
            </div>

            {selectedType === RecordType.HOURLY_LEAVE && (
              <div className="space-y-2 pt-1">
                <span className="block text-sm font-semibold">مدت مرخصی ساعتی</span>
                <div className="grid grid-cols-2 gap-2.5">
                  <label className="text-xs space-y-1">
                    <span>ساعت</span>
                    <input
                      type="number"
                      min={0}
                      max={24}
                      value={leaveHoursText}
                      onChange={(e) => setLeaveHoursText(e.target.value.slice(0, 2))}
                      className="w-full px-3 py-2.5 rounded-xl border text-sm tabular-nums outline-none"
                      style={{
                        backgroundColor: 'var(--kb-surface-variant)',
                        borderColor: 'var(--kb-outline)',
                      }}
                    />
                  </label>
                  <label className="text-xs space-y-1">
                    <span>دقیقه</span>
                    <input
                      type="number"
                      min={0}
                      max={59}
                      value={leaveMinsText}
                      onChange={(e) => setLeaveMinsText(e.target.value.slice(0, 2))}
                      className="w-full px-3 py-2.5 rounded-xl border text-sm tabular-nums outline-none"
                      style={{
                        backgroundColor: 'var(--kb-surface-variant)',
                        borderColor: 'var(--kb-outline)',
                      }}
                    />
                  </label>
                </div>
                {hourlyLeaveTotalMins <= 0 && (
                  <p className="text-xs font-medium" style={{ color: 'var(--kb-error)' }}>
                    مدت مرخصی ساعتی باید بیشتر از ۰ دقیقه باشد.
                  </p>
                )}
              </div>
            )}

            <div
              className="rounded-xl p-3 text-xs leading-relaxed"
              style={{
                backgroundColor: 'var(--kb-surface-variant)',
                color: 'var(--kb-on-surface-variant)',
              }}
            >
              یادآوری: مرخصی‌ها، غیبت‌ها و ماموریت‌ها به صورت مجزا گزارش‌گیری می‌شوند و در جمع ساعات کارکرد واقعی محاسبه نمی‌گردند.
            </div>
          </section>
        )}

        {/* Daily Notes */}
        <label className="block space-y-1.5">
          <span className="text-xs font-semibold" style={{ color: 'var(--kb-on-surface-variant)' }}>
            یادداشت روزانه (اختیاری)
          </span>
          <textarea
            rows={3}
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder="توضیحات تکمیلی درباره کارکرد، مرخصی یا ماموریت..."
            className="w-full px-3.5 py-2.5 rounded-2xl border text-sm outline-none resize-y"
            style={{
              backgroundColor: 'var(--kb-surface)',
              borderColor: 'var(--kb-outline)',
              color: 'var(--kb-on-surface)',
            }}
          />
        </label>

        {/* Save & Delete Actions */}
        <button
          type="button"
          disabled={!canSave}
          onClick={handleSave}
          className="w-full h-[52px] rounded-2xl flex items-center justify-center gap-2 text-base font-bold cursor-pointer disabled:opacity-45 disabled:cursor-not-allowed transition"
          style={{
            backgroundColor: 'var(--kb-primary)',
            color: 'var(--kb-on-primary)',
          }}
        >
          <Save className="w-5 h-5" />
          <span>{existingRecord === null ? 'ذخیره رکورد' : 'ثبت تغییرات'}</span>
        </button>

        {existingRecord !== null && (
          <button
            type="button"
            onClick={() => setShowDeleteConfirm(true)}
            className="w-full h-12 rounded-2xl border flex items-center justify-center gap-1.5 text-sm font-semibold cursor-pointer"
            style={{
              borderColor: 'var(--kb-error)',
              color: 'var(--kb-error)',
            }}
          >
            <Trash2 className="w-4 h-4" />
            <span>حذف این رکورد</span>
          </button>
        )}
      </div>
    </div>
  );
};

const CalcStat: React.FC<{ label: string; value: string; color: string }> = ({
  label,
  value,
  color,
}) => (
  <div className="flex flex-col items-center">
    <span className="text-[11px]" style={{ color: 'var(--kb-on-surface-variant)' }}>
      {label}
    </span>
    <span className="mt-0.5 text-sm sm:text-base font-bold tabular-nums" style={{ color }}>
      {value}
    </span>
  </div>
);
