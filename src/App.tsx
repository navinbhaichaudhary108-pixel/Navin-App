import { useState } from 'react';
import { BookOpen, Moon, Network, Shield, Sun, Target } from 'lucide-react';

type Lang = 'gu' | 'hi' | 'en';

const COPY: Record<Lang, { title: string; subtitle: string; badge: string; notice: string }> = {
  gu: {
    title: 'Navin App',
    subtitle: 'ગુજરાત સરકારી પરીક્ષાઓ અને UPSC માટે મલ્ટિ-એજન્ટ પ્લેટફોર્મ',
    badge: 'ફેઝ ૧ • ફ્રન્ટએન્ડ તૈયાર',
    notice: 'API જોડાયેલ નથી / ફેઝ ૨ માટે તૈયાર (---)',
  },
  hi: {
    title: 'Navin App',
    subtitle: 'गुजरात सरकारी परीक्षाएं और UPSC हेतु मल्टी-एजेंट प्लेटफ़ॉर्म',
    badge: 'फ़ेज़ 1 • फ़्रंटएंड तैयार',
    notice: 'API कनेक्ट नहीं / फ़ेज़ 2 हेतु तैयार (---)',
  },
  en: {
    title: 'Navin App',
    subtitle: 'Multi-Agent platform for Gujarat Government Exams & UPSC',
    badge: 'Phase 1 • Frontend Ready',
    notice: 'API Not Connected / Ready for Phase 2 Integration (---)',
  },
};

export default function App() {
  const [lang, setLang] = useState<Lang>('gu');
  const [dark, setDark] = useState(false);
  const t = COPY[lang];

  return (
    <div className={dark ? 'dark' : ''}>
      <div className="min-h-screen bg-[#F8FAFC] text-[#0A192F] dark:bg-[#0A192F] dark:text-[#F8FAFC]">
        <header className="sticky top-0 z-10 flex items-center justify-between border-b border-slate-200 bg-white px-4 py-3 dark:border-slate-700 dark:bg-[#112240]">
          <div className="flex items-center gap-2 font-bold">
            <span className="inline-flex h-8 w-8 items-center justify-center rounded-lg bg-[#0A192F] text-[#D4AF37]">
              <BookOpen className="h-4 w-4" />
            </span>
            <span>{t.title}</span>
          </div>
          <div className="flex items-center gap-2">
            <div className="flex overflow-hidden rounded-lg border border-[#D4AF37]/60 text-xs font-semibold">
              {(['gu', 'hi', 'en'] as Lang[]).map((code) => (
                <button
                  key={code}
                  type="button"
                  onClick={() => setLang(code)}
                  className={`px-2.5 py-1.5 ${
                    lang === code
                      ? 'bg-[#D4AF37] text-[#0A192F]'
                      : 'bg-transparent text-slate-600 dark:text-slate-200'
                  }`}
                >
                  {code === 'gu' ? 'ગુ' : code === 'hi' ? 'हि' : 'EN'}
                </button>
              ))}
            </div>
            <button
              type="button"
              onClick={() => setDark((d) => !d)}
              className="rounded-lg border border-slate-300 p-2 dark:border-slate-600"
              aria-label="Toggle theme"
            >
              {dark ? <Sun className="h-4 w-4 text-[#EAB308]" /> : <Moon className="h-4 w-4" />}
            </button>
          </div>
        </header>

        <main className="mx-auto max-w-2xl space-y-4 p-4">
          <section className="rounded-2xl border border-[#D4AF37]/60 bg-[#0A192F] p-5 text-white">
            <span className="inline-block rounded-full bg-[#D4AF37]/20 px-3 py-1 text-xs font-semibold text-[#D4AF37]">
              {t.badge}
            </span>
            <h1 className="mt-3 text-2xl font-bold">{t.title}</h1>
            <p className="mt-1 text-sm text-slate-200">{t.subtitle}</p>
          </section>

          <section className="grid grid-cols-2 gap-3">
            <div className="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-700 dark:bg-[#112240]">
              <Target className="h-5 w-5 text-[#D4AF37]" />
              <div className="mt-2 text-lg font-bold">12</div>
              <div className="text-xs text-slate-500 dark:text-slate-300">Modules</div>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-700 dark:bg-[#112240]">
              <Network className="h-5 w-5 text-[#D4AF37]" />
              <div className="mt-2 text-lg font-bold">1 + 10</div>
              <div className="text-xs text-slate-500 dark:text-slate-300">Agents</div>
            </div>
          </section>

          <section className="flex items-start gap-3 rounded-xl border border-[#D4AF37]/50 bg-amber-50 p-4 text-sm dark:bg-[#2C230C]">
            <Shield className="mt-0.5 h-5 w-5 shrink-0 text-[#D4AF37]" />
            <span>{t.notice}</span>
          </section>
        </main>
      </div>
    </div>
  );
}
