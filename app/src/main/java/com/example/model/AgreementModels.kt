package com.example.model

import com.squareup.moshi.JsonClass

enum class LanguageOption(
  val code: String,
  val englishName: String,
  val nativeName: String,
  val shortLabel: String,
  val speechLocale: String,
) {
  ENGLISH("en", "English", "English", "EN", "en-IN"),
  HINDI("hi", "Hindi", "हिन्दी", "हिन्दी", "hi-IN"),
  TAMIL("ta", "Tamil", "தமிழ்", "தமிழ்", "ta-IN"),
  TELUGU("te", "Telugu", "తెలుగు", "తెలుగు", "te-IN"),
  BENGALI("bn", "Bengali", "বাংলা", "বাংলা", "bn-IN"),
  MARATHI("mr", "Marathi", "मराठी", "मराठी", "mr-IN"),
  KANNADA("kn", "Kannada", "ಕನ್ನಡ", "ಕನ್ನಡ", "kn-IN");

  companion object {
    fun fromCode(code: String?): LanguageOption =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
  }
}

enum class AgreementCategory(
  val title: String,
  val subtitle: String,
  val stampDutyGuidance: String,
) {
  HOUSE_RENTAL(
    title = "House Rental",
    subtitle = "11-month residential leave & license",
    stampDutyGuidance = "11-month residential agreements typically use ₹100–₹500 e-Stamp paper; 12+ month leases require sub-registrar registration under Section 17 of the Registration Act, 1908.",
  ),
  GADGET_SALE(
    title = "Mobile / Laptop Sale",
    subtitle = "Second-hand device transfer & IMEI receipt",
    stampDutyGuidance = "Movable property sale receipt valid under Indian Contract Act, 1872. Keep original invoice copy and government ID verification for IMEI/serial protection.",
  ),
  LAND_PROPERTY_LEASE(
    title = "Land / Property Lease",
    subtitle = "Plot, shop, or agricultural lease terms",
    stampDutyGuidance = "Leases exceeding 11 months require compulsory registration and state-specific stamp duty under the Indian Stamp Act.",
  ),
  VEHICLE_SALE(
    title = "Vehicle Sale",
    subtitle = "Car / two-wheeler sale & Form 29/30 undertaking",
    stampDutyGuidance = "Pair with signed RTO Form 29 & Form 30 and record exact delivery date/time for challan and third-party liability cut-off.",
  ),
  FREELANCE_CONTRACT(
    title = "Freelance Contract",
    subtitle = "Scope, milestones, IP & payment protection",
    stampDutyGuidance = "Enforceable under the Indian Contract Act, 1872 and Information Technology Act, 2000 (Section 10A) via Aadhaar eSign.",
  ),
  SCANNED_CUSTOM(
    title = "Scanned Agreement",
    subtitle = "Digitized physical paper document",
    stampDutyGuidance = "Verify original stamp paper value and witness signatures if the physical document governs immovable property.",
  );

  companion object {
    fun fromName(name: String?): AgreementCategory =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SCANNED_CUSTOM
  }
}

enum class AgreementStatus(val label: String) {
  DRAFT("Draft"),
  REVIEWED("Reviewed"),
  SIGNED("Signed & Sealed");

  companion object {
    fun fromName(name: String?): AgreementStatus =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: DRAFT
  }
}

enum class RiskSeverity(val label: String) {
  HIGH("High Risk"),
  MEDIUM("Caution"),
  MISSING("Missing Clause"),
  SAFE("Verified Standard");

  companion object {
    fun fromName(name: String?): RiskSeverity =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MEDIUM
  }
}

@JsonClass(generateAdapter = true)
data class AgreementClause(
  val number: Int,
  val heading: String,
  val body: String,
  val plainSummary: String = "",
)

@JsonClass(generateAdapter = true)
data class RiskFinding(
  val id: String,
  val severity: String, // RiskSeverity.name
  val clauseTitle: String,
  val excerpt: String,
  val explanation: String,
  val suggestedFix: String,
) {
  fun severityEnum(): RiskSeverity = RiskSeverity.fromName(severity)
}

@JsonClass(generateAdapter = true)
data class ClauseTranslation(
  val number: Int,
  val translatedHeading: String,
  val translatedBody: String,
  val plainExplanation: String,
)

@JsonClass(generateAdapter = true)
data class LocalizedTranslation(
  val languageCode: String,
  val translatedTitle: String,
  val plainSummary: String,
  val clauses: List<ClauseTranslation>,
  val localizedRisks: List<RiskFinding>,
  val keyObligations: List<String>,
  val generatedAtIso: String,
)

@JsonClass(generateAdapter = true)
data class DigitalSeal(
  val signerName: String,
  val aadhaarLastFour: String,
  val aadhaarTxnId: String,
  val authMethod: String,
  val biometricVerified: Boolean,
  val deviceName: String,
  val deviceFingerprintHash: String,
  val documentSha256: String,
  val timestampIso: String,
  val sealSerialNumber: String,
)

data class AgreementRecord(
  val id: String,
  val title: String,
  val category: AgreementCategory,
  val partyAName: String,
  val partyBName: String,
  val locationCity: String,
  val amountInr: String,
  val status: AgreementStatus,
  val plainEnglishSummary: String,
  val clauses: List<AgreementClause>,
  val rawText: String,
  val riskFindings: List<RiskFinding>,
  val translations: Map<String, LocalizedTranslation>,
  val seal: DigitalSeal?,
  val sourceType: String, // "TEMPLATE", "VOICE_AI", "OCR_SCAN"
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
) {
  val highRiskCount: Int
    get() = riskFindings.count {
      val s = it.severityEnum()
      s == RiskSeverity.HIGH || s == RiskSeverity.MISSING
    }

  val mediumRiskCount: Int
    get() = riskFindings.count { it.severityEnum() == RiskSeverity.MEDIUM }

  fun fullReadableText(): String {
    if (clauses.isEmpty()) return rawText
    return buildString {
      appendLine(title.uppercase())
      appendLine("Parties: $partyAName and $partyBName")
      if (locationCity.isNotBlank()) appendLine("Place: $locationCity")
      if (amountInr.isNotBlank()) appendLine("Consideration: ₹$amountInr")
      appendLine()
      clauses.forEach { clause ->
        appendLine("${clause.number}. ${clause.heading}")
        appendLine(clause.body)
        appendLine()
      }
    }.trim()
  }
}

data class TemplateField(
  val key: String,
  val label: String,
  val placeholder: String,
  val defaultValue: String,
  val isMultiline: Boolean = false,
  val isNumeric: Boolean = false,
)

data class AgreementTemplate(
  val category: AgreementCategory,
  val fields: List<TemplateField>,
  val voiceHintExample: String,
)
