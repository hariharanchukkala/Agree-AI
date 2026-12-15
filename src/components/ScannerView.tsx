import { useEffect, useRef, useState } from 'react';
import {
  Camera,
  CheckCircle2,
  FileScan,
  Loader2,
  ShieldAlert,
  Sparkles,
  Upload,
  X,
} from 'lucide-react';
import {
  analyzeClausesLocally,
  detectAgreementCategory,
  extractTextWithLocalOcr,
} from '../lib/localAnalyzer';
import { getCategoryTitle } from '../lib/templates';
import type {
  AgreementRecord,
  LanguageCode,
  RiskFinding,
} from '../types/agreement';
import { RiskSeverityLabel } from './DigitalSealCard';

const SAMPLE_PAPER_AGREEMENT = `RENTAL AGREEMENT - BENGALURU
Landlord: Suresh Reddy
Tenant: Meera Krishnan
Premises: Flat 104, Sai Residency, BTM Layout, Bengaluru
Monthly Rent: Rs. 18,500 payable on 5th of every month.
Security Deposit: Rs. 90,000 paid via UPI. Security deposit shall be non-refundable if tenant vacates before 11 months.
Landlord reserves the sole discretion to terminate and evict without notice if any rule is violated.
Tenant shall be solely liable for all future claims and structural maintenance.`;

interface ScannerViewProps {
  preferredLanguage: LanguageCode;
  onAgreementSaved: (record: AgreementRecord) => void;
}

export function ScannerView({
  preferredLanguage,
  onAgreementSaved,
}: ScannerViewProps) {
  const [cameraOpen, setCameraOpen] = useState(false);
  const [capturedPreviewUrl, setCapturedPreviewUrl] = useState<string | null>(null);
  const [capturedBase64Jpeg, setCapturedBase64Jpeg] = useState<string>('');
  const [ocrText, setOcrText] = useState<string>('');
  const [ocrProgress, setOcrProgress] = useState<number | null>(null);
  const [ocrEngineLabel, setOcrEngineLabel] = useState<string>('');
  const [localFindings, setLocalFindings] = useState<RiskFinding[]>([]);
  const [isAiAuditing, setIsAiAuditing] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const videoRef = useRef<HTMLVideoElement | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    return () => {
      stopCameraStream();
    };
  }, []);

  function stopCameraStream() {
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((t) => t.stop());
      streamRef.current = null;
    }
    setCameraOpen(false);
  }

  async function startCamera() {
    setErrorMsg(null);
    if (!navigator.mediaDevices?.getUserMedia) {
      setErrorMsg(
        'Camera capture is unavailable in this browser. Upload a photo of the agreement instead.'
      );
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: { ideal: 'environment' } },
        audio: false,
      });
      streamRef.current = stream;
      setCameraOpen(true);
      setTimeout(() => {
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
          videoRef.current.play().catch(() => {});
        }
      }, 60);
    } catch {
      setErrorMsg(
        'Camera permission was declined or no camera was detected. Use Photo Upload or Sample Paper below.'
      );
    }
  }

  function captureCameraFrame() {
    const video = videoRef.current;
    if (!video) return;
    const canvas = document.createElement('canvas');
    const w = video.videoWidth || 1280;
    const h = video.videoHeight || 960;
    const scale = Math.min(1, 1400 / Math.max(w, h));
    canvas.width = Math.round(w * scale);
    canvas.height = Math.round(h * scale);
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    ctx.drawImage(video, 0, 0, canvas.width, canvas.height);
    const dataUrl = canvas.toDataURL('image/jpeg', 0.86);
    stopCameraStream();
    void processImageDataUrl(dataUrl);
  }

  async function processImageDataUrl(dataUrl: string) {
    setErrorMsg(null);
    setCapturedPreviewUrl(dataUrl);
    const base64 = dataUrl.includes(',') ? dataUrl.split(',')[1] : dataUrl;
    setCapturedBase64Jpeg(base64);
    setOcrProgress(0);
    setOcrEngineLabel('Extracting text locally on your device…');

    try {
      const result = await extractTextWithLocalOcr(dataUrl, (pct) => {
        setOcrProgress(pct);
      });
      setOcrProgress(null);
      setOcrEngineLabel(result.engine);
      if (result.text) {
        setOcrText(result.text);
        const category = detectAgreementCategory(result.text);
        setLocalFindings(analyzeClausesLocally(result.text, category));
      } else {
        setErrorMsg(
          'Local OCR extracted very little legible text from this photo. You can still run AI Deep Vision Review or adjust lighting.'
        );
      }
    } catch {
      setOcrProgress(null);
      setOcrEngineLabel('');
      setErrorMsg(
        'Local OCR engine could not read the image. Check image clarity or use AI Deep Vision Review.'
      );
    }
  }

  function handleFileSelected(file: File | undefined) {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        void processImageDataUrl(reader.result);
      }
    };
    reader.readAsDataURL(file);
  }

  function handleTextChanged(nextText: string) {
    setOcrText(nextText);
    const cat = detectAgreementCategory(nextText);
    setLocalFindings(analyzeClausesLocally(nextText, cat));
  }

  function handleLoadSamplePaper() {
    setErrorMsg(null);
    setCapturedPreviewUrl(null);
    setCapturedBase64Jpeg('');
    setOcrEngineLabel('Physical Paper Sample (On-Device Local Audit)');
    handleTextChanged(SAMPLE_PAPER_AGREEMENT);
  }

  function handleSaveOfflineScan() {
    if (!ocrText.trim()) {
      setErrorMsg('Capture a paper agreement or load text before saving.');
      return;
    }
    const category = detectAgreementCategory(ocrText);
    const findings = analyzeClausesLocally(ocrText, category);
    const lines = ocrText
      .split(/\n+/)
      .map((l) => l.trim())
      .filter(Boolean);
    const clauses = lines.map((line, idx) => ({
      number: idx + 1,
      heading: idx === 0 ? 'Scanned Document Header' : `Clause ${idx + 1}`,
      body: line,
      plainSummary: 'Extracted locally from paper photograph.',
    }));
    const now = Date.now();
    onAgreementSaved({
      id: crypto.randomUUID(),
      title: `Scanned ${getCategoryTitle(category)}`,
      category,
      partyAName: 'Party A (See Scan)',
      partyBName: 'Party B (See Scan)',
      locationCity: 'India',
      amountInr: '',
      status: 'REVIEWED',
      plainEnglishSummary: `On-device local scan detected ${findings.filter((f) => f.severity !== 'SAFE').length} clause risk or missing-protection alerts.`,
      clauses,
      rawText: ocrText.trim(),
      riskFindings: findings,
      translations: {},
      seal: null,
      sourceType: 'OCR_SCAN',
      createdAtMillis: now,
      updatedAtMillis: now,
    });
  }

  async function handleRunAiDeepScan() {
    setErrorMsg(null);
    if (!ocrText.trim() && !capturedBase64Jpeg) {
      setErrorMsg('Take a photo of a document or paste scanned text first.');
      return;
    }
    setIsAiAuditing(true);
    try {
      const res = await fetch('/api/agreements/scan', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          ocrText,
          imageBase64Jpeg: capturedBase64Jpeg,
          targetLanguage: preferredLanguage,
        }),
      });
      const data = await res.json();
      if (!res.ok) {
        throw new Error(data.error || 'AI deep review failed.');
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

      onAgreementSaved({
        id: crypto.randomUUID(),
        title: data.title || 'Scanned Physical Agreement',
        category: data.category || 'SCANNED_CUSTOM',
        partyAName: data.partyAName || 'Party A',
        partyBName: data.partyBName || 'Party B',
        locationCity: data.locationCity || 'India',
        amountInr: data.amountInr || '',
        status: 'REVIEWED',
        plainEnglishSummary: data.plainEnglishSummary,
        clauses: data.clauses || [],
        rawText: data.cleanedDocumentText || ocrText,
        riskFindings: data.riskFindings || localFindings,
        translations,
        seal: null,
        sourceType: 'OCR_SCAN',
        createdAtMillis: now,
        updatedAtMillis: now,
      });
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : 'AI deep review unavailable. Your local risk findings remain saved offline.'
      );
    } finally {
      setIsAiAuditing(false);
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
          Paper Agreement OCR &amp; Instant Risk Scanner
        </h1>
        <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
          Photograph a physical paper contract. Text extraction and initial clause risk detection run locally on your device for privacy and offline access.
        </p>
      </div>

      {/* Capture Actions */}
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <button
          type="button"
          onClick={startCamera}
          className="flex min-h-[54px] items-center justify-center gap-2.5 rounded-xl bg-indigo-900 px-4 text-sm font-semibold text-white transition-colors hover:bg-indigo-800 dark:bg-indigo-600 dark:hover:bg-indigo-500"
        >
          <Camera className="h-4 w-4" />
          Open Camera Scanner
        </button>

        <button
          type="button"
          onClick={() => fileInputRef.current?.click()}
          className="flex min-h-[54px] items-center justify-center gap-2.5 rounded-xl border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-800 transition-colors hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100 dark:hover:bg-slate-800"
        >
          <Upload className="h-4 w-4 text-indigo-800 dark:text-indigo-300" />
          Upload Paper Photo
        </button>
        <input
          ref={fileInputRef}
          type="file"
          accept="image/*"
          capture="environment"
          className="hidden"
          onChange={(e) => handleFileSelected(e.target.files?.[0])}
        />

        <button
          type="button"
          onClick={handleLoadSamplePaper}
          className="flex min-h-[54px] items-center justify-center gap-2.5 rounded-xl border border-slate-300 bg-white px-4 text-sm font-medium text-slate-700 transition-colors hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300 dark:hover:bg-slate-800"
        >
          <FileScan className="h-4 w-4" />
          Load Sample Risky Contract
        </button>
      </div>

      {errorMsg && (
        <div
          role="alert"
          className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-sm text-red-800 dark:border-red-800/60 dark:bg-red-950/30 dark:text-red-300"
        >
          {errorMsg}
        </div>
      )}

      {/* Live Camera Viewfinder */}
      {cameraOpen && (
        <div className="relative overflow-hidden rounded-xl border border-slate-300 bg-slate-950 dark:border-slate-700">
          <video
            ref={videoRef}
            playsInline
            muted
            className="max-h-[380px] w-full object-cover"
          />
          <div className="pointer-events-none absolute inset-4 rounded-lg border-2 border-dashed border-amber-400/80" />
          <div className="flex items-center justify-between bg-slate-900/95 px-4 py-3 text-white">
            <span className="text-xs text-slate-300">
              Align the agreement page inside the dashed frame
            </span>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={stopCameraStream}
                className="inline-flex min-h-[40px] items-center gap-1 rounded-lg border border-slate-600 px-3 text-xs font-medium text-slate-200 hover:bg-slate-800"
              >
                <X className="h-3.5 w-3.5" />
                Cancel
              </button>
              <button
                type="button"
                onClick={captureCameraFrame}
                className="inline-flex min-h-[40px] items-center gap-1.5 rounded-lg bg-amber-500 px-4 text-xs font-semibold text-slate-950 hover:bg-amber-400"
              >
                <Camera className="h-3.5 w-3.5" />
                Capture &amp; Extract
              </button>
            </div>
          </div>
        </div>
      )}

      {/* OCR Extraction Progress */}
      {ocrProgress !== null && (
        <div className="rounded-xl border border-indigo-200 bg-indigo-50/70 p-4 dark:border-indigo-800 dark:bg-indigo-950/30">
          <div className="flex items-center justify-between text-xs font-semibold text-indigo-900 dark:text-indigo-200">
            <span className="flex items-center gap-2">
              <Loader2 className="h-4 w-4 animate-spin" />
              Running On-Device Tesseract OCR…
            </span>
            <span className="font-mono-num">{ocrProgress}%</span>
          </div>
          <div className="mt-2 h-2 overflow-hidden rounded-full bg-indigo-200 dark:bg-indigo-900">
            <div
              className="h-full bg-indigo-800 transition-all dark:bg-indigo-400"
              style={{ width: `${ocrProgress}%` }}
            />
          </div>
        </div>
      )}

      {/* Two-Column Split: Scanned Photo / Extracted OCR Text + Instant Risk Analysis */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        <div className="space-y-4 lg:col-span-7">
          {capturedPreviewUrl && (
            <div className="overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900">
              <div className="flex items-center justify-between border-b border-slate-100 px-4 py-2.5 text-xs text-slate-600 dark:border-slate-800 dark:text-slate-400">
                <span>Captured Paper Page</span>
                <button
                  type="button"
                  onClick={() => {
                    setCapturedPreviewUrl(null);
                    setCapturedBase64Jpeg('');
                  }}
                  className="font-medium text-slate-700 hover:underline dark:text-slate-300"
                >
                  Clear Photo
                </button>
              </div>
              <img
                src={capturedPreviewUrl}
                alt="Scanned paper agreement"
                className="max-h-64 w-full object-contain bg-slate-50 dark:bg-slate-950"
              />
            </div>
          )}

          <div className="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
            <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
              <label
                htmlFor="ocr-extracted-text"
                className="text-sm font-semibold text-slate-900 dark:text-slate-100"
              >
                Extracted Agreement Text (Editable)
              </label>
              {ocrEngineLabel && (
                <span className="text-xs font-medium text-emerald-700 dark:text-emerald-400">
                  {ocrEngineLabel}
                </span>
              )}
            </div>
            <textarea
              id="ocr-extracted-text"
              rows={10}
              value={ocrText}
              onChange={(e) => handleTextChanged(e.target.value)}
              placeholder="Take a photo, upload an agreement image, or load the sample risky contract to run instant on-device clause detection."
              className="font-mono-num w-full rounded-lg border border-slate-300 bg-slate-50/50 p-3.5 text-xs leading-relaxed text-slate-900 placeholder:text-slate-400 focus:border-indigo-700 focus:outline-none dark:border-slate-700 dark:bg-slate-950 dark:text-slate-100"
            />
            <div className="mt-4 flex flex-wrap items-center justify-end gap-3">
              <button
                type="button"
                disabled={!ocrText.trim()}
                onClick={handleSaveOfflineScan}
                className="inline-flex min-h-[44px] items-center gap-2 rounded-lg border border-slate-300 bg-white px-4 text-sm font-medium text-slate-800 hover:bg-slate-50 disabled:opacity-50 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100 dark:hover:bg-slate-700"
              >
                <CheckCircle2 className="h-4 w-4 text-emerald-700 dark:text-emerald-400" />
                Save Local Scan to Vault
              </button>
              <button
                type="button"
                disabled={isAiAuditing || (!ocrText.trim() && !capturedBase64Jpeg)}
                onClick={handleRunAiDeepScan}
                className="inline-flex min-h-[44px] items-center gap-2 rounded-lg bg-indigo-900 px-4 text-sm font-semibold text-white hover:bg-indigo-800 disabled:opacity-50 dark:bg-indigo-600 dark:hover:bg-indigo-500"
              >
                {isAiAuditing ? (
                  <>
                    <Loader2 className="h-4 w-4 animate-spin" />
                    Running AI Deep Audit…
                  </>
                ) : (
                  <>
                    <Sparkles className="h-4 w-4" />
                    AI Deep Review &amp; Translate
                  </>
                )}
              </button>
            </div>
          </div>
        </div>

        {/* Live On-Device Risk Analysis Panel */}
        <div className="lg:col-span-5">
          <div className="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3.5 dark:border-slate-800">
              <div className="flex items-center gap-2">
                <ShieldAlert className="h-4 w-4 text-amber-700 dark:text-amber-400" />
                <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                  Instant On-Device Risk Check
                </h2>
              </div>
              {ocrText.trim() && (
                <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
                  {getCategoryTitle(detectAgreementCategory(ocrText))}
                </span>
              )}
            </div>

            {localFindings.length === 0 ? (
              <p className="py-8 text-center text-sm text-slate-500 dark:text-slate-400">
                Extracted clauses will be checked instantly here for missing notice periods, deposit traps, uncapped liability, or absent RTO/IMEI details.
              </p>
            ) : (
              <ul className="mt-4 space-y-3">
                {localFindings.map((finding) => (
                  <li
                    key={finding.id}
                    className="rounded-lg border border-slate-200 bg-slate-50/70 p-3.5 dark:border-slate-800 dark:bg-slate-950/60"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <RiskSeverityLabel severity={finding.severity} />
                    </div>
                    <h3 className="mt-1.5 text-sm font-semibold text-slate-900 dark:text-slate-100">
                      {finding.clauseTitle}
                    </h3>
                    <p className="mt-1 text-xs leading-relaxed text-slate-600 dark:text-slate-300">
                      {finding.explanation}
                    </p>
                    <div className="mt-2 border-t border-slate-200/70 pt-2 text-xs text-indigo-900 dark:border-slate-800 dark:text-indigo-300">
                      <span className="font-semibold">Recommended safeguard: </span>
                      {finding.suggestedFix}
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
