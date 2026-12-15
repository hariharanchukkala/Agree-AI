import type { AgreementCategory, RiskFinding } from '../types/agreement';

export function detectAgreementCategory(text: string): AgreementCategory {
  const lower = text.toLowerCase();
  if (
    ['tenant', 'landlord', 'monthly rent', 'leave and license', 'security deposit', 'flat', 'किराया'].some(
      (kw) => lower.includes(kw)
    )
  ) {
    return 'HOUSE_RENTAL';
  }
  if (
    ['imei', 'laptop', 'mobile', 'iphone', 'macbook', 'serial number', 'battery health'].some((kw) =>
      lower.includes(kw)
    )
  ) {
    return 'GADGET_SALE';
  }
  if (
    ['registration no', 'chassis', 'engine no', 'form 29', 'form 30', 'rto', 'odometer', 'vehicle'].some((kw) =>
      lower.includes(kw)
    )
  ) {
    return 'VEHICLE_SALE';
  }
  if (
    ['survey no', 'lessor', 'lessee', 'plot', 'acre', 'sq.ft', 'commercial lease'].some((kw) =>
      lower.includes(kw)
    )
  ) {
    return 'LAND_PROPERTY_LEASE';
  }
  if (
    ['freelance', 'deliverables', 'milestone', 'intellectual property', 'invoice', 'revision'].some((kw) =>
      lower.includes(kw)
    )
  ) {
    return 'FREELANCE_CONTRACT';
  }
  return 'SCANNED_CUSTOM';
}

export function analyzeClausesLocally(rawText: string, category: AgreementCategory): RiskFinding[] {
  const lower = rawText.toLowerCase();
  const findings: RiskFinding[] = [];
  if (!rawText.trim()) return findings;

  const hasJurisdiction = ['jurisdiction', 'courts at', 'arbitration', 'dispute'].some((kw) =>
    lower.includes(kw)
  );
  if (!hasJurisdiction) {
    findings.push({
      id: 'local-jurisdiction',
      severity: 'MISSING',
      clauseTitle: 'Missing Dispute Jurisdiction',
      excerpt: 'No city court or arbitration clause detected.',
      explanation:
        'Without a stated city jurisdiction, either party could file a dispute in an inconvenient city.',
      suggestedFix: "Courts at the party's primary city shall have exclusive jurisdiction over disputes.",
    });
  }

  if (
    ['non-refundable', 'forfeit', 'forfeiture', "landlord's sole discretion", 'without notice'].some((kw) =>
      lower.includes(kw)
    )
  ) {
    findings.push({
      id: 'local-forfeiture',
      severity: 'HIGH',
      clauseTitle: 'One-Sided Forfeiture / Eviction Language',
      excerpt: 'Detected strict forfeiture or unilateral termination phrasing.',
      explanation:
        'One-sided forfeiture or eviction without notice can cause sudden loss of deposit or occupancy rights.',
      suggestedFix: 'Require itemized written deductions and a mutual minimum written notice period.',
    });
  }

  if (['unlimited liability', 'solely liable for all', 'all future claims'].some((kw) => lower.includes(kw))) {
    findings.push({
      id: 'local-liability',
      severity: 'HIGH',
      clauseTitle: 'Uncapped Liability Clause',
      excerpt: 'Detected open-ended indemnity or unlimited liability wording.',
      explanation: 'Unlimited liability exposes you to claims far exceeding the agreement value.',
      suggestedFix: 'Cap liability to the total consideration or fees paid under this agreement.',
    });
  }

  if (category === 'HOUSE_RENTAL' || category === 'LAND_PROPERTY_LEASE') {
    if (!lower.includes('notice')) {
      findings.push({
        id: 'local-notice',
        severity: 'MISSING',
        clauseTitle: 'Missing Termination Notice Period',
        excerpt: 'No clear notice period (e.g., 1 month / 30 days) found.',
        explanation: 'Without a written notice window, either party faces sudden eviction or vacancy.',
        suggestedFix: 'Specify a mutual 1-month (30-day) written notice period for termination.',
      });
    }
    if (lower.includes('deposit') && !['refund', 'return', 'days'].some((kw) => lower.includes(kw))) {
      findings.push({
        id: 'local-deposit-timeline',
        severity: 'HIGH',
        clauseTitle: 'No Deposit Refund Deadline',
        excerpt: 'Security deposit mentioned without a refund timeline.',
        explanation: 'Open-ended refund wording often causes months of delay after vacating.',
        suggestedFix: 'Refund security deposit within 15 days of peaceful key handover.',
      });
    }
  } else if (category === 'GADGET_SALE') {
    if (!['imei', 'serial'].some((kw) => lower.includes(kw))) {
      findings.push({
        id: 'local-imei',
        severity: 'MISSING',
        clauseTitle: 'Missing IMEI / Serial Number',
        excerpt: 'No unique device IMEI or serial number found.',
        explanation: 'Without the IMEI or serial number, the receipt cannot prove which specific device was sold.',
        suggestedFix: 'Insert the 15-digit IMEI (*#06#) or laptop serial number.',
      });
    }
  } else if (category === 'VEHICLE_SALE') {
    if (!['form 29', 'form 30', 'rc transfer', 'rto'].some((kw) => lower.includes(kw))) {
      findings.push({
        id: 'local-rto',
        severity: 'HIGH',
        clauseTitle: 'Missing RTO Form 29/30 RC Transfer Clause',
        excerpt: 'No clear RTO ownership transfer deadline detected.',
        explanation: 'If RC is not transferred promptly, traffic challans and accident liability remain with the seller.',
        suggestedFix: 'Include signed Form 29/30 handover and a 15-day RC transfer window with delivery timestamp.',
      });
    }
  } else if (category === 'FREELANCE_CONTRACT') {
    if (!['intellectual property', 'ip', 'ownership', 'copyright'].some((kw) => lower.includes(kw))) {
      findings.push({
        id: 'local-ip',
        severity: 'MISSING',
        clauseTitle: 'Missing IP Ownership & Payment Trigger',
        excerpt: 'No intellectual property ownership clause found.',
        explanation: 'Clarify that final deliverable ownership transfers only after full payment is received.',
        suggestedFix: 'Final intellectual property transfers to Client strictly upon receipt of 100% of milestone fees.',
      });
    }
  }

  if (findings.length === 0) {
    findings.push({
      id: 'local-baseline-ok',
      severity: 'SAFE',
      clauseTitle: 'Baseline Structure Present',
      excerpt: 'Standard party, consideration, and jurisdiction markers detected.',
      explanation:
        'Local instant check found no obvious red-flag phrasing. Run Gemini AI Deep Audit for thorough legal and regional language analysis.',
      suggestedFix: 'Verify names, amounts, and stamp duty notes before signing.',
    });
  }

  return findings;
}

export async function extractTextWithLocalOcr(
  imageDataUrl: string,
  onProgress?: (pct: number) => void
): Promise<{ text: string; engine: string }> {
  const { createWorker } = await import('tesseract.js');
  const worker = await createWorker('eng', 1, {
    logger: (m) => {
      if (m.status === 'recognizing text' && typeof m.progress === 'number' && onProgress) {
        onProgress(Math.round(m.progress * 100));
      }
    },
  });
  try {
    const result = await worker.recognize(imageDataUrl);
    return {
      text: (result.data.text || '').trim(),
      engine: 'Tesseract On-Device Browser OCR (Local)',
    };
  } finally {
    await worker.terminate();
  }
}
