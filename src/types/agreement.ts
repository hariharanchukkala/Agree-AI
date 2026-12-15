export type LanguageCode = 'en' | 'hi' | 'ta' | 'te' | 'bn' | 'mr' | 'kn';

export interface LanguageOption {
  code: LanguageCode;
  englishName: string;
  nativeName: string;
  speechLocale: string;
}

export const SUPPORTED_LANGUAGES: LanguageOption[] = [
  { code: 'en', englishName: 'English', nativeName: 'English', speechLocale: 'en-IN' },
  { code: 'hi', englishName: 'Hindi', nativeName: 'हिन्दी', speechLocale: 'hi-IN' },
  { code: 'ta', englishName: 'Tamil', nativeName: 'தமிழ்', speechLocale: 'ta-IN' },
  { code: 'te', englishName: 'Telugu', nativeName: 'తెలుగు', speechLocale: 'te-IN' },
  { code: 'bn', englishName: 'Bengali', nativeName: 'বাংলা', speechLocale: 'bn-IN' },
  { code: 'mr', englishName: 'Marathi', nativeName: 'मराठी', speechLocale: 'mr-IN' },
  { code: 'kn', englishName: 'Kannada', nativeName: 'ಕನ್ನಡ', speechLocale: 'kn-IN' },
];

export type AgreementCategory =
  | 'HOUSE_RENTAL'
  | 'GADGET_SALE'
  | 'LAND_PROPERTY_LEASE'
  | 'VEHICLE_SALE'
  | 'FREELANCE_CONTRACT'
  | 'SCANNED_CUSTOM';

export type AgreementStatus = 'DRAFT' | 'REVIEWED' | 'SIGNED';

export type RiskSeverity = 'HIGH' | 'MEDIUM' | 'MISSING' | 'SAFE';

export interface AgreementClause {
  number: number;
  heading: string;
  body: string;
  plainSummary: string;
}

export interface RiskFinding {
  id: string;
  severity: RiskSeverity;
  clauseTitle: string;
  excerpt: string;
  explanation: string;
  suggestedFix: string;
}

export interface ClauseTranslation {
  number: number;
  translatedHeading: string;
  translatedBody: string;
  plainExplanation: string;
}

export interface LocalizedTranslation {
  languageCode: LanguageCode;
  translatedTitle: string;
  plainSummary: string;
  clauses: ClauseTranslation[];
  localizedRisks: RiskFinding[];
  keyObligations: string[];
  generatedAtIso: string;
}

export interface DigitalSeal {
  signerName: string;
  aadhaarLastFour: string;
  aadhaarTxnId: string;
  authMethod: string;
  biometricVerified: boolean;
  deviceName: string;
  deviceFingerprintHash: string;
  documentSha256: string;
  timestampIso: string;
  sealSerialNumber: string;
}

export interface AgreementRecord {
  id: string;
  title: string;
  category: AgreementCategory;
  partyAName: string;
  partyBName: string;
  locationCity: string;
  amountInr: string;
  status: AgreementStatus;
  plainEnglishSummary: string;
  clauses: AgreementClause[];
  rawText: string;
  riskFindings: RiskFinding[];
  translations: Partial<Record<LanguageCode, LocalizedTranslation>>;
  seal: DigitalSeal | null;
  sourceType: 'TEMPLATE' | 'VOICE_AI' | 'OCR_SCAN';
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface TemplateField {
  key: string;
  label: string;
  placeholder: string;
  defaultValue: string;
  isMultiline?: boolean;
  isNumeric?: boolean;
}

export interface AgreementTemplate {
  category: AgreementCategory;
  title: string;
  subtitle: string;
  stampDutyGuidance: string;
  voiceHintExample: string;
  fields: TemplateField[];
}
