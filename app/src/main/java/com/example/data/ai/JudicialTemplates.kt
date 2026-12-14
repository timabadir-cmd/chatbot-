package com.example.data.ai

import com.example.data.model.AppLanguage
import com.example.data.model.CaseJudicialMeta
import com.example.data.model.JudicialTemplateType
import com.example.data.model.LegalCase
import java.util.Calendar

object JudicialTemplates {
    const val DEFAULT_JUDGE = "ኑህ መሀመድ"
    val QUICK_ADD_JUDGES = listOf("ኑህ መሀመድ", "አብራሂም ረሺድ", "ቲማጅ አብዱልቃድር")

    fun approximateEthiopianDateString(): String {
        val cal = Calendar.getInstance()
        val gYear = cal.get(Calendar.YEAR)
        val gMonth = cal.get(Calendar.MONTH) + 1
        val ethYear = if (gMonth >= 9) gYear - 7 else gYear - 8
        return "$ethYear ዓ.ም."
    }

    val MANDATORY_DEPTH_RULE: String = """
        MANDATORY JUDICIAL DEPTH RULE (NON-NEGOTIABLE):
        - NEVER write brief, superficial summaries in the Legal Analysis (ምርመራ / ፍርድ / ትንተና) section.
        - For EVERY framed issue (ጭብጥ), write multiple thorough, well-reasoned paragraphs covering ALL FOUR pillars:
          (a) Factual evaluation and burden of proof (የፍሬ ነገር ምዘናና የማስረጃ ሸክም - Civil Code / Civil Procedure Code evidentiary burdens),
          (b) Detailed evaluation of documentary and testimonial evidence submitted by both sides (የሰነድና የሰው ማስረጃዎች ምዘና - citing specific exhibit dates, ref numbers, witnesses),
          (c) Interpretation and application of relevant Ethiopian laws (Civil Code / የፍትሐብሔር ሕግ, Civil Procedure Code / የፍትሐብሔር ሥነ ሥርዓት ሕግ, relevant proclamations, and Federal Supreme Court Cassation Division binding decisions / የሰበር ሰሚ ችሎት አስገዳጅ ውሳኔዎች),
          (d) Direct, explicit legal reasoning explaining why each claim, defense, or preliminary objection is accepted or rejected, including how contract validity/rescission/nullity, registration requirements, causation, and party responsibility apply to the proven facts.
        - Never invent facts, dates, or document numbers not grounded in the uploaded photos, text, or Judge's direction. If any record detail is illegible or missing, indicate [አልተገለጸም / በመዝገቡ መሰረት ይሟላ].
    """.trimIndent()

    fun buildTemplateBlueprint(
        meta: CaseJudicialMeta,
        activeCase: LegalCase?,
        courtName: String,
        language: AppLanguage,
    ): String {
        val cleanCourt = courtName.ifBlank { "የሐረሪ ክልል ከፍተኛ ፍርድ ቤት" }
        val fileNo = meta.fileNumber.ifBlank { activeCase?.title ?: "[የመ/ቁ]" }
        val dateStr = meta.ethiopianDate.ifBlank { "[ቀን]" }
        val judgesList = meta.judges.filter { it.isNotBlank() }.ifEmpty { listOf(DEFAULT_JUDGE) }
        val judgesFormatted = judgesList.joinToString("፣ ")

        val templateStructure = when (meta.templateType) {
            JudicialTemplateType.APPEAL_JUDGMENT -> """
                TEMPLATE A — የይግባኝ ውሳኔ (APPEAL JUDGMENT):
                Follow Judge Nuh Mohamed's formal appellate judicial tone and exact structure:
                1. HEADER:
                   $cleanCourt
                   የመ/ቁጥር፦ $fileNo
                   ቀን፦ $dateStr
                   ዳኞች፦ ${if (judgesList.size >= 3) judgesFormatted else "$judgesFormatted (እና አባል ዳኞች)"}
                   ይግባኝ ባይ፦ [ከመዝገቡ የተገኘ ስም] (ጠበቃ ካለ [የጠበቃ ስም])
                   መልስ ሰጭ፦ [ከመዝገቡ የተገኘ ስም]
                   "መዝገቡ የተቀጠረው ለውሳኔ ሲሆን ተመርምሮ የሚከተለው ተወስኗል።"
                2. CENTERED TITLE:
                   ፍ ር ድ
                3. APPELLANT & RESPONDENT SUMMARIES:
                   - Detailed summary of the lower court's ruling/judgment, appellant's grounds of appeal (የይግባኝ ቅሬታዎች), and respondent's reply/cross-objections.
                4. ISSUE FRAMING (የተያዙ ጭብጦች):
                   - Numbered appellate legal and factual issues.
                5. DEEP APPELLATE LEGAL ANALYSIS (ምርመራና የፍርድ ትንተና):
                   - Apply Ethiopian Civil Procedure Code Art. 348 (የፍ/ብ/ሥ/ሥ/ሕ/ቁ 348 — confirming, reversing, or varying lower court decree) along with substantive Ethiopian Civil Code, relevant proclamations, and Federal Supreme Court Cassation precedents across multiple thorough paragraphs per issue.
                6. NUMBERED OPERATIVE ORDERS (ው ሳ ኔ):
                   - Numbered disposition orders (1, 2, 3...) explicitly addressing: affirmation/reversal/modification, relief granted, lifting or continuation of stay orders (የእግድ መነሳት/መቀጠል), costs & expenses (ወጪና ኪሳራ), and right of appeal (ይግባኝ የማቅረብ መብት).
                   - Close strictly with:
                     "መዝገቡ ተዘግቷል መዝገብ ቤት ይመለስ።"
                     "የማይነበብ የሶስቱም ዳኞች ፊርማ አለበት።"
            """.trimIndent()

            JudicialTemplateType.DIRECT_JUDGMENT -> """
                TEMPLATE B — የቀጥታ ውሳኔ (DIRECT JUDGMENT):
                Follow Judge Nuh Mohamed's formal first-instance judgment tone and exact structure:
                1. HEADER:
                   $cleanCourt
                   የመ/ቁጥር፦ $fileNo
                   ቀን፦ $dateStr
                   ዳኛ፦ $judgesFormatted
                   ከሳሽ / ከሳሾች፦ [ከመዝገቡ የተገኙ ስሞች]
                   ተከሳሽ / ተከሳሾች፦ [ከመዝገቡ የተገኙ ስሞች]
                   "መዝገቡ የተቀጠረው ለውሳኔ ሲሆን ተመርምሮ የሚከተለው ተወስኗል።"
                2. CENTERED TITLE:
                   ፍ ር ድ
                3. CLAIM, EVIDENCE & DEFENSE SUMMARIES:
                   - Thorough summary of Plaintiff's statement of claim, relief sought, and listed documentary/witness evidence, followed by Defendant's statement of defense, objections, and counter-evidence.
                4. ISSUE FRAMING (ፍርድ ቤቱ የያዛቸው ጭብጦች):
                   - Numbered factual and legal issues framed for resolution.
                5. DEEP LEGAL & EVIDENTIARY ANALYSIS (ምርመራና የፍርድ ምክንያቶች):
                   - Multiple detailed paragraphs per issue assessing burden of proof, documentary & witness credibility, Civil Code provisions (contract formation/validity/nullity/rescission, property/registration, extra-contractual liability, causation, party responsibility), and Federal Supreme Court Cassation binding interpretations.
                6. NUMBERED OPERATIVE ORDERS (ው ሳ ኔ):
                   - Clear numbered disposition orders (1, 2, 3...) addressing liability, performance/damages/restitution, interest/costs (ወጪና ኪሳራ), and right of appeal.
                   - Close strictly with:
                     "መዝገቡ ተዘግቷል፤ ወደ መዝገብ ቤት ይመለስ።"
                     "${if (judgesList.size > 1) "የማይነበብ የዳኞቹ ፊርማ አለበት።" else "የማይነበብ የዳኛው ፊርማ አለበት።"}"
            """.trimIndent()

            JudicialTemplateType.RULING -> """
                TEMPLATE C — ብይን (PROCEDURAL / INTERLOCUTORY RULING):
                Follow Judge Nuh Mohamed's formal ruling tone and exact structure:
                1. HEADER:
                   $cleanCourt
                   የመ/ቁጥር፦ $fileNo
                   ቀን፦ $dateStr
                   ዳኛ፦ $judgesFormatted
                   ከሳሽ፦ [ከመዝገቡ የተገኘ ስም]
                   ተከሳሽ / ተከሳሾች፦ [ከመዝገቡ የተገኙ ስሞች]
                   "መዝገቡ የተቀጠረው ለብይን ሲሆን ተመርምሮ የሚከተለው ተበይኗል።"
                2. CENTERED TITLE:
                   ብ ይ ን
                3. SUIT & PRELIMINARY OBJECTION SUMMARY:
                   - Clear summary of the main application/suit, preliminary objections raised (such as Civil Procedure Code Art. 244 / የመጀመሪያ ደረጃ መቃወሚያዎች, jurisdiction / የዳኝነት ስልጣን, res judicata / በፍርድ ያለቀ, limitation / ይርጋ, joinder/capacity, or interlocutory injunctions/stays), and opposing responses.
                4. ISSUE FRAMING (ለብይን የተያዙ ጭብጦች):
                   - Numbered procedural/legal issues framed for ruling.
                5. DEEP PROCEDURAL & LEGAL ANALYSIS (የብይኑ ምርመራ):
                   - Detailed multi-paragraph analysis applying Ethiopian Civil Procedure Code (including Art. 244 and jurisdiction/procedural articles), substantive statutory bars, and Cassation rulings.
                6. NUMBERED OPERATIVE ORDERS (ት ዕ ዛ ዝ):
                   - Clear numbered procedural orders (1, 2, 3...) sustaining or dismissing the objection/application and directing next procedural steps (or closing the file if dispositive).
                   - Close strictly with:
                     "መዝገቡ ተዘግቷል መዝገብ ቤት ይመለስ።"
                     "${if (judgesList.size > 1) "የማይነበብ የዳኞቹ ፊርማ አለበት።" else "የማይነበብ የዳኛው ፊርማ አለበት።"}"
            """.trimIndent()
        }

        val langNote = if (language == AppLanguage.AMHARIC) {
            "Write the entire document in formal, dignified judicial Amharic (Power Geez / formal Ethiopian High Court register)."
        } else {
            "Use the exact Ethiopian judicial Amharic headings/citations shown in the template where formal terms apply, and provide full clear judicial analysis in ${language.aiLanguageName} (or formal Amharic if pleadings are Amharic)."
        }

        return "$templateStructure\n\n$langNote\n\n$MANDATORY_DEPTH_RULE"
    }
}
