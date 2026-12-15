package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TemplateCatalog
import com.example.model.AgreementCategory
import com.example.model.LanguageOption
import com.example.ui.CreateUiState

@Composable
fun CreateScreen(
  uiState: CreateUiState,
  preferredLanguage: LanguageOption,
  initialMode: Int = 0, // 0 = Template, 1 = Voice & AI Prompt
  onSelectCategory: (AgreementCategory) -> Unit,
  onCreateFromTemplate: (AgreementCategory, Map<String, String>) -> Unit,
  onDraftWithAi: (String, AgreementCategory, LanguageOption) -> Unit,
  onClearError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var modeIndex by remember(initialMode) { mutableIntStateOf(initialMode) }
  var voicePrompt by remember { mutableStateOf("") }
  var voiceLocale by remember { mutableStateOf(preferredLanguage) }
  var explanationLanguage by remember { mutableStateOf(preferredLanguage) }
  var voiceNotice by remember { mutableStateOf<String?>(null) }

  val template = remember(uiState.selectedCategory) {
    TemplateCatalog.findTemplate(uiState.selectedCategory)
  }

  val fieldValues = remember(uiState.selectedCategory) {
    mutableStateMapOf<String, String>().apply {
      template.fields.forEach { put(it.key, it.defaultValue) }
    }
  }

  LaunchedEffect(preferredLanguage) {
    explanationLanguage = preferredLanguage
  }

  val speechLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
      if (!spoken.isNullOrBlank()) {
        voicePrompt = if (voicePrompt.isBlank()) spoken else "$voicePrompt\n$spoken"
        voiceNotice = null
      }
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 28.dp),
  ) {
    item {
      Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(
          text = "Create Agreement",
          style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Build offline from Indian templates or speak naturally in English or regional languages.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(14.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = modeIndex == 0,
            onClick = {
              modeIndex = 0
              onClearError()
            },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          ) {
            Text("Template Form", maxLines = 1)
          }
          SegmentedButton(
            selected = modeIndex == 1,
            onClick = {
              modeIndex = 1
              onClearError()
            },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          ) {
            Text("Voice & AI", maxLines = 1)
          }
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }

    // Category Selector Row (shared by both modes)
    item {
      Column(modifier = Modifier.padding(top = 14.dp)) {
        Text(
          text = "Agreement Type",
          style = MaterialTheme.typography.labelLarge,
          modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
          contentPadding = PaddingValues(horizontal = 20.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(TemplateCatalog.templates, key = { it.category.name }) { item ->
            val selected = item.category == uiState.selectedCategory
            Surface(
              onClick = { onSelectCategory(item.category) },
              shape = RoundedCornerShape(10.dp),
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
              border = BorderStroke(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
              ),
            ) {
              Text(
                text = item.category.title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    if (modeIndex == 0) {
      // Structured Template Form Mode (Works 100% Offline)
      item {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = template.category.stampDutyGuidance,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp),
          )
        }
      }

      items(template.fields, key = { "${template.category.name}_${it.key}" }) { field ->
        OutlinedTextField(
          value = fieldValues[field.key] ?: "",
          onValueChange = { fieldValues[field.key] = it },
          label = { Text(field.label) },
          placeholder = { Text(field.placeholder) },
          singleLine = !field.isMultiline,
          minLines = if (field.isMultiline) 3 else 1,
          keyboardOptions = if (field.isNumeric) {
            KeyboardOptions(keyboardType = KeyboardType.Number)
          } else {
            KeyboardOptions.Default
          },
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
          shape = RoundedCornerShape(12.dp),
        )
      }

      item {
        Spacer(modifier = Modifier.height(12.dp))
        Button(
          onClick = { onCreateFromTemplate(uiState.selectedCategory, fieldValues.toMap()) },
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(50.dp),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Create Draft & Run Risk Check")
        }
      }
    } else {
      // Voice Command + AI Prompt Mode
      item {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
          Text(
            text = "Speak or Type Your Terms",
            style = MaterialTheme.typography.titleMedium,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Dictate in English, Hindi, Tamil, Telugu, or Bengali. Gemini structures the legal clauses and prepares a plain-language explanation.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "Voice Input Language",
            style = MaterialTheme.typography.labelLarge,
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LanguageOption.entries, key = { it.code }) { lang ->
              val selected = lang == voiceLocale
              Surface(
                onClick = { voiceLocale = lang },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                  1.dp,
                  if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
              ) {
                Text(
                  text = lang.nativeName,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          OutlinedButton(
            onClick = {
              val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLocale.speechLocale)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak agreement terms (${voiceLocale.nativeName})")
              }
              runCatching { speechLauncher.launch(intent) }.onFailure {
                voiceNotice = "Speech recognition app is unavailable on this device. Please type your request below."
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tap to Dictate (${voiceLocale.nativeName})")
          }

          if (voiceNotice != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = voiceNotice!!,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.tertiary,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))
          OutlinedTextField(
            value = voicePrompt,
            onValueChange = { voicePrompt = it },
            label = { Text("Agreement instructions") },
            placeholder = { Text(template.voiceHintExample) },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
          )

          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            onClick = { voicePrompt = template.voiceHintExample },
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = "Use example: \"${template.voiceHintExample}\"",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(12.dp),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = "Also Explain Clauses In",
            style = MaterialTheme.typography.labelLarge,
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LanguageOption.entries, key = { "exp_${it.code}" }) { lang ->
              val selected = lang == explanationLanguage
              Surface(
                onClick = { explanationLanguage = lang },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                  1.dp,
                  if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
              ) {
                Text(
                  text = "${lang.englishName} (${lang.nativeName})",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
              }
            }
          }

          if (uiState.createError != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.errorContainer,
            ) {
              Text(
                text = uiState.createError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = {
              onDraftWithAi(voicePrompt, uiState.selectedCategory, explanationLanguage)
            },
            enabled = !uiState.isGeneratingWithAi,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          ) {
            if (uiState.isGeneratingWithAi) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text("Drafting with Gemini AI…")
            } else {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Generate Agreement with AI")
            }
          }
        }
      }
    }
  }
}
