import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';
import {
  AppearanceCornerStyle,
  AppThemeOption,
  CORNER_STYLE_META,
  ThemeMode,
} from '../../domain/model/models';

export interface KarbanColorTokens {
  primary: string;
  onPrimary: string;
  primaryContainer: string;
  onPrimaryContainer: string;
  secondary: string;
  onSecondary: string;
  secondaryContainer: string;
  onSecondaryContainer: string;
  tertiaryContainer: string;
  onTertiaryContainer: string;
  background: string;
  onBackground: string;
  surface: string;
  onSurface: string;
  surfaceVariant: string;
  onSurfaceVariant: string;
  outline: string;
  outlineVariant: string;
  error: string;
  errorContainer: string;
  onErrorContainer: string;
  heroGradientStart: string;
  heroGradientMid: string;
  heroGradientEnd: string;
  chartWork: string;
  chartOvertime: string;
  chartShortage: string;
  chartLateness: string;
  chartAbsence: string;
  chartLeave: string;
  chartMission: string;
  proGold: string;
  proGoldContainer: string;
  isDarkSurface: boolean;
}

export interface KarbanAppearanceConfig {
  cornerStyle: AppearanceCornerStyle;
  compactCards: boolean;
  cardCornerPx: number;
  buttonCornerPx: number;
  cardPaddingPx: number;
}

export const SEMANTIC_COLORS = {
  work: '#0D9488',
  overtime: '#0284C7',
  shortage: '#D97706',
  lateness: '#E11D48',
  absence: '#DC2626',
  leave: '#7C3AED',
  mission: '#0369A1',
  holiday: '#E11D48',
  proGold: '#D97706',
  proGoldLight: '#F59E0B',
};

function resolveTokens(
  themeOption: AppThemeOption,
  systemOrUserDark: boolean
): KarbanColorTokens {
  switch (themeOption) {
    case AppThemeOption.PRO_BLUE:
      return systemOrUserDark
        ? {
            primary: '#60A5FA',
            onPrimary: '#0A1D44',
            primaryContainer: '#1E3A8A',
            onPrimaryContainer: '#DBEAFE',
            secondary: '#38BDF8',
            onSecondary: '#0A1D44',
            secondaryContainer: '#0C4A6E',
            onSecondaryContainer: '#E0F2FE',
            tertiaryContainer: '#10347A',
            onTertiaryContainer: '#DBEAFE',
            background: '#071124',
            onBackground: '#E2E8F0',
            surface: '#0E1C36',
            onSurface: '#F8FAFC',
            surfaceVariant: '#172B4D',
            onSurfaceVariant: '#CBD5E1',
            outline: '#334155',
            outlineVariant: '#1E3354',
            error: '#F87171',
            errorContainer: '#7F1D1D',
            onErrorContainer: '#FEE2E2',
            heroGradientStart: '#0A1D44',
            heroGradientMid: '#155EEF',
            heroGradientEnd: '#0EA5E9',
            chartWork: '#155EEF',
            chartOvertime: '#0EA5E9',
            chartShortage: '#F59E0B',
            chartLateness: '#E11D48',
            chartAbsence: SEMANTIC_COLORS.absence,
            chartLeave: '#6366F1',
            chartMission: '#0D9488',
            proGold: '#F59E0B',
            proGoldContainer: '#451A03',
            isDarkSurface: true,
          }
        : {
            primary: '#155EEF',
            onPrimary: '#FFFFFF',
            primaryContainer: '#DBEAFE',
            onPrimaryContainer: '#0A1D44',
            secondary: '#0EA5E9',
            onSecondary: '#FFFFFF',
            secondaryContainer: '#E0F2FE',
            onSecondaryContainer: '#075985',
            tertiaryContainer: '#EFF6FF',
            onTertiaryContainer: '#0A1D44',
            background: '#F2F6FD',
            onBackground: '#0F172A',
            surface: '#FFFFFF',
            onSurface: '#0F172A',
            surfaceVariant: '#E8F0FC',
            onSurfaceVariant: '#334155',
            outline: '#BFDBFE',
            outlineVariant: '#DBEAFE',
            error: SEMANTIC_COLORS.absence,
            errorContainer: '#FEE2E2',
            onErrorContainer: '#7F1D1D',
            heroGradientStart: '#0A1D44',
            heroGradientMid: '#155EEF',
            heroGradientEnd: '#0EA5E9',
            chartWork: '#155EEF',
            chartOvertime: '#0EA5E9',
            chartShortage: '#F59E0B',
            chartLateness: '#E11D48',
            chartAbsence: SEMANTIC_COLORS.absence,
            chartLeave: '#6366F1',
            chartMission: '#0D9488',
            proGold: '#D97706',
            proGoldContainer: '#FEF3C7',
            isDarkSurface: false,
          };

    case AppThemeOption.PRO_MODERN_DARK:
      return {
        primary: '#22D3EE',
        onPrimary: '#090D16',
        primaryContainer: '#164E63',
        onPrimaryContainer: '#67E8F9',
        secondary: '#34D399',
        onSecondary: '#090D16',
        secondaryContainer: '#064E3B',
        onSecondaryContainer: '#A7F3D0',
        tertiaryContainer: '#451A03',
        onTertiaryContainer: '#FEF3C7',
        background: '#090D16',
        onBackground: '#F1F5F9',
        surface: '#111827',
        onSurface: '#F8FAFC',
        surfaceVariant: '#1A2234',
        onSurfaceVariant: '#CBD5E1',
        outline: '#243047',
        outlineVariant: '#1F2937',
        error: '#FB7185',
        errorContainer: '#881337',
        onErrorContainer: '#FFE4E6',
        heroGradientStart: '#090D16',
        heroGradientMid: '#132A42',
        heroGradientEnd: '#0E7490',
        chartWork: '#34D399',
        chartOvertime: '#22D3EE',
        chartShortage: '#FBBF24',
        chartLateness: '#FB7185',
        chartAbsence: '#F87171',
        chartLeave: '#C084FC',
        chartMission: '#38BDF8',
        proGold: '#F59E0B',
        proGoldContainer: '#451A03',
        isDarkSurface: true,
      };

    case AppThemeOption.PRO_ELEGANT_PURPLE:
      return systemOrUserDark
        ? {
            primary: '#A78BFA',
            onPrimary: '#230F42',
            primaryContainer: '#4C1D95',
            onPrimaryContainer: '#EDE9FE',
            secondary: '#F472B6',
            onSecondary: '#500724',
            secondaryContainer: '#831843',
            onSecondaryContainer: '#FCE7F3',
            tertiaryContainer: '#3B1A6E',
            onTertiaryContainer: '#EDE9FE',
            background: '#120824',
            onBackground: '#F3E8FF',
            surface: '#1B0F33',
            onSurface: '#FAF5FF',
            surfaceVariant: '#28184A',
            onSurfaceVariant: '#D8B4FE',
            outline: '#581C87',
            outlineVariant: '#3B1A6E',
            error: '#F87171',
            errorContainer: '#7F1D1D',
            onErrorContainer: '#FEE2E2',
            heroGradientStart: '#230F42',
            heroGradientMid: '#6D28D9',
            heroGradientEnd: '#DB2777',
            chartWork: '#7C3AED',
            chartOvertime: '#DB2777',
            chartShortage: '#D97706',
            chartLateness: '#BE123C',
            chartAbsence: SEMANTIC_COLORS.absence,
            chartLeave: '#0D9488',
            chartMission: '#2563EB',
            proGold: '#F59E0B',
            proGoldContainer: '#451A03',
            isDarkSurface: true,
          }
        : {
            primary: '#6D28D9',
            onPrimary: '#FFFFFF',
            primaryContainer: '#EDE9FE',
            onPrimaryContainer: '#230F42',
            secondary: '#DB2777',
            onSecondary: '#FFFFFF',
            secondaryContainer: '#FCE7F3',
            onSecondaryContainer: '#831843',
            tertiaryContainer: '#F7F4FF',
            onTertiaryContainer: '#230F42',
            background: '#F8F5FF',
            onBackground: '#1E1035',
            surface: '#FFFFFF',
            onSurface: '#1E1035',
            surfaceVariant: '#F1EBFE',
            onSurfaceVariant: '#4C3A6E',
            outline: '#D8B4FE',
            outlineVariant: '#E9D5FF',
            error: SEMANTIC_COLORS.absence,
            errorContainer: '#FEE2E2',
            onErrorContainer: '#7F1D1D',
            heroGradientStart: '#230F42',
            heroGradientMid: '#6D28D9',
            heroGradientEnd: '#DB2777',
            chartWork: '#7C3AED',
            chartOvertime: '#DB2777',
            chartShortage: '#D97706',
            chartLateness: '#BE123C',
            chartAbsence: SEMANTIC_COLORS.absence,
            chartLeave: '#0D9488',
            chartMission: '#2563EB',
            proGold: '#D97706',
            proGoldContainer: '#FEF3C7',
            isDarkSurface: false,
          };

    case AppThemeOption.CLASSIC_NAVY_TURQUOISE:
    default:
      return systemOrUserDark
        ? {
            primary: '#2DD4BF',
            onPrimary: '#071426',
            primaryContainer: '#163A5F',
            onPrimaryContainer: '#DCE6F2',
            secondary: '#14B8A6',
            onSecondary: '#071426',
            secondaryContainer: '#134E4A',
            onSecondaryContainer: '#CCFBF1',
            tertiaryContainer: '#1E3A5F',
            onTertiaryContainer: '#DCE6F2',
            background: '#08121E',
            onBackground: '#E2E8F0',
            surface: '#0F1E30',
            onSurface: '#F1F5F9',
            surfaceVariant: '#172A42',
            onSurfaceVariant: '#CBD5E1',
            outline: '#334155',
            outlineVariant: '#1E293B',
            error: '#F87171',
            errorContainer: '#7F1D1D',
            onErrorContainer: '#FEE2E2',
            heroGradientStart: '#071426',
            heroGradientMid: '#0F2744',
            heroGradientEnd: '#0D9488',
            chartWork: SEMANTIC_COLORS.work,
            chartOvertime: SEMANTIC_COLORS.overtime,
            chartShortage: SEMANTIC_COLORS.shortage,
            chartLateness: SEMANTIC_COLORS.lateness,
            chartAbsence: SEMANTIC_COLORS.absence,
            chartLeave: SEMANTIC_COLORS.leave,
            chartMission: SEMANTIC_COLORS.mission,
            proGold: '#F59E0B',
            proGoldContainer: '#451A03',
            isDarkSurface: true,
          }
        : {
            primary: '#0F2744',
            onPrimary: '#FFFFFF',
            primaryContainer: '#DCE6F2',
            onPrimaryContainer: '#071426',
            secondary: '#0D9488',
            onSecondary: '#FFFFFF',
            secondaryContainer: '#CCFBF1',
            onSecondaryContainer: '#0F766E',
            tertiaryContainer: '#F1F5FA',
            onTertiaryContainer: '#0F2744',
            background: '#F4F7FB',
            onBackground: '#0F172A',
            surface: '#FFFFFF',
            onSurface: '#0F172A',
            surfaceVariant: '#F1F5F9',
            onSurfaceVariant: '#334155',
            outline: '#CBD5E1',
            outlineVariant: '#E2E8F0',
            error: SEMANTIC_COLORS.absence,
            errorContainer: '#FEE2E2',
            onErrorContainer: '#7F1D1D',
            heroGradientStart: '#071426',
            heroGradientMid: '#0F2744',
            heroGradientEnd: '#0D9488',
            chartWork: SEMANTIC_COLORS.work,
            chartOvertime: SEMANTIC_COLORS.overtime,
            chartShortage: SEMANTIC_COLORS.shortage,
            chartLateness: SEMANTIC_COLORS.lateness,
            chartAbsence: SEMANTIC_COLORS.absence,
            chartLeave: SEMANTIC_COLORS.leave,
            chartMission: SEMANTIC_COLORS.mission,
            proGold: '#D97706',
            proGoldContainer: '#FEF3C7',
            isDarkSurface: false,
          };
  }
}

interface KarbanThemeContextValue {
  colors: KarbanColorTokens;
  appearance: KarbanAppearanceConfig;
  effectiveThemeOption: AppThemeOption;
}

const DEFAULT_TOKENS = resolveTokens(AppThemeOption.CLASSIC_NAVY_TURQUOISE, false);

const KarbanThemeContext = createContext<KarbanThemeContextValue>({
  colors: DEFAULT_TOKENS,
  appearance: {
    cornerStyle: AppearanceCornerStyle.ROUNDED,
    compactCards: false,
    cardCornerPx: 20,
    buttonCornerPx: 14,
    cardPaddingPx: 16,
  },
  effectiveThemeOption: AppThemeOption.CLASSIC_NAVY_TURQUOISE,
});

export const KarbanThemeProvider: React.FC<{
  themeMode: ThemeMode;
  appThemeOption: AppThemeOption;
  cornerStyle: AppearanceCornerStyle;
  compactCards: boolean;
  isProUnlocked: boolean;
  children: React.ReactNode;
}> = ({ themeMode, appThemeOption, cornerStyle, compactCards, isProUnlocked, children }) => {
  const [systemDark, setSystemDark] = useState<boolean>(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return false;
    return window.matchMedia('(prefers-color-scheme: dark)').matches;
  });

  useEffect(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return;
    const mql = window.matchMedia('(prefers-color-scheme: dark)');
    const handler = (e: MediaQueryListEvent) => setSystemDark(e.matches);
    mql.addEventListener('change', handler);
    return () => mql.removeEventListener('change', handler);
  }, []);

  const systemOrUserDark =
    themeMode === ThemeMode.SYSTEM ? systemDark : themeMode === ThemeMode.DARK;

  const effectiveThemeOption = isProUnlocked
    ? appThemeOption
    : AppThemeOption.CLASSIC_NAVY_TURQUOISE;
  const effectiveCornerStyle = isProUnlocked ? cornerStyle : AppearanceCornerStyle.ROUNDED;
  const effectiveCompactCards = isProUnlocked ? compactCards : false;

  const colors = useMemo(
    () => resolveTokens(effectiveThemeOption, systemOrUserDark),
    [effectiveThemeOption, systemOrUserDark]
  );

  const appearance = useMemo<KarbanAppearanceConfig>(() => {
    const meta = CORNER_STYLE_META[effectiveCornerStyle];
    return {
      cornerStyle: effectiveCornerStyle,
      compactCards: effectiveCompactCards,
      cardCornerPx: meta.cardCornerPx,
      buttonCornerPx: meta.buttonCornerPx,
      cardPaddingPx: effectiveCompactCards ? 12 : 16,
    };
  }, [effectiveCornerStyle, effectiveCompactCards]);

  useEffect(() => {
    const root = document.documentElement;
    root.classList.toggle('dark', colors.isDarkSurface);
    root.style.setProperty('--kb-primary', colors.primary);
    root.style.setProperty('--kb-on-primary', colors.onPrimary);
    root.style.setProperty('--kb-primary-container', colors.primaryContainer);
    root.style.setProperty('--kb-on-primary-container', colors.onPrimaryContainer);
    root.style.setProperty('--kb-secondary', colors.secondary);
    root.style.setProperty('--kb-on-secondary', colors.onSecondary);
    root.style.setProperty('--kb-secondary-container', colors.secondaryContainer);
    root.style.setProperty('--kb-on-secondary-container', colors.onSecondaryContainer);
    root.style.setProperty('--kb-tertiary-container', colors.tertiaryContainer);
    root.style.setProperty('--kb-on-tertiary-container', colors.onTertiaryContainer);
    root.style.setProperty('--kb-bg', colors.background);
    root.style.setProperty('--kb-on-bg', colors.onBackground);
    root.style.setProperty('--kb-surface', colors.surface);
    root.style.setProperty('--kb-on-surface', colors.onSurface);
    root.style.setProperty('--kb-surface-variant', colors.surfaceVariant);
    root.style.setProperty('--kb-on-surface-variant', colors.onSurfaceVariant);
    root.style.setProperty('--kb-outline', colors.outline);
    root.style.setProperty('--kb-outline-variant', colors.outlineVariant);
    root.style.setProperty('--kb-error', colors.error);
    root.style.setProperty('--kb-error-container', colors.errorContainer);
    root.style.setProperty('--kb-on-error-container', colors.onErrorContainer);
    root.style.setProperty('--kb-hero-start', colors.heroGradientStart);
    root.style.setProperty('--kb-hero-mid', colors.heroGradientMid);
    root.style.setProperty('--kb-hero-end', colors.heroGradientEnd);
    root.style.setProperty('--kb-chart-work', colors.chartWork);
    root.style.setProperty('--kb-chart-overtime', colors.chartOvertime);
    root.style.setProperty('--kb-chart-shortage', colors.chartShortage);
    root.style.setProperty('--kb-chart-lateness', colors.chartLateness);
    root.style.setProperty('--kb-chart-absence', colors.chartAbsence);
    root.style.setProperty('--kb-chart-leave', colors.chartLeave);
    root.style.setProperty('--kb-chart-mission', colors.chartMission);
    root.style.setProperty('--kb-pro-gold', colors.proGold);
    root.style.setProperty('--kb-pro-gold-container', colors.proGoldContainer);
    root.style.setProperty('--kb-card-radius', `${appearance.cardCornerPx}px`);
    root.style.setProperty('--kb-button-radius', `${appearance.buttonCornerPx}px`);
    root.style.setProperty('--kb-card-padding', `${appearance.cardPaddingPx}px`);
  }, [colors, appearance]);

  return (
    <KarbanThemeContext.Provider value={{ colors, appearance, effectiveThemeOption }}>
      {children}
    </KarbanThemeContext.Provider>
  );
};

export function useKarbanTheme(): KarbanThemeContextValue {
  return useContext(KarbanThemeContext);
}
