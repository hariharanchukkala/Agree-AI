import type {
  AgreementCategory,
  AgreementClause,
  AgreementRecord,
  AgreementTemplate,
} from '../types/agreement';

export const AGREEMENT_TEMPLATES: AgreementTemplate[] = [
  {
    category: 'HOUSE_RENTAL',
    title: 'House Rental',
    subtitle: '11-month residential leave & license',
    stampDutyGuidance:
      '11-month residential agreements typically use ₹100–₹500 e-Stamp paper; 12+ month leases require sub-registrar registration under Section 17 of the Registration Act, 1908.',
    voiceHintExample:
      'Create an 11-month house rent agreement in Bengaluru for ₹22,000/month and ₹1,00,000 deposit with 1 month notice.',
    fields: [
      { key: 'partyA', label: 'Landlord / Owner Full Name', placeholder: 'Ramesh Kulkarni', defaultValue: 'Ramesh Kulkarni' },
      { key: 'partyB', label: 'Tenant Full Name', placeholder: 'Ananya Sharma', defaultValue: 'Ananya Sharma' },
      { key: 'city', label: 'City & State', placeholder: 'Bengaluru, Karnataka', defaultValue: 'Bengaluru, Karnataka' },
      {
        key: 'address',
        label: 'Rented Property Address',
        placeholder: 'Flat 302, Green Park Residency, Indiranagar',
        defaultValue: 'Flat 302, Green Park Residency, Indiranagar, Bengaluru',
      },
      { key: 'rent', label: 'Monthly Rent (₹)', placeholder: '22000', defaultValue: '22000', isNumeric: true },
      { key: 'deposit', label: 'Refundable Security Deposit (₹)', placeholder: '100000', defaultValue: '100000', isNumeric: true },
      { key: 'durationMonths', label: 'Lease Term (Months)', placeholder: '11', defaultValue: '11', isNumeric: true },
      { key: 'noticeMonths', label: 'Notice Period (Months)', placeholder: '1', defaultValue: '1', isNumeric: true },
      {
        key: 'extras',
        label: 'Furnishing & Special Terms',
        placeholder: 'Fans, geyser, 1 covered parking',
        defaultValue: '2 ceiling fans, geyser, modular kitchen, 1 covered two-wheeler parking; society maintenance extra.',
        isMultiline: true,
      },
    ],
  },
  {
    category: 'GADGET_SALE',
    title: 'Mobile / Laptop Sale',
    subtitle: 'Second-hand device transfer & IMEI receipt',
    stampDutyGuidance:
      'Movable property sale receipt valid under Indian Contract Act, 1872. Keep original invoice copy and government ID verification for IMEI/serial protection.',
    voiceHintExample:
      'Draft a second-hand iPhone 15 sale receipt in Pune from Arjun to Kabir for ₹46,000 paid via UPI.',
    fields: [
      { key: 'partyA', label: 'Seller Full Name', placeholder: 'Arjun Mehta', defaultValue: 'Arjun Mehta' },
      { key: 'partyB', label: 'Buyer Full Name', placeholder: 'Kabir Verma', defaultValue: 'Kabir Verma' },
      { key: 'city', label: 'City & State', placeholder: 'Pune, Maharashtra', defaultValue: 'Pune, Maharashtra' },
      { key: 'deviceModel', label: 'Device Brand, Model & Storage', placeholder: 'Apple iPhone 15 (128GB, Black)', defaultValue: 'Apple iPhone 15 (128GB, Black)' },
      { key: 'imei', label: 'IMEI / Serial Number', placeholder: '356984120498211', defaultValue: '356984120498211' },
      { key: 'price', label: 'Agreed Sale Price (₹)', placeholder: '46000', defaultValue: '46000', isNumeric: true },
      { key: 'paymentMode', label: 'Payment Method & Reference', placeholder: 'UPI Transaction ID', defaultValue: 'UPI Transaction ID verified at handover' },
      {
        key: 'condition',
        label: 'Known Condition & Accessories',
        placeholder: 'Battery health, box, invoice',
        defaultValue: '89% battery health, original box & USB-C cable included, no screen cracks.',
        isMultiline: true,
      },
    ],
  },
  {
    category: 'LAND_PROPERTY_LEASE',
    title: 'Land / Property Lease',
    subtitle: 'Plot, shop, or agricultural lease terms',
    stampDutyGuidance:
      'Leases exceeding 11 months require compulsory registration and state-specific stamp duty under the Indian Stamp Act.',
    voiceHintExample:
      'Prepare a 3-year commercial shop lease in Jaipur for ₹35,000/month with 5% annual escalation.',
    fields: [
      { key: 'partyA', label: 'Lessor (Property Owner)', placeholder: 'Harishchand Agarwal', defaultValue: 'Harishchand Agarwal' },
      { key: 'partyB', label: 'Lessee (Tenant / Business)', placeholder: 'Maa Shakti Traders', defaultValue: 'Maa Shakti Traders' },
      { key: 'city', label: 'City & State', placeholder: 'Jaipur, Rajasthan', defaultValue: 'Jaipur, Rajasthan' },
      { key: 'plotInfo', label: 'Survey / Plot No. & Area', placeholder: 'Shop 14, Johari Bazaar (650 sq.ft)', defaultValue: 'Shop No. 14, Ground Floor, Johari Bazaar, Jaipur (650 sq.ft)' },
      { key: 'rent', label: 'Monthly Rent (₹)', placeholder: '35000', defaultValue: '35000', isNumeric: true },
      { key: 'deposit', label: 'Security Deposit (₹)', placeholder: '140000', defaultValue: '140000', isNumeric: true },
      { key: 'durationMonths', label: 'Lease Duration (Months)', placeholder: '36', defaultValue: '36', isNumeric: true },
      { key: 'escalation', label: 'Annual Escalation (%)', placeholder: '5', defaultValue: '5', isNumeric: true },
      { key: 'useType', label: 'Permitted Use', placeholder: 'Retail / Warehouse / Agricultural', defaultValue: 'Retail electronics and general merchandise shop; no hazardous storage.' },
    ],
  },
  {
    category: 'VEHICLE_SALE',
    title: 'Vehicle Sale',
    subtitle: 'Car / two-wheeler sale & Form 29/30 undertaking',
    stampDutyGuidance:
      'Pair with signed RTO Form 29 & Form 30 and record exact delivery date/time for challan and third-party liability cut-off.',
    voiceHintExample:
      'Create a car sale agreement for Maruti Swift DL-3C-AB-4821 in Delhi for ₹3,85,000 with 15-day RC transfer.',
    fields: [
      { key: 'partyA', label: 'Seller (Registered Owner)', placeholder: 'Vikram Singh', defaultValue: 'Vikram Singh' },
      { key: 'partyB', label: 'Buyer Full Name', placeholder: 'Neha Kapoor', defaultValue: 'Neha Kapoor' },
      { key: 'city', label: 'City & State', placeholder: 'New Delhi', defaultValue: 'New Delhi' },
      { key: 'vehicleModel', label: 'Vehicle Make, Model & Year', placeholder: 'Maruti Suzuki Swift VXi (2020)', defaultValue: 'Maruti Suzuki Swift VXi (2020)' },
      { key: 'regNo', label: 'Registration Number', placeholder: 'DL-3C-AB-4821', defaultValue: 'DL-3C-AB-4821' },
      { key: 'chassisEngine', label: 'Chassis & Engine Number', placeholder: 'CH / ENG digits', defaultValue: 'CH: MA3EJKD1S00849210 / ENG: K12MN7429104' },
      { key: 'odometer', label: 'Odometer Reading (km)', placeholder: '42500', defaultValue: '42500', isNumeric: true },
      { key: 'price', label: 'Total Sale Price (₹)', placeholder: '385000', defaultValue: '385000', isNumeric: true },
      { key: 'rcDays', label: 'RC Transfer Window (Days)', placeholder: '15', defaultValue: '15', isNumeric: true },
    ],
  },
  {
    category: 'FREELANCE_CONTRACT',
    title: 'Freelance Contract',
    subtitle: 'Scope, milestones, IP & payment protection',
    stampDutyGuidance:
      'Enforceable under the Indian Contract Act, 1872 and Information Technology Act, 2000 (Section 10A) via Aadhaar eSign.',
    voiceHintExample:
      'Draft a freelance UI/UX & web app contract between Kaveri Retail and Rohan Das for ₹75,000 in 3 milestones.',
    fields: [
      { key: 'partyA', label: 'Client / Company Name', placeholder: 'Kaveri Retail Pvt. Ltd.', defaultValue: 'Kaveri Retail Pvt. Ltd.' },
      { key: 'partyB', label: 'Freelancer / Consultant Name', placeholder: 'Rohan Das', defaultValue: 'Rohan Das' },
      { key: 'city', label: 'Governing City & State', placeholder: 'Hyderabad, Telangana', defaultValue: 'Hyderabad, Telangana' },
      {
        key: 'scope',
        label: 'Project Scope & Deliverables',
        placeholder: 'Design & development deliverables',
        defaultValue: 'Mobile storefront redesign (12 screens + clickable prototype + asset handoff)',
        isMultiline: true,
      },
      { key: 'fee', label: 'Total Project Fee (₹)', placeholder: '75000', defaultValue: '75000', isNumeric: true },
      { key: 'milestones', label: 'Payment Milestone Schedule', placeholder: '40% advance, 40% beta, 20% final', defaultValue: '40% upfront (₹30,000), 40% on prototype review (₹30,000), 20% on final handoff (₹15,000)' },
      { key: 'timelineDays', label: 'Delivery Timeline (Days)', placeholder: '30', defaultValue: '30', isNumeric: true },
      { key: 'revisions', label: 'Included Revision Rounds', placeholder: '2', defaultValue: '2', isNumeric: true },
    ],
  },
];

export function getTemplateByCategory(category: AgreementCategory): AgreementTemplate {
  return AGREEMENT_TEMPLATES.find((t) => t.category === category) || AGREEMENT_TEMPLATES[0];
}

export function getStampGuidance(category: AgreementCategory): string {
  if (category === 'SCANNED_CUSTOM') {
    return 'Verify original stamp paper value and witness signatures if the physical document governs immovable property.';
  }
  return getTemplateByCategory(category).stampDutyGuidance;
}

export function getCategoryTitle(category: AgreementCategory): string {
  if (category === 'SCANNED_CUSTOM') return 'Scanned Agreement';
  return getTemplateByCategory(category).title;
}

export function buildDraftFromTemplate(
  category: AgreementCategory,
  values: Record<string, string>
): AgreementRecord {
  const now = Date.now();
  const id = crypto.randomUUID();
  const val = (k: string, fallback = '') => (values[k] || '').trim() || fallback;

  const partyA = val('partyA', 'First Party');
  const partyB = val('partyB', 'Second Party');
  const city = val('city', 'India');

  let title = '';
  let amountInr = '';
  let plainEnglishSummary = '';
  let clauses: AgreementClause[] = [];

  if (category === 'HOUSE_RENTAL') {
    const address = val('address', 'Subject Residential Premises');
    const rent = val('rent', '22000');
    const deposit = val('deposit', '100000');
    const duration = val('durationMonths', '11');
    const notice = val('noticeMonths', '1');
    const extras = val('extras', 'Standard fixtures and fittings.');
    amountInr = rent;
    title = `Residential Rental Agreement (${duration} Months)`;
    plainEnglishSummary = `${duration}-month house rental at ${address} for ₹${rent}/month with a ₹${deposit} refundable deposit and ${notice}-month notice period.`;
    clauses = [
      {
        number: 1,
        heading: 'Parties & Premises',
        body: `This Residential Leave and License Agreement is executed at ${city} between ${partyA} ('Landlord') and ${partyB} ('Tenant') for the residential premises at ${address}.`,
        plainSummary: 'Confirms owner, tenant, and exact rented home address.',
      },
      {
        number: 2,
        heading: 'Term of Occupation',
        body: `The license remains in force for ${duration} months. Renewal beyond ${duration} months requires mutual written consent.`,
        plainSummary: `Sets the rental period to ${duration} months without automatic lock-in.`,
      },
      {
        number: 3,
        heading: 'Monthly Rent & Due Date',
        body: `The Tenant shall pay ₹${rent} per month on or before the 5th of each calendar month via UPI or bank transfer.`,
        plainSummary: `Monthly rent is ₹${rent}, paid digitally by the 5th of each month.`,
      },
      {
        number: 4,
        heading: 'Security Deposit & Refund',
        body: `Tenant has paid a refundable interest-free security deposit of ₹${deposit}, to be returned within 15 days of peaceful key handover after verified utility deductions.`,
        plainSummary: `Protects your ₹${deposit} deposit with a mandatory 15-day refund window.`,
      },
      {
        number: 5,
        heading: 'Notice Period & Jurisdiction',
        body: `Either party may terminate with ${notice} month(s) prior written notice. Included fittings: ${extras}. Courts at ${city} hold jurisdiction.`,
        plainSummary: `Either side can exit with ${notice} month(s) written notice.`,
      },
    ];
  } else if (category === 'GADGET_SALE') {
    const model = val('deviceModel', 'Pre-Owned Device');
    const imei = val('imei', 'Not Specified');
    const price = val('price', '46000');
    const payment = val('paymentMode', 'UPI');
    const condition = val('condition', 'Tested at handover.');
    amountInr = price;
    title = `Second-Hand Device Sale — ${model}`;
    plainEnglishSummary = `Sale of pre-owned ${model} (IMEI/Serial: ${imei}) from ${partyA} to ${partyB} for ₹${price}.`;
    clauses = [
      {
        number: 1,
        heading: 'Seller & Buyer Identification',
        body: `This Sale Receipt is executed at ${city} between ${partyA} ('Seller') and ${partyB} ('Buyer') for ${model}.`,
        plainSummary: 'Names the seller, buyer, and device being sold.',
      },
      {
        number: 2,
        heading: 'IMEI / Serial Verification',
        body: `IMEI / Serial Number: ${imei}. Seller confirms lawful ownership free of EMI locks, theft reports, or hypothecation.`,
        plainSummary: `Locks the exact device identifier (${imei}) and confirms clean title.`,
      },
      {
        number: 3,
        heading: 'Consideration & Condition',
        body: `Agreed sale price of ₹${price} paid via ${payment}. Recorded condition: ${condition}`,
        plainSummary: `Confirms ₹${price} payment and documents physical condition at handover.`,
      },
      {
        number: 4,
        heading: 'Indemnity & Jurisdiction',
        body: `Seller indemnifies Buyer against any pre-sale ownership claim or carrier block prior to delivery. Subject to ${city} courts.`,
        plainSummary: 'Protects buyer if any pre-sale dispute surfaces later.',
      },
    ];
  } else if (category === 'LAND_PROPERTY_LEASE') {
    const plotInfo = val('plotInfo', 'Demised Premises');
    const rent = val('rent', '35000');
    const deposit = val('deposit', '140000');
    const duration = val('durationMonths', '36');
    const escalation = val('escalation', '5');
    const useType = val('useType', 'Commercial retail use');
    amountInr = rent;
    title = `Property Lease Agreement (${duration} Months)`;
    plainEnglishSummary = `${duration}-month property lease for ${plotInfo} at ₹${rent}/month (${escalation}% yearly escalation) and ₹${deposit} deposit.`;
    clauses = [
      {
        number: 1,
        heading: 'Lessor, Lessee & Property Schedule',
        body: `Executed at ${city} between ${partyA} ('Lessor') and ${partyB} ('Lessee') for ${plotInfo}.`,
        plainSummary: 'Identifies landlord, business tenant, and plot/shop dimensions.',
      },
      {
        number: 2,
        heading: 'Lease Tenure & Registration',
        body: `Lease term is ${duration} months. For leases of 12 months or longer, both parties shall register the deed with the Sub-Registrar under Section 17 of the Registration Act, 1908.`,
        plainSummary: `Sets ${duration}-month tenure and highlights legal registration requirement.`,
      },
      {
        number: 3,
        heading: 'Rent, Escalation & Deposit',
        body: `Monthly rent of ₹${rent} with ${escalation}% annual escalation, plus ₹${deposit} refundable security deposit.`,
        plainSummary: `Rent starts at ₹${rent}/month and increases ${escalation}% every 12 months.`,
      },
      {
        number: 4,
        heading: 'Permitted Use & Cure Notice',
        body: `Permitted use: ${useType}. No unauthorized sub-letting. 30-day written cure notice applies prior to termination. Jurisdiction: ${city}.`,
        plainSummary: 'Clarifies permitted business use and gives a 30-day cure period.',
      },
    ];
  } else if (category === 'VEHICLE_SALE') {
    const model = val('vehicleModel', 'Motor Vehicle');
    const regNo = val('regNo', 'REG-PENDING');
    const chassisEngine = val('chassisEngine', 'As per RC');
    const odometer = val('odometer', '42500');
    const price = val('price', '385000');
    const rcDays = val('rcDays', '15');
    amountInr = price;
    title = `Vehicle Sale Undertaking — ${regNo}`;
    plainEnglishSummary = `Sale of ${model} (${regNo}) for ₹${price} with RTO Form 29/30 ownership transfer within ${rcDays} days.`;
    clauses = [
      {
        number: 1,
        heading: 'Vehicle Particulars',
        body: `Executed at ${city} between ${partyA} ('Seller') and ${partyB} ('Buyer') for ${model}, Registration ${regNo}, ${chassisEngine}, odometer ${odometer} km.`,
        plainSummary: 'Records registration, chassis/engine numbers, and odometer reading.',
      },
      {
        number: 2,
        heading: 'Sale Consideration & Encumbrance',
        body: `Sale price ₹${price}. Seller confirms vehicle is free from bank hypothecation (or provides Form 35 NOC) and unpaid challans prior to delivery.`,
        plainSummary: `Confirms ₹${price} price and clean NOC / challan status at handover.`,
      },
      {
        number: 3,
        heading: 'RTO Form 29/30 & Liability Cut-Off',
        body: `Signed Form 29 & 30 handed over; Buyer shall complete RC transfer within ${rcDays} days. Post-delivery challans and accidents rest with Buyer.`,
        plainSummary: `Requires RC transfer in ${rcDays} days and separates pre/post-sale liability.`,
      },
    ];
  } else {
    const scope = val('scope', 'Design & software deliverables');
    const fee = val('fee', '75000');
    const milestones = val('milestones', '40% upfront, 40% beta, 20% final');
    const timeline = val('timelineDays', '30');
    const revisions = val('revisions', '2');
    amountInr = fee;
    title = `Freelance Service Contract — ${partyB}`;
    plainEnglishSummary = `Freelance agreement for ₹${fee} over ${timeline} days with ${revisions} revision rounds and IP transfer upon full payment.`;
    clauses = [
      {
        number: 1,
        heading: 'Engagement & Scope of Work',
        body: `Independent Contractor Agreement at ${city} between ${partyA} ('Client') and ${partyB} ('Freelancer'). Deliverables: ${scope}.`,
        plainSummary: 'Locks deliverables so extra requests remain out-of-scope.',
      },
      {
        number: 2,
        heading: 'Fees, Milestones & Revisions',
        body: `Total fee ₹${fee} payable per ${milestones}. Delivery in ${timeline} days; includes ${revisions} structured revision rounds.`,
        plainSummary: `Fixes ₹${fee} milestone payouts and caps free revisions at ${revisions}.`,
      },
      {
        number: 3,
        heading: 'Intellectual Property & Kill Fee',
        body: `Final IP transfers to Client strictly upon receipt of 100% of fees. Mid-project cancellation requires paying completed milestones plus 15% kill fee. Courts at ${city} hold jurisdiction.`,
        plainSummary: 'Protects freelancer IP before full payment and includes fair cancellation cover.',
      },
    ];
  }

  return {
    id,
    title,
    category,
    partyAName: partyA,
    partyBName: partyB,
    locationCity: city,
    amountInr,
    status: 'DRAFT',
    plainEnglishSummary,
    clauses,
    rawText: '',
    riskFindings: [],
    translations: {},
    seal: null,
    sourceType: 'TEMPLATE',
    createdAtMillis: now,
    updatedAtMillis: now,
  };
}

export function formatReadableAgreement(record: AgreementRecord): string {
  if (!record.clauses.length) return record.rawText;
  return [
    record.title.toUpperCase(),
    `Parties: ${record.partyAName} and ${record.partyBName}`,
    record.locationCity ? `Place: ${record.locationCity}` : '',
    record.amountInr ? `Consideration: ₹${record.amountInr}` : '',
    '',
    ...record.clauses.map((c) => `${c.number}. ${c.heading}\n${c.body}\n`),
  ]
    .filter((line) => line !== undefined)
    .join('\n')
    .trim();
}

export const INITIAL_SEED_AGREEMENTS: AgreementRecord[] = [
  {
    id: 'seed-rental-bengaluru-01',
    title: 'Residential Rental Agreement (11 Months)',
    category: 'HOUSE_RENTAL',
    partyAName: 'Ramesh Kulkarni',
    partyBName: 'Ananya Sharma',
    locationCity: 'Bengaluru, Karnataka',
    amountInr: '22000',
    status: 'SIGNED',
    plainEnglishSummary:
      '11-month flat rental in Indiranagar, Bengaluru at ₹22,000/month with ₹1,00,000 refundable deposit and 1-month notice period.',
    clauses: [
      {
        number: 1,
        heading: 'Parties & Premises',
        body: "This Residential Leave and License Agreement is executed at Bengaluru between Ramesh Kulkarni ('Landlord') and Ananya Sharma ('Tenant') for Flat 302, Green Park Residency, Indiranagar.",
        plainSummary: 'Names the owner, tenant, and exact flat address.',
      },
      {
        number: 2,
        heading: 'Rent & Security Deposit',
        body: 'Monthly rent is ₹22,000 due by the 5th of each month. Refundable interest-free security deposit of ₹1,00,000 shall be returned within 15 days of key handover.',
        plainSummary: '₹22,000 monthly rent; ₹1,00,000 deposit must be returned within 15 days of moving out.',
      },
      {
        number: 3,
        heading: 'Notice Period & Exit',
        body: 'Either party may terminate after a 3-month initial lock-in by giving 1 month written notice.',
        plainSummary: 'Requires 3 months stay minimum, then 1 month written notice to vacate.',
      },
    ],
    rawText: '',
    riskFindings: [
      {
        id: 'rf-1',
        severity: 'SAFE',
        clauseTitle: '15-Day Deposit Refund Timeline',
        excerpt: 'Security deposit of ₹1,00,000 shall be returned within 15 days of key handover.',
        explanation: 'Explicitly protects the tenant against arbitrary deposit delays.',
        suggestedFix: 'Keep bank transfer receipt and exit inspection photos at handover.',
      },
      {
        id: 'rf-2',
        severity: 'MEDIUM',
        clauseTitle: 'Painting Deduction Not Capped',
        excerpt: 'Normal wear and tear not separated from repainting charges.',
        explanation: "Landlords sometimes deduct 1 full month's rent for repainting even after short stays.",
        suggestedFix: 'Add a note waiving full repainting charges if tenancy is under 11 months.',
      },
    ],
    translations: {
      hi: {
        languageCode: 'hi',
        translatedTitle: 'आवासीय किराया अनुबंध (11 महीने)',
        plainSummary:
          'बेंगलुरु के इंदिरानगर में फ्लैट 302 के लिए 11 महीने का किराया समझौता: ₹22,000 मासिक किराया, ₹1,00,000 रिफंडेबल सिक्योरिटी डिपॉजिट और 1 महीने का नोटिस।',
        clauses: [
          {
            number: 1,
            translatedHeading: 'पक्षकार और संपत्ति का विवरण',
            translatedBody:
              'यह 11 महीने का आवासीय किराया समझौता बेंगलुरु में मकान मालिक रमेश कुलकर्णी और किरायेदार अनन्या शर्मा के बीच फ्लैट 302, ग्रीन पार्क रेजीडेंसी के लिए किया गया है।',
            plainExplanation: 'इसमें मालिक, किरायेदार और फ्लैट का पूरा पता स्पष्ट रूप से दर्ज है।',
          },
          {
            number: 2,
            translatedHeading: 'किराया और सिक्योरिटी डिपॉजिट',
            translatedBody:
              'मासिक किराया ₹22,000 हर महीने की 5 तारीख तक देय है। चाबी वापस करने के 15 दिनों के भीतर ₹1,00,000 की सिक्योरिटी राशि लौटाई जाएगी।',
            plainExplanation: 'मकान खाली करने के 15 दिन के अंदर आपका ₹1,00,000 डिपॉजिट वापस मिलना तय है।',
          },
          {
            number: 3,
            translatedHeading: 'नोटिस अवधि और समाप्ति',
            translatedBody:
              '3 महीने की शुरुआती लॉक-इन अवधि के बाद कोई भी पक्ष 1 महीने का लिखित नोटिस देकर समझौता समाप्त कर सकता है।',
            plainExplanation: 'कम से कम 3 महीने रहना होगा, उसके बाद 1 महीने पहले लिखित सूचना देकर खाली कर सकते हैं।',
          },
        ],
        localizedRisks: [
          {
            id: 'rf-hi-2',
            severity: 'MEDIUM',
            clauseTitle: 'पेंटिंग खर्च की सीमा तय नहीं',
            excerpt: 'सामान्य टूट-फूट और पेंटिंग शुल्क अलग से स्पष्ट नहीं हैं।',
            explanation: 'स्पष्ट सीमा न होने पर खाली करते समय पूरा एक महीने का किराया पेंटिंग के नाम पर काटा जा सकता है।',
            suggestedFix: 'शामिल करें कि 11 महीने से कम रहने पर केवल वास्तविक क्षति का ही शुल्क लिया जाएगा।',
          },
        ],
        keyObligations: [
          'हर महीने की 5 तारीख तक ₹22,000 किराया भुगतान',
          'चाबी सौंपने के 15 दिनों में ₹1,00,000 डिपॉजिट वापसी',
          'छोड़ने से 1 महीने पहले लिखित नोटिस आवश्यक',
        ],
        generatedAtIso: '2026-12-10T11:20:00+05:30',
      },
    },
    seal: {
      signerName: 'Ananya Sharma',
      aadhaarLastFour: '4829',
      aadhaarTxnId: 'UIDAI-ESIGN-904821',
      authMethod: 'Aadhaar eSign OTP + Phone Biometric Sensor',
      biometricVerified: true,
      deviceName: 'Mobile Web Biometric Vault',
      deviceFingerprintHash: '7c91e3a8b4120f5d',
      documentSha256: 'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855',
      timestampIso: '2026-12-10 11:24:18 IST',
      sealSerialNumber: 'AGREE-IN-2026-4829A1',
    },
    sourceType: 'TEMPLATE',
    createdAtMillis: Date.now() - 86_400_000 * 4,
    updatedAtMillis: Date.now() - 86_400_000 * 4,
  },
  {
    id: 'seed-laptop-pune-02',
    title: 'Second-Hand MacBook Air M2 Sale',
    category: 'GADGET_SALE',
    partyAName: 'Siddharth Nair',
    partyBName: 'Priya Deshmukh',
    locationCity: 'Pune, Maharashtra',
    amountInr: '62000',
    status: 'REVIEWED',
    plainEnglishSummary:
      'Used MacBook Air M2 sale in Pune for ₹62,000. Missing original GST invoice check & battery/defect disclosure.',
    clauses: [
      {
        number: 1,
        heading: 'Device & Parties',
        body: "Siddharth Nair ('Seller') agrees to sell one used Apple MacBook Air M2 (8GB/256GB, Serial C02XK941MD6R) to Priya Deshmukh ('Buyer') for ₹62,000.",
        plainSummary: 'Identifies buyer, seller, price (₹62,000), and laptop serial number.',
      },
      {
        number: 2,
        heading: 'Payment & Handover',
        body: 'Buyer pays ₹62,000 via UPI on handover. Seller transfers Apple ID / Activation Lock sign-out at the time of delivery.',
        plainSummary: 'Payment via UPI once Activation Lock / Find My Mac is signed out.',
      },
    ],
    rawText: '',
    riskFindings: [
      {
        id: 'rf-lap-1',
        severity: 'MISSING',
        clauseTitle: 'Missing Original Tax Invoice Clause',
        excerpt: 'No mention of original purchase bill or warranty transfer.',
        explanation: 'Without an original GST invoice copy, service centres may refuse warranty or ownership checks.',
        suggestedFix: 'Attach copy of original purchase invoice and confirm seller holds full title.',
      },
      {
        id: 'rf-lap-2',
        severity: 'HIGH',
        clauseTitle: 'No Hidden Defect / Battery Health Disclosure',
        excerpt: 'As-is handover without disclosing battery cycle count or water damage history.',
        explanation: 'Protects the buyer from undisclosed liquid damage or logic-board faults discovered within 48 hours.',
        suggestedFix: 'Record battery cycle count and confirm zero liquid/display repair history.',
      },
    ],
    translations: {},
    seal: null,
    sourceType: 'TEMPLATE',
    createdAtMillis: Date.now() - 3_600_000 * 5,
    updatedAtMillis: Date.now() - 3_600_000 * 5,
  },
];
