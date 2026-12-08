import React, { useState } from 'react';
import { Check, Delete, KeyRound, Lock } from 'lucide-react';
import { PersianFormatters } from '../../domain/jalali/jalaliDate';
import { AppLockSettings } from '../../domain/model/models';
import { AppLockManager, GeneratedPinCredentials } from '../../security/appLockManager';

export const AppLockGate: React.FC<{
  appLockSettings: AppLockSettings;
  onUnlockSuccess: () => void;
  onResetPinWithRecovery: (creds: GeneratedPinCredentials) => void;
}> = ({ appLockSettings, onUnlockSuccess, onResetPinWithRecovery }) => {
  const [enteredPin, setEnteredPin] = useState('');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [showRecoveryDialog, setShowRecoveryDialog] = useState(false);

  const verifyAndSubmit = async () => {
    const ok = await AppLockManager.verifyPin(enteredPin, appLockSettings);
    if (ok) {
      setErrorMessage(null);
      setEnteredPin('');
      onUnlockSuccess();
    } else {
      setErrorMessage('کد پین واردشده نادرست است.');
      setEnteredPin('');
    }
  };

  const dotCount = Math.max(4, Math.min(8, enteredPin.length));

  return (
    <div
      className="min-h-screen w-full flex flex-col items-center justify-center p-6"
      style={{ backgroundColor: 'var(--kb-bg)', color: 'var(--kb-on-bg)' }}
    >
      <div className="w-full max-w-sm flex flex-col items-center gap-4">
        <div
          className="w-18 h-18 rounded-full flex items-center justify-center"
          style={{ backgroundColor: 'var(--kb-primary-container)' }}
        >
          <img
            src="/images/karban-logo.jpg"
            alt="کاربان"
            className="w-13 h-13 rounded-full object-cover"
          />
        </div>

        <div className="flex items-center gap-1.5">
          <Lock className="w-5 h-5" style={{ color: 'var(--kb-primary)' }} />
          <h1 className="text-xl font-bold">کاربان قفل شده است</h1>
        </div>

        <p
          className="text-xs text-center leading-relaxed"
          style={{ color: 'var(--kb-on-surface-variant)' }}
        >
          برای دسترسی به اطلاعات حضور و غیاب، کد پین خود را وارد کنید
        </p>

        {/* PIN Dots */}
        <div dir="ltr" className="flex items-center gap-2.5 py-2">
          {Array.from({ length: dotCount }, (_, i) => (
            <span
              key={i}
              className="w-3.5 h-3.5 rounded-full transition-colors"
              style={{
                backgroundColor:
                  i < enteredPin.length ? 'var(--kb-primary)' : 'var(--kb-outline-variant)',
              }}
            />
          ))}
        </div>

        {errorMessage && (
          <p className="text-xs font-semibold text-center" style={{ color: 'var(--kb-error)' }}>
            {errorMessage}
          </p>
        )}

        {/* Numeric Keypad */}
        <div dir="ltr" className="flex flex-col items-center gap-3 mt-1">
          {[
            ['1', '2', '3'],
            ['4', '5', '6'],
            ['7', '8', '9'],
          ].map((row, idx) => (
            <div key={idx} className="flex items-center gap-3.5">
              {row.map((digit) => (
                <button
                  key={digit}
                  type="button"
                  onClick={() => {
                    if (enteredPin.length < 8) {
                      setErrorMessage(null);
                      setEnteredPin((prev) => prev + digit);
                    }
                  }}
                  className="w-16 h-16 rounded-full shadow-xs border flex items-center justify-center text-xl font-bold cursor-pointer transition active:scale-95"
                  style={{
                    backgroundColor: 'var(--kb-surface)',
                    borderColor: 'var(--kb-outline-variant)',
                    color: 'var(--kb-on-surface)',
                  }}
                >
                  {PersianFormatters.toPersianDigits(digit)}
                </button>
              ))}
            </div>
          ))}

          <div className="flex items-center gap-3.5">
            <button
              type="button"
              aria-label="حذف رقم"
              onClick={() => {
                if (enteredPin.length > 0) setEnteredPin((prev) => prev.slice(0, -1));
              }}
              className="w-16 h-16 rounded-full flex items-center justify-center cursor-pointer transition active:scale-95"
              style={{
                backgroundColor: 'var(--kb-surface-variant)',
                color: 'var(--kb-on-surface-variant)',
              }}
            >
              <Delete className="w-5 h-5" />
            </button>

            <button
              type="button"
              onClick={() => {
                if (enteredPin.length < 8) {
                  setErrorMessage(null);
                  setEnteredPin((prev) => prev + '0');
                }
              }}
              className="w-16 h-16 rounded-full shadow-xs border flex items-center justify-center text-xl font-bold cursor-pointer transition active:scale-95"
              style={{
                backgroundColor: 'var(--kb-surface)',
                borderColor: 'var(--kb-outline-variant)',
                color: 'var(--kb-on-surface)',
              }}
            >
              {PersianFormatters.toPersianDigits('0')}
            </button>

            <button
              type="button"
              aria-label="تایید پین"
              disabled={enteredPin.length < 4}
              onClick={verifyAndSubmit}
              className="w-16 h-16 rounded-full flex items-center justify-center cursor-pointer transition active:scale-95 disabled:opacity-50"
              style={{
                backgroundColor:
                  enteredPin.length >= 4 ? 'var(--kb-primary)' : 'var(--kb-surface-variant)',
                color:
                  enteredPin.length >= 4
                    ? 'var(--kb-on-primary)'
                    : 'var(--kb-on-surface-variant)',
              }}
            >
              <Check className="w-6 h-6" />
            </button>
          </div>
        </div>

        {appLockSettings.recoveryHash.trim().length > 0 && (
          <button
            type="button"
            onClick={() => setShowRecoveryDialog(true)}
            className="mt-2 inline-flex items-center gap-1.5 text-xs font-semibold cursor-pointer"
            style={{ color: 'var(--kb-primary)' }}
          >
            <KeyRound className="w-4 h-4" />
            <span>فراموشی پین؟ بازیابی با کد یک‌بارمصرف</span>
          </button>
        )}
      </div>

      {showRecoveryDialog && (
        <PinRecoveryDialog
          appLockSettings={appLockSettings}
          onRecoveredAndReset={(creds) => {
            setShowRecoveryDialog(false);
            onResetPinWithRecovery(creds);
            onUnlockSuccess();
          }}
          onDismiss={() => setShowRecoveryDialog(false)}
        />
      )}
    </div>
  );
};

const PinRecoveryDialog: React.FC<{
  appLockSettings: AppLockSettings;
  onRecoveredAndReset: (creds: GeneratedPinCredentials) => void;
  onDismiss: () => void;
}> = ({ appLockSettings, onRecoveredAndReset, onDismiss }) => {
  const [recoveryInput, setRecoveryInput] = useState('');
  const [newPin, setNewPin] = useState('');
  const [confirmPin, setConfirmPin] = useState('');
  const [step2Creds, setStep2Creds] = useState<GeneratedPinCredentials | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  if (step2Creds) {
    return (
      <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50">
        <div
          className="w-full max-w-md p-5 shadow-xl border space-y-3"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: '24px',
            color: 'var(--kb-on-surface)',
          }}
        >
          <h3 className="text-base font-bold">کد بازیابی جدید شما</h3>
          <p className="text-xs leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
            پین جدید ثبت شد. این کد بازیابی یک‌بارمصرف را در جای امن یادداشت کنید (فقط همین یک‌بار نمایش داده می‌شود):
          </p>
          <div
            dir="ltr"
            className="p-3.5 rounded-xl text-center text-base font-bold tracking-wider"
            style={{
              backgroundColor: 'var(--kb-secondary-container)',
              color: 'var(--kb-on-secondary-container)',
            }}
          >
            {step2Creds.recoveryCodePlain}
          </div>
          <div className="flex justify-end pt-2">
            <button
              type="button"
              onClick={() => onRecoveredAndReset(step2Creds)}
              className="px-4 py-2 text-sm font-bold rounded-xl cursor-pointer"
              style={{
                backgroundColor: 'var(--kb-primary)',
                color: 'var(--kb-on-primary)',
              }}
            >
              یادداشت کردم و ورود
            </button>
          </div>
        </div>
      </div>
    );
  }

  const handleSubmit = async () => {
    const normalizedPin = PersianFormatters.toLatinDigits(newPin.trim());
    const normalizedConfirm = PersianFormatters.toLatinDigits(confirmPin.trim());
    const ok = await AppLockManager.verifyRecoveryCode(recoveryInput, appLockSettings);
    if (!ok) {
      setErrorMsg('کد بازیابی یک‌بارمصرف نادرست است.');
      return;
    }
    if (!AppLockManager.isValidPinFormat(normalizedPin)) {
      setErrorMsg('پین جدید باید بین ۴ تا ۸ رقم عددی باشد.');
      return;
    }
    if (normalizedPin !== normalizedConfirm) {
      setErrorMsg('تکرار پین جدید مطابقت ندارد.');
      return;
    }
    const creds = await AppLockManager.createPinCredentials(normalizedPin);
    setStep2Creds(creds);
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-md p-5 shadow-xl border space-y-3"
        style={{
          backgroundColor: 'var(--kb-surface)',
          borderColor: 'var(--kb-outline-variant)',
          borderRadius: '24px',
          color: 'var(--kb-on-surface)',
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <h3 className="text-base font-bold">بازیابی قفل برنامه</h3>
        <p className="text-xs leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
          کد بازیابی یک‌بارمصرفی که هنگام ساخت پین نمایش داده شد (مانند KBN-XXXX-XXXX) را وارد کرده و پین جدید تعیین کنید.
        </p>

        <input
          type="text"
          dir="ltr"
          placeholder="کد بازیابی یک‌بارمصرف (KBN-XXXX-XXXX)"
          value={recoveryInput}
          onChange={(e) => {
            setRecoveryInput(e.target.value);
            setErrorMsg(null);
          }}
          className="w-full px-3 py-2.5 rounded-xl border text-sm outline-none"
          style={{
            backgroundColor: 'var(--kb-surface-variant)',
            borderColor: 'var(--kb-outline)',
            color: 'var(--kb-on-surface)',
          }}
        />

        <input
          type="password"
          inputMode="numeric"
          maxLength={8}
          placeholder="پین جدید (۴ تا ۸ رقم)"
          value={newPin}
          onChange={(e) => {
            setNewPin(e.target.value.slice(0, 8));
            setErrorMsg(null);
          }}
          className="w-full px-3 py-2.5 rounded-xl border text-sm outline-none"
          style={{
            backgroundColor: 'var(--kb-surface-variant)',
            borderColor: 'var(--kb-outline)',
            color: 'var(--kb-on-surface)',
          }}
        />

        <input
          type="password"
          inputMode="numeric"
          maxLength={8}
          placeholder="تکرار پین جدید"
          value={confirmPin}
          onChange={(e) => {
            setConfirmPin(e.target.value.slice(0, 8));
            setErrorMsg(null);
          }}
          className="w-full px-3 py-2.5 rounded-xl border text-sm outline-none"
          style={{
            backgroundColor: 'var(--kb-surface-variant)',
            borderColor: 'var(--kb-outline)',
            color: 'var(--kb-on-surface)',
          }}
        />

        {errorMsg && (
          <p className="text-xs font-semibold" style={{ color: 'var(--kb-error)' }}>
            {errorMsg}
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
            style={{
              backgroundColor: 'var(--kb-primary)',
              color: 'var(--kb-on-primary)',
            }}
          >
            تایید و تغییر پین
          </button>
        </div>
      </div>
    </div>
  );
};
