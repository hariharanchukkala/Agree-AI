import { useEffect, useState } from 'react';
import {
  Camera,
  ChevronRight,
  FilePlus2,
  FileText,
  Fingerprint,
  FolderLock,
  Home,
  Languages,
  Moon,
  ShieldCheck,
  Sun,
} from 'lucide-react';
import { AgreementDetailView } from './components/AgreementDetailView';
import { CreateView } from './components/CreateView';
import { ScannerView } from './components/ScannerView';
import { VaultView } from './components/VaultView';
import {
  AGREEMENT_TEMPLATES,
  getCategoryTitle,
  INITIAL_SEED_AGREEMENTS,
} from './lib/templates';
import {
  SUPPORTED_LANGUAGES,
  type AgreementCategory,
  type AgreementRecord,
  type LanguageCode,
} from './types/agreement';

type TabRoute = 'HOME' | 'CREATE' | 'SCAN' | 'VAULT' | 'DETAIL';

const STORAGE_AGREEMENTS_KEY = 'agreeai_agreements_v1';
const STORAGE_LANG_KEY = 'agreeai_preferred_lang_v1';
const STORAGE_THEME_KEY = 'agreeai_theme_v1';

function loadInitialAgreements(): AgreementRecord[] {
  try {
    const raw = localStorage.getItem(STORAGE_AGREEMENTS_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as AgreementRecord[];
      if (Array.isArray(parsed) && parsed.length > 0) return parsed;
    }
  } catch {
    // Fallback to seed data
  }
  return INITIAL_SEED_AGREEMENTS;
}

function loadInitialLanguage(): LanguageCode {
  try {
    const raw = localStorage.getItem(STORAGE_LANG_KEY) as LanguageCode | null;
    if (raw && SUPPORTED_LANGUAGES.some((l) => l.code === raw)) return raw;
  } catch {
    // Ignore
  }
  return 'hi';
}

function loadInitialDarkTheme(): boolean {
  try {
    const raw = localStorage.getItem(STORAGE_THEME_KEY);
    if (raw === 'dark') return true;
    if (raw === 'light') return false;
  } catch {
    // Ignore
  }
  return false;
}

export default function App() {
  const [agreements, setAgreements] = useState<AgreementRecord[]>(loadInitialAgreements);
  const [preferredLanguage, setPreferredLanguage] =
    useState<LanguageCode>(loadInitialLanguage);
  const [isDark, setIsDark] = useState<boolean>(loadInitialDarkTheme);
  const [activeTab, setActiveTab] = useState<TabRoute>('HOME');
  const [selectedAgreementId, setSelectedAgreementId] = useState<string | null>(null);
  const [createPresetCategory, setCreatePresetCategory] =
    useState<AgreementCategory>('HOUSE_RENTAL');

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_AGREEMENTS_KEY, JSON.stringify(agreements));
    } catch {
      // Ignore storage quota errors
    }
  }, [agreements]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_LANG_KEY, preferredLanguage);
    } catch {
      // Ignore
    }
  }, [preferredLanguage]);

  useEffect(() => {
    const root = document.documentElement;
    if (isDark) {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
    try {
      localStorage.setItem(STORAGE_THEME_KEY, isDark ? 'dark' : 'light');
    } catch {
      // Ignore
    }
  }, [isDark]);

  const selectedAgreement =
    agreements.find((a) => a.id === selectedAgreementId) || null;

  function handleSaveNewAgreement(record: AgreementRecord) {
    setAgreements((prev) => [record, ...prev]);
    setSelectedAgreementId(record.id);
    setActiveTab('DETAIL');
  }

  function handleUpdateAgreement(updated: AgreementRecord) {
    setAgreements((prev) =>
      prev.map((item) => (item.id === updated.id ? updated : item))
    );
  }

  function handleDeleteAgreement(id: string) {
    setAgreements((prev) => prev.filter((item) => item.id !== id));
    if (selectedAgreementId === id) {
      setSelectedAgreementId(null);
      setActiveTab('VAULT');
    }
  }

  function openTemplateCreator(category: AgreementCategory) {
    setCreatePresetCategory(category);
    setActiveTab('CREATE');
  }

  function openAgreementDetail(id: string) {
    setSelectedAgreementId(id);
    setActiveTab('DETAIL');
  }

  const navItems: { id: Exclude<TabRoute, 'DETAIL'>; label: string }[] = [
    { id: 'HOME', label: 'Overview' },
    { id: 'CREATE', label: 'Create' },
    { id: 'SCAN', label: 'Scan Paper' },
    { id: 'VAULT', label: 'Vault' },
  ];

  const signedCount = agreements.filter((a) => a.status === 'SIGNED').length;

  return (
    <div className="min-h-screen bg-[#FAF9F6] text-slate-900 pb-24 md:pb-12 dark:bg-[#0E141B] dark:text-slate-100">
      {/* 3-Zone Top Bar */}
      <header className="sticky top-0 z-30 border-b border-slate-200/80 bg-[#FAF9F6]/95 backdrop-blur-sm dark:border-slate-800 dark:bg-[#0E141B]/95">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-4 px-4 sm:px-6">
          {/* Left: Brand Wordmark */}
          <button
            type="button"
            onClick={() => setActiveTab('HOME')}
            className="flex items-center gap-2.5 text-left"
          >
            <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-indigo-900 text-white dark:bg-indigo-600">
              <Fingerprint className="h-5 w-5" />
            </span>
            <span className="text-lg font-bold tracking-tight text-slate-900 dark:text-slate-100">
              AgreeAI
            </span>
          </button>

          {/* Center: 4 Nav Links (Desktop) */}
          <nav
            aria-label="Primary navigation"
            className="hidden items-center gap-1 md:flex"
          >
            {navItems.map((item) => {
              const isCurrent =
                activeTab === item.id ||
                (activeTab === 'DETAIL' && item.id === 'VAULT');
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setActiveTab(item.id)}
                  className={`whitespace-nowrap rounded-lg px-3.5 py-2 text-sm font-medium transition-colors ${
                    isCurrent
                      ? 'bg-indigo-900/10 text-indigo-950 dark:bg-indigo-500/20 dark:text-indigo-200'
                      : 'text-slate-600 hover:bg-slate-200/60 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100'
                  }`}
                >
                  {item.label}
                </button>
              );
            })}
          </nav>

          {/* Right: Single Primary CTA */}
          <button
            type="button"
            onClick={() => openTemplateCreator('HOUSE_RENTAL')}
            className="inline-flex min-h-[40px] shrink-0 items-center gap-1.5 whitespace-nowrap rounded-lg bg-indigo-900 px-3.5 text-sm font-semibold text-white transition-colors hover:bg-indigo-800 dark:bg-indigo-600 dark:hover:bg-indigo-500"
          >
            <FilePlus2 className="h-4 w-4" />
            <span>New Agreement</span>
          </button>
        </div>
      </header>

      {/* Secondary Workspace Preferences Strip (Comprehension Language + Theme Toggle) */}
      <div className="border-b border-slate-200/70 bg-white/70 dark:border-slate-800/80 dark:bg-slate-900/50">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-2.5 sm:px-6">
          <div className="flex items-center gap-2 text-xs text-slate-600 dark:text-slate-300">
            <Languages className="h-3.5 w-3.5 text-indigo-800 dark:text-indigo-300" />
            <span className="font-medium">Comprehension Language:</span>
            <select
              aria-label="Preferred comprehension language"
              value={preferredLanguage}
              onChange={(e) => setPreferredLanguage(e.target.value as LanguageCode)}
              className="min-h-[32px] rounded-md border border-slate-300 bg-white px-2 text-xs font-medium text-slate-900 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100"
            >
              {SUPPORTED_LANGUAGES.map((lang) => (
                <option key={lang.code} value={lang.code}>
                  {lang.nativeName} ({lang.englishName})
                </option>
              ))}
            </select>
          </div>

          <button
            type="button"
            onClick={() => setIsDark((d) => !d)}
            aria-label={isDark ? 'Switch to light mode' : 'Switch to dark mode'}
            className="inline-flex min-h-[32px] items-center gap-1.5 rounded-md border border-slate-300 bg-white px-2.5 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800"
          >
            {isDark ? (
              <>
                <Sun className="h-3.5 w-3.5 text-amber-400" />
                <span>Light</span>
              </>
            ) : (
              <>
                <Moon className="h-3.5 w-3.5 text-indigo-900" />
                <span>Dark</span>
              </>
            )}
          </button>
        </div>
      </div>

      {/* Main Content */}
      <main className="mx-auto max-w-6xl px-4 py-6 sm:px-6 sm:py-8">
        {activeTab === 'HOME' && (
          <div className="space-y-8">
            {/* Hero */}
            <section className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8 dark:border-slate-800 dark:bg-slate-900">
              <div className="max-w-2xl">
                <p className="text-xs font-semibold uppercase tracking-wider text-amber-700 dark:text-amber-400">
                  Everyday Indian Legal Clarity · Offline &amp; Multilingual
                </p>
                <h1 className="mt-2 text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl dark:text-slate-100">
                  Create, review, translate, and seal agreements in minutes.
                </h1>
                <p className="mt-2.5 text-sm leading-relaxed text-slate-600 dark:text-slate-300">
                  Draft rental leases, device or vehicle sales, and freelance contracts by template or voice. Spot missing protections in Hindi, Tamil, Telugu, or Bengali before verifying with Aadhaar eSign and your phone&apos;s biometric sensor.
                </p>

                <div className="mt-5 flex flex-wrap gap-3">
                  <button
                    type="button"
                    onClick={() => openTemplateCreator('HOUSE_RENTAL')}
                    className="inline-flex min-h-[46px] items-center gap-2 rounded-lg bg-indigo-900 px-5 text-sm font-semibold text-white hover:bg-indigo-800 dark:bg-indigo-600 dark:hover:bg-indigo-500"
                  >
                    <FilePlus2 className="h-4 w-4" />
                    Draft or Speak Terms
                  </button>
                  <button
                    type="button"
                    onClick={() => setActiveTab('SCAN')}
                    className="inline-flex min-h-[46px] items-center gap-2 rounded-lg border border-slate-300 bg-white px-5 text-sm font-semibold text-slate-800 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100 dark:hover:bg-slate-700"
                  >
                    <Camera className="h-4 w-4 text-indigo-800 dark:text-indigo-300" />
                    Scan Paper Contract
                  </button>
                </div>
              </div>

              <div className="mt-6 flex flex-wrap gap-x-6 gap-y-2 border-t border-slate-100 pt-4 text-xs text-slate-600 dark:border-slate-800 dark:text-slate-400">
                <span>
                  <strong className="font-mono-num text-slate-900 dark:text-slate-100">
                    {agreements.length}
                  </strong>{' '}
                  Agreements Stored Offline
                </span>
                <span>
                  <strong className="font-mono-num text-emerald-700 dark:text-emerald-400">
                    {signedCount}
                  </strong>{' '}
                  Biometrically Sealed
                </span>
                <span>
                  <strong className="font-mono-num text-slate-900 dark:text-slate-100">
                    7
                  </strong>{' '}
                  Indian Languages Supported
                </span>
              </div>
            </section>

            {/* Quick Indian Templates */}
            <section className="space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
                  Everyday Indian Templates
                </h2>
                <button
                  type="button"
                  onClick={() => openTemplateCreator('HOUSE_RENTAL')}
                  className="text-xs font-semibold text-indigo-800 hover:underline dark:text-indigo-300"
                >
                  Open Builder
                </button>
              </div>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
                {AGREEMENT_TEMPLATES.map((tpl) => (
                  <button
                    key={tpl.category}
                    type="button"
                    onClick={() => openTemplateCreator(tpl.category)}
                    className="group flex min-h-[96px] flex-col justify-between rounded-xl border border-slate-200 bg-white p-4 text-left transition-colors hover:border-indigo-700 dark:border-slate-800 dark:bg-slate-900 dark:hover:border-indigo-400"
                  >
                    <div>
                      <div className="flex items-center justify-between gap-2">
                        <h3 className="text-sm font-semibold text-slate-900 group-hover:text-indigo-900 dark:text-slate-100 dark:group-hover:text-indigo-300">
                          {tpl.title}
                        </h3>
                        <ChevronRight className="h-4 w-4 text-slate-400 group-hover:text-indigo-700 dark:group-hover:text-indigo-300" />
                      </div>
                      <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
                        {tpl.subtitle}
                      </p>
                    </div>
                  </button>
                ))}
              </div>
            </section>

            {/* Recent Agreements */}
            <section className="space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
                  Recent Agreements
                </h2>
                <button
                  type="button"
                  onClick={() => setActiveTab('VAULT')}
                  className="text-xs font-semibold text-indigo-800 hover:underline dark:text-indigo-300"
                >
                  View All in Vault
                </button>
              </div>

              <div className="divide-y divide-slate-200 overflow-hidden rounded-xl border border-slate-200 bg-white dark:divide-slate-800 dark:border-slate-800 dark:bg-slate-900">
                {agreements.slice(0, 4).map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => openAgreementDetail(item.id)}
                    className="flex w-full items-center justify-between gap-4 p-4 text-left transition-colors hover:bg-slate-50 sm:px-5 dark:hover:bg-slate-800/60"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
                        <span className="font-medium text-indigo-900 dark:text-indigo-300">
                          {getCategoryTitle(item.category)}
                        </span>
                        <span>·</span>
                        <span>{item.locationCity || 'India'}</span>
                        {item.amountInr && (
                          <>
                            <span>·</span>
                            <span className="font-mono-num font-medium text-slate-700 dark:text-slate-200">
                              ₹{item.amountInr}
                            </span>
                          </>
                        )}
                        <span>·</span>
                        {item.status === 'SIGNED' ? (
                          <span className="inline-flex items-center gap-1 font-semibold text-emerald-700 dark:text-emerald-400">
                            <ShieldCheck className="h-3.5 w-3.5" />
                            Signed &amp; Sealed
                          </span>
                        ) : (
                          <span className="font-medium text-amber-700 dark:text-amber-400">
                            Needs Review / Sign
                          </span>
                        )}
                      </div>
                      <h3 className="mt-1 truncate text-sm font-semibold text-slate-900 dark:text-slate-100">
                        {item.title}
                      </h3>
                      <p className="mt-0.5 truncate text-xs text-slate-500 dark:text-slate-400">
                        {item.partyAName} &amp; {item.partyBName}
                      </p>
                    </div>
                    <ChevronRight className="h-4 w-4 shrink-0 text-slate-400" />
                  </button>
                ))}
              </div>
            </section>
          </div>
        )}

        {activeTab === 'CREATE' && (
          <CreateView
            preferredLanguage={preferredLanguage}
            initialCategory={createPresetCategory}
            onAgreementCreated={handleSaveNewAgreement}
          />
        )}

        {activeTab === 'SCAN' && (
          <ScannerView
            preferredLanguage={preferredLanguage}
            onAgreementSaved={handleSaveNewAgreement}
          />
        )}

        {activeTab === 'VAULT' && (
          <VaultView
            agreements={agreements}
            onOpenAgreement={openAgreementDetail}
            onDeleteAgreement={handleDeleteAgreement}
          />
        )}

        {activeTab === 'DETAIL' && selectedAgreement && (
          <AgreementDetailView
            agreement={selectedAgreement}
            preferredLanguage={preferredLanguage}
            onUpdateAgreement={handleUpdateAgreement}
            onBack={() => setActiveTab('VAULT')}
          />
        )}
      </main>

      {/* Mobile Bottom Navigation Bar */}
      <nav
        aria-label="Mobile navigation"
        className="fixed inset-x-0 bottom-0 z-30 grid h-16 grid-cols-4 border-t border-slate-200 bg-white/95 backdrop-blur-sm md:hidden dark:border-slate-800 dark:bg-slate-900/95"
      >
        {(
          [
            { id: 'HOME', label: 'Overview', Icon: Home },
            { id: 'CREATE', label: 'Create', Icon: FileText },
            { id: 'SCAN', label: 'Scan', Icon: Camera },
            { id: 'VAULT', label: 'Vault', Icon: FolderLock },
          ] as const
        ).map(({ id, label, Icon }) => {
          const isCurrent =
            activeTab === id || (activeTab === 'DETAIL' && id === 'VAULT');
          return (
            <button
              key={id}
              type="button"
              onClick={() => setActiveTab(id)}
              className={`flex min-h-[48px] flex-col items-center justify-center gap-0.5 text-[11px] font-medium ${
                isCurrent
                  ? 'text-indigo-900 dark:text-indigo-300'
                  : 'text-slate-500 dark:text-slate-400'
              }`}
            >
              <Icon className="h-5 w-5" />
              <span>{label}</span>
            </button>
          );
        })}
      </nav>
    </div>
  );
}
