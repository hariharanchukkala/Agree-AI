package com.example.service

import android.graphics.Bitmap
import android.util.Base64
import com.example.BuildConfig
import com.example.model.AgreementCategory
import com.example.model.AgreementClause
import com.example.model.AgreementRecord
import com.example.model.ClauseTranslation
import com.example.model.LanguageOption
import com.example.model.LocalizedTranslation
import com.example.model.RiskFinding
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class GeminiConfigException(message: String) : Exception(message)

@JsonClass(generateAdapter = true)
data class GeminiDraftResponse(
  val title: String,
  val category: String,
  val partyAName: String,
  val partyBName: String,
  val locationCity: String,
  val amountInr: String,
  val plainEnglishSummary: String,
  val clauses: List<AgreementClause>,
  val riskFindings: List<RiskFinding>,
  val localizedTranslation: GeminiTranslationResponse? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiReviewResponse(
  val plainEnglishSummary: String,
  val riskFindings: List<RiskFinding>,
)

@JsonClass(generateAdapter = true)
data class GeminiTranslationResponse(
  val translatedTitle: String,
  val plainSummary: String,
  val clauses: List<ClauseTranslation>,
  val localizedRisks: List<RiskFinding>,
  val keyObligations: List<String>,
)

@JsonClass(generateAdapter = true)
data class GeminiScanResponse(
  val title: String,
  val category: String,
  val partyAName: String,
  val partyBName: String,
  val locationCity: String,
  val amountInr: String,
  val cleanedDocumentText: String,
  val plainEnglishSummary: String,
  val clauses: List<AgreementClause>,
  val riskFindings: List<RiskFinding>,
  val localizedTranslation: GeminiTranslationResponse? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiApiErrorEnvelope(val error: GeminiApiErrorBody? = null)

@JsonClass(generateAdapter = true)
data class GeminiApiErrorBody(val code: Int? = null, val message: String? = null, val status: String? = null)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(val candidates: List<CandidateItem>? = null)

@JsonClass(generateAdapter = true)
data class CandidateItem(val content: CandidateContent? = null)

@JsonClass(generateAdapter = true)
data class CandidateContent(val parts: List<CandidatePart>? = null)

@JsonClass(generateAdapter = true)
data class CandidatePart(val text: String? = null)

class GeminiLegalService {
  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  private val httpClient = OkHttpClient.Builder()
    .connectTimeout(25, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  fun isApiKeyConfigured(): Boolean {
    val key = BuildConfig.GEMINI_API_KEY.trim()
    return key.isNotEmpty() && key != "MY_GEMINI_API_KEY"
  }

  private fun requireApiKey(): String {
    val key = BuildConfig.GEMINI_API_KEY.trim()
    if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
      throw GeminiConfigException(
        "Gemini API key is not configured. Add your GEMINI_API_KEY in Settings > Secrets to run AI drafting, deep risk review, and regional language translation."
      )
    }
    return key
  }

  suspend fun draftAgreementFromPrompt(
    userPrompt: String,
    categoryHint: AgreementCategory,
    explanationLanguage: LanguageOption,
  ): Result<GeminiDraftResponse> = withContext(Dispatchers.IO) {
    runCatching {
      val systemInstruction = """
        You are AgreeAI, an Indian legal-clarity assistant helping citizens, tenants, freelancers, and small businesses draft fair, balanced everyday agreements enforceable under Indian law (Indian Contract Act 1872, IT Act 2000 Section 10A).
        Draft formal clauses in clear English with INR (₹) amounts and Indian context (e.g., 11-month leave & license, RTO Form 29/30, IMEI serial checks, milestone IP protection).
        Also audit your own draft for any missing details the user didn't provide (mark them as MEDIUM or MISSING findings).
        If targetLanguage is not English, also populate localizedTranslation in that regional Indian language (${explanationLanguage.englishName} / ${explanationLanguage.nativeName}) with natural, easy-to-understand everyday phrasing.
      """.trimIndent()

      val translationPromptNote = if (explanationLanguage != LanguageOption.ENGLISH) {
        "Also generate localizedTranslation in ${explanationLanguage.englishName} (${explanationLanguage.nativeName}) explaining every clause and risk in simple everyday ${explanationLanguage.englishName}."
      } else {
        "Set localizedTranslation to null."
      }

      val prompt = """
        Category hint: ${categoryHint.name} (${categoryHint.title})
        Target explanation language: ${explanationLanguage.englishName} (${explanationLanguage.code})
        User request / voice transcript:
        "$userPrompt"
        
        $translationPromptNote
        Return ONLY valid JSON matching the requested schema.
      """.trimIndent()

      val rawJson = callGeminiJson(
        systemInstruction = systemInstruction,
        userText = prompt,
        imageBase64Jpeg = null,
        schemaJson = if (explanationLanguage == LanguageOption.ENGLISH) {
          DRAFT_ENGLISH_ONLY_SCHEMA_JSON
        } else {
          DRAFT_WITH_TRANSLATION_SCHEMA_JSON
        },
      )
      moshi.adapter(GeminiDraftResponse::class.java).fromJson(rawJson)
        ?: error("Unable to parse AI agreement response.")
    }
  }

  suspend fun reviewAgreementRisks(agreement: AgreementRecord): Result<GeminiReviewResponse> =
    withContext(Dispatchers.IO) {
      runCatching {
        val systemInstruction = """
          You are AgreeAI, an Indian consumer & contract protection reviewer.
          Examine everyday Indian agreements (rental, used phone/laptop, property lease, vehicle sale, freelance).
          Identify risky, unfair, ambiguous, or missing clauses (severity MUST be one of: HIGH, MEDIUM, MISSING, SAFE).
          Explain each issue in plain, non-jargon language and give an actionable suggestedFix.
        """.trimIndent()

        val prompt = """
          Agreement Title: ${agreement.title}
          Category: ${agreement.category.title}
          Parties: ${agreement.partyAName} & ${agreement.partyBName}
          City: ${agreement.locationCity}
          Consideration: ₹${agreement.amountInr}
          
          Full Agreement Text:
          ${agreement.fullReadableText()}
          
          Return ONLY valid JSON matching the schema.
        """.trimIndent()

        val rawJson = callGeminiJson(
          systemInstruction = systemInstruction,
          userText = prompt,
          imageBase64Jpeg = null,
          schemaJson = REVIEW_SCHEMA_JSON,
        )
        moshi.adapter(GeminiReviewResponse::class.java).fromJson(rawJson)
          ?: error("Unable to parse AI review response.")
      }
    }

  suspend fun translateAndExplainAgreement(
    agreement: AgreementRecord,
    targetLanguage: LanguageOption,
  ): Result<LocalizedTranslation> = withContext(Dispatchers.IO) {
    runCatching {
      val systemInstruction = """
        You are AgreeAI's multilingual Indian legal comprehension specialist.
        Translate and explain legal agreements accurately into ${targetLanguage.englishName} (${targetLanguage.nativeName}).
        Use respectful, natural, everyday ${targetLanguage.englishName} script (never Romanized transliteration unless a technical acronym like UPI, IMEI, RTO, GST, or ₹ requires it).
        For every clause, provide both an accurate translation and a plain-language "what this means for you" explanation.
        Also translate and explain any risk findings and list clear keyObligations in ${targetLanguage.englishName}.
      """.trimIndent()

      val risksText = if (agreement.riskFindings.isEmpty()) {
        "No prior risk findings recorded; identify the top 2–4 practical cautions or missing checks for this agreement in ${targetLanguage.englishName}."
      } else {
        agreement.riskFindings.joinToString("\n") {
          "- [${it.severity}] ${it.clauseTitle}: ${it.explanation} | Fix: ${it.suggestedFix}"
        }
      }

      val prompt = """
        Target Language: ${targetLanguage.englishName} (${targetLanguage.nativeName}, code: ${targetLanguage.code})
        Title: ${agreement.title}
        Category: ${agreement.category.title}
        
        Clauses:
        ${agreement.clauses.joinToString("\n\n") { "${it.number}. ${it.heading}\n${it.body}" }.ifBlank { agreement.rawText }}
        
        Risk Findings to localize:
        $risksText
        
        Return ONLY valid JSON matching the schema.
      """.trimIndent()

      val rawJson = callGeminiJson(
        systemInstruction = systemInstruction,
        userText = prompt,
        imageBase64Jpeg = null,
        schemaJson = TRANSLATION_SCHEMA_JSON,
      )
      val parsed = moshi.adapter(GeminiTranslationResponse::class.java).fromJson(rawJson)
        ?: error("Unable to parse translation response.")

      val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
      LocalizedTranslation(
        languageCode = targetLanguage.code,
        translatedTitle = parsed.translatedTitle,
        plainSummary = parsed.plainSummary,
        clauses = parsed.clauses,
        localizedRisks = parsed.localizedRisks,
        keyObligations = parsed.keyObligations,
        generatedAtIso = nowIso,
      )
    }
  }

  suspend fun analyzeScannedDocument(
    ocrText: String,
    bitmap: Bitmap?,
    targetLanguage: LanguageOption,
  ): Result<GeminiScanResponse> = withContext(Dispatchers.IO) {
    runCatching {
      val systemInstruction = """
        You are AgreeAI's physical document OCR & legal review engine for India.
        Given on-device extracted OCR text (and optional camera photo of the physical agreement), clean up OCR artifacts, structure the clauses cleanly, identify the agreement category (one of HOUSE_RENTAL, GADGET_SALE, LAND_PROPERTY_LEASE, VEHICLE_SALE, FREELANCE_CONTRACT, SCANNED_CUSTOM), extract parties/city/INR amount, highlight risky or missing clauses (HIGH, MEDIUM, MISSING, SAFE), and provide a plain English summary.
        If targetLanguage is not English, also provide localizedTranslation in ${targetLanguage.englishName} (${targetLanguage.nativeName}).
      """.trimIndent()

      val langNote = if (targetLanguage != LanguageOption.ENGLISH) {
        "Also generate localizedTranslation in ${targetLanguage.englishName} (${targetLanguage.nativeName})."
      } else {
        "Set localizedTranslation to null."
      }

      val prompt = """
        On-device ML Kit OCR text extracted from physical paper document:
        ---
        ${ocrText.ifBlank { "(No clear text extracted by on-device OCR; inspect the attached document photo directly.)" }}
        ---
        
        Target explanation language: ${targetLanguage.englishName} (${targetLanguage.code})
        $langNote
        Return ONLY valid JSON matching the schema.
      """.trimIndent()

      val base64Jpeg = bitmap?.let { encodeScaledJpegBase64(it) }
      val rawJson = callGeminiJson(
        systemInstruction = systemInstruction,
        userText = prompt,
        imageBase64Jpeg = base64Jpeg,
        schemaJson = if (targetLanguage == LanguageOption.ENGLISH) {
          SCAN_ENGLISH_ONLY_SCHEMA_JSON
        } else {
          SCAN_WITH_TRANSLATION_SCHEMA_JSON
        },
      )
      moshi.adapter(GeminiScanResponse::class.java).fromJson(rawJson)
        ?: error("Unable to parse scanned document AI analysis.")
    }
  }

  private fun encodeScaledJpegBase64(bitmap: Bitmap): String {
    val maxDim = 1280
    val scale = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
    val scaled = if (scale < 1f) {
      Bitmap.createScaledBitmap(
        bitmap,
        (bitmap.width * scale).toInt().coerceAtLeast(1),
        (bitmap.height * scale).toInt().coerceAtLeast(1),
        true,
      )
    } else {
      bitmap
    }
    val stream = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 82, stream)
    return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
  }

  private fun callGeminiJson(
    systemInstruction: String,
    userText: String,
    imageBase64Jpeg: String?,
    schemaJson: String,
  ): String {
    val apiKey = requireApiKey()
    val partsJson = buildString {
      append("[")
      if (!imageBase64Jpeg.isNullOrBlank()) {
        append("""{"inlineData":{"mimeType":"image/jpeg","data":"$imageBase64Jpeg"}},""")
      }
      append("""{"text":${jsonString(userText)}}""")
      append("]")
    }

    val requestPayload = """
      {
        "systemInstruction": {
          "parts": [{"text": ${jsonString(systemInstruction)}}]
        },
        "contents": [
          {
            "role": "user",
            "parts": $partsJson
          }
        ],
        "generationConfig": {
          "responseMimeType": "application/json",
          "responseSchema": $schemaJson
        }
      }
    """.trimIndent()

    val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_ID:generateContent"
    val request = Request.Builder()
      .url(url)
      .addHeader("x-goog-api-key", apiKey)
      .addHeader("User-Agent", "aistudio-build")
      .post(requestPayload.toRequestBody(jsonMediaType))
      .build()

    httpClient.newCall(request).execute().use { response ->
      val bodyText = response.body?.string().orEmpty()
      if (!response.isSuccessful) {
        val errMsg = runCatching {
          moshi.adapter(GeminiApiErrorEnvelope::class.java).fromJson(bodyText)?.error?.message
        }.getOrNull()
        val friendly = when (response.code) {
          400, 403 -> errMsg ?: "Invalid or unauthorized Gemini API key. Check Settings > Secrets."
          429 -> "Gemini API rate limit reached. Please wait a moment and try again."
          else -> errMsg ?: "Gemini API error (${response.code}). Check your connection and retry."
        }
        throw IllegalStateException(friendly)
      }

      val parsed = moshi.adapter(GenerateContentResponse::class.java).fromJson(bodyText)
      val text = parsed?.candidates
        ?.firstOrNull()
        ?.content
        ?.parts
        ?.firstOrNull { !it.text.isNullOrBlank() }
        ?.text
        ?.trim()
        ?: error("Gemini returned an empty response.")

      return stripMarkdownFences(text)
    }
  }

  private fun stripMarkdownFences(raw: String): String {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("```")) return trimmed
    return trimmed
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
  }

  private fun jsonString(value: String): String =
    moshi.adapter(String::class.java).toJson(value)

  companion object {
    private const val MODEL_ID = "gemini-4-hydrogen"

    private const val RISK_ITEM_SCHEMA = """
      {
        "type": "object",
        "properties": {
          "id": {"type": "string"},
          "severity": {"type": "string", "enum": ["HIGH", "MEDIUM", "MISSING", "SAFE"]},
          "clauseTitle": {"type": "string"},
          "excerpt": {"type": "string"},
          "explanation": {"type": "string"},
          "suggestedFix": {"type": "string"}
        },
        "required": ["id", "severity", "clauseTitle", "excerpt", "explanation", "suggestedFix"]
      }
    """

    private const val CLAUSE_SCHEMA = """
      {
        "type": "object",
        "properties": {
          "number": {"type": "integer"},
          "heading": {"type": "string"},
          "body": {"type": "string"},
          "plainSummary": {"type": "string"}
        },
        "required": ["number", "heading", "body", "plainSummary"]
      }
    """

    private const val TRANSLATION_SCHEMA_JSON = """
      {
        "type": "object",
        "properties": {
          "translatedTitle": {"type": "string"},
          "plainSummary": {"type": "string"},
          "clauses": {
            "type": "array",
            "items": {
              "type": "object",
              "properties": {
                "number": {"type": "integer"},
                "translatedHeading": {"type": "string"},
                "translatedBody": {"type": "string"},
                "plainExplanation": {"type": "string"}
              },
              "required": ["number", "translatedHeading", "translatedBody", "plainExplanation"]
            }
          },
          "localizedRisks": {
            "type": "array",
            "items": $RISK_ITEM_SCHEMA
          },
          "keyObligations": {
            "type": "array",
            "items": {"type": "string"}
          }
        },
        "required": ["translatedTitle", "plainSummary", "clauses", "localizedRisks", "keyObligations"]
      }
    """

    private const val REVIEW_SCHEMA_JSON = """
      {
        "type": "object",
        "properties": {
          "plainEnglishSummary": {"type": "string"},
          "riskFindings": {
            "type": "array",
            "items": $RISK_ITEM_SCHEMA
          }
        },
        "required": ["plainEnglishSummary", "riskFindings"]
      }
    """

    private const val DRAFT_ENGLISH_ONLY_SCHEMA_JSON = """
      {
        "type": "object",
        "properties": {
          "title": {"type": "string"},
          "category": {"type": "string", "enum": ["HOUSE_RENTAL", "GADGET_SALE", "LAND_PROPERTY_LEASE", "VEHICLE_SALE", "FREELANCE_CONTRACT", "SCANNED_CUSTOM"]},
          "partyAName": {"type": "string"},
          "partyBName": {"type": "string"},
          "locationCity": {"type": "string"},
          "amountInr": {"type": "string"},
          "plainEnglishSummary": {"type": "string"},
          "clauses": {"type": "array", "items": $CLAUSE_SCHEMA},
          "riskFindings": {"type": "array", "items": $RISK_ITEM_SCHEMA}
        },
        "required": ["title", "category", "partyAName", "partyBName", "locationCity", "amountInr", "plainEnglishSummary", "clauses", "riskFindings"]
      }
    """

    private const val DRAFT_WITH_TRANSLATION_SCHEMA_JSON = """
      {
        "type": "object",
        "properties": {
          "title": {"type": "string"},
          "category": {"type": "string", "enum": ["HOUSE_RENTAL", "GADGET_SALE", "LAND_PROPERTY_LEASE", "VEHICLE_SALE", "FREELANCE_CONTRACT", "SCANNED_CUSTOM"]},
          "partyAName": {"type": "string"},
          "partyBName": {"type": "string"},
          "locationCity": {"type": "string"},
          "amountInr": {"type": "string"},
          "plainEnglishSummary": {"type": "string"},
          "clauses": {"type": "array", "items": $CLAUSE_SCHEMA},
          "riskFindings": {"type": "array", "items": $RISK_ITEM_SCHEMA},
          "localizedTranslation": $TRANSLATION_SCHEMA_JSON
        },
        "required": ["title", "category", "partyAName", "partyBName", "locationCity", "amountInr", "plainEnglishSummary", "clauses", "riskFindings", "localizedTranslation"]
      }
    """

    private const val SCAN_ENGLISH_ONLY_SCHEMA_JSON = """
      {
        "type": "object",
        "properties": {
          "title": {"type": "string"},
          "category": {"type": "string", "enum": ["HOUSE_RENTAL", "GADGET_SALE", "LAND_PROPERTY_LEASE", "VEHICLE_SALE", "FREELANCE_CONTRACT", "SCANNED_CUSTOM"]},
          "partyAName": {"type": "string"},
          "partyBName": {"type": "string"},
          "locationCity": {"type": "string"},
          "amountInr": {"type": "string"},
          "cleanedDocumentText": {"type": "string"},
          "plainEnglishSummary": {"type": "string"},
          "clauses": {"type": "array", "items": $CLAUSE_SCHEMA},
          "riskFindings": {"type": "array", "items": $RISK_ITEM_SCHEMA}
        },
        "required": ["title", "category", "partyAName", "partyBName", "locationCity", "amountInr", "cleanedDocumentText", "plainEnglishSummary", "clauses", "riskFindings"]
      }
    """

    private const val SCAN_WITH_TRANSLATION_SCHEMA_JSON = """
      {
        "type": "object",
        "properties": {
          "title": {"type": "string"},
          "category": {"type": "string", "enum": ["HOUSE_RENTAL", "GADGET_SALE", "LAND_PROPERTY_LEASE", "VEHICLE_SALE", "FREELANCE_CONTRACT", "SCANNED_CUSTOM"]},
          "partyAName": {"type": "string"},
          "partyBName": {"type": "string"},
          "locationCity": {"type": "string"},
          "amountInr": {"type": "string"},
          "cleanedDocumentText": {"type": "string"},
          "plainEnglishSummary": {"type": "string"},
          "clauses": {"type": "array", "items": $CLAUSE_SCHEMA},
          "riskFindings": {"type": "array", "items": $RISK_ITEM_SCHEMA},
          "localizedTranslation": $TRANSLATION_SCHEMA_JSON
        },
        "required": ["title", "category", "partyAName", "partyBName", "locationCity", "amountInr", "cleanedDocumentText", "plainEnglishSummary", "clauses", "riskFindings", "localizedTranslation"]
      }
    """
  }
}
