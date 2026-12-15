# AgreeAI: Project Analysis & Product Design

**Concept-stage assessment | 15 December 2026**

## 1. Executive summary
AgreeAI is a proposed mobile-first platform that helps individuals, freelancers and small businesses create, review, scan and digitally sign everyday agreements. Its value is not merely AI-generated legal text. It is a guided workflow that reduces drafting friction, explains important terms, catches missing or inconsistent information, and provides a trustworthy signing and record-keeping process.

The concept addresses a real usability problem, but it sits in a high-trust, legally sensitive category. It should not launch as an unrestricted AI lawyer or claim that a phone fingerprint creates a legally valid signature. The recommended product is a template-led agreement assistant with human-confirmed inputs, controlled AI assistance, clear legal boundaries and integration with an authorised eSign provider.

## 2. Problem statement
People often create routine agreements using copied templates, informal messages or expensive intermediaries. They may not understand clauses, notice missing terms, or know when stamp duty, registration, witnesses or professional advice are required. Paper agreements are also difficult to search and review on a phone.

- Drafting from generic templates is time-consuming and error-prone.
- Legal language is difficult for non-specialists to understand.
- Parties coordinate edits and signatures across multiple channels.
- Existing paper agreements are hard to extract, compare and review.
- Users can confuse a biometric unlock or image of a thumbprint with a legally recognised electronic signature.

## 3. Proposed solution
A guided mobile workspace takes users from a plain-language description to a reviewed agreement and, where legally and operationally appropriate, an eSigned final document.

| Capability | User value | Required control |
|---|---|---|
| Template-led drafting | Faster first draft | Lawyer-reviewed, versioned templates |
| Voice and guided input | Less typing | Confirm every extracted fact |
| AI review | Understand clauses and identify gaps | Guidance, not legal opinion |
| Paper scan | Make documents searchable | OCR confidence and source highlighting |
| eSign integration | Remote signing with evidence | Authorised ESP / licensed CA, explicit consent |
| Secure vault | Find completed agreements | Encryption, access controls, retention and export |

## 4. Target users and use cases
- Individuals, tenants and landlords: residential rental agreement drafts.
- Consumers: second-hand phone / laptop sale receipt and terms.
- Vehicle buyers and sellers: sale documentation and handover checklist.
- Freelancers: scope, milestones, payment and IP clauses.
- Small businesses: basic service and vendor agreements.
- Property owners: lease and property-related workflows, only after legal and state-specific review.

**MVP priority:** start with two or three lower-complexity, high-frequency templates. Do not promise that complex land or property-sale transactions can be completed through a generic eSign workflow.

## 5. User journey
1. Select a template or scan an existing agreement.
2. Enter parties, dates, amounts, location, purpose and key terms through a guided form or voice input.
3. Review extracted facts and correct errors before generation.
4. Generate a structured draft from an approved template and controlled clause library.
5. Run completeness checks plus AI-assisted explanation and risk flagging.
6. Show each party the final document, version and consent language.
7. For eligible documents, hand off the signing request to an authorised eSign provider.
8. Verify returned signature evidence and store the final document and audit events.
9. Allow download, controlled sharing, access revocation and deletion subject to retention obligations.

## 6. Product modules
- **Template catalogue:** categories, eligibility notes, state/version metadata.
- **Agreement builder:** guided forms, conditional fields, voice input.
- **Document generation:** clause assembly, numbering and PDF export.
- **AI review assistant:** plain-language summaries, missing-term flags and contradictions.
- **Paper scanner:** camera capture, OCR, page ordering and extraction.
- **Identity and signing:** consent, eSign provider handoff and signature validation.
- **Agreement vault:** encrypted files, versions and audit trail.
- **Legal operations console:** template publishing, versioning and issue tracking.

## 7. AI design and guardrails
Use a hybrid architecture. Deterministic rules should handle required fields, dates, amount consistency, missing signatures and template eligibility. A language model can explain clauses, summarise scanned content and suggest questions, but should not invent statutory requirements or silently rewrite legal obligations.

- Retrieve clauses only from a reviewed, version-controlled library.
- Attach template clause IDs or source references to explanations where possible.
- Separate facts extracted from user input from model-generated suggestions.
- Require explicit user approval for every material change.
- Show uncertainty and OCR confidence; do not silently fill low-confidence fields.
- Do not score a contract as legally safe or guarantee enforceability.
- Test for hallucinations, omissions, bias and multilingual quality.

## 8. Proposed technical architecture
| Layer | Suggested components | Design notes |
|---|---|---|
| Mobile client | Flutter or native Android/iOS, camera, voice, secure local storage | Mobile-first and low-bandwidth |
| Document intelligence | OCR, layout parser, speech-to-text, language detection | Correction and confidence display |
| Agreement engine | Template renderer, clause library, validation rules | Deterministic core; jurisdiction metadata |
| AI services | LLM for explanation and summarisation; retrieval layer | No unconstrained legal drafting |
| Backend | API gateway, authentication, consent service, encrypted document store | Least privilege and tenant isolation |
| Signing integration | Authorised eSign ESP / licensed CA APIs | Sandbox, callbacks, certificate validation |
| Observability | Security logs, error tracking, abuse monitoring | Avoid logging Aadhaar, biometrics or unnecessary document text |

## 9. Signing, biometrics and trust model
These are separate responsibilities:

1. **Device biometric unlock:** the operating system confirms a locally enrolled user passed a device-authentication prompt. AgreeAI should receive only a success/failure result where supported. It must not collect or store fingerprint images or templates.
2. **Aadhaar eSign:** integrate through an authorised eSign Service Provider. The provider performs the prescribed identity-authentication and digital-signature process. AgreeAI must obtain and retain signer consent and required application-side logs as specified by the provider and applicable rules.
3. **Digital seal:** show actual cryptographic signature status and provider/certificate evidence. A decorative thumbprint-style graphic may be used only as a visual motif and must never imply that AgreeAI captured a fingerprint or that the graphic itself is a legal signature.
4. **Timestamp and integrity:** preserve provider-supplied signing time, document hash, certificate/signature validation result and audit events. A device ID alone is not proof of identity or legal execution.

The CCA describes eSign as an online electronic-signature service integrated into applications and facilitated by licensed Certifying Authorities. Its FAQ says an external application can act as an Application Service Provider (ASP) of an eSign Service Provider (ESP), with consent and logs handled by the ASP. AgreeAI should partner with an authorised provider rather than issue signatures itself.

## 10. Legal and regulatory considerations
This is a product-design summary, not legal advice. Obtain Indian counsel and provider review before launch. Applicability depends on the document, parties, state, transaction and execution method.

- **Information Technology Act, 2000:** electronic records and electronic signatures are recognised within the Act's framework. Section 10A supports contracts formed through electronic means. Confirm that the specific document and execution method are eligible.
- **Aadhaar eSign:** follow the current CCA framework and selected ESP requirements for onboarding, consent, authentication, logging and signature validation.
- **Stamp duty:** eSigning does not automatically pay stamp duty. Duty, payment method, timing and admissibility can vary by instrument and state. Do not show a universal rate without jurisdiction and document details.
- **Registration:** some immovable-property instruments and leases may require registration under the Registration Act, 1908 and state amendments/rules. eSign alone does not replace presentation to the appropriate registration authority where compulsory registration applies.
- **Property-sale caveat:** the First Schedule to the IT Act has been amended over time. Do not rely on older copies that still list contracts for sale/conveyance of immovable property as excluded. Verify the current consolidated law and separate registration/stamp requirements for each property workflow.
- **Data protection:** the DPDP Act, 2023 and DPDP Rules, 2025 establish obligations around lawful processing, notice, consent, safeguards and individual rights, with commencement staged by notification. Map actual go-live dates and obligations before launch.
- **Aadhaar handling:** minimise Aadhaar data. Do not store raw biometric information. Use only permitted provider flows and offer an alternative route where appropriate.

Each template should carry an eligibility panel stating what the app can do, what it cannot do, whether state-specific stamp/registration steps may apply, and when a lawyer or registration professional is needed.

## 11. Privacy and security requirements
- Collect only fields necessary for the chosen agreement.
- Encrypt data in transit and at rest; protect keys using managed key services or hardware-backed controls.
- Use role-based access, strong account recovery and session controls.
- Keep raw Aadhaar identifiers, OTPs and biometric data out of logs and analytics.
- Obtain explicit consent for scanning, AI processing, sharing and eSign initiation.
- Offer deletion/export controls and a documented retention schedule, subject to legal obligations and disputes.
- Protect signed documents with audit events, version history and cryptographic hashes.
- Conduct threat modelling, penetration testing, vendor due diligence and incident-response exercises before public launch.

## 12. Offline capability
Offline-first is feasible for drafting and document access, but not every trust operation.

| Can work offline | Requires connectivity / external service |
|---|---|
| Open cached templates and saved drafts | Aadhaar eSign authentication and signing |
| Edit form fields and save locally | Remote identity checks and provider callbacks |
| View previously downloaded documents | Remote timestamp or certificate-status checks |
| Run limited local checks if packaged | Cloud AI review, sync, sharing and account recovery |

The interface must distinguish **saved on this device**, **uploaded and synchronised**, and **signed and verified**.

## 13. MVP and roadmap
| Stage | Scope | Exit criteria |
|---|---|---|
| 0. Discovery | User interviews, lawyer review, ESP feasibility, state selection | Validated problem and compliance map |
| 1. Prototype | 2–3 templates, guided form, PDF generation, plain-language help | Users complete drafts and correct facts |
| 2. Private pilot | OCR, risk checklist, secure vault, consent UX | Measured extraction and review quality |
| 3. Signing pilot | ESP sandbox then production onboarding | Provider-approved end-to-end signing |
| 4. Expansion | Regional languages, more templates, business workflows, state rules | Quality and support capacity scale safely |

Suggested first templates: residential rental draft for one selected state and term range, second-hand movable-goods sale agreement, and freelancer service agreement. Keep property sale/conveyance out of the initial automated-signing promise.

## 14. Business model options
- Freemium: limited free drafts and paid downloads / advanced review.
- Pay-per-agreement: one-time fee for generation, review and signing facilitation.
- Subscription: recurring plans for freelancers, brokers or small businesses.
- B2B / embedded: APIs or branded workflows for property managers and business platforms.

Signing fees may be controlled by the ESP. Display provider charges, stamp duty, registration fees, taxes and professional review separately.

## 15. Main risks and mitigations
| Risk | Mitigation |
|---|---|
| Incorrect legal output | Reviewed templates, bounded AI, lawyer review and disclaimers |
| OCR / speech errors | Confidence display, source highlighting and mandatory confirmation |
| False legal-validity claims | Provider-backed eSign, eligibility gates and clear status labels |
| Stamp / registration omissions | Jurisdiction-aware checks and escalation |
| Privacy breach | Minimisation, encryption, access control and audits |
| Fraud / repudiation | Version lock, hash, consent, provider evidence and audit trail |
| Language errors | Human confirmation, language testing and conservative fallback |

## 16. Positioning and differentiation
AgreeAI competes with template websites, document automation tools, eSign providers, legal-service marketplaces and general-purpose AI assistants. Its differentiation should be the integrated phone workflow: scan-to-understand, guided creation, plain-language review, India-aware execution checks and reliable signing evidence.

Avoid positioning it as a replacement for lawyers or government registration systems.

## 17. Success metrics
- Draft completion rate.
- Correction rate and severity for OCR / voice extraction.
- Precision and recall of risk flags against expert-reviewed cases.
- Signing completion rate among eligible signing attempts.
- Signed-document integrity validation rate.
- User comprehension of key obligations.
- Support, complaint and dispute rate.
- Cost per completed agreement.

## 18. Final assessment
AgreeAI is a promising concept with a clear user problem and coherent mobile workflow. OCR, speech and language-model components are feasible. The hardest parts are legal template quality, state-specific execution requirements, authorised eSign integration, privacy and preventing users from over-trusting AI risk labels.

**Recommendation:** proceed to a narrow prototype, but position AgreeAI as an agreement assistant rather than an automated lawyer. Build template quality, plain-language explanations and safe document handling first. Treat Aadhaar eSign as a partner integration and device biometrics only as local app authentication.

## 19. References
- CCA, eSign service overview: https://www.cca.gov.in/eSign.html
- CCA, eSign Service FAQ: https://cca.gov.in/eSign_service_faq.html
- India Code, Information Technology Act, 2000: https://www.indiacode.nic.in/bitstream/123456789/13116/1/it_act_2000_updated.pdf
- India Code, Registration Act, 1908: https://www.indiacode.nic.in/bitstream/123456789/19013/1/the_registration_act%2C_1908.pdf
- MeitY, DPDP Rules, 2025: https://www.meity.gov.in/static/uploads/2025/11/53450e6e5dc0bfa85ebd78686cadad39.pdf
- UIDAI, Aadhaar Act and regulations: https://uidai.gov.in/en/aadhaar-act

Verify the latest consolidated law, amendments, state rules, notifications and provider terms before implementation. This document is not a legal opinion.
