package com.example.data.local

import com.example.model.AgreementCategory
import com.example.model.AgreementClause
import com.example.model.AgreementRecord
import com.example.model.AgreementStatus
import com.example.model.AgreementTemplate
import com.example.model.ClauseTranslation
import com.example.model.DigitalSeal
import com.example.model.LocalizedTranslation
import com.example.model.RiskFinding
import com.example.model.RiskSeverity
import com.example.model.TemplateField
import java.util.UUID

object TemplateCatalog {

  val templates: List<AgreementTemplate> = listOf(
    AgreementTemplate(
      category = AgreementCategory.HOUSE_RENTAL,
      voiceHintExample = "Create an 11-month house rent agreement in Bengaluru for ₹22,000/month and ₹1,00,000 deposit with 1 month notice.",
      fields = listOf(
        TemplateField("partyA", "Landlord / Owner Full Name", "e.g., Ramesh Kulkarni", "Ramesh Kulkarni"),
        TemplateField("partyB", "Tenant Full Name", "e.g., Ananya Sharma", "Ananya Sharma"),
        TemplateField("city", "City & State", "e.g., Bengaluru, Karnataka", "Bengaluru, Karnataka"),
        TemplateField("address", "Rented Property Address", "Flat / House No., Street, Locality", "Flat 302, Green Park Residency, Indiranagar, Bengaluru"),
        TemplateField("rent", "Monthly Rent (₹)", "22000", "22000", isNumeric = true),
        TemplateField("deposit", "Refundable Security Deposit (₹)", "100000", "100000", isNumeric = true),
        TemplateField("durationMonths", "Lease Term (Months)", "11", "11", isNumeric = true),
        TemplateField("noticeMonths", "Notice Period (Months)", "1", "1", isNumeric = true),
        TemplateField("extras", "Furnishing & Special Terms", "Fans, geyser, 1 car parking, painting clause", "2 ceiling fans, geyser, modular kitchen, 1 covered two-wheeler parking; society maintenance extra.", isMultiline = true),
      ),
    ),
    AgreementTemplate(
      category = AgreementCategory.GADGET_SALE,
      voiceHintExample = "Draft a second-hand iPhone 15 sale receipt in Pune from Arjun to Kabir for ₹46,000 paid via UPI.",
      fields = listOf(
        TemplateField("partyA", "Seller Full Name", "e.g., Arjun Mehta", "Arjun Mehta"),
        TemplateField("partyB", "Buyer Full Name", "e.g., Kabir Verma", "Kabir Verma"),
        TemplateField("city", "City & State", "e.g., Pune, Maharashtra", "Pune, Maharashtra"),
        TemplateField("deviceModel", "Device Brand, Model & Storage", "e.g., Apple iPhone 15 (128GB, Black)", "Apple iPhone 15 (128GB, Black)"),
        TemplateField("imei", "IMEI / Serial Number", "15-digit IMEI or Laptop Serial", "356984120498211"),
        TemplateField("price", "Agreed Sale Price (₹)", "46000", "46000", isNumeric = true),
        TemplateField("paymentMode", "Payment Method & Reference", "UPI / IMPS / Cash", "UPI Transaction ID verified at handover"),
        TemplateField("condition", "Known Condition & Accessories", "Original box, cable, minor bezel scuff", "89% battery health, original box & USB-C cable included, no screen cracks."),
      ),
    ),
    AgreementTemplate(
      category = AgreementCategory.LAND_PROPERTY_LEASE,
      voiceHintExample = "Prepare a 3-year commercial shop lease in Jaipur for ₹35,000/month with 5% annual escalation.",
      fields = listOf(
        TemplateField("partyA", "Lessor (Property Owner)", "e.g., Harishchand Agarwal", "Harishchand Agarwal"),
        TemplateField("partyB", "Lessee (Tenant / Business)", "e.g., Maa Shakti Traders", "Maa Shakti Traders"),
        TemplateField("city", "City & State", "e.g., Jaipur, Rajasthan", "Jaipur, Rajasthan"),
        TemplateField("plotInfo", "Survey / Plot No. & Area", "Plot 14, MI Road, 650 sq.ft", "Shop No. 14, Ground Floor, Johari Bazaar, Jaipur (650 sq.ft)"),
        TemplateField("rent", "Monthly / Annual Rent (₹)", "35000", "35000", isNumeric = true),
        TemplateField("deposit", "Security Deposit (₹)", "140000", "140000", isNumeric = true),
        TemplateField("durationMonths", "Lease Duration (Months)", "36", "36", isNumeric = true),
        TemplateField("escalation", "Annual Rent Escalation (%)", "5", "5", isNumeric = true),
        TemplateField("useType", "Permitted Use", "Retail / Warehouse / Agricultural", "Retail electronics and general merchandise shop; no hazardous storage."),
      ),
    ),
    AgreementTemplate(
      category = AgreementCategory.VEHICLE_SALE,
      voiceHintExample = "Create a car sale agreement for Maruti Swift DL-3C-AB-4821 in Delhi for ₹3,85,000 with 15-day RC transfer.",
      fields = listOf(
        TemplateField("partyA", "Seller (Registered Owner)", "e.g., Vikram Singh", "Vikram Singh"),
        TemplateField("partyB", "Buyer Full Name", "e.g., Neha Kapoor", "Neha Kapoor"),
        TemplateField("city", "City & State", "e.g., New Delhi", "New Delhi"),
        TemplateField("vehicleModel", "Vehicle Make, Model & Year", "e.g., Maruti Suzuki Swift VXi (2020)", "Maruti Suzuki Swift VXi (2020)"),
        TemplateField("regNo", "Registration Number", "e.g., DL-3C-AB-4821", "DL-3C-AB-4821"),
        TemplateField("chassisEngine", "Chassis & Engine Number", "Last 6 or full digits", "CH: MA3EJKD1S00849210 / ENG: K12MN7429104"),
        TemplateField("odometer", "Odometer Reading (km)", "42500", "42500", isNumeric = true),
        TemplateField("price", "Total Sale Price (₹)", "385000", "385000", isNumeric = true),
        TemplateField("rcDays", "RC Transfer Window (Days)", "15", "15", isNumeric = true),
      ),
    ),
    AgreementTemplate(
      category = AgreementCategory.FREELANCE_CONTRACT,
      voiceHintExample = "Draft a freelance UI/UX & Android app contract between Studio Kaveri and Rohan Das for ₹75,000 in 3 milestones.",
      fields = listOf(
        TemplateField("partyA", "Client / Company Name", "e.g., Kaveri Retail Pvt. Ltd.", "Kaveri Retail Pvt. Ltd."),
        TemplateField("partyB", "Freelancer / Consultant Name", "e.g., Rohan Das", "Rohan Das"),
        TemplateField("city", "Governing City & State", "e.g., Hyderabad, Telangana", "Hyderabad, Telangana"),
        TemplateField("scope", "Project Scope & Deliverables", "Design & development deliverables", "Mobile storefront redesign (12 screens + clickable prototype + asset handoff)", isMultiline = true),
        TemplateField("fee", "Total Project Fee (₹)", "75000", "75000", isNumeric = true),
        TemplateField("milestones", "Payment Milestone Schedule", "40% advance, 40% beta, 20% final", "40% upfront (₹30,000), 40% on prototype review (₹30,000), 20% on final handoff (₹15,000)"),
        TemplateField("timelineDays", "Delivery Timeline (Days)", "30", "30", isNumeric = true),
        TemplateField("revisions", "Included Revision Rounds", "2", "2", isNumeric = true),
      ),
    ),
  )

  fun findTemplate(category: AgreementCategory): AgreementTemplate =
    templates.firstOrNull { it.category == category } ?: templates.first()

  fun buildDraftFromTemplate(
    template: AgreementTemplate,
    values: Map<String, String>,
  ): AgreementRecord {
    val now = System.currentTimeMillis()
    val id = UUID.randomUUID().toString()
    fun v(key: String, fallback: String = ""): String =
      values[key]?.trim().takeUnless { it.isNullOrEmpty() } ?: fallback

    val partyA = v("partyA", "First Party")
    val partyB = v("partyB", "Second Party")
    val city = v("city", "India")

    return when (template.category) {
      AgreementCategory.HOUSE_RENTAL -> {
        val address = v("address", "Subject Residential Premises")
        val rent = v("rent", "20000")
        val deposit = v("deposit", "60000")
        val duration = v("durationMonths", "11")
        val notice = v("noticeMonths", "1")
        val extras = v("extras", "Standard fixtures and fittings in working condition.")
        val clauses = listOf(
          AgreementClause(
            1,
            "Parties & Premises",
            "This Residential Leave and License Agreement is executed at $city between $partyA (hereinafter 'Landlord') and $partyB (hereinafter 'Tenant') for the residential premises at $address.",
            "Confirms who is renting the home, who owns it, and the exact flat/house address.",
          ),
          AgreementClause(
            2,
            "Term of Occupation",
            "The license shall remain in force for a period of $duration months. Any renewal beyond $duration months shall require mutual written consent and revised terms.",
            "Sets the rental duration to $duration months; renewal is not automatic without both parties agreeing.",
          ),
          AgreementClause(
            3,
            "Monthly Rent & Due Date",
            "The Tenant shall pay a monthly rent of ₹$rent on or before the 5th day of each calendar month via bank transfer or UPI to the Landlord's designated account.",
            "Monthly rent is ₹$rent, payable digitally by the 5th of every month.",
          ),
          AgreementClause(
            4,
            "Security Deposit & Refund",
            "The Tenant has paid an interest-free refundable security deposit of ₹$deposit. The Landlord shall refund the full deposit within 15 days of peaceful handover of keys, after deducting only verified unpaid utility bills or structural damages beyond normal wear and tear.",
            "Protects your ₹$deposit deposit—must be refunded within 15 days of vacating, minus genuine utility dues.",
          ),
          AgreementClause(
            5,
            "Notice Period & Termination",
            "Either party may terminate this agreement without penalty after any agreed initial lock-in by giving $notice month(s) prior written notice via email or WhatsApp/registered post.",
            "Either Landlord or Tenant can end the agreement by giving $notice month(s) written notice.",
          ),
          AgreementClause(
            6,
            "Fixtures, Utilities & Jurisdiction",
            "Included fittings: $extras. Electricity, water, and internet charges shall be paid as per actual meter/provider bills. Courts at $city shall have exclusive jurisdiction.",
            "Lists included fittings, clarifies utility bills, and names $city courts for dispute resolution.",
          ),
        )
        AgreementRecord(
          id = id,
          title = "Residential Rental Agreement ($duration Months)",
          category = AgreementCategory.HOUSE_RENTAL,
          partyAName = partyA,
          partyBName = partyB,
          locationCity = city,
          amountInr = rent,
          status = AgreementStatus.DRAFT,
          plainEnglishSummary = "$duration-month house rental at $address for ₹$rent/month with a ₹$deposit refundable deposit and $notice-month notice period.",
          clauses = clauses,
          rawText = "",
          riskFindings = emptyList(),
          translations = emptyMap(),
          seal = null,
          sourceType = "TEMPLATE",
          createdAtMillis = now,
          updatedAtMillis = now,
        )
      }

      AgreementCategory.GADGET_SALE -> {
        val model = v("deviceModel", "Electronic Device")
        val imei = v("imei", "Not Specified")
        val price = v("price", "25000")
        val payment = v("paymentMode", "UPI")
        val condition = v("condition", "Tested and working at handover.")
        val clauses = listOf(
          AgreementClause(
            1,
            "Seller & Buyer Identification",
            "This Sale Receipt & Ownership Transfer Agreement is made at $city between $partyA ('Seller') and $partyB ('Buyer') for the pre-owned device described below.",
            "Identifies both the seller and buyer of the used device.",
          ),
          AgreementClause(
            2,
            "Device & Unique Identifier",
            "Device: $model. IMEI / Serial Number: $imei. Seller confirms lawful ownership free from EMI locks, bank hypothecation, theft reports, or third-party claims.",
            "Locks the exact IMEI/Serial ($imei) and confirms the device is not stolen or under active EMI lock.",
          ),
          AgreementClause(
            3,
            "Consideration & Payment",
            "Buyer agrees to pay ₹$price as full and final sale consideration via $payment. Seller acknowledges receipt of the complete sum upon delivery.",
            "Records the ₹$price payment method so neither party can dispute payment later.",
          ),
          AgreementClause(
            4,
            "Condition & As-Is Inspection",
            "Recorded condition and accessories: $condition. Buyer has physically inspected and tested screen, battery, network, and ports prior to handover; sale is on an 'as-is, where-is' basis thereafter.",
            "Documents current battery/physical condition and confirms the buyer tested the device before paying.",
          ),
          AgreementClause(
            5,
            "Indemnity & Jurisdiction",
            "Seller indemnifies the Buyer against any pre-sale legal claim or blacklist issue arising prior to the handover timestamp. Subject to $city jurisdiction.",
            "Protects the buyer if any pre-sale ownership dispute or carrier block surfaces later.",
          ),
        )
        AgreementRecord(
          id = id,
          title = "Second-Hand Device Sale — $model",
          category = AgreementCategory.GADGET_SALE,
          partyAName = partyA,
          partyBName = partyB,
          locationCity = city,
          amountInr = price,
          status = AgreementStatus.DRAFT,
          plainEnglishSummary = "Sale of pre-owned $model (IMEI/Serial: $imei) from $partyA to $partyB for ₹$price.",
          clauses = clauses,
          rawText = "",
          riskFindings = emptyList(),
          translations = emptyMap(),
          seal = null,
          sourceType = "TEMPLATE",
          createdAtMillis = now,
          updatedAtMillis = now,
        )
      }

      AgreementCategory.LAND_PROPERTY_LEASE -> {
        val plotInfo = v("plotInfo", "Demised Premises")
        val rent = v("rent", "35000")
        val deposit = v("deposit", "100000")
        val duration = v("durationMonths", "36")
        val escalation = v("escalation", "5")
        val useType = v("useType", "Lawful commercial/residential use")
        val clauses = listOf(
          AgreementClause(
            1,
            "Lessor, Lessee & Property Schedule",
            "This Lease Deed is executed at $city between $partyA ('Lessor') and $partyB ('Lessee') concerning the property at $plotInfo.",
            "Defines the property owner, tenant business/person, and exact survey/plot description.",
          ),
          AgreementClause(
            2,
            "Lease Tenure & Stamp Registration",
            "The lease period is $duration months. Where the term is 12 months or longer, both parties shall register this deed with the local Sub-Registrar under Section 17 of the Registration Act, 1908.",
            "Sets a $duration-month tenure and reminds both parties that leases of 12+ months must be registered.",
          ),
          AgreementClause(
            3,
            "Rent, Escalation & Deposit",
            "Lessee shall pay rent of ₹$rent per month with an annual escalation of $escalation% upon completion of every 12 months. A refundable security deposit of ₹$deposit is held by the Lessor.",
            "Monthly rent starts at ₹$rent, rises by $escalation% yearly, with ₹$deposit refundable deposit.",
          ),
          AgreementClause(
            4,
            "Permitted Use & No Sub-Letting",
            "The premises shall be used strictly for: $useType. Lessee shall not sub-let, assign, or make permanent structural alterations without the Lessor's prior written approval.",
            "Restricts usage to $useType and prevents unauthorized sub-letting.",
          ),
          AgreementClause(
            5,
            "Default, Termination & Jurisdiction",
            "Default in rent for two consecutive months entitles Lessor to issue a 30-day cure notice prior to termination. Disputes are subject to courts in $city.",
            "Gives a 30-day cure notice if rent is delayed, and assigns $city courts for disputes.",
          ),
        )
        AgreementRecord(
          id = id,
          title = "Property Lease Agreement ($duration Months)",
          category = AgreementCategory.LAND_PROPERTY_LEASE,
          partyAName = partyA,
          partyBName = partyB,
          locationCity = city,
          amountInr = rent,
          status = AgreementStatus.DRAFT,
          plainEnglishSummary = "$duration-month property lease for $plotInfo at ₹$rent/month ($escalation% yearly escalation) and ₹$deposit deposit.",
          clauses = clauses,
          rawText = "",
          riskFindings = emptyList(),
          translations = emptyMap(),
          seal = null,
          sourceType = "TEMPLATE",
          createdAtMillis = now,
          updatedAtMillis = now,
        )
      }

      AgreementCategory.VEHICLE_SALE -> {
        val model = v("vehicleModel", "Motor Vehicle")
        val regNo = v("regNo", "REG-PENDING")
        val chassisEngine = v("chassisEngine", "As per RC")
        val odometer = v("odometer", "0")
        val price = v("price", "200000")
        val rcDays = v("rcDays", "15")
        val clauses = listOf(
          AgreementClause(
            1,
            "Parties & Vehicle Particulars",
            "Executed at $city between $partyA ('Seller') and $partyB ('Buyer') for the sale of $model bearing Registration No. $regNo, $chassisEngine, current odometer reading $odometer km.",
            "Locks the vehicle registration, chassis/engine numbers, and odometer reading at handover.",
          ),
          AgreementClause(
            2,
            "Sale Consideration & Encumbrance Status",
            "Total agreed price is ₹$price. Seller confirms the vehicle is free from active bank loan hypothecation (or provides valid Form 35 NOC) and unpaid challans prior to delivery.",
            "Fixes the ₹$price sale price and confirms no pending loan or unpaid challan before handover.",
          ),
          AgreementClause(
            3,
            "RC Transfer & Form 29/30 Obligation",
            "Seller has handed over signed RTO Form 29, Form 30, original RC, valid insurance, and PUC. Buyer undertakes to complete RTO ownership transfer within $rcDays days of delivery.",
            "Requires RTO Form 29/30 handover and ownership transfer within $rcDays days.",
          ),
          AgreementClause(
            4,
            "Liability Cut-Off at Handover",
            "From the date and exact timestamp of physical delivery, the Buyer assumes full civil and criminal liability for traffic challans, accidents, and third-party claims; prior liabilities remain with the Seller.",
            "Protects Seller from post-sale traffic fines/accidents and protects Buyer from pre-sale fines.",
          ),
        )
        AgreementRecord(
          id = id,
          title = "Vehicle Sale Undertaking — $regNo",
          category = AgreementCategory.VEHICLE_SALE,
          partyAName = partyA,
          partyBName = partyB,
          locationCity = city,
          amountInr = price,
          status = AgreementStatus.DRAFT,
          plainEnglishSummary = "Sale of $model ($regNo) for ₹$price with Form 29/30 RC transfer within $rcDays days.",
          clauses = clauses,
          rawText = "",
          riskFindings = emptyList(),
          translations = emptyMap(),
          seal = null,
          sourceType = "TEMPLATE",
          createdAtMillis = now,
          updatedAtMillis = now,
        )
      }

      else -> {
        val scope = v("scope", "Design & consulting deliverables")
        val fee = v("fee", "50000")
        val milestones = v("milestones", "50% upfront, 50% on final delivery")
        val timeline = v("timelineDays", "30")
        val revisions = v("revisions", "2")
        val clauses = listOf(
          AgreementClause(
            1,
            "Engagement & Scope of Work",
            "This Independent Contractor Agreement is made at $city between $partyA ('Client') and $partyB ('Freelancer'). Deliverables: $scope.",
            "Defines the exact work scope so out-of-scope requests are clearly separated.",
          ),
          AgreementClause(
            2,
            "Fees & Milestone Payments",
            "Total project fee is ₹$fee, payable per schedule: $milestones. Invoices are payable within 7 working days of submission; delayed payments beyond 15 days pause active work.",
            "Locks the ₹$fee total fee, payment milestones, and a 7-day invoice payment window.",
          ),
          AgreementClause(
            3,
            "Timeline & Revision Cap",
            "Estimated delivery timeline is $timeline days subject to timely client feedback. Fee includes up to $revisions structured revision round(s); extra revisions shall be billed separately.",
            "Protects the freelancer against unlimited free rework by capping included revisions at $revisions.",
          ),
          AgreementClause(
            4,
            "Intellectual Property Transfer",
            "All final deliverables and source files transfer exclusively to the Client only upon receipt of 100% of the agreed fees. Freelancer retains right to showcase non-confidential samples in portfolio.",
            "Ensures Client gets full ownership once paid, and Freelancer doesn't lose IP before receiving final payment.",
          ),
          AgreementClause(
            5,
            "Kill Fee & Dispute Resolution",
            "If Client cancels mid-project without breach, Client shall compensate Freelancer for all completed milestones plus 15% of remaining work. Governed by Indian law at $city courts.",
            "Includes a fair cancellation (kill) fee for work already performed.",
          ),
        )
        AgreementRecord(
          id = id,
          title = "Freelance Service Contract — $partyB",
          category = AgreementCategory.FREELANCE_CONTRACT,
          partyAName = partyA,
          partyBName = partyB,
          locationCity = city,
          amountInr = fee,
          status = AgreementStatus.DRAFT,
          plainEnglishSummary = "Freelance agreement for ₹$fee over $timeline days with $revisions revisions and IP transfer upon full payment.",
          clauses = clauses,
          rawText = "",
          riskFindings = emptyList(),
          translations = emptyMap(),
          seal = null,
          sourceType = "TEMPLATE",
          createdAtMillis = now,
          updatedAtMillis = now,
        )
      }
    }
  }

  fun initialSeedAgreements(): List<AgreementRecord> {
    val now = System.currentTimeMillis()
    val sampleRental = AgreementRecord(
      id = "seed-rental-bengaluru-01",
      title = "Residential Rental Agreement (11 Months)",
      category = AgreementCategory.HOUSE_RENTAL,
      partyAName = "Ramesh Kulkarni",
      partyBName = "Ananya Sharma",
      locationCity = "Bengaluru, Karnataka",
      amountInr = "22000",
      status = AgreementStatus.SIGNED,
      plainEnglishSummary = "11-month flat rental in Indiranagar, Bengaluru at ₹22,000/month with ₹1,00,000 refundable deposit and 1-month notice period.",
      clauses = listOf(
        AgreementClause(
          1,
          "Parties & Premises",
          "This Residential Leave and License Agreement is executed at Bengaluru between Ramesh Kulkarni ('Landlord') and Ananya Sharma ('Tenant') for Flat 302, Green Park Residency, Indiranagar.",
          "Names the owner, tenant, and exact flat address.",
        ),
        AgreementClause(
          2,
          "Rent & Security Deposit",
          "Monthly rent is ₹22,000 due by the 5th of each month. Refundable interest-free security deposit of ₹1,00,000 shall be returned within 15 days of key handover.",
          "₹22,000 monthly rent; ₹1,00,000 deposit must be returned within 15 days of moving out.",
        ),
        AgreementClause(
          3,
          "Notice Period & Exit",
          "Either party may terminate after a 3-month initial lock-in by giving 1 month written notice.",
          "Requires 3 months stay minimum, then 1 month written notice to vacate.",
        ),
      ),
      rawText = "",
      riskFindings = listOf(
        RiskFinding(
          id = "rf-1",
          severity = RiskSeverity.SAFE.name,
          clauseTitle = "15-Day Deposit Refund Timeline",
          excerpt = "Security deposit of ₹1,00,000 shall be returned within 15 days of key handover.",
          explanation = "Explicitly protects the tenant against arbitrary deposit delays.",
          suggestedFix = "Keep bank transfer receipt and exit inspection photos at handover.",
        ),
        RiskFinding(
          id = "rf-2",
          severity = RiskSeverity.MEDIUM.name,
          clauseTitle = "Painting Deduction Not Capped",
          excerpt = "Normal wear and tear not separated from repainting charges.",
          explanation = "Landlords sometimes deduct 1 full month's rent for repainting even after short stays.",
          suggestedFix = "Add a note waiving full repainting charges if tenancy is under 11 months.",
        ),
      ),
      translations = mapOf(
        "hi" to LocalizedTranslation(
          languageCode = "hi",
          translatedTitle = "आवासीय किराया अनुबंध (11 महीने)",
          plainSummary = "बेंगलुरु के इंदिरानगर में फ्लैट 302 के लिए 11 महीने का किराया समझौता: ₹22,000 मासिक किराया, ₹1,00,000 रिफंडेबल सिक्योरिटी डिपॉजिट और 1 महीने का नोटिस।",
          clauses = listOf(
            ClauseTranslation(
              1,
              "पक्षकार और संपत्ति का विवरण",
              "यह 11 महीने का आवासीय किराया समझौता बेंगलुरु में मकान मालिक रमेश कुलकर्णी और किरायेदार अनन्या शर्मा के बीच फ्लैट 302, ग्रीन पार्क रेजीडेंसी के लिए किया गया है।",
              "इसमें मालिक, किरायेदार और फ्लैट का पूरा पता स्पष्ट रूप से दर्ज है।",
            ),
            ClauseTranslation(
              2,
              "किराया और सिक्योरिटी डिपॉजिट",
              "मासिक किराया ₹22,000 हर महीने की 5 तारीख तक देय है। चाबी वापस करने के 15 दिनों के भीतर ₹1,00,000 की सिक्योरिटी राशि लौटाई जाएगी।",
              "मकान खाली करने के 15 दिन के अंदर आपका ₹1,00,000 डिपॉजिट वापस मिलना तय है।",
            ),
            ClauseTranslation(
              3,
              "नोटिस अवधि और समाप्ति",
              "3 महीने की शुरुआती लॉक-इन अवधि के बाद कोई भी पक्ष 1 महीने का लिखित नोटिस देकर समझौता समाप्त कर सकता है।",
              "कम से कम 3 महीने रहना होगा, उसके बाद 1 महीने पहले लिखित सूचना देकर खाली कर सकते हैं।",
            ),
          ),
          localizedRisks = listOf(
            RiskFinding(
              id = "rf-hi-2",
              severity = RiskSeverity.MEDIUM.name,
              clauseTitle = "पेंटिंग खर्च की सीमा तय नहीं",
              excerpt = "सामान्य टूट-फूट और पेंटिंग शुल्क अलग से स्पष्ट नहीं हैं।",
              explanation = "स्पष्ट सीमा न होने पर खाली करते समय पूरा एक महीने का किराया पेंटिंग के नाम पर काटा जा सकता है।",
              suggestedFix = "शामिल करें कि 11 महीने से कम रहने पर केवल वास्तविक क्षति का ही शुल्क लिया जाएगा।",
            ),
          ),
          keyObligations = listOf(
            "हर महीने की 5 तारीख तक ₹22,000 किराया भुगतान",
            "चाबी सौंपने के 15 दिनों में ₹1,00,000 डिपॉजिट वापसी",
            "छोड़ने से 1 महीने पहले लिखित नोटिस आवश्यक",
          ),
          generatedAtIso = "2026-12-10T11:20:00+05:30",
        ),
      ),
      seal = DigitalSeal(
        signerName = "Ananya Sharma",
        aadhaarLastFour = "4829",
        aadhaarTxnId = "UIDAI-ESIGN-904821",
        authMethod = "Aadhaar eSign OTP + Fingerprint Biometric",
        biometricVerified = true,
        deviceName = "Pixel Android Device",
        deviceFingerprintHash = "7c91e3a8b4120f5d",
        documentSha256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
        timestampIso = "2026-12-10 11:24:18 IST",
        sealSerialNumber = "AGREE-IN-2026-4829A1",
      ),
      sourceType = "TEMPLATE",
      createdAtMillis = now - 86_400_000L * 4,
      updatedAtMillis = now - 86_400_000L * 4,
    )

    val sampleLaptop = AgreementRecord(
      id = "seed-laptop-pune-02",
      title = "Second-Hand MacBook Air M2 Sale",
      category = AgreementCategory.GADGET_SALE,
      partyAName = "Siddharth Nair",
      partyBName = "Priya Deshmukh",
      locationCity = "Pune, Maharashtra",
      amountInr = "62000",
      status = AgreementStatus.REVIEWED,
      plainEnglishSummary = "Used MacBook Air M2 sale in Pune for ₹62,000. Missing original GST invoice check & 48-hour hardware defect window.",
      clauses = listOf(
        AgreementClause(
          1,
          "Device & Parties",
          "Siddharth Nair ('Seller') agrees to sell one used Apple MacBook Air M2 (8GB/256GB, Serial C02XK941MD6R) to Priya Deshmukh ('Buyer') for ₹62,000.",
          "Identifies buyer, seller, price (₹62,000), and laptop serial number.",
        ),
        AgreementClause(
          2,
          "Payment & Handover",
          "Buyer pays ₹62,000 via UPI on handover. Seller transfers Apple ID / Activation Lock sign-out at the time of delivery.",
          "Payment via UPI once Activation Lock / Find My Mac is signed out.",
        ),
      ),
      rawText = "",
      riskFindings = listOf(
        RiskFinding(
          id = "rf-lap-1",
          severity = RiskSeverity.MISSING.name,
          clauseTitle = "Missing Original Tax Invoice Clause",
          excerpt = "No mention of original purchase bill or warranty transfer.",
          explanation = "Without an original GST invoice copy, service centres may refuse warranty or ownership checks.",
          suggestedFix = "Attach photo/PDF of original purchase invoice and confirm seller holds full title.",
        ),
        RiskFinding(
          id = "rf-lap-2",
          severity = RiskSeverity.HIGH.name,
          clauseTitle = "No Hidden Defect / Battery Health Disclosure",
          excerpt = "As-is handover without disclosing battery cycle count or water damage history.",
          explanation = "Protects the buyer from undisclosed liquid damage or logic-board faults discovered within 48 hours.",
          suggestedFix = "Record battery cycle count and confirm zero liquid/display repair history.",
        ),
      ),
      translations = emptyMap(),
      seal = null,
      sourceType = "TEMPLATE",
      createdAtMillis = now - 3_600_000L * 5,
      updatedAtMillis = now - 3_600_000L * 5,
    )

    return listOf(sampleRental, sampleLaptop)
  }
}
