package com.example.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.UserPrefs
import com.example.model.AgreementRecord
import com.example.model.AgreementStatus
import com.example.model.LanguageOption
import com.example.model.RiskFinding
import com.example.service.RegionalTtsHelper
import com.example.service.SecuritySealService
import com.example.ui.ReviewUiState
import com.example.ui.components.BiometricReadyBadge
import com.example.ui.components.RiskSeverityLabel
import com.example.ui.components.VerifiedDigitalSealCard

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
  is FragmentActivity -> this
  is ContextWrapper -> baseContext.findFragmentActivity()
  else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgreementDetailScreen(
  agreement: AgreementRecord?,
  userPrefs: UserPrefs,
  reviewState: ReviewUiState,
  ttsHelper: RegionalTtsHelper,
  onBack: () -> Unit,
  onRunAiRiskAudit: (String) -> Unit,
  onTranslateAndExplain: (String, LanguageOption) -> Unit,
  onApplyFix: (String, RiskFinding) -> Unit,
  onCompleteSigning: (Context, String, String, String, Boolean, String) -> Unit,
  onDeleteDraft: (String) -> Unit,
  onClearMessages: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (agreement == null) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Agreement not found", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = onBack) { Text("Back to Home") }
      }
    }
    return
  }

  val context = LocalContext.current
  val isSpeaking by ttsHelper.isSpeaking.collectAsStateWithLifecycle()
  var activeLanguage by remember(agreement.id) { mutableStateOf(userPrefs.preferredLanguage) }
  var showSignSheet by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  LaunchedEffect(agreement.id) {
    onClearMessages()
  }

  val localized = if (activeLanguage == LanguageOption.ENGLISH) {
    null
  } else {
    agreement.translations[activeLanguage.code]
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      Column {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = {
            ttsHelper.stop()
            onBack()
          }) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
          Text(
            text = localized?.translatedTitle ?: agreement.title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = { SecuritySealService.shareAgreementCertificate(context, agreement) }) {
            Icon(Icons.Rounded.Share, contentDescription = "Share agreement")
          }
          if (agreement.status != AgreementStatus.SIGNED) {
            IconButton(onClick = { showDeleteConfirm = true }) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete draft")
            }
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    },
    bottomBar = {
      if (agreement.status != AgreementStatus.SIGNED) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 2.dp,
          shadowElevation = 4.dp,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 12.dp),
          ) {
            Button(
              onClick = { showSignSheet = true },
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            ) {
              Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Aadhaar eSign & Biometric Seal")
            }
          }
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(bottom = 28.dp),
    ) {
      // Status & Key Parties Strip
      item {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
          val meta = buildList {
            add(agreement.category.title)
            if (agreement.locationCity.isNotBlank()) add(agreement.locationCity)
            if (agreement.amountInr.isNotBlank()) add("₹${agreement.amountInr}")
            add(agreement.status.label)
          }.joinToString(" · ")
          Text(
            text = meta,
            style = MaterialTheme.typography.labelMedium,
            color = if (agreement.status == AgreementStatus.SIGNED) {
              MaterialTheme.colorScheme.secondary
            } else {
              MaterialTheme.colorScheme.primary
            },
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "${agreement.partyAName}  ↔  ${agreement.partyBName}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }

      // Verified Digital Seal Card (when signed)
      if (agreement.seal != null) {
        item {
          VerifiedDigitalSealCard(
            seal = agreement.seal,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
          )
          Spacer(modifier = Modifier.height(12.dp))
        }
      }

      // Multilingual Comprehension Switcher
      item {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(
                imageVector = Icons.Rounded.Translate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Read & Explain In",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            val speechText = if (localized != null) {
              "${localized.translatedTitle}. ${localized.plainSummary}. " +
                localized.keyObligations.joinToString(". ")
            } else {
              "${agreement.title}. ${agreement.plainEnglishSummary}"
            }
            TextButton(
              onClick = {
                if (isSpeaking) ttsHelper.stop() else ttsHelper.speak(speechText, activeLanguage)
              },
            ) {
              Icon(
                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(if (isSpeaking) "Stop Audio" else "Listen")
            }
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LanguageOption.entries, key = { it.code }) { lang ->
              val selected = lang == activeLanguage
              val hasCached = lang == LanguageOption.ENGLISH || agreement.translations.containsKey(lang.code)
              Surface(
                onClick = {
                  ttsHelper.stop()
                  activeLanguage = lang
                },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                  1.dp,
                  if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
              ) {
                Text(
                  text = if (hasCached && lang != LanguageOption.ENGLISH) {
                    "${lang.nativeName} ✓"
                  } else {
                    lang.nativeName
                  },
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                )
              }
            }
          }

          // Translate CTA when regional language isn't cached yet
          if (activeLanguage != LanguageOption.ENGLISH && localized == null) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = "Understand every clause in ${activeLanguage.englishName} (${activeLanguage.nativeName})",
                  style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Translates all legal clauses, highlights risk warnings, and stores a plain-language guide offline on this phone.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                  onClick = { onTranslateAndExplain(agreement.id, activeLanguage) },
                  enabled = reviewState.translatingLanguage == null,
                  shape = RoundedCornerShape(10.dp),
                ) {
                  if (reviewState.translatingLanguage == activeLanguage) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(16.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Translating to ${activeLanguage.englishName}…")
                  } else {
                    Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Translate & Explain in ${activeLanguage.nativeName}")
                  }
                }
              }
            }
          }
        }
      }

      // Error or Status Feedback Banners
      if (reviewState.reviewError != null) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
          ) {
            Text(
              text = reviewState.reviewError,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }
      if (reviewState.statusBanner != null) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text = reviewState.statusBanner,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }

      // Plain-Language Summary + Key Obligations
      item {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = if (localized != null) {
                "Plain Summary (${activeLanguage.nativeName} · Saved Offline)"
              } else {
                "Plain-Language Summary"
              },
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = localized?.plainSummary ?: agreement.plainEnglishSummary,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )

            if (localized != null && localized.keyObligations.isNotEmpty()) {
              Spacer(modifier = Modifier.height(12.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "Key Duties & Commitments",
                style = MaterialTheme.typography.labelLarge,
              )
              Spacer(modifier = Modifier.height(6.dp))
              localized.keyObligations.forEach { duty ->
                Row(
                  modifier = Modifier.padding(vertical = 3.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = duty,
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              }
            }
          }
        }
      }

      // Risk & Missing Clause Review Section
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Risk & Missing Clause Review",
            style = MaterialTheme.typography.titleLarge,
          )
          TextButton(
            onClick = { onRunAiRiskAudit(agreement.id) },
            enabled = !reviewState.isAuditingRisks,
          ) {
            if (reviewState.isAuditingRisks) {
              CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Auditing…")
            } else {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("AI Audit")
            }
          }
        }
      }

      val displayedRisks = localized?.localizedRisks?.takeIf { it.isNotEmpty() } ?: agreement.riskFindings
      if (displayedRisks.isEmpty()) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text(
              text = "Tap 'AI Audit' to scan every clause for hidden risks or missing Indian legal protections.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(displayedRisks, key = { "${activeLanguage.code}_${it.id}_${it.clauseTitle}" }) { finding ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 5.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              RiskSeverityLabel(severity = finding.severityEnum())
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = finding.clauseTitle,
                style = MaterialTheme.typography.titleMedium,
              )
              if (finding.excerpt.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "\"${finding.excerpt}\"",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = finding.explanation,
                style = MaterialTheme.typography.bodyMedium,
              )
              if (finding.suggestedFix.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "Protection tip: ${finding.suggestedFix}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
                if (agreement.status != AgreementStatus.SIGNED && localized == null) {
                  Spacer(modifier = Modifier.height(6.dp))
                  OutlinedButton(
                    onClick = { onApplyFix(agreement.id, finding) },
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Protective Clause")
                  }
                }
              }
            }
          }
        }
      }

      // Clause-by-Clause Agreement Document (Dual-Language when translated)
      item {
        Text(
          text = if (localized != null) {
            "Clause-by-Clause (${activeLanguage.nativeName} + English)"
          } else {
            "Agreement Clauses"
          },
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
        )
      }

      items(agreement.clauses, key = { "clause_${it.number}_${it.heading}" }) { clause ->
        val translatedClause = localized?.clauses?.firstOrNull { it.number == clause.number }
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            if (translatedClause != null) {
              Text(
                text = "${clause.number}. ${translatedClause.translatedHeading}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = translatedClause.translatedBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Text(
                  text = "Meaning: ${translatedClause.plainExplanation}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(10.dp),
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Original English: ${clause.number}. ${clause.heading}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = clause.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              Text(
                text = "${clause.number}. ${clause.heading}",
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = clause.body,
                style = MaterialTheme.typography.bodyLarge,
              )
              if (clause.plainSummary.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                  Text(
                    text = "Plain meaning: ${clause.plainSummary}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Stamp duty guidance note
      item {
        Text(
          text = agreement.category.stampDutyGuidance,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )
      }
    }
  }

  // Delete Draft Confirmation Sheet
  if (showDeleteConfirm) {
    ModalBottomSheet(onDismissRequest = { showDeleteConfirm = false }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      ) {
        Text("Delete Draft Agreement?", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "This removes \"${agreement.title}\" from your offline AgreeAI vault.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedButton(
            onClick = { showDeleteConfirm = false },
            modifier = Modifier.weight(1f),
          ) {
            Text("Cancel")
          }
          Button(
            onClick = {
              showDeleteConfirm = false
              onDeleteDraft(agreement.id)
            },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          ) {
            Text("Delete")
          }
        }
      }
    }
  }

  // Aadhaar eSign + Phone Biometric Signing Bottom Sheet
  if (showSignSheet) {
    AadhaarBiometricSignSheet(
      agreement = agreement,
      defaultName = userPrefs.signerName.ifBlank { agreement.partyBName },
      onDismiss = { showSignSheet = false },
      onVerifiedAndSign = { signerName, aadhaarDigits, bioVerified, method ->
        showSignSheet = false
        onCompleteSigning(context, agreement.id, signerName, aadhaarDigits, bioVerified, method)
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AadhaarBiometricSignSheet(
  agreement: AgreementRecord,
  defaultName: String,
  onDismiss: () -> Unit,
  onVerifiedAndSign: (String, String, Boolean, String) -> Unit,
) {
  val context = LocalContext.current
  val capability = remember { SecuritySealService.checkBiometricCapability(context) }

  var step by remember { mutableIntStateOf(1) }
  var signerName by remember { mutableStateOf(defaultName) }
  var aadhaarInput by remember { mutableStateOf("") }
  var consentChecked by remember { mutableStateOf(false) }
  var otpSent by remember { mutableStateOf(false) }
  var otpInput by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val demoOtp = "482910"

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .imePadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Text(
        text = "Aadhaar eSign & Biometric Seal",
        style = MaterialTheme.typography.titleLarge,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = if (step == 1) {
          "Step 1 of 2 · Identity & UIDAI eSign OTP verification"
        } else {
          "Step 2 of 2 · Phone fingerprint biometric seal"
        },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )

      Spacer(modifier = Modifier.height(14.dp))

      if (step == 1) {
        if (agreement.highRiskCount > 0) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.errorContainer,
          ) {
            Text(
              text = "Heads up: ${agreement.highRiskCount} high-risk or missing clause(s) are still unaddressed in this agreement.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(12.dp),
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
        }

        OutlinedTextField(
          value = signerName,
          onValueChange = { signerName = it },
          label = { Text("Full Name (as per Aadhaar)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
          value = aadhaarInput,
          onValueChange = { next ->
            val digits = next.filter { it.isDigit() }.take(12)
            aadhaarInput = digits
            errorMsg = null
          },
          label = { Text("12-Digit Aadhaar Number") },
          placeholder = { Text("e.g., 451289344829") },
          supportingText = { Text("Only the masked last 4 digits are saved locally.") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(top = 4.dp),
        ) {
          Checkbox(
            checked = consentChecked,
            onCheckedChange = { consentChecked = it },
          )
          Text(
            text = "I consent to Aadhaar eSign authentication under Section 10A of the IT Act, 2000.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (!otpSent) {
          Spacer(modifier = Modifier.height(10.dp))
          Button(
            onClick = {
              when {
                signerName.isBlank() -> errorMsg = "Enter your full name."
                !SecuritySealService.isValidAadhaarInput(aadhaarInput) ->
                  errorMsg = "Enter a valid 12-digit Aadhaar number (cannot start with 0 or 1)."
                !consentChecked -> errorMsg = "Please accept Aadhaar eSign consent."
                else -> {
                  errorMsg = null
                  otpSent = true
                }
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text("Send Aadhaar eSign OTP")
          }
        } else {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = "UIDAI Sandbox eSign OTP issued for ${SecuritySealService.maskAadhaar(aadhaarInput)}: $demoOtp",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(10.dp),
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = otpInput,
            onValueChange = { otpInput = it.filter { ch -> ch.isDigit() }.take(6) },
            label = { Text("Enter 6-digit eSign OTP") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Button(
            onClick = {
              if (otpInput == demoOtp) {
                errorMsg = null
                step = 2
              } else {
                errorMsg = "OTP mismatch. Enter $demoOtp to complete sandbox Aadhaar eSign verification."
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text("Verify OTP & Continue to Biometric")
          }
        }
      } else {
        BiometricReadyBadge(
          biometricAvailable = capability != SecuritySealService.BiometricCapability.NOT_ENROLLED_OR_UNAVAILABLE,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Authenticate with your phone's fingerprint sensor (or device lock) to cryptographically bind this agreement to your device and generate your thumb-impression digital seal.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(
          onClick = {
            val activity = context.findFragmentActivity()
            if (capability == SecuritySealService.BiometricCapability.NOT_ENROLLED_OR_UNAVAILABLE || activity == null) {
              onVerifiedAndSign(
                signerName,
                aadhaarInput,
                false,
                "Aadhaar eSign OTP + Device Cryptographic Binding",
              )
            } else {
              SecuritySealService.launchBiometricPrompt(
                activity = activity,
                title = "AgreeAI Digital Seal",
                subtitle = "Confirm fingerprint to sign ${agreement.title}",
                onSuccess = {
                  onVerifiedAndSign(
                    signerName,
                    aadhaarInput,
                    true,
                    "Aadhaar eSign OTP + Phone Biometric Sensor",
                  )
                },
                onError = { msg -> errorMsg = msg },
              )
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
          ),
        ) {
          Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            if (capability == SecuritySealService.BiometricCapability.NOT_ENROLLED_OR_UNAVAILABLE) {
              "Generate Cryptographic Seal"
            } else {
              "Verify Fingerprint & Seal Document"
            }
          )
        }
      }

      if (errorMsg != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = errorMsg!!,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}
