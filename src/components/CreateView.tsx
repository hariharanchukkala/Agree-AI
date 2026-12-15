import { useEffect, useRef, useState } from 'react';
import {
  FileText,
  Info,
  Loader2,
  Mic,
  MicOff,
  Sparkles,
  WifiOff,
} from 'lucide-react';
import { analyzeClausesLocally } from '../lib/localAnalyzer';
import {
  AGREEMENT_TEMPLATES,
  buildDraftFromTemplate,
  formatReadableAgreement,
  getTemplateByCategory,
} from '../lib/templates';
import {
  SUPPORTED_LANGUAGES,
  type AgreementCategory,
  type AgreementRecord,
  type LanguageCode,
} from '../types/agreement';

interface BrowserSpeechRecognitionEvent {
  results: ArrayLike<ArrayLike<{ transcript: string }>>;
}

interface BrowserSpeechRecognition {
  lang: string;
  continuous: boolean;
  interimResults: boolean;
  onresult: ((event: BrowserSpeechRecognitionEvent) => void) | null;
  onerror: ((event: { error: string }) => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
}

type SpeechRecognitionCtor = new () => BrowserSpeechRecognition;

interface CreateViewProps {
  preferredLanguage: LanguageCode;
  initialCategory?: AgreementCategory;
  onAgreementCreated: (record: AgreementRecord) => void;
}

export function CreateView({
  preferredLanguage,
  initialCategory = 'HOUSE_RENTAL',
  onAgreementCreated,
}: CreateViewProps) {
  const [mode, setMode] = useState<'TEMPLATE' | 'VOICE_AI'>('TEMPLATE');
  const [selectedCategory, setSelectedCategory] =
    useState<AgreementCategory>(initialCategory);
  const [fieldValues, setFieldValues] = useState<Record<string, string>>({});
  const [voicePrompt, setVoicePrompt] = useState('');
  const [voiceLang, setVoiceLang] = useState<LanguageCode>(preferredLanguage);
  const [isListening, setIsListening] = useState(false);
  const [isGenerating, setIsGenerating] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const recognitionRef = useRef<BrowserSpeechRecognition | null>(null);

  const activeTemplate = getTemplateByCategory(selectedCategory);

  useEffect(() => {
    setSelectedCategory(initialCategory);
  }, [initialCategory]);

  useEffect(() => {
    const defaults: Record<string, string> = {};
    for (const f of activeTemplate.fields) {
      defaults[f.key] = f.defaultValue;
    }
    setFieldValues(defaults);
    setErrorMsg(null);
  }, [activeTemplate]);

  useEffect(() => {
    return () => {
      try {
        recognitionRef.current?.stop();
      } catch {
        // Ignore cleanup stop errors
      }
    };
  }, []);

  const speechCtor: SpeechRecognitionCtor | null =
    typeof window !== 'undefined'
      ? ((window as unknown as Record<string, SpeechRecognitionCtor>)
          .SpeechRecognition ||
          (window as unknown as Record<string, SpeechRecognitionCtor>)
            .webkitSpeechRecognition ||
          null)
      : null;

  function toggleVoiceRecording() {
    setErrorMsg(null);
    if (isListening) {
      try {
        recognitionRef.current?.stop();
      } catch {
        // Ignore
      }
      setIsListening(false);
      return;
    }
    if (!speechCtor) {
      setErrorMsg(
        'Live microphone dictation is unavailable in this browser. Type or paste your voice note below.'
      );
      return;
    }

    const langObj =
      SUPPORTED_LANGUAGES.find((l) => l.code === voiceLang) ||
      SUPPORTED_LANGUAGES[0];

    const recognition = new speechCtor();
    recognition.lang = langObj.speechLocale;
    recognition.continuous = true;
    recognition.interimResults = false;
    recognition.onresult = (event) => {
      const parts: string[] = [];
      for (let i = 0; i < event.results.length; i += 1) {
        const chunk = event.results[i]?.[0]?.transcript;
        if (chunk) parts.push(chunk.trim());
      }
      if (parts.length > 0) {
        setVoicePrompt((prev) =>
          prev.trim() ? `${prev.trim()} ${parts[parts.length - 1]}` : parts.join(' ')
        );
      }
    };
    recognition.onerror = (ev) => {
      setIsListening(false);
      setErrorMsg(
        ev.error === 'not-allowed'
          ? 'Microphone permission denied. Allow microphone access or type your terms directly.'
          : `Voice capture stopped (${ev.error}). You can edit or type your terms below.`
      );
    };
    recognition.onend = () => {
      setIsListening(false);
    };
    recognitionRef.current = recognition;
    setIsListening(true);
    recognition.start();
  }

  function handleBuildOfflineTemplate() {
    setErrorMsg(null);
    const draft = buildDraftFromTemplate(selectedCategory, fieldValues);
    const readable = formatReadableAgreement(draft);
    const localRisks = analyzeClausesLocally(readable, draft.category);
    const ready: AgreementRecord = {
      ...draft,
      rawText: readable,
      riskFindings: localRisks,
      status: 'REVIEWED',
    };
    onAgreementCreated(ready);
  }

  async function handleGenerateAiDraft() {
    setErrorMsg(null);
    if (!voicePrompt.trim()) {
      setErrorMsg('Speak or enter the agreement terms you want drafted.');
      return;
    }

    setIsGenerating(true);
    try {
      const res = await fetch('/api/agreements/draft', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          prompt: voicePrompt.trim(),
          categoryHint: selectedCategory,
          targetLanguage: preferredLanguage,
        }),
      });
      const data = await res.json();
      if (!res.ok) {
        throw new Error(data.error || 'Could not generate AI agreement.');
      }

      const now = Date.now();
      const translations: AgreementRecord['translations'] = {};
      if (preferredLanguage !== 'en' && data.localizedTranslation) {
        translations[preferredLanguage] = {
          languageCode: preferredLanguage,
          ...data.localizedTranslation,
          generatedAtIso: new Date().toISOString(),
        };
      }

      const record: AgreementRecord = {
        id: crypto.randomUUID(),
        title: data.title,
        category: data.category,
        partyAName: data.partyAName,
        partyBName: data.partyBName,
        locationCity: data.locationCity,
        amountInr: data.amountInr,
        status: 'REVIEWED',
        plainEnglishSummary: data.plainEnglishSummary,
        clauses: data.clauses || [],
        rawText: '',
        riskFindings: data.riskFindings || [],
        translations,
        seal: null,
        sourceType: 'VOICE_AI',
        createdAtMillis: now,
        updatedAtMillis: now,
      };
      record.rawText = formatReadableAgreement(record);
      onAgreementCreated(record);
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : 'Unable to reach AI drafting service. Switch to Offline Template mode anytime.'
      );
    } finally {
      setIsGenerating(false);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
            Draft New Agreement
          </h1>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
            Choose an Indian legal template for instant offline drafting, or describe your terms by voice or text.
          </p>
        </div>

        <div
          className="inline-flex rounded-lg border border-slate-200 bg-white p-1 dark:border-slate-700 dark:bg-slate-900"
          role="tablist"
          aria-label="Drafting method"
        >
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'TEMPLATE'}
            onClick={() => setMode('TEMPLATE')}
            className={`min-h-[40px] rounded-md px-3.5 text-sm font-medium transition-colors ${
              mode === 'TEMPLATE'
                ? 'bg-indigo-900 text-white dark:bg-indigo-600'
                : 'text-slate-700 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800'
            }`}
          >
            Indian Template
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'VOICE_AI'}
            onClick={() => setMode('VOICE_AI')}
            className={`inline-flex min-h-[40px] items-center gap-1.5 rounded-md px-3.5 text-sm font-medium transition-colors ${
              mode === 'VOICE_AI'
                ? 'bg-indigo-900 text-white dark:bg-indigo-600'
                : 'text-slate-700 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800'
            }`}
          >
            <Mic className="h-4 w-4" />
            Voice &amp; AI Draft
          </button>
        </div>
      </div>

      {/* 5 Everyday Indian Categories */}
      <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-5">
        {AGREEMENT_TEMPLATES.map((tpl) => {
          const isSelected = tpl.category === selectedCategory;
          return (
            <button
              key={tpl.category}
              type="button"
              onClick={() => setSelectedCategory(tpl.category)}
              className={`min-h-[68px] rounded-xl border p-3.5 text-left transition-all ${
                isSelected
                  ? 'border-indigo-800 bg-indigo-50/70 ring-1 ring-indigo-800/30 dark:border-indigo-400 dark:bg-indigo-950/40 dark:ring-indigo-400/30'
                  : 'border-slate-200 bg-white hover:border-slate-300 dark:border-slate-800 dark:bg-slate-900 dark:hover:border-slate-700'
              }`}
            >
              <div className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                {tpl.title}
              </div>
              <div className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
                {tpl.subtitle}
              </div>
            </button>
          );
        })}
      </div>

      {/* Stamp Duty & Registration Guidance */}
      <div className="flex items-start gap-3 rounded-xl border border-amber-700/20 bg-amber-50/60 p-4 text-sm text-amber-950 dark:border-amber-500/25 dark:bg-amber-950/20 dark:text-amber-200">
        <Info className="mt-0.5 h-4 w-4 shrink-0 text-amber-700 dark:text-amber-400" />
        <div>
          <span className="font-semibold">Indian Stamp &amp; Validity Note: </span>
          {activeTemplate.stampDutyGuidance}
        </div>
      </div>

      {errorMsg && (
        <div
          role="alert"
          className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-sm text-red-800 dark:border-red-800/60 dark:bg-red-950/30 dark:text-red-300"
        >
          {errorMsg}
        </div>
      )}

      {mode === 'TEMPLATE' ? (
        <div className="rounded-xl border border-slate-200 bg-white p-5 sm:p-6 dark:border-slate-800 dark:bg-slate-900">
          <div className="mb-5 flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-4 dark:border-slate-800">
            <div>
              <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
                {activeTemplate.title} Details
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Works 100% offline with instant on-device clause &amp; risk audit.
              </p>
            </div>
            <span className="inline-flex items-center gap-1.5 text-xs font-medium text-emerald-700 dark:text-emerald-400">
              <WifiOff className="h-3.5 w-3.5" />
              Offline Ready
            </span>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            {activeTemplate.fields.map((field) => (
              <label
                key={field.key}
                className={`block ${field.isMultiline ? 'sm:col-span-2' : ''}`}
              >
                <span className="mb-1.5 block text-xs font-medium text-slate-700 dark:text-slate-300">
                  {field.label}
                </span>
                {field.isMultiline ? (
                  <textarea
                    rows={3}
                    value={fieldValues[field.key] ?? ''}
                    placeholder={field.placeholder}
                    onChange={(e) =>
                      setFieldValues((prev) => ({ ...prev, [field.key]: e.target.value }))
                    }
                    className="w-full rounded-lg border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-700 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-slate-100 dark:focus:border-indigo-400"
                  />
                ) : (
                  <input
                    type={field.isNumeric ? 'text' : 'text'}
                    inputMode={field.isNumeric ? 'numeric' : 'text'}
                    value={fieldValues[field.key] ?? ''}
                    placeholder={field.placeholder}
                    onChange={(e) =>
                      setFieldValues((prev) => ({ ...prev, [field.key]: e.target.value }))
                    }
                    className={`min-h-[44px] w-full rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-700 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-slate-100 dark:focus:border-indigo-400 ${
                      field.isNumeric ? 'font-mono-num' : ''
                    }`}
                  />
                )}
              </label>
            ))}
          </div>

          <div className="mt-6 flex flex-wrap items-center justify-end gap-3 border-t border-slate-100 pt-5 dark:border-slate-800">
            <button
              type="button"
              onClick={handleBuildOfflineTemplate}
              className="inline-flex min-h-[46px] items-center justify-center gap-2 rounded-lg bg-indigo-900 px-5 text-sm font-semibold text-white transition-colors hover:bg-indigo-800 dark:bg-indigo-600 dark:hover:bg-indigo-500"
            >
              <FileText className="h-4 w-4" />
              Generate &amp; Review Clauses
            </button>
          </div>
        </div>
      ) : (
        <div className="rounded-xl border border-slate-200 bg-white p-5 sm:p-6 dark:border-slate-800 dark:bg-slate-900">
          <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
                Describe Agreement in Everyday Language or Voice
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Speak in Hindi, Tamil, Telugu, Bengali, Marathi, Kannada, or English — AI drafts balanced clauses and explains them in your preferred language.
              </p>
            </div>
            <label className="flex items-center gap-2 text-xs text-slate-600 dark:text-slate-300">
              <span>Voice Language:</span>
              <select
                value={voiceLang}
                onChange={(e) => setVoiceLang(e.target.value as LanguageCode)}
                className="min-h-[38px] rounded-lg border border-slate-300 bg-white px-2.5 text-xs font-medium text-slate-900 dark:border-slate-700 dark:bg-slate-950 dark:text-slate-100"
              >
                {SUPPORTED_LANGUAGES.map((lang) => (
                  <option key={lang.code} value={lang.code}>
                    {lang.nativeName} ({lang.englishName})
                  </option>
                ))}
              </select>
            </label>
          </div>

          <textarea
            rows={5}
            value={voicePrompt}
            onChange={(e) => setVoicePrompt(e.target.value)}
            placeholder={activeTemplate.voiceHintExample}
            className="w-full rounded-xl border border-slate-300 bg-white p-4 text-sm leading-relaxed text-slate-900 placeholder:text-slate-400 focus:border-indigo-700 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-slate-100 dark:focus:border-indigo-400"
          />

          <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2.5">
              <button
                type="button"
                onClick={toggleVoiceRecording}
                className={`inline-flex min-h-[44px] items-center gap-2 rounded-lg border px-4 text-sm font-medium transition-colors ${
                  isListening
                    ? 'border-red-600 bg-red-600 text-white hover:bg-red-700'
                    : 'border-slate-300 bg-white text-slate-800 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100 dark:hover:bg-slate-700'
                }`}
              >
                {isListening ? (
                  <>
                    <MicOff className="h-4 w-4" />
                    Stop Listening
                  </>
                ) : (
                  <>
                    <Mic className="h-4 w-4 text-indigo-800 dark:text-indigo-300" />
                    Speak Terms
                  </>
                )}
              </button>

              <button
                type="button"
                onClick={() => setVoicePrompt(activeTemplate.voiceHintExample)}
                className="min-h-[44px] rounded-lg border border-slate-200 px-3.5 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
              >
                Insert Example Prompt
              </button>
            </div>

            <button
              type="button"
              disabled={isGenerating}
              onClick={handleGenerateAiDraft}
              className="inline-flex min-h-[46px] items-center gap-2 rounded-lg bg-indigo-900 px-5 text-sm font-semibold text-white transition-colors hover:bg-indigo-800 disabled:opacity-60 dark:bg-indigo-600 dark:hover:bg-indigo-500"
            >
              {isGenerating ? (
                <>
                  <Loader2 className="h-4 w-4 animate-spin" />
                  Drafting with AgreeAI…
                </>
              ) : (
                <>
                  <Sparkles className="h-4 w-4" />
                  Draft &amp; Audit with AI
                </>
              )}
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
