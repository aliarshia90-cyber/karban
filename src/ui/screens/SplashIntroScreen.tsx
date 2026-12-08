import React, { useEffect, useState } from 'react';

interface SplashIntroScreenProps {
  autoAdvanceOnFirstLaunch: boolean;
  onContinue: () => void;
}

export const SplashIntroScreen: React.FC<SplashIntroScreenProps> = ({
  autoAdvanceOnFirstLaunch,
  onContinue,
}) => {
  const [appeared, setAppeared] = useState(false);

  useEffect(() => {
    const t0 = window.setTimeout(() => setAppeared(true), 40);
    let tAdvance: number | undefined;
    if (autoAdvanceOnFirstLaunch) {
      tAdvance = window.setTimeout(() => {
        onContinue();
      }, 3200);
    }
    return () => {
      window.clearTimeout(t0);
      if (tAdvance !== undefined) window.clearTimeout(tAdvance);
    };
  }, [autoAdvanceOnFirstLaunch, onContinue]);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-6 overflow-y-auto"
      style={{
        background: 'linear-gradient(180deg, #071426 0%, #0F2744 52%, #163A5F 100%)',
        color: '#FFFFFF',
      }}
    >
      <style>{`
        @keyframes karban-minute-spin {
          from { transform: rotate(0deg); }
          to { transform: rotate(360deg); }
        }
        @keyframes karban-hour-spin {
          from { transform: rotate(300deg); }
          to { transform: rotate(660deg); }
        }
      `}</style>

      <div className="w-full max-w-[460px] flex flex-col items-center text-center">
        {/* Logo Card */}
        <div
          className="w-[124px] h-[124px] rounded-[32px] p-3.5 transition-all duration-700 ease-out"
          style={{
            backgroundColor: 'rgba(255, 255, 255, 0.08)',
            transform: appeared ? 'scale(1)' : 'scale(0.78)',
            opacity: appeared ? 1 : 0,
          }}
        >
          <img
            src="/images/karban-logo.jpg"
            alt="لوگوی کاربان"
            className="w-full h-full object-cover rounded-[22px]"
          />
        </div>

        {/* Animated Analog Clock */}
        <div
          className="mt-6 w-[88px] h-[88px] transition-opacity duration-700"
          style={{ opacity: appeared ? 1 : 0 }}
        >
          <svg viewBox="0 0 88 88" className="w-full h-full" aria-hidden="true">
            <circle cx="44" cy="44" r="39" fill="rgba(20, 184, 166, 0.16)" />
            <circle cx="44" cy="44" r="39" fill="none" stroke="#2DD4BF" strokeWidth="2.5" />

            {Array.from({ length: 12 }, (_, i) => {
              const rad = ((i * 30 - 90) * Math.PI) / 180;
              const outer = 35;
              const inner = i % 3 === 0 ? 29 : 32;
              return (
                <line
                  key={i}
                  x1={44 + Math.cos(rad) * inner}
                  y1={44 + Math.sin(rad) * inner}
                  x2={44 + Math.cos(rad) * outer}
                  y2={44 + Math.sin(rad) * outer}
                  stroke={i % 3 === 0 ? 'rgba(255,255,255,0.9)' : 'rgba(255,255,255,0.45)'}
                  strokeWidth={i % 3 === 0 ? 2 : 1.2}
                  strokeLinecap="round"
                />
              );
            })}

            <g
              style={{
                transformOrigin: '44px 44px',
                animation: 'karban-hour-spin 36s linear infinite',
              }}
            >
              <line
                x1="44"
                y1="44"
                x2="44"
                y2="25"
                stroke="#FFFFFF"
                strokeWidth="3.5"
                strokeLinecap="round"
              />
            </g>

            <g
              style={{
                transformOrigin: '44px 44px',
                animation: 'karban-minute-spin 6s linear infinite',
              }}
            >
              <line
                x1="44"
                y1="44"
                x2="44"
                y2="16"
                stroke="#2DD4BF"
                strokeWidth="2.5"
                strokeLinecap="round"
              />
            </g>

            <circle cx="44" cy="44" r="3.5" fill="#FFFFFF" />
          </svg>
        </div>

        {/* Title & Subtitle */}
        <div
          className="mt-6 w-full flex flex-col items-center transition-all duration-700 delay-150"
          style={{
            opacity: appeared ? 1 : 0,
            transform: appeared ? 'translateY(0)' : 'translateY(16px)',
          }}
        >
          <h1 className="text-4xl font-bold tracking-tight text-white">کاربان</h1>

          <p className="mt-2.5 text-base leading-relaxed text-white/85">
            دستیار شخصی مدیریت حضور، ساعات کاری، تقویم شمسی و اوقات شرعی
          </p>

          <div
            className="mt-3 px-3.5 py-1.5 rounded-full text-xs font-medium"
            style={{ backgroundColor: 'rgba(255, 255, 255, 0.1)', color: '#2DD4BF' }}
          >
            کاملاً آفلاین و خصوصی روی دستگاه شما
          </div>

          <p className="mt-3 text-xs text-white/75">سازنده: جابر وجدانی</p>

          <button
            type="button"
            onClick={onContinue}
            className="mt-7 w-full h-[52px] rounded-2xl text-base font-bold cursor-pointer transition hover:opacity-95 active:scale-[0.99]"
            style={{ backgroundColor: '#14B8A6', color: '#071426' }}
          >
            ورود به کاربان
          </button>
        </div>
      </div>
    </div>
  );
};
