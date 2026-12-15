import { useMemo, useState } from 'react';
import {
  FileText,
  FolderLock,
  Search,
  ShieldCheck,
  Trash2,
} from 'lucide-react';
import { getCategoryTitle } from '../lib/templates';
import type { AgreementRecord } from '../types/agreement';

interface VaultViewProps {
  agreements: AgreementRecord[];
  onOpenAgreement: (id: string) => void;
  onDeleteAgreement: (id: string) => void;
}

export function VaultView({
  agreements,
  onOpenAgreement,
  onDeleteAgreement,
}: VaultViewProps) {
  const [query, setQuery] = useState('');
  const [filter, setFilter] = useState<'ALL' | 'SIGNED' | 'DRAFTS' | 'SCANNED'>('ALL');

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return agreements.filter((item) => {
      if (filter === 'SIGNED' && item.status !== 'SIGNED') return false;
      if (filter === 'DRAFTS' && item.status === 'SIGNED') return false;
      if (filter === 'SCANNED' && item.sourceType !== 'OCR_SCAN') return false;
      if (!q) return true;
      return (
        item.title.toLowerCase().includes(q) ||
        item.partyAName.toLowerCase().includes(q) ||
        item.partyBName.toLowerCase().includes(q) ||
        item.locationCity.toLowerCase().includes(q)
      );
    });
  }, [agreements, filter, query]);

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
            Offline Agreement Vault
          </h1>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
            All drafts, regional translations, OCR scans, and Aadhaar eSigned certificates stay stored locally on this device.
          </p>
        </div>
        <div className="flex items-center gap-2 text-xs font-medium text-emerald-700 dark:text-emerald-400">
          <FolderLock className="h-4 w-4" />
          {agreements.length} Stored On-Device
        </div>
      </div>

      {/* Search & Filter Controls */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="relative flex-1 sm:max-w-sm">
          <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search title, party name, or city…"
            className="min-h-[44px] w-full rounded-lg border border-slate-300 bg-white pr-3.5 pl-10 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-700 focus:outline-none dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100"
          />
        </div>

        <div className="flex flex-wrap gap-1.5">
          {(
            [
              { id: 'ALL', label: 'All' },
              { id: 'SIGNED', label: 'Signed & Sealed' },
              { id: 'DRAFTS', label: 'Drafts & Reviewed' },
              { id: 'SCANNED', label: 'OCR Scanned' },
            ] as const
          ).map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setFilter(tab.id)}
              className={`min-h-[40px] rounded-lg border px-3.5 text-xs font-medium transition-colors ${
                filter === tab.id
                  ? 'border-indigo-800 bg-indigo-900 text-white dark:border-indigo-500 dark:bg-indigo-600'
                  : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-300 dark:hover:bg-slate-800'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      {/* List */}
      {filtered.length === 0 ? (
        <div className="rounded-xl border border-slate-200 bg-white p-10 text-center dark:border-slate-800 dark:bg-slate-900">
          <FileText className="mx-auto h-8 w-8 text-slate-400" />
          <p className="mt-3 text-sm font-medium text-slate-700 dark:text-slate-300">
            No matching agreements in your vault.
          </p>
        </div>
      ) : (
        <div className="divide-y divide-slate-200 overflow-hidden rounded-xl border border-slate-200 bg-white dark:divide-slate-800 dark:border-slate-800 dark:bg-slate-900">
          {filtered.map((item) => {
            const cachedLangs = Object.keys(item.translations);
            const highCount = item.riskFindings.filter(
              (f) => f.severity === 'HIGH' || f.severity === 'MISSING'
            ).length;
            return (
              <div
                key={item.id}
                className="flex flex-col justify-between gap-4 p-4 sm:flex-row sm:items-center sm:p-5"
              >
                <button
                  type="button"
                  onClick={() => onOpenAgreement(item.id)}
                  className="flex-1 text-left"
                >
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
                        {highCount > 0 ? `${highCount} Clause Alerts` : 'Reviewed Draft'}
                      </span>
                    )}
                    {cachedLangs.length > 0 && (
                      <>
                        <span>·</span>
                        <span className="text-slate-600 dark:text-slate-300">
                          Translated ({cachedLangs.join(', ').toUpperCase()})
                        </span>
                      </>
                    )}
                  </div>
                  <h3 className="mt-1 text-base font-semibold text-slate-900 hover:text-indigo-800 dark:text-slate-100 dark:hover:text-indigo-300">
                    {item.title}
                  </h3>
                  <p className="mt-0.5 text-xs text-slate-600 dark:text-slate-400">
                    {item.partyAName} &amp; {item.partyBName}
                  </p>
                </button>

                <div className="flex items-center gap-2 self-end sm:self-center">
                  <button
                    type="button"
                    onClick={() => onOpenAgreement(item.id)}
                    className="min-h-[42px] rounded-lg border border-slate-300 bg-white px-3.5 text-xs font-semibold text-slate-800 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100 dark:hover:bg-slate-700"
                  >
                    Open
                  </button>
                  {item.status !== 'SIGNED' && (
                    <button
                      type="button"
                      onClick={() => onDeleteAgreement(item.id)}
                      aria-label={`Delete ${item.title}`}
                      className="inline-flex min-h-[42px] min-w-[42px] items-center justify-center rounded-lg border border-slate-200 text-slate-500 hover:border-red-300 hover:text-red-600 dark:border-slate-700 dark:text-slate-400 dark:hover:border-red-800 dark:hover:text-red-400"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
