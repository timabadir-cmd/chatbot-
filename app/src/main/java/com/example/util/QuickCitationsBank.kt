package com.example.util

enum class CitationCategory(val amharicLabel: String, val englishLabel: String) {
    PROCEDURE("ሥነ ሥርዓት", "Procedure"),
    CONTRACTS("ውልና ፍትሐብሔር", "Contracts"),
    PROPERTY("ንብረትና ይዞታ", "Property"),
    CLOSINGS("መዝጊያ ሐረጎች", "Closings"),
}

data class LegalSnippet(
    val id: String,
    val category: CitationCategory,
    val titleAm: String,
    val titleEn: String,
    val citationText: String,
)

/**
 * Curated Ethiopian High Court citation and judicial phrase bank for 1-tap draft insertion.
 */
object QuickCitationsBank {
    val ALL: List<LegalSnippet> = listOf(
        LegalSnippet(
            id = "civ_pro_348",
            category = CitationCategory.PROCEDURE,
            titleAm = "የፍ/ብ/ሥ/ሥ/ሕ/ቁ 348 (ይግባኝ)",
            titleEn = "Civil Proc. Code Art. 348 (Appeal)",
            citationText = "በፍትሐብሔር ሥነ ሥርዓት ሕግ ቁጥር 348(1)(ሀ) መሠረት የሥር ፍርድ ቤት የሰጠው ውሳኔ/ብይን ተመርምሮ...",
        ),
        LegalSnippet(
            id = "civ_pro_244",
            category = CitationCategory.PROCEDURE,
            titleAm = "የፍ/ብ/ሥ/ሥ/ሕ/ቁ 244 (መቃወሚያ)",
            titleEn = "Civil Proc. Code Art. 244 (Preliminary Objection)",
            citationText = "ተከሳሽ በፍትሐብሔር ሥነ ሥርዓት ሕግ ቁጥር 244 መሠረት ያቀረበው የመጀመሪያ ደረጃ መቃወሚያ...",
        ),
        LegalSnippet(
            id = "civ_pro_burden",
            category = CitationCategory.PROCEDURE,
            titleAm = "የማስረጃ ሸክም (አንቀጽ 258/259)",
            titleEn = "Burden of Proof (Arts. 258–259)",
            citationText = "በፍትሐብሔር ሕግ ቁጥር 2001 እና በሥነ ሥርዓት ሕጉ መሠረት ክስ ያቀረበው ወገን ያቀረበውን ፍሬ ነገር በማስረጃ የማስረዳት ሸክም አለበት።",
        ),
        LegalSnippet(
            id = "civ_code_1731",
            category = CitationCategory.CONTRACTS,
            titleAm = "የፍትሐብሔር ሕግ ቁ. 1731 (ውል እንደ ሕግ)",
            titleEn = "Civil Code Art. 1731 (Binding Contract)",
            citationText = "በፍትሐብሔር ሕግ ቁጥር 1731(1) መሠረት በሕግ አግባብ የተመሠረተ ውል በተዋዋዮቹ መካከል እንደ ሕግ ሆኖ ያገለግላል።",
        ),
        LegalSnippet(
            id = "civ_code_1723",
            category = CitationCategory.CONTRACTS,
            titleAm = "የፍትሐብሔር ሕግ ቁ. 1723 (የማይንቀሳቀስ ንብረት ውል)",
            titleEn = "Civil Code Art. 1723 (Form of Immovable Contract)",
            citationText = "የማይንቀሳቀስ ንብረትን የሚመለከት ውል በፍትሐብሔር ሕግ ቁጥር 1723 መሠረት በጽሁፍ ተደርጎ በፍርድ ቤት ወይም ውልና ማስረጃ ፊት መመዝገብ አለበት።",
        ),
        LegalSnippet(
            id = "cassation_cite",
            category = CitationCategory.CONTRACTS,
            titleAm = "የሰበር ሰሚ ችሎት አስገዳጅ ውሳኔ ናሙና",
            titleEn = "Cassation Binding Precedent Template",
            citationText = "የፌዴራል ጠቅላይ ፍርድ ቤት ሰበር ሰሚ ችሎት በሰበር መዝገብ ቁጥር [___] ቅጽ [___] ላይ በሰጠው አስገዳጅ የሕግ ትርጉም መሠረት...",
        ),
        LegalSnippet(
            id = "civ_code_1195",
            category = CitationCategory.PROPERTY,
            titleAm = "የፍትሐብሔር ሕግ ቁ. 1195 (የባለቤትነት ማረጋገጫ)",
            titleEn = "Civil Code Art. 1195 (Title Deed)",
            citationText = "በፍትሐብሔር ሕግ ቁጥር 1195 መሠረት በሕጋዊ አግባብ የተሰጠ የይዞታ/የባለቤትነት ማረጋገጫ ደብተር ያለው ወገን ሕጋዊ ባለቤት እንደሆነ ይገመታል።",
        ),
        LegalSnippet(
            id = "civ_code_1206",
            category = CitationCategory.PROPERTY,
            titleAm = "የፍትሐብሔር ሕግ ቁ. 1206 (ንብረትን የማስመለስ መብት)",
            titleEn = "Civil Code Art. 1206 (Recovery of Property)",
            citationText = "በፍትሐብሔር ሕግ ቁጥር 1206 መሠረት የንብረቱ ባለቤት ንብረቱን ያለአግባብ ከያዘው ወገን የማስመለስ መብት አለው።",
        ),
        LegalSnippet(
            id = "closing_judgment",
            category = CitationCategory.CLOSINGS,
            titleAm = "የውሳኔ መዝጊያ (ቀጥታ)",
            titleEn = "Standard Judgment Closing",
            citationText = "ይግባኝ የማቅረብ መብት የተጠበቀ ነው።\nመዝገቡ ተዘግቷል፤ ወደ መዝገብ ቤት ይመለስ።\nየማይነበብ የዳኛው ፊርማ አለበት።",
        ),
        LegalSnippet(
            id = "closing_panel",
            category = CitationCategory.CLOSINGS,
            titleAm = "የሶስት ዳኞች መዝጊያ (ይግባኝ)",
            titleEn = "Three-Judge Panel Closing",
            citationText = "መዝገቡ ተዘግቷል፤ ወደ መዝገብ ቤት ይመለስ።\nየማይነበብ የሶስቱም ዳኞች ፊርማ አለበት።",
        ),
        LegalSnippet(
            id = "closing_ruling",
            category = CitationCategory.CLOSINGS,
            titleAm = "የብይን መቅድም",
            titleEn = "Ruling Opening Formula",
            citationText = "መዝገቡ የተቀጠረው ለብይን ሲሆን ተመርምሮ የሚከተለው ተበይኗል።",
        ),
    )

    fun byCategory(category: CitationCategory): List<LegalSnippet> =
        ALL.filter { it.category == category }
}
