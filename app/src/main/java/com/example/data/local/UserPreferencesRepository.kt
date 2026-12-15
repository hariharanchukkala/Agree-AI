package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LanguageOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore by preferencesDataStore(name = "agreeai_prefs")

data class UserPrefs(
  val preferredLanguage: LanguageOption = LanguageOption.ENGLISH,
  val signerName: String = "",
  val aadhaarLastFour: String = "",
)

class UserPreferencesRepository(private val context: Context) {
  private object Keys {
    val PREFERRED_LANG = stringPreferencesKey("preferred_lang")
    val SIGNER_NAME = stringPreferencesKey("signer_name")
    val AADHAAR_LAST_FOUR = stringPreferencesKey("aadhaar_last_four")
  }

  val userPrefs: Flow<UserPrefs> = context.userPrefsDataStore.data.map { prefs ->
    UserPrefs(
      preferredLanguage = LanguageOption.fromCode(prefs[Keys.PREFERRED_LANG]),
      signerName = prefs[Keys.SIGNER_NAME] ?: "",
      aadhaarLastFour = prefs[Keys.AADHAAR_LAST_FOUR] ?: "",
    )
  }

  suspend fun setPreferredLanguage(language: LanguageOption) {
    context.userPrefsDataStore.edit { prefs ->
      prefs[Keys.PREFERRED_LANG] = language.code
    }
  }

  suspend fun saveSignerProfile(name: String, aadhaarLastFour: String) {
    context.userPrefsDataStore.edit { prefs ->
      prefs[Keys.SIGNER_NAME] = name.trim()
      prefs[Keys.AADHAAR_LAST_FOUR] = aadhaarLastFour.takeLast(4)
    }
  }
}
