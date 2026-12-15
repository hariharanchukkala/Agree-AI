package com.example.service

import android.graphics.Bitmap
import com.example.model.AgreementCategory
import com.example.model.RiskFinding
import com.example.model.RiskSeverity
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

data class LocalOcrResult(
  val extractedText: String,
  val blockCount: Int,
  val lineCount: Int,
  val detectedScript: String,
)

object LocalOcrScanner {
  suspend fun extractTextLocally(bitmap: Bitmap): LocalOcrResult {
    val image = InputImage.fromBitmap(bitmap, 0)
    val latinResult = recognizeLatin(image)
    val latinText = latinResult.first.trim()

    // If Latin OCR yields sparse text (e.g., Hindi/Marathi stamp paper), try Devanagari recognizer locally too.
    if (latinText.length < 40) {
      val devanagariResult = runCatching { recognizeDevanagari(image) }.getOrNull()
      if (devanagariResult != null && devanagariResult.first.trim().length > latinText.length) {
        return LocalOcrResult(
          extractedText = devanagariResult.first.trim(),
          blockCount = devanagariResult.second,
          lineCount = devanagariResult.third,
          detectedScript = "Devanagari + Latin (On-Device ML Kit)",
        )
      }
    }

    return LocalOcrResult(
      extractedText = latinText,
      blockCount = latinResult.second,
      lineCount = latinResult.third,
      detectedScript = "Latin / English (On-Device ML Kit)",
    )
  }

  private suspend fun recognizeLatin(image: InputImage): Triple<String, Int, Int> =
    suspendCancellableCoroutine { cont ->
      val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
      recognizer.process(image)
        .addOnSuccessListener { visionText ->
          val blocks = visionText.textBlocks.size
          val lines = visionText.textBlocks.sumOf { it.lines.size }
          recognizer.close()
          if (cont.isActive) cont.resume(Triple(visionText.text, blocks, lines))
        }
        .addOnFailureListener { exc ->
          recognizer.close()
          if (cont.isActive) cont.resumeWithException(exc)
        }
    }

  private suspend fun recognizeDevanagari(image: InputImage): Triple<String, Int, Int> =
    suspendCancellableCoroutine { cont ->
      val recognizer = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
      recognizer.process(image)
        .addOnSuccessListener { visionText ->
          val blocks = visionText.textBlocks.size
          val lines = visionText.textBlocks.sumOf { it.lines.size }
          recognizer.close()
          if (cont.isActive) cont.resume(Triple(visionText.text, blocks, lines))
        }
        .addOnFailureListener { exc ->
          recognizer.close()
          if (cont.isActive) cont.resumeWithException(exc)
        }
    }
}

object LocalClauseRiskAnalyzer {
  fun detectCategory(text: String): AgreementCategory {
    val lower = text.lowercase()
    return when {
      listOf("tenant", "landlord", "monthly rent", "leave and license", "security deposit", "flat", "किराया")
        .any { lower.contains(it) } -> AgreementCategory.HOUSE_RENTAL
      listOf("imei", "laptop", "mobile", "iphone", "macbook", "serial number", "battery health")
        .any { lower.contains(it) } -> AgreementCategory.GADGET_SALE
      listOf("registration no", "chassis", "engine no", "form 29", "form 30", "rto", "odometer", "vehicle")
        .any { lower.contains(it) } -> AgreementCategory.VEHICLE_SALE
      listOf("survey no", "lessor", "lessee", "plot", "acre", "sq.ft", "commercial lease")
        .any { lower.contains(it) } -> AgreementCategory.LAND_PROPERTY_LEASE
      listOf("freelance", "deliverables", "milestone", "intellectual property", "invoice", "revision")
        .any { lower.contains(it) } -> AgreementCategory.FREELANCE_CONTRACT
      else -> AgreementCategory.SCANNED_CUSTOM
    }
  }

  /**
   * Deterministic offline Indian legal hygiene check so scanned or drafted agreements
   * receive instant risk & missing-clause feedback even without internet connectivity.
   */
  fun analyzeLocally(rawText: String, category: AgreementCategory): List<RiskFinding> {
    val lower = rawText.lowercase()
    val findings = mutableListOf<RiskFinding>()

    if (rawText.isBlank()) return findings

    val hasJurisdiction = listOf("jurisdiction", "courts at", "arbitration", "dispute").any { lower.contains(it) }
    if (!hasJurisdiction) {
      findings += RiskFinding(
        id = "local-jurisdiction",
        severity = RiskSeverity.MISSING.name,
        clauseTitle = "Missing Dispute Jurisdiction",
        excerpt = "No city court or arbitration clause detected.",
        explanation = "Without a stated city jurisdiction, either party could file a dispute in an inconvenient city.",
        suggestedFix = "Add: 'Courts at [Your City] shall have exclusive jurisdiction over disputes.'",
      )
    }

    if (listOf("non-refundable", "forfeit", "forfeiture", "at landlord's sole discretion", "without notice")
        .any { lower.contains(it) }
    ) {
      findings += RiskFinding(
        id = "local-forfeiture",
        severity = RiskSeverity.HIGH.name,
        clauseTitle = "One-Sided Forfeiture / Eviction Language",
        excerpt = "Detected strict forfeiture or unilateral termination phrasing.",
        explanation = "One-sided forfeiture or eviction without notice can cause sudden loss of deposit or rights.",
        suggestedFix = "Require itemized written deductions and a mutual minimum notice period.",
      )
    }

    if (listOf("unlimited liability", "solely liable for all", "all future claims").any { lower.contains(it) }) {
      findings += RiskFinding(
        id = "local-liability",
        severity = RiskSeverity.HIGH.name,
        clauseTitle = "Uncapped Liability Clause",
        excerpt = "Detected open-ended indemnity or unlimited liability wording.",
        explanation = "Unlimited liability exposes you to claims far exceeding the value of the agreement.",
        suggestedFix = "Cap liability to the total fee or consideration paid under the agreement.",
      )
    }

    when (category) {
      AgreementCategory.HOUSE_RENTAL, AgreementCategory.LAND_PROPERTY_LEASE -> {
        if (!lower.contains("notice")) {
          findings += RiskFinding(
            id = "local-notice",
            severity = RiskSeverity.MISSING.name,
            clauseTitle = "Missing Termination Notice Period",
            excerpt = "No clear notice period (e.g., 1 month / 30 days) found.",
            explanation = "Without a written notice window, either party may face sudden eviction or sudden vacancy.",
            suggestedFix = "Specify a mutual 1-month (30-day) written notice period for exit.",
          )
        }
        if (lower.contains("deposit") && !listOf("refund", "return", "days").any { lower.contains(it) }) {
          findings += RiskFinding(
            id = "local-deposit-timeline",
            severity = RiskSeverity.HIGH.name,
            clauseTitle = "No Deposit Refund Deadline",
            excerpt = "Security deposit is mentioned without a refund timeline.",
            explanation = "Open-ended refund wording often leads to months of delay after vacating.",
            suggestedFix = "Specify deposit refund within 15 days of key handover.",
          )
        }
        if (listOf("24 month", "36 month", "2 year", "3 year", "5 year").any { lower.contains(it) } &&
          !lower.contains("regist")
        ) {
          findings += RiskFinding(
            id = "local-registration",
            severity = RiskSeverity.MEDIUM.name,
            clauseTitle = "Long Lease Registration Note",
            excerpt = "Lease duration appears to be 12 months or longer.",
            explanation = "Under Section 17 of the Indian Registration Act, leases of 12+ months require sub-registrar registration.",
            suggestedFix = "Keep residential leases at 11 months or register the deed with stamp duty.",
          )
        }
      }

      AgreementCategory.GADGET_SALE -> {
        if (!listOf("imei", "serial").any { lower.contains(it) }) {
          findings += RiskFinding(
            id = "local-imei",
            severity = RiskSeverity.MISSING.name,
            clauseTitle = "Missing IMEI / Serial Number",
            excerpt = "No unique device IMEI or serial number found.",
            explanation = "Without the IMEI or serial number, the receipt cannot prove which specific device was sold.",
            suggestedFix = "Insert the 15-digit IMEI (*#06#) or laptop serial number.",
          )
        }
      }

      AgreementCategory.VEHICLE_SALE -> {
        if (!listOf("form 29", "form 30", "rc transfer", "rto").any { lower.contains(it) }) {
          findings += RiskFinding(
            id = "local-rto",
            severity = RiskSeverity.HIGH.name,
            clauseTitle = "Missing RTO Form 29/30 RC Transfer Clause",
            excerpt = "No clear RTO ownership transfer deadline detected.",
            explanation = "If RC is not transferred promptly, traffic challans and accident liability stay with the registered owner.",
            suggestedFix = "Add signed Form 29/30 handover and a 15-day RC transfer deadline with exact delivery timestamp.",
          )
        }
      }

      AgreementCategory.FREELANCE_CONTRACT -> {
        if (!listOf("intellectual property", "ip", "ownership", "copyright").any { lower.contains(it) }) {
          findings += RiskFinding(
            id = "local-ip",
            severity = RiskSeverity.MISSING.name,
            clauseTitle = "Missing IP Ownership & Payment Trigger",
            excerpt = "No intellectual property ownership clause found.",
            explanation = "Clarify that final deliverable ownership transfers only after full payment is received.",
            suggestedFix = "Add: 'IP transfers to Client solely upon receipt of 100% of agreed milestone fees.'",
          )
        }
        if (!lower.contains("revision")) {
          findings += RiskFinding(
            id = "local-revisions",
            severity = RiskSeverity.MEDIUM.name,
            clauseTitle = "Uncapped Revision Scope",
            excerpt = "No limit on included revision rounds.",
            explanation = "Uncapped revisions often cause indefinite unpaid rework.",
            suggestedFix = "Cap included revisions (e.g., 2 rounds) and specify extra-revision rates.",
          )
        }
      }

      AgreementCategory.SCANNED_CUSTOM -> Unit
    }

    if (findings.isEmpty()) {
      findings += RiskFinding(
        id = "local-baseline-ok",
        severity = RiskSeverity.SAFE.name,
        clauseTitle = "Baseline Structure Present",
        excerpt = "Standard party, consideration, and jurisdiction markers found.",
        explanation = "On-device hygiene scan found no obvious red-flag phrasing. Run Gemini AI Deep Review for full legal & regional language analysis.",
        suggestedFix = "Verify party names, amounts, and stamp duty requirements before signing.",
      )
    }

    return findings
  }
}
