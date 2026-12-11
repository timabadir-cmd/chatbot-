package com.example

import com.example.data.model.AppLanguage
import com.example.data.model.StyleDoc
import com.example.ui.i18n.ZemeniI18n
import com.example.util.AmharicNormalizer
import com.example.util.LegalSearchScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZemeniUnitTests {

    @Test
    fun appLanguage_containsOnlyAmharicAndEnglish() {
        assertEquals(listOf(AppLanguage.AMHARIC, AppLanguage.ENGLISH), AppLanguage.entries)
        assertEquals(AppLanguage.AMHARIC, AppLanguage.fromRaw("OROMO"))
        assertEquals(AppLanguage.AMHARIC, AppLanguage.fromRaw("TIGRIGNA"))
        assertEquals(AppLanguage.AMHARIC, AppLanguage.fromRaw("SOMALI"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromRaw("ENGLISH"))
    }

    @Test
    fun amharicStrings_defineGroupedMenusAndSubmenus() {
        val am = ZemeniI18n.get(AppLanguage.AMHARIC)
        assertEquals("የሕግ ምክክርና ውይይት", am.tabChat)
        assertEquals("የረቂቅ ዝግጅት", am.menuDraftPrep)
        assertEquals("ክስና መልስ ማጠቃለያ", am.tabSummary)
        assertEquals("ውሳኔ / ብይን ረቂቅ", am.tabDraft)
        assertEquals("መዝገብ ቤት", am.menuRegistryOffice)
        assertEquals("የተዘጉ መዝገቦች ማህደር", am.tabArchives)
        assertEquals("የአጻጻፍ መመሪያ", am.tabStyle)

        val en = ZemeniI18n.get(AppLanguage.ENGLISH)
        assertEquals("Draft Preparation", en.menuDraftPrep)
        assertEquals("Records Office", en.menuRegistryOffice)
    }

    @Test
    fun amharicNormalizer_matchesHomophonesAndBuildsQueries() {
        val docs = listOf(
            StyleDoc(
                id = "d1",
                name = "የፍርድ መዝገብ 123",
                content = "ከሳሽ ስለ ሀገርና ሠላም ክርክር አቅርበዋል።",
                caseType = "ፍትሐብሔር",
            )
        )
        val matches = AmharicNormalizer.searchInReferenceDocs(
            docs = docs,
            cases = emptyList(),
            query = "ሐገር ሰላም",
        )
        assertEquals(1, matches.size)
        assertEquals("የፍርድ መዝገብ 123", matches.first().title)

        val built = AmharicNormalizer.buildOnlineLegalQuery(
            query = "የመሬት ክርክር",
            site = "https://ethiopianlegalbrief.com/some-page",
            scope = LegalSearchScope.CASSATION,
        )
        assertTrue(built.contains("site:ethiopianlegalbrief.com"))
        assertTrue(built.contains("የመሬት ክርክር"))
    }
}
