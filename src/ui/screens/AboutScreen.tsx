import React from 'react';
import {
  ArrowRight,
  AtSign,
  BadgeCheck,
  Camera,
  Mail,
  PlayCircle,
  User,
} from 'lucide-react';
import { PersianFormatters } from '../../domain/jalali/jalaliDate';
import { APP_VERSION_NAME } from '../../domain/model/models';

interface AboutScreenProps {
  onReplayIntro: () => void;
  onBack: () => void;
}

export const AboutScreen: React.FC<AboutScreenProps> = ({ onReplayIntro, onBack }) => {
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
        <h1 className="text-lg font-bold">درباره کاربان</h1>
      </header>

      <div className="w-full max-w-[760px] mx-auto p-4 space-y-4 pb-12">
        {/* Hero Card */}
        <section
          className="rounded-3xl p-6 text-white flex flex-col items-center text-center gap-2.5 shadow-sm"
          style={{
            background: 'linear-gradient(135deg, #071426 0%, #0F2744 45%, #163A5F 75%, #0D9488 100%)',
          }}
        >
          <div className="w-[92px] h-[92px] rounded-3xl p-2.5 bg-white/15">
            <img
              src="/images/karban-logo.jpg"
              alt="لوگوی کاربان"
              className="w-full h-full object-cover rounded-2xl"
            />
          </div>
          <h2 className="text-2xl font-bold">کاربان (Karban)</h2>
          <span className="px-3 py-1 rounded-[10px] bg-white/16 text-xs font-medium tabular-nums">
            نسخه {PersianFormatters.toPersianDigits(APP_VERSION_NAME)}
          </span>
          <p className="text-sm text-white/90 leading-relaxed max-w-md">
            ردیاب شخصی حضور و غیاب، محاسبه ساعات کاری، تقویم رسمی جلالی و اوقات شرعی با ذخیره‌سازی کاملاً آفلاین و امن روی دستگاه.
          </p>
        </section>

        {/* Developer Info Card */}
        <section
          className="border shadow-xs p-4.5 space-y-3.5"
          style={{
            backgroundColor: 'var(--kb-surface)',
            borderColor: 'var(--kb-outline-variant)',
            borderRadius: '20px',
          }}
        >
          <h3 className="text-base font-bold" style={{ color: 'var(--kb-primary)' }}>
            اطلاعات توسعه‌دهنده و ارتباط
          </h3>

          <InfoRow
            icon={<User className="w-5 h-5" />}
            label="توسعه‌دهنده"
            value="جابر وجدانی (Jaber Vojdani)"
          />
          <InfoRow
            icon={<AtSign className="w-5 h-5" />}
            label="ایمیل پشتیبانی"
            value="aliarshia90@gmail.com"
          />
          <InfoRow
            icon={<Camera className="w-5 h-5" />}
            label="اینستاگرام"
            value="@jaber.vojdanie"
          />
          <InfoRow
            icon={<BadgeCheck className="w-5 h-5" />}
            label="حریم خصوصی"
            value="۱۰۰٪ آفلاین — بدون نیاز به اینترنت و ثبت‌نام"
          />

          <div className="pt-1 space-y-2.5">
            <a
              href="mailto:aliarshia90@gmail.com?subject=%D9%BE%DB%8C%D8%B4%D9%86%D9%87%D8%A7%D8%AF%20%2F%20%D9%BE%D8%B4%D8%AA%DB%8C%D8%A8%D8%A7%D9%86%DB%8C%20%D8%A7%D9%BE%D9%84%DB%8C%DA%A9%DB%8C%D8%B4%D9%86%20%DA%A9%D8%A7%D8%B1%D8%A8%D8%A7%D9%86"
              className="w-full h-12 rounded-[14px] flex items-center justify-center gap-2 text-sm font-bold no-underline"
              style={{
                backgroundColor: 'var(--kb-primary)',
                color: 'var(--kb-on-primary)',
              }}
            >
              <Mail className="w-4 h-4 shrink-0" />
              <span>ارسال ایمیل به توسعه‌دهنده</span>
            </a>

            <a
              href="https://www.instagram.com/jaber.vojdanie/"
              target="_blank"
              rel="noopener noreferrer"
              className="w-full h-12 rounded-[14px] border flex items-center justify-center gap-2 text-sm font-semibold no-underline"
              style={{
                borderColor: 'var(--kb-outline)',
                color: 'var(--kb-primary)',
              }}
            >
              <Camera className="w-4 h-4 shrink-0" />
              <span>مشاهده صفحه اینستاگرام (@jaber.vojdanie)</span>
            </a>
          </div>
        </section>

        <button
          type="button"
          onClick={onReplayIntro}
          className="w-full h-12 rounded-[14px] border flex items-center justify-center gap-2 text-sm font-semibold cursor-pointer"
          style={{
            borderColor: 'var(--kb-outline)',
            color: 'var(--kb-primary)',
          }}
        >
          <PlayCircle className="w-4 h-4 shrink-0" />
          <span>نمایش مجدد انیمیشن معرفی برنامه</span>
        </button>
      </div>
    </div>
  );
};

const InfoRow: React.FC<{ icon: React.ReactNode; label: string; value: string }> = ({
  icon,
  label,
  value,
}) => (
  <div className="flex items-center gap-3">
    <span className="shrink-0" style={{ color: 'var(--kb-secondary)' }}>
      {icon}
    </span>
    <div>
      <span className="block text-xs" style={{ color: 'var(--kb-on-surface-variant)' }}>
        {label}
      </span>
      <span className="block text-sm font-semibold">{value}</span>
    </div>
  </div>
);
