import React from 'react';
import {
  ArrowRight,
  Award,
  BadgeCheck,
  CheckCircle2,
  Info,
  RefreshCw,
  ShoppingBag,
} from 'lucide-react';
import { BazaarBillingUiState } from '../../billing/billingManager';
import { PRO_FEATURES_LIST, ProEntitlement } from '../../domain/model/models';
import { useKarbanTheme } from '../theme/karbanTheme';

interface ProUpgradeScreenProps {
  entitlement: ProEntitlement;
  isProUnlocked: boolean;
  billingState: BazaarBillingUiState;
  onPurchaseClick: () => void;
  onRestoreClick: () => void;
  onBack: () => void;
}

export const ProUpgradeScreen: React.FC<ProUpgradeScreenProps> = ({
  entitlement,
  isProUnlocked,
  billingState,
  onPurchaseClick,
  onRestoreClick,
  onBack,
}) => {
  const { colors } = useKarbanTheme();

  return (
    <div
      className="fixed inset-0 z-40 flex flex-col overflow-y-auto"
      style={{ backgroundColor: 'var(--kb-bg)', color: 'var(--kb-on-bg)' }}
    >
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
        <h1 className="text-lg font-bold">کاربان حرفه‌ای (Pro)</h1>
      </header>

      <div className="w-full max-w-[760px] mx-auto p-4 space-y-3.5 pb-12">
        {/* Hero Banner */}
        <section
          className="p-5 text-white space-y-2.5 shadow-sm"
          style={{
            borderRadius: 'var(--kb-card-radius)',
            background: `linear-gradient(135deg, ${colors.heroGradientStart}, ${colors.heroGradientMid}, ${colors.heroGradientEnd})`,
          }}
        >
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-full bg-white/15 flex items-center justify-center shrink-0">
              {isProUnlocked ? (
                <BadgeCheck className="w-6 h-6" style={{ color: colors.proGold }} />
              ) : (
                <Award className="w-6 h-6" style={{ color: colors.proGold }} />
              )}
            </div>
            <div>
              <h2 className="text-lg font-bold">
                {isProUnlocked ? 'نسخه حرفه‌ای فعال است' : 'ارتقا به کاربان حرفه‌ای'}
              </h2>
              <p className="text-xs text-white/85">
                {isProUnlocked
                  ? 'تمامی ۱۳ قابلیت حرفه‌ای به‌صورت دائمی برای شما باز هستند.'
                  : 'پرداخت یک‌باره و دائمی از طریق کافه‌بازار • بدون اشتراک ماهانه'}
              </p>
            </div>
          </div>

          {isProUnlocked && entitlement.orderId.trim().length > 0 && (
            <div className="rounded-xl px-3 py-2 bg-white/12 text-xs text-white tabular-nums">
              شناسه سفارش: {entitlement.orderId}
            </div>
          )}
        </section>

        {/* Billing Actions & Config Status */}
        <section
          className="border shadow-xs p-4 space-y-3"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: 'var(--kb-card-radius)',
          }}
        >
          {!billingState.isConfigured && (
            <div
              className="rounded-xl p-3 flex items-start gap-2 text-xs leading-relaxed"
              style={{
                backgroundColor: 'var(--kb-secondary-container)',
                color: 'var(--kb-on-secondary-container)',
              }}
            >
              <Info className="w-4 h-4 shrink-0 mt-0.5" />
              <span>
                پرداخت درون‌برنامه‌ای کافه‌بازار (Poolakey) ویژه نسخه اندروید است و کلید RSA/شناسه محصول در نسخه وب پیکربندی نشده است.
              </span>
            </div>
          )}

          {billingState.statusMessage && (
            <div
              className="rounded-xl p-3 text-xs leading-relaxed"
              style={{
                backgroundColor: 'var(--kb-secondary-container)',
                color: 'var(--kb-on-secondary-container)',
              }}
            >
              {billingState.statusMessage}
            </div>
          )}

          {billingState.errorMessage && (
            <div
              className="rounded-xl p-3 text-xs leading-relaxed"
              style={{
                backgroundColor: 'var(--kb-error-container)',
                color: 'var(--kb-on-error-container)',
              }}
            >
              {billingState.errorMessage}
            </div>
          )}

          {!isProUnlocked && (
            <button
              type="button"
              disabled={billingState.isBusy}
              onClick={onPurchaseClick}
              className="w-full h-12 px-4 flex items-center justify-center gap-2 text-sm font-bold text-white cursor-pointer disabled:opacity-50"
              style={{
                backgroundColor: colors.proGold,
                borderRadius: 'var(--kb-button-radius)',
              }}
            >
              <ShoppingBag className="w-4 h-4 shrink-0" />
              <span>خرید دائمی از کافه‌بازار</span>
            </button>
          )}

          <button
            type="button"
            disabled={billingState.isBusy}
            onClick={onRestoreClick}
            className="w-full h-11 px-4 border flex items-center justify-center gap-2 text-sm font-semibold cursor-pointer disabled:opacity-50"
            style={{
              borderColor: 'var(--kb-outline)',
              color: 'var(--kb-primary)',
              borderRadius: 'var(--kb-button-radius)',
            }}
          >
            <RefreshCw className="w-4 h-4 shrink-0" />
            <span>بررسی و بازیابی خرید قبلی</span>
          </button>
        </section>

        <h3 className="text-base font-bold pt-1">امکانات نسخه حرفه‌ای (۱۳ قابلیت کامل)</h3>

        <div className="space-y-2.5">
          {PRO_FEATURES_LIST.map((item) => (
            <div
              key={item.feature}
              className="border shadow-xs p-3.5 flex items-center gap-3"
              style={{
                backgroundColor: 'var(--kb-surface)',
                borderColor: 'var(--kb-outline-variant)',
                borderRadius: 'var(--kb-card-radius)',
              }}
            >
              {isProUnlocked ? (
                <CheckCircle2
                  className="w-5 h-5 shrink-0"
                  style={{ color: colors.chartWork }}
                />
              ) : (
                <Award className="w-5 h-5 shrink-0" style={{ color: colors.proGold }} />
              )}
              <div>
                <p className="text-sm font-bold">{item.titleFa}</p>
                <p className="text-xs mt-0.5" style={{ color: 'var(--kb-on-surface-variant)' }}>
                  {item.descriptionFa}
                </p>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
