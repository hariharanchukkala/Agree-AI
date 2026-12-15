import { useEffect, useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  Download,
  Fingerprint,
  Languages,
  Loader2,
  PlusCircle,
  ShieldAlert,
  ShieldCheck,
  Sparkles,
  Square,
  Volume2,
  WifiOff,
  X,
} from 'lucide-react';
import { analyzeClausesLocally } from '../lib/localAnalyzer';
import {
  downloadAgreementCertificate,
  generateDigitalSeal,
  isValidAadhaarInput,
  maskAadhaar,
  verifyDeviceBiometricIfAvailable,
} from '../lib/sealService';
import {
  formatReadableAgreement,
  getCategoryTitle,
  getStampGuidance,
} from '../lib/templates';
import {
  SUPPORTED_LANGUAGES,
  type AgreementRecord,
  type LanguageCode,
  type RiskFinding,
} from '../types/agreement';
import {
  RiskSeverityLabel,
  ThumbImpressionMark,
  VerifiedDigitalSealCard,
} from './DigitalSealCard';

interface AgreementDetailViewProps {
  agreement: AgreementRecord;
  preferredLanguage: LanguageCode;
  onUpdateAgreement: (updated: AgreementRecord) => void;
  onBack: () => void;
}

export function AgreementDetailView({
  agreement,
  preferredLanguage,
  onUpdateAgreement,
  onBack,
}: AgreementDetailViewProps) {
  const [activeLang, setActiveLang] = useState<LanguageCode>(preferredLanguage);
  const [isTranslating, setIsTranslating] = useState(false);
  const [isReviewing, setIsReviewing] = useState(false);
  const [isSpeaking, setIsSpeaking] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionNotice, setActionNotice] = useState<string | null>(null);

  // Aadhaar eSign + Biometric modal state
  const [signModalOpen, setSignModalOpen] = useState(false);
  const [signStep, setSignStep] = useState<'AADHAAR_OTP' | 'BIOMETRIC'>('AADHAAR_OTP');
  const [signerName, setSignerName] = useState(agreement.partyBName || agreement.partyAName);
  const [aadhaarDigits, setAadhaarDigits] = useState('');
  const [otpInput, setOtpInput] = useState('482910');
  const [consentAccepted, setConsentAccepted] = useState(false);
  const [isSealing, setIsSealing] = useState(false);
  const [signError, setSignError] = useState<string | null>(null);

  const activeTranslation =
    activeLang !== 'en' ? agreement.translations[activeLang] : undefined;

  useEffect(() => {
    setActiveLang(preferredLanguage);
  }, [agreement.id, preferredLanguage]);

  useEffect(() => {
    return () => {
      if (typeof window !== 'undefined' && window.speechSynthesis) {
        window.speechSynthesis.cancel();
      }
    };
  }, []);

  async function handleSelectLanguage(code: LanguageCode) {
    setActionError(null);
    setActionNotice(null);
    setActiveLang(code);
    if (code === 'en' || agreement.translations[code]) {
      return;
    }

    setIsTranslating(true);
    try {
      const res = await fetch('/api/agreements/translate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          title: agreement.title,
          category: agreement.category,
          clauses: agreement.clauses,
          rawText: agreement.rawText || formatReadableAgreement(agreement),
          riskFindings: agreement.riskFindings,
          targetLanguage: code,
        }),
      });
      const data = await res.json();
      if (!res.ok) {
        throw new Error(data.error || 'Could not translate agreement.');
      }

      const updated: AgreementRecord = {
        ...agreement,
        translations: {
          ...agreement.translations,
          [code]: {
            languageCode: code,
            translatedTitle: data.translatedTitle,
            plainSummary: data.plainSummary,
            clauses: data.clauses || [],
            localizedRisks: data.localizedRisks || [],
            keyObligations: data.keyObligations || [],
            generatedAtIso: data.generatedAtIso || new Date().toISOString(),
          },
        },
        updatedAtMillis: Date.now(),
      };
      onUpdateAgreement(updated);
      setActionNotice('Regional translation saved offline for future review.');
    } catch (err) {
      setActionError(
        err instanceof Error
          ? err.message
          : 'Unable to translate right now. Original English clauses remain available offline.'
      );
    } finally {
      setIsTranslating(false);
    }
  }

  async function handleAiRiskReview() {
    setActionError(null);
    setActionNotice(null);
    setIsReviewing(true);
    try {
      const fullText = agreement.rawText || formatReadableAgreement(agreement);
      const res = await fetch('/api/agreements/review', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          title: agreement.title,
          category: agreement.category,
          partyAName: agreement.partyAName,
          partyBName: agreement.partyBName,
          locationCity: agreement.locationCity,
          amountInr: agreement.amountInr,
          fullText,
        }),
      });
      const data = await res.json();
      if (!res.ok) {
        throw new Error(data.error || 'AI risk review failed.');
      }
      onUpdateAgreement({
        ...agreement,
        plainEnglishSummary: data.plainEnglishSummary || agreement.plainEnglishSummary,
        riskFindings: data.riskFindings || agreement.riskFindings,
        status: agreement.status === 'SIGNED' ? 'SIGNED' : 'REVIEWED',
        updatedAtMillis: Date.now(),
      });
      setActionNotice('AI clause & risk audit updated.');
    } catch (err) {
      const localFallback = analyzeClausesLocally(
        agreement.rawText || formatReadableAgreement(agreement),
        agreement.category
      );
      onUpdateAgreement({
        ...agreement,
        riskFindings: localFallback,
        updatedAtMillis: Date.now(),
      });
      setActionError(
        err instanceof Error
          ? `${err.message} Refreshed with instant on-device local check.`
          : 'AI review unavailable; refreshed with instant on-device check.'
      );
    } finally {
      setIsReviewing(false);
    }
  }

  function handleApplySuggestedFix(finding: RiskFinding) {
    if (agreement.status === 'SIGNED') return;
    const nextNumber = agreement.clauses.length + 1;
    const newClause = {
      number: nextNumber,
      heading: `Protective Safeguard — ${finding.clauseTitle}`,
      body: finding.suggestedFix,
      plainSummary: `Added safeguard: ${finding.explanation}`,
    };
    const nextClauses = [...agreement.clauses, newClause];
    const updated: AgreementRecord = {
      ...agreement,
      clauses: nextClauses,
      riskFindings: agreement.riskFindings.map((rf) =>
        rf.id === finding.id ? { ...rf, severity: 'SAFE' as const } : rf
      ),
      updatedAtMillis: Date.now(),
    };
    updated.rawText = formatReadableAgreement(updated);
    onUpdateAgreement(updated);
    setActionNotice(`Added safeguard clause #${nextNumber} to the agreement.`);
  }

  function handleToggleSpeak() {
    if (typeof window === 'undefined' || !window.speechSynthesis) {
      setActionError('Read-aloud voice synthesis is not supported in this browser.');
      return;
    }
    if (isSpeaking) {
      window.speechSynthesis.cancel();
      setIsSpeaking(false);
      return;
    }

    const langObj =
      SUPPORTED_LANGUAGES.find((l) => l.code === activeLang) ||
      SUPPORTED_LANGUAGES[0];

    const spokenText = activeTranslation
      ? [
          activeTranslation.translatedTitle,
          activeTranslation.plainSummary,
          ...activeTranslation.keyObligations,
          ...activeTranslation.clauses.map((c) => `${c.translatedHeading}. ${c.plainExplanation}`),
        ].join('. ')
      : [
          agreement.title,
          agreement.plainEnglishSummary,
          ...agreement.clauses.map((c) => `${c.heading}. ${c.plainSummary}`),
        ].join('. ');

    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(spokenText);
    utterance.lang = langObj.speechLocale;
    utterance.rate = 0.96;
    utterance.onend = () => setIsSpeaking(false);
    utterance.onerror = () => setIsSpeaking(false);
    setIsSpeaking(true);
    window.speechSynthesis.speak(utterance);
  }

  function handleContinueToBiometric() {
    setSignError(null);
    if (!signerName.trim()) {
      setSignError('Enter the full legal name of the signer.');
      return;
    }
    if (!isValidAadhaarInput(aadhaarDigits)) {
      setSignError('Enter a valid 12-digit Aadhaar number (cannot start with 0 or 1).');
      return;
    }
    if (otpInput.trim() !== '482910') {
      setSignError('Enter the sandbox Aadhaar OTP 482910 to proceed.');
      return;
    }
    if (!consentAccepted) {
      setSignError('Please accept IT Act Section 10A electronic consent to sign.');
      return;
    }
    setSignStep('BIOMETRIC');
  }

  async function handleConfirmBiometricSeal() {
    setSignError(null);
    setIsSealing(true);
    try {
      const bio = await verifyDeviceBiometricIfAvailable();
      const seal = await generateDigitalSeal(
        agreement,
        signerName,
        aadhaarDigits,
        bio.verified,
        bio.method
      );
      const updated: AgreementRecord = {
        ...agreement,
        status: 'SIGNED',
        seal,
        rawText: agreement.rawText || formatReadableAgreement(agreement),
        updatedAtMillis: Date.now(),
      };
      onUpdateAgreement(updated);
      setSignModalOpen(false);
      setSignStep('AADHAAR_OTP');
      setActionNotice('Agreement verified and sealed with Aadhaar eSign & biometric thumb mark.');
    } catch {
      setSignError('Could not complete SHA-256 digital sealing.');
    } finally {
      setIsSealing(false);
    }
  }

  const displayRisks =
    activeTranslation && activeTranslation.localizedRisks.length > 0
      ? activeTranslation.localizedRisks
      : agreement.riskFindings;

  const langObj =
    SUPPORTED_LANGUAGES.find((l) => l.code === activeLang) ||
    SUPPORTED_LANGUAGES[0];

  return (
    <div className="space-y-6">
      {/* Top Action Bar */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <button
          type="button"
          onClick={onBack}
          className="inline-flex min-h-[42px] items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3.5 text-sm font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800"
        >
          <ArrowLeft className="h-4 w-4" />
          Back
        </button>

        <div className="flex flex-wrap items-center gap-2.5">
          <button
            type="button"
            onClick={handleToggleSpeak}
            className="inline-flex min-h-[42px] items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3.5 text-xs font-semibold text-slate-800 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100 dark:hover:bg-slate-800"
          >
            {isSpeaking ? (
              <>
                <Square className="h-3.5 w-3.5 text-red-600" />
                Stop Audio
              </>
            ) : (
              <>
                <Volume2 className="h-4 w-4 text-indigo-800 dark:text-indigo-300" />
                Listen ({langObj.nativeName})
              </>
            )}
          </button>

          <button
            type="button"
            onClick={() => downloadAgreementCertificate(agreement)}
            className="inline-flex min-h-[42px] items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3.5 text-xs font-semibold text-slate-800 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100 dark:hover:bg-slate-800"
          >
            <Download className="h-4 w-4" />
            Export .TXT
          </button>

          {agreement.status !== 'SIGNED' && (
            <button
              type="button"
              onClick={() => {
                setSignStep('AADHAAR_OTP');
                setSignError(null);
                setSignModalOpen(true);
              }}
              className="inline-flex min-h-[42px] items-center gap-1.5 rounded-lg bg-emerald-700 px-4 text-xs font-semibold text-white hover:bg-emerald-600 dark:bg-emerald-600 dark:hover:bg-emerald-500"
            >
              <Fingerprint className="h-4 w-4" />
              Aadhaar eSign &amp; Seal
            </button>
          )}
        </div>
      </div>

      {/* Document Summary Header */}
      <div className="rounded-xl border border-slate-200 bg-white p-5 sm:p-6 dark:border-slate-800 dark:bg-slate-900">
        <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
          <span className="font-semibold text-indigo-900 dark:text-indigo-300">
            {getCategoryTitle(agreement.category)}
          </span>
          <span>·</span>
          <span>{agreement.locationCity || 'India'}</span>
          {agreement.amountInr && (
            <>
              <span>·</span>
              <span className="font-mono-num font-semibold text-slate-800 dark:text-slate-200">
                ₹{agreement.amountInr}
              </span>
            </>
          )}
          <span>·</span>
          {agreement.status === 'SIGNED' ? (
            <span className="inline-flex items-center gap-1 font-semibold text-emerald-700 dark:text-emerald-400">
              <ShieldCheck className="h-3.5 w-3.5" />
              Verified &amp; Sealed
            </span>
          ) : (
            <span className="font-medium text-amber-700 dark:text-amber-400">
              Ready for Review &amp; eSign
            </span>
          )}
        </div>

        <h1 className="mt-2 text-xl font-bold tracking-tight text-slate-900 sm:text-2xl dark:text-slate-100">
          {activeTranslation ? activeTranslation.translatedTitle : agreement.title}
        </h1>
        <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
          Parties: <strong className="font-medium text-slate-800 dark:text-slate-200">{agreement.partyAName}</strong> &amp;{' '}
          <strong className="font-medium text-slate-800 dark:text-slate-200">{agreement.partyBName}</strong>
        </p>

        <div className="mt-4 rounded-lg border border-indigo-100 bg-indigo-50/60 p-4 text-sm leading-relaxed text-slate-800 dark:border-indigo-900/50 dark:bg-indigo-950/25 dark:text-slate-200">
          <span className="block text-xs font-semibold uppercase tracking-wider text-indigo-900 dark:text-indigo-300">
            Plain-Language Summary ({langObj.nativeName})
          </span>
          <p className="mt-1">
            {activeTranslation
              ? activeTranslation.plainSummary
              : agreement.plainEnglishSummary}
          </p>
        </div>

        <p className="mt-3 text-xs text-slate-500 dark:text-slate-400">
          {getStampGuidance(agreement.category)}
        </p>
      </div>

      {/* Verified Seal if signed */}
      {agreement.seal && <VerifiedDigitalSealCard seal={agreement.seal} />}

      {actionNotice && (
        <div className="flex items-center gap-2 rounded-xl border border-emerald-300 bg-emerald-50 px-4 py-3 text-sm text-emerald-800 dark:border-emerald-800/60 dark:bg-emerald-950/30 dark:text-emerald-300">
          <CheckCircle2 className="h-4 w-4 shrink-0" />
          <span>{actionNotice}</span>
        </div>
      )}

      {actionError && (
        <div
          role="alert"
          className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-sm text-red-800 dark:border-red-800/60 dark:bg-red-950/30 dark:text-red-300"
        >
          {actionError}
        </div>
      )}

      {/* Regional Language Comprehension Selector */}
      <div className="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-2">
            <Languages className="h-4 w-4 text-indigo-800 dark:text-indigo-300" />
            <div>
              <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                Understand in Your Regional Language
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Translate clauses, risks, and plain explanations into Hindi, Tamil, Telugu, Bengali, Marathi, or Kannada and cache offline.
              </p>
            </div>
          </div>

          {activeLang !== 'en' && activeTranslation && (
            <span className="inline-flex items-center gap-1.5 text-xs font-medium text-emerald-700 dark:text-emerald-400">
              <WifiOff className="h-3.5 w-3.5" />
              Saved Offline
            </span>
          )}
        </div>

        <div className="mt-4 flex flex-wrap gap-2">
          {SUPPORTED_LANGUAGES.map((lang) => {
            const selected = activeLang === lang.code;
            const cached = lang.code === 'en' || Boolean(agreement.translations[lang.code]);
            return (
              <button
                key={lang.code}
                type="button"
                disabled={isTranslating}
                onClick={() => void handleSelectLanguage(lang.code)}
                className={`min-h-[40px] rounded-lg border px-3.5 text-xs font-medium transition-colors ${
                  selected
                    ? 'border-indigo-800 bg-indigo-900 text-white dark:border-indigo-500 dark:bg-indigo-600'
                    : 'border-slate-200 bg-slate-50 text-slate-800 hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-800/70 dark:text-slate-200 dark:hover:bg-slate-800'
                }`}
              >
                {lang.nativeName} · {lang.englishName}
                {cached && lang.code !== 'en' ? ' ✓' : ''}
              </button>
            );
          })}
        </div>

        {isTranslating && (
          <div className="mt-3 flex items-center gap-2 text-xs font-medium text-indigo-800 dark:text-indigo-300">
            <Loader2 className="h-4 w-4 animate-spin" />
            Translating legal terms &amp; plain explanations into {langObj.englishName}…
          </div>
        )}

        {activeTranslation && activeTranslation.keyObligations.length > 0 && (
          <div className="mt-4 border-t border-slate-100 pt-4 dark:border-slate-800">
            <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
              Key Duties &amp; Obligations ({langObj.nativeName})
            </h3>
            <ul className="mt-2 grid grid-cols-1 gap-2 sm:grid-cols-2">
              {activeTranslation.keyObligations.map((ob, idx) => (
                <li
                  key={idx}
                  className="flex items-start gap-2 rounded-lg border border-slate-200/80 bg-slate-50/70 p-2.5 text-xs text-slate-800 dark:border-slate-800 dark:bg-slate-950/50 dark:text-slate-200"
                >
                  <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-700 dark:text-emerald-400" />
                  <span>{ob}</span>
                </li>
              ))}
            </ul>
          </div>
        )}
      </div>

      {/* Main Split: Clauses & Side-by-Side Regional Explanation + Risk Audit */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        {/* Clauses */}
        <div className="space-y-4 lg:col-span-7">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
              Agreement Clauses ({agreement.clauses.length})
            </h2>
            {activeTranslation && (
              <span className="text-xs text-slate-500 dark:text-slate-400">
                Showing {langObj.nativeName} + English Legal Clause
              </span>
            )}
          </div>

          <div className="space-y-3">
            {agreement.clauses.map((clause) => {
              const tClause = activeTranslation?.clauses.find(
                (c) => c.number === clause.number
              );
              return (
                <article
                  key={clause.number}
                  className="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900"
                >
                  <div className="flex items-baseline gap-2">
                    <span className="font-mono-num text-xs font-semibold text-indigo-800 dark:text-indigo-300">
                      {String(clause.number).padStart(2, '0')}
                    </span>
                    <h3 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                      {tClause ? tClause.translatedHeading : clause.heading}
                    </h3>
                  </div>

                  {tClause ? (
                    <div className="mt-2.5 space-y-2.5">
                      <p className="text-sm leading-relaxed text-slate-900 dark:text-slate-100">
                        {tClause.translatedBody}
                      </p>
                      <div className="rounded-lg bg-amber-50/70 p-3 text-xs leading-relaxed text-amber-950 dark:bg-amber-950/25 dark:text-amber-200">
                        <span className="font-semibold">Plain Meaning: </span>
                        {tClause.plainExplanation}
                      </div>
                      <details className="text-xs text-slate-500 dark:text-slate-400">
                        <summary className="cursor-pointer font-medium hover:text-slate-700 dark:hover:text-slate-200">
                          View Original English Clause ({clause.heading})
                        </summary>
                        <p className="mt-1.5 leading-relaxed text-slate-700 dark:text-slate-300">
                          {clause.body}
                        </p>
                      </details>
                    </div>
                  ) : (
                    <div className="mt-2 space-y-2.5">
                      <p className="text-sm leading-relaxed text-slate-800 dark:text-slate-200">
                        {clause.body}
                      </p>
                      <p className="rounded-lg bg-slate-50 p-3 text-xs leading-relaxed text-slate-600 dark:bg-slate-950/60 dark:text-slate-300">
                        <span className="font-semibold text-slate-800 dark:text-slate-200">
                          In plain words:{' '}
                        </span>
                        {clause.plainSummary}
                      </p>
                    </div>
                  )}
                </article>
              );
            })}
          </div>
        </div>

        {/* Risk Audit */}
        <div className="space-y-4 lg:col-span-5">
          <div className="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
            <div className="flex items-center justify-between gap-2 border-b border-slate-100 pb-3.5 dark:border-slate-800">
              <div className="flex items-center gap-2">
                <ShieldAlert className="h-4 w-4 text-amber-700 dark:text-amber-400" />
                <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                  Pre-Sign Risk &amp; Missing Clause Check
                </h2>
              </div>
              <button
                type="button"
                disabled={isReviewing}
                onClick={() => void handleAiRiskReview()}
                className="inline-flex min-h-[34px] items-center gap-1 rounded-lg border border-indigo-200 bg-indigo-50 px-2.5 text-xs font-semibold text-indigo-900 hover:bg-indigo-100 disabled:opacity-50 dark:border-indigo-800 dark:bg-indigo-950/50 dark:text-indigo-200 dark:hover:bg-indigo-900/60"
              >
                {isReviewing ? (
                  <Loader2 className="h-3.5 w-3.5 animate-spin" />
                ) : (
                  <Sparkles className="h-3.5 w-3.5" />
                )}
                Re-Audit
              </button>
            </div>

            {displayRisks.length === 0 ? (
              <p className="py-6 text-center text-xs text-slate-500 dark:text-slate-400">
                Click Re-Audit to scan all clauses for hidden risks or missing protections before signing.
              </p>
            ) : (
              <ul className="mt-4 space-y-3">
                {displayRisks.map((finding) => (
                  <li
                    key={finding.id}
                    className="rounded-lg border border-slate-200 bg-slate-50/70 p-3.5 dark:border-slate-800 dark:bg-slate-950/60"
                  >
                    <RiskSeverityLabel severity={finding.severity} />
                    <h3 className="mt-1 text-sm font-semibold text-slate-900 dark:text-slate-100">
                      {finding.clauseTitle}
                    </h3>
                    <p className="mt-1 text-xs leading-relaxed text-slate-600 dark:text-slate-300">
                      {finding.explanation}
                    </p>
                    <div className="mt-2.5 border-t border-slate-200/70 pt-2.5 text-xs text-slate-700 dark:border-slate-800 dark:text-slate-300">
                      <span className="font-semibold text-indigo-900 dark:text-indigo-300">
                        Suggested Fix:{' '}
                      </span>
                      {finding.suggestedFix}
                    </div>
                    {agreement.status !== 'SIGNED' && finding.severity !== 'SAFE' && (
                      <button
                        type="button"
                        onClick={() => handleApplySuggestedFix(finding)}
                        className="mt-2.5 inline-flex min-h-[34px] items-center gap-1 rounded-md border border-indigo-300 bg-white px-2.5 text-xs font-semibold text-indigo-900 hover:bg-indigo-50 dark:border-indigo-700 dark:bg-slate-900 dark:text-indigo-300 dark:hover:bg-indigo-950"
                      >
                        <PlusCircle className="h-3.5 w-3.5" />
                        Add Safeguard Clause
                      </button>
                    )}
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      </div>

      {/* Aadhaar eSign & Biometric Authentication Modal */}
      {signModalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 p-4 backdrop-blur-xs"
          role="dialog"
          aria-modal="true"
          aria-labelledby="esign-modal-title"
        >
          <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-xl dark:border-slate-800 dark:bg-slate-900">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wider text-emerald-700 dark:text-emerald-400">
                  IT Act Section 10A eSign
                </p>
                <h2
                  id="esign-modal-title"
                  className="mt-1 text-lg font-bold text-slate-900 dark:text-slate-100"
                >
                  {signStep === 'AADHAAR_OTP'
                    ? 'Aadhaar eSign Verification'
                    : 'Phone Biometric & Thumb Seal'}
                </h2>
              </div>
              <button
                type="button"
                onClick={() => setSignModalOpen(false)}
                aria-label="Close eSign dialog"
                className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700 dark:hover:bg-slate-800 dark:hover:text-slate-200"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {signError && (
              <div
                role="alert"
                className="mt-4 rounded-lg border border-red-300 bg-red-50 px-3 py-2.5 text-xs text-red-800 dark:border-red-800/60 dark:bg-red-950/40 dark:text-red-300"
              >
                {signError}
              </div>
            )}

            {signStep === 'AADHAAR_OTP' ? (
              <div className="mt-4 space-y-4">
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-slate-700 dark:text-slate-300">
                    Signer Full Name
                  </span>
                  <input
                    type="text"
                    value={signerName}
                    onChange={(e) => setSignerName(e.target.value)}
                    className="min-h-[44px] w-full rounded-lg border border-slate-300 bg-white px-3.5 text-sm text-slate-900 focus:border-indigo-700 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-slate-100"
                  />
                </label>

                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-slate-700 dark:text-slate-300">
                    12-Digit Aadhaar Number (Stored Masked Only)
                  </span>
                  <input
                    type="text"
                    inputMode="numeric"
                    maxLength={14}
                    placeholder="e.g. 5432 8765 4829"
                    value={aadhaarDigits}
                    onChange={(e) => setAadhaarDigits(e.target.value)}
                    className="font-mono-num min-h-[44px] w-full rounded-lg border border-slate-300 bg-white px-3.5 text-sm text-slate-900 focus:border-indigo-700 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-slate-100"
                  />
                  {aadhaarDigits.replace(/\D/g, '').length >= 4 && (
                    <span className="font-mono-num mt-1 block text-xs text-slate-500 dark:text-slate-400">
                      Masked certificate ID: {maskAadhaar(aadhaarDigits)}
                    </span>
                  )}
                </label>

                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-slate-700 dark:text-slate-300">
                    Aadhaar eSign OTP (Sandbox Code: 482910)
                  </span>
                  <input
                    type="text"
                    inputMode="numeric"
                    maxLength={6}
                    value={otpInput}
                    onChange={(e) => setOtpInput(e.target.value)}
                    className="font-mono-num min-h-[44px] w-full rounded-lg border border-slate-300 bg-white px-3.5 text-sm text-slate-900 focus:border-indigo-700 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-slate-100"
                  />
                </label>

                <label className="flex items-start gap-2.5 rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs text-slate-700 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-300">
                  <input
                    type="checkbox"
                    checked={consentAccepted}
                    onChange={(e) => setConsentAccepted(e.target.checked)}
                    className="mt-0.5 h-4 w-4 rounded border-slate-300 text-indigo-800"
                  />
                  <span>
                    I have reviewed all clauses and consent to electronically sign this agreement using masked Aadhaar eSign &amp; device biometric authentication under Section 10A of the IT Act, 2000.
                  </span>
                </label>

                <button
                  type="button"
                  onClick={handleContinueToBiometric}
                  className="min-h-[46px] w-full rounded-lg bg-indigo-900 px-4 text-sm font-semibold text-white hover:bg-indigo-800 dark:bg-indigo-600 dark:hover:bg-indigo-500"
                >
                  Verify OTP &amp; Continue to Biometric
                </button>
              </div>
            ) : (
              <div className="mt-5 space-y-5 text-center">
                <div className="mx-auto flex justify-center">
                  <ThumbImpressionMark className="h-24 w-24" />
                </div>
                <div className="space-y-1.5">
                  <p className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                    Authenticate with Device Fingerprint / Biometric Lock
                  </p>
                  <p className="text-xs text-slate-600 dark:text-slate-400">
                    Generates a tamper-evident SHA-256 hash, IST timestamp, device fingerprint binding, and verified thumb-impression seal for{' '}
                    <span className="font-mono-num font-medium">{maskAadhaar(aadhaarDigits)}</span>.
                  </p>
                </div>

                <div className="flex gap-2.5">
                  <button
                    type="button"
                    onClick={() => setSignStep('AADHAAR_OTP')}
                    className="min-h-[46px] flex-1 rounded-lg border border-slate-300 bg-white px-4 text-sm font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200"
                  >
                    Back
                  </button>
                  <button
                    type="button"
                    disabled={isSealing}
                    onClick={() => void handleConfirmBiometricSeal()}
                    className="inline-flex min-h-[46px] flex-[2] items-center justify-center gap-2 rounded-lg bg-emerald-700 px-4 text-sm font-semibold text-white hover:bg-emerald-600 disabled:opacity-60 dark:bg-emerald-600 dark:hover:bg-emerald-500"
                  >
                    {isSealing ? (
                      <>
                        <Loader2 className="h-4 w-4 animate-spin" />
                        Sealing Agreement…
                      </>
                    ) : (
                      <>
                        <Fingerprint className="h-4 w-4" />
                        Confirm Biometric &amp; Seal
                      </>
                    )}
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
