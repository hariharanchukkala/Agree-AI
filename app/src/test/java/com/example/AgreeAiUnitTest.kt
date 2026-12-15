package com.example

import com.example.data.local.TemplateCatalog
import com.example.model.AgreementCategory
import com.example.model.LanguageOption
import com.example.model.RiskSeverity
import com.example.service.LocalClauseRiskAnalyzer
import com.example.service.SecuritySealService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgreeAiUnitTest {

  @Test
  fun templates_coverAllFiveIndianCategories() {
    val categories = TemplateCatalog.templates.map { it.category }.toSet()
    assertTrue(categories.contains(AgreementCategory.HOUSE_RENTAL))
    assertTrue(categories.contains(AgreementCategory.GADGET_SALE))
    assertTrue(categories.contains(AgreementCategory.LAND_PROPERTY_LEASE))
    assertTrue(categories.contains(AgreementCategory.VEHICLE_SALE))
    assertTrue(categories.contains(AgreementCategory.FREELANCE_CONTRACT))
  }

  @Test
  fun buildDraftFromTemplate_populatesClausesAndAmounts() {
    val rentalTemplate = TemplateCatalog.findTemplate(AgreementCategory.HOUSE_RENTAL)
    val draft = TemplateCatalog.buildDraftFromTemplate(
      rentalTemplate,
      mapOf(
        "partyA" to "Suresh Iyer",
        "partyB" to "Meera Krishnan",
        "city" to "Chennai, Tamil Nadu",
        "rent" to "18000",
        "deposit" to "75000",
      ),
    )
    assertEquals("Suresh Iyer", draft.partyAName)
    assertEquals("Meera Krishnan", draft.partyBName)
    assertEquals("18000", draft.amountInr)
    assertTrue(draft.clauses.size >= 5)
    assertTrue(draft.fullReadableText().contains("18000"))
  }

  @Test
  fun localClauseRiskAnalyzer_flagsUnfairRentalAndMissingImei() {
    val riskyRental = """
      RENTAL AGREEMENT
      Tenant pays Rs. 25,000 monthly rent. Deposit is non-refundable and Landlord may evict without notice.
    """.trimIndent()
    val rentalCat = LocalClauseRiskAnalyzer.detectCategory(riskyRental)
    assertEquals(AgreementCategory.HOUSE_RENTAL, rentalCat)
    val rentalRisks = LocalClauseRiskAnalyzer.analyzeLocally(riskyRental, rentalCat)
    assertTrue(rentalRisks.any { it.severityEnum() == RiskSeverity.HIGH })
    assertTrue(rentalRisks.any { it.severityEnum() == RiskSeverity.MISSING })

    val gadgetText = "Sold used iPhone 14 to Rahul for Rs. 38,000 in Pune."
    val gadgetRisks = LocalClauseRiskAnalyzer.analyzeLocally(gadgetText, AgreementCategory.GADGET_SALE)
    assertTrue(gadgetRisks.any { it.id == "local-imei" })
  }

  @Test
  fun securitySealService_validatesAndMasksAadhaarAndHashesConsistently() {
    assertTrue(SecuritySealService.isValidAadhaarInput("451289344829"))
    assertFalse(SecuritySealService.isValidAadhaarInput("012345678901"))
    assertFalse(SecuritySealService.isValidAadhaarInput("444444444444"))
    assertEquals("XXXX-XXXX-4829", SecuritySealService.maskAadhaar("4512 8934 4829"))

    val hash1 = SecuritySealService.sha256Hex("AgreeAI Test Agreement")
    val hash2 = SecuritySealService.sha256Hex("AgreeAI Test Agreement")
    assertEquals(64, hash1.length)
    assertEquals(hash1, hash2)
  }

  @Test
  fun regionalLanguages_includeHindiTamilTeluguBengali() {
    assertEquals(LanguageOption.HINDI, LanguageOption.fromCode("hi"))
    assertEquals(LanguageOption.TAMIL, LanguageOption.fromCode("ta"))
    assertEquals(LanguageOption.TELUGU, LanguageOption.fromCode("te"))
    assertEquals(LanguageOption.BENGALI, LanguageOption.fromCode("bn"))
  }
}
