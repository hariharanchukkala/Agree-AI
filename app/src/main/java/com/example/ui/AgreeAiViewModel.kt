package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AgreeAiApplication
import com.example.data.local.TemplateCatalog
import com.example.data.local.UserPrefs
import com.example.model.AgreementCategory
import com.example.model.AgreementClause
import com.example.model.AgreementRecord
import com.example.model.AgreementStatus
import com.example.model.LanguageOption
import com.example.model.LocalizedTranslation
import com.example.model.RiskFinding
import com.example.service.LocalClauseRiskAnalyzer
import com.example.service.LocalOcrScanner
import com.example.service.RegionalTtsHelper
import com.example.service.SecuritySealService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanUiState(
  val capturedBitmap: Bitmap? = null,
  val isExtractingOcr: Boolean = false,
  val extractedText: String = "",
  val detectedScript: String = "",
  val detectedCategory: AgreementCategory = AgreementCategory.SCANNED_CUSTOM,
  val instantLocalRisks: List<RiskFinding> = emptyList(),
  val isRunningAiAnalysis: Boolean = false,
  val scanError: String? = null,
)

data class CreateUiState(
  val selectedCategory: AgreementCategory = AgreementCategory.HOUSE_RENTAL,
  val isGeneratingWithAi: Boolean = false,
  val createError: String? = null,
)

data class ReviewUiState(
  val isAuditingRisks: Boolean = false,
  val translatingLanguage: LanguageOption? = null,
  val reviewError: String? = null,
  val statusBanner: String? = null,
)

class AgreeAiViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as AgreeAiApplication
  private val vault = app.vaultRepository
  private val prefsRepo = app.userPreferencesRepository
  private val gemini = app.geminiLegalService

  val ttsHelper = RegionalTtsHelper(application)

  val agreements: StateFlow<List<AgreementRecord>> = vault.observeAll()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val userPrefs: StateFlow<UserPrefs> = prefsRepo.userPrefs
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefs())

  private val _createState = MutableStateFlow(CreateUiState())
  val createState: StateFlow<CreateUiState> = _createState.asStateFlow()

  private val _scanState = MutableStateFlow(ScanUiState())
  val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

  private val _reviewState = MutableStateFlow(ReviewUiState())
  val reviewState: StateFlow<ReviewUiState> = _reviewState.asStateFlow()

  val isGeminiKeyConfigured: Boolean
    get() = gemini.isApiKeyConfigured()

  init {
    viewModelScope.launch {
      vault.seedIfEmpty()
    }
  }

  fun observeAgreement(id: String) = vault.observeById(id)

  fun setPreferredLanguage(language: LanguageOption) {
    viewModelScope.launch {
      prefsRepo.setPreferredLanguage(language)
    }
  }

  fun selectTemplateCategory(category: AgreementCategory) {
    _createState.update { it.copy(selectedCategory = category, createError = null) }
  }

  fun clearCreateError() {
    _createState.update { it.copy(createError = null) }
  }

  fun clearReviewMessages() {
    _reviewState.update { it.copy(reviewError = null, statusBanner = null) }
  }

  fun clearScanError() {
    _scanState.update { it.copy(scanError = null) }
  }

  fun createFromTemplate(
    category: AgreementCategory,
    fieldValues: Map<String, String>,
    onCreated: (String) -> Unit,
  ) {
    viewModelScope.launch {
      val template = TemplateCatalog.findTemplate(category)
      val draft = TemplateCatalog.buildDraftFromTemplate(template, fieldValues)
      val localRisks = LocalClauseRiskAnalyzer.analyzeLocally(draft.fullReadableText(), category)
      val finalRecord = draft.copy(riskFindings = localRisks)
      vault.save(finalRecord)
      onCreated(finalRecord.id)
    }
  }

  fun draftWithVoiceOrPrompt(
    prompt: String,
    categoryHint: AgreementCategory,
    explanationLanguage: LanguageOption,
    onCreated: (String) -> Unit,
  ) {
    if (prompt.isBlank()) {
      _createState.update { it.copy(createError = "Speak or type your agreement details first.") }
      return
    }
    viewModelScope.launch {
      _createState.update { it.copy(isGeneratingWithAi = true, createError = null) }
      val result = gemini.draftAgreementFromPrompt(prompt, categoryHint, explanationLanguage)
      result.fold(
        onSuccess = { ai ->
          val now = System.currentTimeMillis()
          val id = UUID.randomUUID().toString()
          val translations = if (ai.localizedTranslation != null && explanationLanguage != LanguageOption.ENGLISH) {
            val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
            mapOf(
              explanationLanguage.code to LocalizedTranslation(
                languageCode = explanationLanguage.code,
                translatedTitle = ai.localizedTranslation.translatedTitle,
                plainSummary = ai.localizedTranslation.plainSummary,
                clauses = ai.localizedTranslation.clauses,
                localizedRisks = ai.localizedTranslation.localizedRisks,
                keyObligations = ai.localizedTranslation.keyObligations,
                generatedAtIso = nowIso,
              )
            )
          } else {
            emptyMap()
          }
          val record = AgreementRecord(
            id = id,
            title = ai.title,
            category = AgreementCategory.fromName(ai.category),
            partyAName = ai.partyAName,
            partyBName = ai.partyBName,
            locationCity = ai.locationCity,
            amountInr = ai.amountInr,
            status = AgreementStatus.REVIEWED,
            plainEnglishSummary = ai.plainEnglishSummary,
            clauses = ai.clauses,
            rawText = "",
            riskFindings = ai.riskFindings,
            translations = translations,
            seal = null,
            sourceType = "VOICE_AI",
            createdAtMillis = now,
            updatedAtMillis = now,
          )
          vault.save(record)
          _createState.update { it.copy(isGeneratingWithAi = false) }
          onCreated(id)
        },
        onFailure = { err ->
          _createState.update {
            it.copy(
              isGeneratingWithAi = false,
              createError = err.message ?: "Unable to draft with AI.",
            )
          }
        },
      )
    }
  }

  /**
   * Runs 100% on-device ML Kit OCR + instant offline Indian clause risk highlighting.
   */
  fun processScannedBitmapLocally(bitmap: Bitmap) {
    viewModelScope.launch {
      _scanState.update {
        it.copy(
          capturedBitmap = bitmap,
          isExtractingOcr = true,
          scanError = null,
        )
      }
      runCatching {
        LocalOcrScanner.extractTextLocally(bitmap)
      }.fold(
        onSuccess = { ocr ->
          val detectedCategory = LocalClauseRiskAnalyzer.detectCategory(ocr.extractedText)
          val localRisks = LocalClauseRiskAnalyzer.analyzeLocally(ocr.extractedText, detectedCategory)
          _scanState.update {
            it.copy(
              isExtractingOcr = false,
              extractedText = ocr.extractedText,
              detectedScript = ocr.detectedScript,
              detectedCategory = detectedCategory,
              instantLocalRisks = localRisks,
            )
          }
        },
        onFailure = { err ->
          _scanState.update {
            it.copy(
              isExtractingOcr = false,
              scanError = "On-device OCR failed: ${err.message}",
            )
          }
        },
      )
    }
  }

  fun updateScannedTextAndReanalyze(updatedText: String) {
    val category = LocalClauseRiskAnalyzer.detectCategory(updatedText)
    val risks = LocalClauseRiskAnalyzer.analyzeLocally(updatedText, category)
    _scanState.update {
      it.copy(
        extractedText = updatedText,
        detectedCategory = category,
        instantLocalRisks = risks,
      )
    }
  }

  fun loadSamplePaperAgreementForTesting() {
    val samplePaperText = """
      RENTAL AGREEMENT (DRAFT)
      Executed on 10 Dec 2026 between Mr. Suresh Verma (Landlord) and Mr. Karan Malhotra (Tenant)
      for Flat 104, Sai Krupa Apartments, Andheri East, Mumbai.
      1. Monthly rent is Rs. 28,000 payable on 1st of every month.
      2. Tenant has paid Security Deposit of Rs. 1,20,000 which shall be non-refundable if Tenant leaves before 11 months.
      3. Landlord may terminate and ask Tenant to vacate without notice at Landlord's sole discretion.
      4. Tenant shall bear unlimited liability for all building society charges and structural repairs.
    """.trimIndent()
    val category = LocalClauseRiskAnalyzer.detectCategory(samplePaperText)
    val risks = LocalClauseRiskAnalyzer.analyzeLocally(samplePaperText, category)
    _scanState.update {
      it.copy(
        capturedBitmap = null,
        extractedText = samplePaperText,
        detectedScript = "Sample Physical Paper Transcript (Local Audit)",
        detectedCategory = category,
        instantLocalRisks = risks,
        scanError = null,
      )
    }
  }

  fun saveLocalScanOffline(onSaved: (String) -> Unit) {
    val state = _scanState.value
    if (state.extractedText.isBlank()) {
      _scanState.update { it.copy(scanError = "Scan or enter agreement text first.") }
      return
    }
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      val id = UUID.randomUUID().toString()
      val lines = state.extractedText.lines().map { it.trim() }.filter { it.isNotEmpty() }
      val title = lines.firstOrNull()?.take(48) ?: "Scanned Paper Agreement"
      val clauses = lines.chunked(3).mapIndexed { index, group ->
        AgreementClause(
          number = index + 1,
          heading = "Scanned Section ${index + 1}",
          body = group.joinToString(" "),
          plainSummary = "Extracted directly via on-device OCR.",
        )
      }
      val record = AgreementRecord(
        id = id,
        title = title,
        category = state.detectedCategory,
        partyAName = "Party A (See Scan)",
        partyBName = "Party B (See Scan)",
        locationCity = "India",
        amountInr = "",
        status = AgreementStatus.REVIEWED,
        plainEnglishSummary = "Digitized locally on device (${state.instantLocalRisks.size} instant clause alerts found).",
        clauses = clauses,
        rawText = state.extractedText,
        riskFindings = state.instantLocalRisks,
        translations = emptyMap(),
        seal = null,
        sourceType = "OCR_SCAN",
        createdAtMillis = now,
        updatedAtMillis = now,
      )
      vault.save(record)
      onSaved(id)
    }
  }

  fun runAiDeepScan(targetLanguage: LanguageOption, onCompleted: (String) -> Unit) {
    val state = _scanState.value
    if (state.extractedText.isBlank() && state.capturedBitmap == null) {
      _scanState.update { it.copy(scanError = "Capture a document photo or load text first.") }
      return
    }
    viewModelScope.launch {
      _scanState.update { it.copy(isRunningAiAnalysis = true, scanError = null) }
      val result = gemini.analyzeScannedDocument(
        ocrText = state.extractedText,
        bitmap = state.capturedBitmap,
        targetLanguage = targetLanguage,
      )
      result.fold(
        onSuccess = { ai ->
          val now = System.currentTimeMillis()
          val id = UUID.randomUUID().toString()
          val translations = if (ai.localizedTranslation != null && targetLanguage != LanguageOption.ENGLISH) {
            val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
            mapOf(
              targetLanguage.code to LocalizedTranslation(
                languageCode = targetLanguage.code,
                translatedTitle = ai.localizedTranslation.translatedTitle,
                plainSummary = ai.localizedTranslation.plainSummary,
                clauses = ai.localizedTranslation.clauses,
                localizedRisks = ai.localizedTranslation.localizedRisks,
                keyObligations = ai.localizedTranslation.keyObligations,
                generatedAtIso = nowIso,
              )
            )
          } else {
            emptyMap()
          }
          val record = AgreementRecord(
            id = id,
            title = ai.title,
            category = AgreementCategory.fromName(ai.category),
            partyAName = ai.partyAName,
            partyBName = ai.partyBName,
            locationCity = ai.locationCity,
            amountInr = ai.amountInr,
            status = AgreementStatus.REVIEWED,
            plainEnglishSummary = ai.plainEnglishSummary,
            clauses = ai.clauses,
            rawText = ai.cleanedDocumentText,
            riskFindings = ai.riskFindings,
            translations = translations,
            seal = null,
            sourceType = "OCR_SCAN",
            createdAtMillis = now,
            updatedAtMillis = now,
          )
          vault.save(record)
          _scanState.update { it.copy(isRunningAiAnalysis = false) }
          onCompleted(id)
        },
        onFailure = { err ->
          _scanState.update {
            it.copy(
              isRunningAiAnalysis = false,
              scanError = err.message ?: "AI scan analysis failed.",
            )
          }
        },
      )
    }
  }

  fun runAiRiskAudit(agreementId: String) {
    viewModelScope.launch {
      val record = vault.getById(agreementId) ?: return@launch
      _reviewState.update { it.copy(isAuditingRisks = true, reviewError = null, statusBanner = null) }
      gemini.reviewAgreementRisks(record).fold(
        onSuccess = { review ->
          val updated = record.copy(
            plainEnglishSummary = review.plainEnglishSummary,
            riskFindings = review.riskFindings,
            status = if (record.status == AgreementStatus.SIGNED) AgreementStatus.SIGNED else AgreementStatus.REVIEWED,
            updatedAtMillis = System.currentTimeMillis(),
          )
          vault.save(updated)
          _reviewState.update {
            it.copy(
              isAuditingRisks = false,
              statusBanner = "AI clause review updated (${review.riskFindings.size} findings).",
            )
          }
        },
        onFailure = { err ->
          _reviewState.update {
            it.copy(
              isAuditingRisks = false,
              reviewError = err.message ?: "AI risk review failed.",
            )
          }
        },
      )
    }
  }

  fun translateAndExplain(agreementId: String, targetLanguage: LanguageOption) {
    if (targetLanguage == LanguageOption.ENGLISH) return
    viewModelScope.launch {
      val record = vault.getById(agreementId) ?: return@launch
      _reviewState.update { it.copy(translatingLanguage = targetLanguage, reviewError = null, statusBanner = null) }
      gemini.translateAndExplainAgreement(record, targetLanguage).fold(
        onSuccess = { localized ->
          val nextTranslations = record.translations.toMutableMap().apply {
            put(targetLanguage.code, localized)
          }
          vault.save(
            record.copy(
              translations = nextTranslations,
              updatedAtMillis = System.currentTimeMillis(),
            )
          )
          _reviewState.update {
            it.copy(
              translatingLanguage = null,
              statusBanner = "Translated & explained in ${targetLanguage.englishName} (${targetLanguage.nativeName}) — saved offline.",
            )
          }
        },
        onFailure = { err ->
          _reviewState.update {
            it.copy(
              translatingLanguage = null,
              reviewError = err.message ?: "Translation failed.",
            )
          }
        },
      )
    }
  }

  fun applySuggestedClauseFix(agreementId: String, finding: RiskFinding) {
    viewModelScope.launch {
      val record = vault.getById(agreementId) ?: return@launch
      if (record.status == AgreementStatus.SIGNED) return@launch
      val nextNum = (record.clauses.maxOfOrNull { it.number } ?: 0) + 1
      val newClause = AgreementClause(
        number = nextNum,
        heading = "Protective Clause: ${finding.clauseTitle}",
        body = finding.suggestedFix,
        plainSummary = "Added to address: ${finding.explanation}",
      )
      val remainingRisks = record.riskFindings.filterNot { it.id == finding.id }
      vault.save(
        record.copy(
          clauses = record.clauses + newClause,
          riskFindings = remainingRisks,
          updatedAtMillis = System.currentTimeMillis(),
        )
      )
      _reviewState.update {
        it.copy(statusBanner = "Added protective clause for '${finding.clauseTitle}'.")
      }
    }
  }

  fun completeAadhaarBiometricSigning(
    context: Context,
    agreementId: String,
    signerName: String,
    aadhaarDigits: String,
    biometricVerified: Boolean,
    authMethod: String,
    onSigned: () -> Unit,
  ) {
    viewModelScope.launch {
      val record = vault.getById(agreementId) ?: return@launch
      val seal = SecuritySealService.generateVerifiedSeal(
        context = context,
        agreement = record,
        signerName = signerName,
        aadhaarDigits = aadhaarDigits,
        biometricVerified = biometricVerified,
        authMethod = authMethod,
      )
      prefsRepo.saveSignerProfile(signerName, seal.aadhaarLastFour)
      vault.save(
        record.copy(
          status = AgreementStatus.SIGNED,
          seal = seal,
          updatedAtMillis = System.currentTimeMillis(),
        )
      )
      onSigned()
    }
  }

  fun deleteAgreement(agreementId: String, onDeleted: () -> Unit) {
    viewModelScope.launch {
      vault.delete(agreementId)
      onDeleted()
    }
  }

  override fun onCleared() {
    super.onCleared()
    ttsHelper.shutdown()
  }
}
