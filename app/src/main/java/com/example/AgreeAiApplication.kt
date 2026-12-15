package com.example

import android.app.Application
import com.example.data.local.AgreeAiDatabase
import com.example.data.local.AgreementVaultRepository
import com.example.data.local.UserPreferencesRepository
import com.example.service.GeminiLegalService

class AgreeAiApplication : Application() {
  val database: AgreeAiDatabase by lazy { AgreeAiDatabase.getInstance(this) }
  val vaultRepository: AgreementVaultRepository by lazy {
    AgreementVaultRepository(database.agreementDao())
  }
  val userPreferencesRepository: UserPreferencesRepository by lazy {
    UserPreferencesRepository(this)
  }
  val geminiLegalService: GeminiLegalService by lazy { GeminiLegalService() }
}
