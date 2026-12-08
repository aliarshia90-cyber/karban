import React from 'react';
import { Award, Lock } from 'lucide-react';
import { PersianFormatters } from '../../domain/jalali/jalaliDate';
import { useKarbanTheme } from '../theme/karbanTheme';

export const ProBadgeChip: React.FC<{ label?: string }> = ({ label = 'نسخه حرفه‌ای' }) => {
  const { colors } = useKarbanTheme();
  return (
    <span
      className="inline-flex items-center gap-1 px-2 py-0.5 rounded-lg text-[11px] font-bold whitespace-nowrap shrink-0"
      style={{ backgroundColor: colors.proGoldContainer, color: colors.proGold }}
    >
      <Award className="w-3.5 h-3.5" />
      <span>{label}</span>
    </span>
  );
};

export const ProFeatureLockedCard: React.FC<{
  title: string;
  description: string;
  onUpgradeClick: () => void;
}> = ({ title, description, onUpgradeClick }) => {
  const { colors } = useKarbanTheme();
  return (
    <div
      onClick={onUpgradeClick}
      role="button"
      tabIndex={0}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          onUpgradeClick();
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
      <div className="flex items-center gap-3">
        <div
          className="w-10 h-10 rounded-full flex items-center justify-center shrink-0"
          style={{ backgroundColor: colors.proGoldContainer, color: colors.proGold }}
        >
          <Lock className="w-5 h-5" />
        </div>
        <div className="flex-1 min-w-0">
          <div className="flex items-center gap-1.5 flex-wrap">
            <span className="text-sm font-bold" style={{ color: 'var(--kb-on-surface)' }}>
              {title}
            </span>
            <ProBadgeChip label="Pro" />
          </div>
          <p className="mt-0.5 text-xs leading-relaxed" style={{ color: 'var(--kb-on-surface-variant)' }}>
            {description}
          </p>
        </div>
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            onUpgradeClick();
          }}
          className="px-3.5 py-2 text-xs font-bold text-white whitespace-nowrap shrink-0 cursor-pointer"
          style={{
            backgroundColor: colors.proGold,
            borderRadius: 'var(--kb-button-radius)',
          }}
        >
          ارتقا
        </button>
      </div>
    </div>
  );
};

export interface ChartBarEntry {
  label: string;
  primaryMinutes: number;
  secondaryMinutes?: number;
}

export const WorkTrendBarChart: React.FC<{
  entries: ChartBarEntry[];
  primaryColor: string;
  secondaryColor: string;
  primaryLegend: string;
  secondaryLegend: string;
}> = ({ entries, primaryColor, secondaryColor, primaryLegend, secondaryLegend }) => {
  const maxVal = Math.max(
    60,
    ...entries.map((e) => e.primaryMinutes + (e.secondaryMinutes ?? 0))
  );

  const showEvery = entries.length > 20 ? 5 : entries.length > 10 ? 2 : 1;

  return (
    <div className="w-full space-y-2.5">
      <div className="flex items-center gap-4 flex-wrap">
        <div className="flex items-center gap-1.5">
          <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: primaryColor }} />
          <span className="text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
            {primaryLegend}
          </span>
        </div>
        <div className="flex items-center gap-1.5">
          <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: secondaryColor }} />
          <span className="text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
            {secondaryLegend}
          </span>
        </div>
      </div>

      {entries.length === 0 ? (
        <p className="text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
          داده‌ای برای رسم نمودار در این بازه وجود ندارد.
        </p>
      ) : (
        <>
          <div className="w-full h-28 flex items-end gap-1 pt-2">
            {entries.map((entry, idx) => {
              const pPct = Math.min(100, Math.max(0, (entry.primaryMinutes / maxVal) * 100));
              const sPct = Math.min(
                100 - pPct,
                Math.max(0, ((entry.secondaryMinutes ?? 0) / maxVal) * 100)
              );
              const titleText = `${PersianFormatters.toPersianDigits(entry.label)} — ${primaryLegend}: ${PersianFormatters.formatDurationCompact(entry.primaryMinutes)}${
                (entry.secondaryMinutes ?? 0) > 0
                  ? ` | ${secondaryLegend}: ${PersianFormatters.formatDurationCompact(entry.secondaryMinutes ?? 0)}`
                  : ''
              }`;
              return (
                <div
                  key={`${entry.label}-${idx}`}
                  title={titleText}
                  className="flex-1 h-full rounded-md relative overflow-hidden flex flex-col justify-end"
                  style={{ backgroundColor: 'var(--kb-surface-variant)' }}
                >
                  {sPct > 0 && (
                    <div
                      className="w-full transition-all duration-300"
                      style={{ height: `${sPct}%`, backgroundColor: secondaryColor }}
                    />
                  )}
                  {pPct > 0 && (
                    <div
                      className="w-full transition-all duration-300"
                      style={{ height: `${pPct}%`, backgroundColor: primaryColor }}
                    />
                  )}
                </div>
              );
            })}
          </div>
          <div className="flex items-center justify-between text-[11px] tabular-nums">
            {entries.map((entry, idx) =>
              idx % showEvery === 0 || idx === entries.length - 1 ? (
                <span key={`${entry.label}-${idx}`} style={{ color: 'var(--kb-on-surface-variant)' }}>
                  {PersianFormatters.toPersianDigits(entry.label)}
                </span>
              ) : null
            )}
          </div>
        </>
      )}
    </div>
  );
};
