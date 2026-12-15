import { AlertTriangle, CheckCircle2, Fingerprint, ShieldAlert, ShieldCheck } from 'lucide-react';
import type { DigitalSeal, RiskSeverity } from '../types/agreement';

export function RiskSeverityLabel({ severity }: { severity: RiskSeverity }) {
  if (severity === 'HIGH') {
    return (
      <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-red-700 dark:text-red-400">
        <ShieldAlert className="h-3.5 w-3.5 shrink-0" />
        High Risk
      </span>
    );
  }
  if (severity === 'MISSING') {
    return (
      <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-amber-700 dark:text-amber-400">
        <AlertTriangle className="h-3.5 w-3.5 shrink-0" />
        Missing Clause
      </span>
    );
  }
  if (severity === 'MEDIUM') {
    return (
      <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-orange-700 dark:text-orange-400">
        <AlertTriangle className="h-3.5 w-3.5 shrink-0" />
        Caution
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-700 dark:text-emerald-400">
      <CheckCircle2 className="h-3.5 w-3.5 shrink-0" />
      Verified Standard
    </span>
  );
}

export function ThumbImpressionMark({ className = 'h-20 w-20' }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 120 120"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-label="Biometric thumb impression digital seal"
    >
      <circle
        cx="60"
        cy="60"
        r="55"
        stroke="currentColor"
        strokeWidth="2.2"
        strokeDasharray="4 3"
        className="text-emerald-700 dark:text-emerald-400"
      />
      <circle
        cx="60"
        cy="60"
        r="47"
        stroke="currentColor"
        strokeWidth="1.2"
        className="text-emerald-700/40 dark:text-emerald-400/40"
      />
      {/* Thumbprint concentric ridges */}
      <g
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        className="text-emerald-800 dark:text-emerald-300"
      >
        <path d="M40 77C36 68 37 51 45 42C51 35 61 33 69 36C78 39 83 49 82 61C81 71 78 79 72 85" />
        <path d="M46 79C43 70 43 54 50 47C55 41 64 40 70 43C75 46 77 54 76 64C75 72 71 80 65 86" />
        <path d="M52 81C49 71 50 57 55 52C59 48 65 48 69 51C72 54 72 62 70 70C68 77 64 82 59 86" />
        <path d="M58 80C56 71 57 60 61 57C64 55 66 57 66 63C66 70 63 77 59 82" />
        <path d="M35 68C32 56 35 42 44 34C54 26 69 27 78 36C86 44 88 58 85 71" />
      </g>
      <circle cx="95" cy="94" r="14" className="fill-emerald-700 dark:fill-emerald-500" />
      <path
        d="M89.5 94L93.5 98L101 90"
        stroke="#FFFFFF"
        strokeWidth="2.4"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export function VerifiedDigitalSealCard({ seal }: { seal: DigitalSeal }) {
  return (
    <section className="rounded-xl border border-emerald-700/30 bg-emerald-50/60 p-5 dark:border-emerald-500/30 dark:bg-emerald-950/25">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-start gap-4">
          <ThumbImpressionMark className="h-20 w-20 shrink-0" />
          <div className="space-y-1">
            <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-emerald-800 dark:text-emerald-300">
              <ShieldCheck className="h-4 w-4" />
              Verified Aadhaar eSign &amp; Biometric Seal
            </div>
            <h3 className="text-lg font-semibold text-slate-900 dark:text-slate-100">
              Signed by {seal.signerName}
            </h3>
            <p className="text-xs text-slate-600 dark:text-slate-300">
              {seal.authMethod}
            </p>
            <p className="font-mono-num text-xs text-emerald-800 dark:text-emerald-300">
              Serial: {seal.sealSerialNumber} · {seal.timestampIso}
            </p>
          </div>
        </div>
        <div className="flex items-center gap-1.5 self-start rounded-lg border border-emerald-700/25 bg-white/80 px-3 py-1.5 text-xs font-medium text-emerald-800 dark:border-emerald-500/30 dark:bg-slate-900/70 dark:text-emerald-300">
          <Fingerprint className="h-3.5 w-3.5" />
          IT Act Sec 10A Valid
        </div>
      </div>

      <dl className="mt-4 grid grid-cols-1 gap-3 border-t border-emerald-700/15 pt-4 text-xs sm:grid-cols-2 lg:grid-cols-4 dark:border-emerald-500/20">
        <div>
          <dt className="text-slate-500 dark:text-slate-400">Aadhaar Masked ID</dt>
          <dd className="font-mono-num mt-0.5 font-medium text-slate-900 dark:text-slate-100">
            XXXX-XXXX-{seal.aadhaarLastFour}
          </dd>
        </div>
        <div>
          <dt className="text-slate-500 dark:text-slate-400">eSign Txn Reference</dt>
          <dd className="font-mono-num mt-0.5 font-medium text-slate-900 dark:text-slate-100">
            {seal.aadhaarTxnId}
          </dd>
        </div>
        <div>
          <dt className="text-slate-500 dark:text-slate-400">Device Binding</dt>
          <dd className="font-mono-num mt-0.5 truncate font-medium text-slate-900 dark:text-slate-100" title={seal.deviceName}>
            {seal.deviceFingerprintHash}
          </dd>
        </div>
        <div>
          <dt className="text-slate-500 dark:text-slate-400">Document SHA-256</dt>
          <dd
            className="font-mono-num mt-0.5 truncate font-medium text-slate-900 dark:text-slate-100"
            title={seal.documentSha256}
          >
            {seal.documentSha256}
          </dd>
        </div>
      </dl>
    </section>
  );
}
