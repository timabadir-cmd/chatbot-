package com.example

import com.example.data.ai.GeminiRestClient
import com.example.data.ai.JudicialTemplates
import com.example.data.model.AppLanguage
import com.example.data.model.CaseJudicialMeta
import com.example.data.model.DraftGrade
import com.example.data.model.DraftType
import com.example.data.model.JudicialTemplateType
import com.example.data.model.LegalCase
import com.example.data.model.StyleDoc
import com.example.ui.i18n.ZemeniI18n
import com.example.ui.viewmodel.ZemeniTab
import com.example.util.AmharicNormalizer
import com.example.util.ArchivePrecedentMatcher
import com.example.util.LegalSearchScope
import com.example.voice.PreparedAudio
import com.example.voice.parseSampleRateFromMime
import com.example.voice.pcm16ToWavBytes
import com.example.voice.prepareAudioForPlayback
import com.example.voice.preparePlayableAudio
import com.example.voice.splitZemenaiChunks
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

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
    fun navigationAndJudicialStrings_defineThreeMenusAndScreenshotLabels() {
        assertEquals(listOf(ZemeniTab.WORKSPACE, ZemeniTab.CHAT, ZemeniTab.ARCHIVES), ZemeniTab.entries)

        val am = ZemeniI18n.get(AppLanguage.AMHARIC)
        assertEquals("መዝገብ እና ረቂቅ", am.navWorkspaceMenu)
        assertEquals("ወዳጄ Gemini", am.navChatMenu)
        assertEquals("ማህደር (Archives)", am.navArchivesMenu)
        assertEquals("ውሳኔ ወይም ብይን በቀጥታ አዘጋጅ", am.prepareDirectDecisionBtn)
        assertTrue(am.newCasePillBtn.isNotBlank())
        assertTrue(am.quickAddJudgesLabel.isNotBlank())
        assertTrue(am.voiceDictationTitle.isNotBlank())
        assertTrue(am.readinessSectionTitle.isNotBlank())
        assertTrue(am.assistantCardTitle.isNotBlank())
        assertTrue(am.witnessDocsTitle.isNotBlank())
        assertTrue(am.selectDocumentsBtn.isNotBlank())
        assertTrue(am.directDecisionGeneratingNotice.isNotBlank())
        assertTrue(am.testConnectionButton.isNotBlank())
        assertTrue(am.syncOnlineLabel.isNotBlank())
        assertTrue(am.passcodeTitle.isNotBlank())

        val en = ZemeniI18n.get(AppLanguage.ENGLISH)
        assertEquals("Case & Draft", en.navWorkspaceMenu)
        assertEquals("Zemeni Gemini", en.navChatMenu)
        assertEquals("Archives", en.navArchivesMenu)
        assertEquals("ውሳኔ ወይም ብይን በቀጥታ አዘጋጅ", en.prepareDirectDecisionBtn)
        assertTrue(en.readinessSectionTitle.isNotBlank())
        assertTrue(en.voiceDictationTitle.isNotBlank())
        assertTrue(en.assistantCardTitle.isNotBlank())
        assertTrue(en.witnessDocsTitle.isNotBlank())
        assertTrue(en.selectDocumentsBtn.isNotBlank())
        assertTrue(en.directDecisionGeneratingNotice.isNotBlank())
    }

    @Test
    fun judicialTemplates_encodeAllThreeTemplatesWithRequiredProvisionsAndClosings() {
        assertEquals("ኑህ መሀመድ", JudicialTemplates.DEFAULT_JUDGE)
        assertTrue(JudicialTemplates.QUICK_ADD_JUDGES.contains("አብራሂም ረሺድ"))
        assertTrue(JudicialTemplates.QUICK_ADD_JUDGES.contains("ቲማጅ አብዱልቃድር"))

        val dummyCase = LegalCase(id = "c1", title = "ፍ/መ/ቁ 14820")

        val appeal = JudicialTemplates.buildTemplateBlueprint(
            meta = CaseJudicialMeta(
                fileNumber = "ይግ/መ/ቁ 9001",
                ethiopianDate = "05/06/2018 ዓ.ም.",
                templateType = JudicialTemplateType.APPEAL_JUDGMENT,
                judges = listOf("ኑህ መሀመድ", "አብራሂም ረሺድ", "ቲማጅ አብዱልቃድር"),
            ),
            activeCase = dummyCase,
            courtName = "የሐረሪ ክልል ከፍተኛ ፍርድ ቤት",
            language = AppLanguage.AMHARIC,
        )
        assertTrue(appeal.contains("348"))
        assertTrue(appeal.contains("መዝገቡ የተቀጠረው ለውሳኔ ሲሆን ተመርምሮ የሚከተለው ተወስኗል።"))
        assertTrue(appeal.contains("የማይነበብ የሶስቱም ዳኞች ፊርማ አለበት።"))

        val direct = JudicialTemplates.buildTemplateBlueprint(
            meta = CaseJudicialMeta(
                fileNumber = "ፍ/መ/ቁ 14820",
                ethiopianDate = "05/06/2018 ዓ.ም.",
                templateType = JudicialTemplateType.DIRECT_JUDGMENT,
                judges = listOf("ኑህ መሀመድ"),
            ),
            activeCase = dummyCase,
            courtName = "",
            language = AppLanguage.AMHARIC,
        )
        assertEquals(DraftType.JUDGMENT, JudicialTemplateType.DIRECT_JUDGMENT.draftType)
        assertTrue(direct.contains("መዝገቡ ተዘግቷል፤ ወደ መዝገብ ቤት ይመለስ።"))
        assertTrue(direct.contains("የማይነበብ የዳኛው ፊርማ አለበት።"))

        val ruling = JudicialTemplates.buildTemplateBlueprint(
            meta = CaseJudicialMeta(
                fileNumber = "ፍ/መ/ቁ 2204",
                ethiopianDate = "05/06/2018 ዓ.ም.",
                templateType = JudicialTemplateType.RULING,
                judges = listOf("ኑህ መሀመድ"),
            ),
            activeCase = dummyCase,
            courtName = "",
            language = AppLanguage.AMHARIC,
        )
        assertEquals(DraftType.RULING, JudicialTemplateType.RULING.draftType)
        assertTrue(ruling.contains("244"))
        assertTrue(ruling.contains("መዝገቡ የተቀጠረው ለብይን ሲሆን ተመርምሮ የሚከተለው ተበይኗል።"))
        assertTrue(ruling.contains("ት ዕ ዛ ዝ"))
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

    @Test
    fun splitZemenaiChunks_handlesAmharicAndParagraphLimits() {
        assertTrue(splitZemenaiChunks("   \n  ").isEmpty())

        val amharicText = "ከሳሽ አቤቱታ አቅርበዋል። ተከሳሽ መልስ ሰጥተዋል።\n\nፍርድ ቤቱ መዝገቡን መርምሮ ብይን ሰጥቷል።"
        val singleMerged = splitZemenaiChunks(amharicText, maxChunkLength = 450)
        assertEquals(1, singleMerged.size)

        val twoMerged = splitZemenaiChunks(amharicText, maxChunkLength = 40)
        assertEquals(2, twoMerged.size)
        assertTrue(twoMerged.all { it.length <= 40 })

        val splitChunks = splitZemenaiChunks(amharicText, maxChunkLength = 25)
        assertTrue(splitChunks.size >= 3)
        assertTrue(splitChunks.all { it.length <= 25 })
    }

    @Test
    fun pcm16ToWavBytes_writesValidRiffWaveHeader() {
        val pcm = byteArrayOf(0x01, 0x02, 0x03, 0x04)
        val wav = pcm16ToWavBytes(pcm, sampleRate = 24000, channels = 1)
        assertEquals(48, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))

        val header = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(40, header.getInt(4))
        assertEquals(24000, header.getInt(24))
        assertEquals(4, header.getInt(40))
        assertArrayEquals(pcm, wav.copyOfRange(44, 48))

        assertEquals(24000, parseSampleRateFromMime("audio/L16;codec=pcm;rate=24000"))
        assertEquals(16000, parseSampleRateFromMime("audio/pcm;rate=16000"))

        val (prepared, ext) = preparePlayableAudio(pcm, "audio/L16;rate=24000")
        assertEquals("wav", ext)
        assertEquals(48, prepared.size)
    }

    @Test
    fun prepareAudioForPlayback_handlesRawPcmWavStrippingAndEncodedAudio() {
        val rawPcm = byteArrayOf(0x10, 0x20, 0x30, 0x40)
        val pcmResult = prepareAudioForPlayback(rawPcm, "audio/L16;codec=pcm;rate=24000")
        assertTrue(pcmResult is PreparedAudio.Pcm16)
        pcmResult as PreparedAudio.Pcm16
        assertEquals(24000, pcmResult.sampleRate)
        assertArrayEquals(rawPcm, pcmResult.pcmBytes)

        val wrappedWav = pcm16ToWavBytes(rawPcm, sampleRate = 22050, channels = 1)
        val unwrappedResult = prepareAudioForPlayback(wrappedWav, "audio/wav")
        assertTrue(unwrappedResult is PreparedAudio.Pcm16)
        unwrappedResult as PreparedAudio.Pcm16
        assertEquals(22050, unwrappedResult.sampleRate)
        assertArrayEquals(rawPcm, unwrappedResult.pcmBytes)

        val mp3Bytes = byteArrayOf(0x49, 0x44, 0x33)
        val encodedResult = prepareAudioForPlayback(mp3Bytes, "audio/mpeg")
        assertTrue(encodedResult is PreparedAudio.Encoded)
        encodedResult as PreparedAudio.Encoded
        assertEquals("mp3", encodedResult.extension)
        assertArrayEquals(mp3Bytes, encodedResult.bytes)
    }

    @Test
    fun geminiRestClient_mapsModelIdsAndNewStringsExist() {
        val hydrogenCandidates = GeminiRestClient.buildRestCandidateModels("gemini-4-hydrogen")
        assertEquals(
            listOf("gemini-3.1-pro-preview", "gemini-3-flash-preview", "gemini-3.1-flash-lite-preview"),
            hydrogenCandidates,
        )
        assertEquals(
            listOf("gemini-3-flash-preview", "gemini-3.1-flash-lite-preview"),
            GeminiRestClient.buildRestCandidateModels("gemini-3.8-flash"),
        )
        assertEquals(
            listOf("gemini-3.1-flash-lite-preview", "gemini-3-flash-preview"),
            GeminiRestClient.buildRestCandidateModels("gemini-3.5-flash-lite"),
        )

        val am = ZemeniI18n.get(AppLanguage.AMHARIC)
        val en = ZemeniI18n.get(AppLanguage.ENGLISH)
        assertTrue(am.switchAccountButton.isNotBlank())
        assertTrue(am.geminiApiKeyLabel.isNotBlank())
        assertTrue(am.voiceEnterApiKeyBtn.isNotBlank())
        assertTrue(en.switchAccountButton.isNotBlank())
        assertTrue(en.geminiApiKeyLabel.isNotBlank())
        assertTrue(en.voiceEnterApiKeyBtn.isNotBlank())
        assertEquals("ወደ መዝገብ ቤት አስቀምጥ", am.saveToArchiveMenuBtn)
        assertTrue(am.savedToArchivesSuccessNotice.isNotBlank())
        assertTrue(am.savedToArchivesBadge.isNotBlank())
        assertTrue(en.saveToArchiveMenuBtn.isNotBlank())
        assertTrue(en.savedToArchivesSuccessNotice.isNotBlank())
        assertTrue(en.savedToArchivesBadge.isNotBlank())

        assertTrue(am.chatWorkspaceSyncFormat.contains("%1\$d"))
        assertTrue(am.notificationsLabel.isNotBlank())
        assertTrue(am.notificationsAllowBtn.isNotBlank())
        assertTrue(am.notificationDecisionReadyTitle.isNotBlank())
        assertTrue(en.chatWorkspaceSyncFormat.contains("%1\$d"))
        assertTrue(en.notificationsLabel.isNotBlank())
        assertTrue(en.notificationsAllowBtn.isNotBlank())
        assertTrue(en.notificationDecisionReadyTitle.isNotBlank())
    }

    @Test
    fun archivePrecedentMatcher_findsSimilarNonStyleArchiveAndExtractsReasoning() {
        val padding = "የከሳሽና የተከሳሽ የመጀመሪያ መግለጫዎችና የችሎት አመጣጥ መረጃዎች በዝርዝር ቀርበዋል። ".repeat(55)
        val civilDoc = StyleDoc(
            id = "land",
            name = "ፍ/መ/ቁ 8810 — የመሬት ይዞታና የውል አለመግባባት",
            caseType = "ፍትሐብሔር",
            styleReference = false,
            content = "$padding\nየፍርድ ቤቱ ምርመራና የሕግ ትንታኔ፡ ፍርድ ቤቱ በፍትሐብሔር ሕግ ቁጥር 1195 እና 1731 መሠረት የይዞታ ማረጋገጫ ደብተር ያለው ወገን ሕጋዊ ባለመብት መሆኑን መርምሮ አረጋግጧል።\nውሳኔ፡ የከሳሽ ክስ ተቀባይነት አግኝቷል።",
        )
        val unrelatedDoc = StyleDoc(
            id = "criminal",
            name = "ወ/መ/ቁ 401 — የትራፊክ አደጋ",
            caseType = "ወንጀል",
            styleReference = true,
            content = "የፍርድ ቤቱ ምርመራ፡ የትራፊክ አደጋና የፍጥነት ወሰን መጣስ።",
        )
        val activeCase = LegalCase(
            id = "active_1",
            title = "ፍ/መ/ቁ 9120",
            category = "ፍትሐብሔር",
            draft = "must be excluded",
        )
        val pastExcellentCase = LegalCase(
            id = "excellent",
            title = "ፍ/መ/ቁ 7712 — የይዞታ ማረጋገጫ",
            category = "ፍትሐብሔር",
            archived = true,
            draftGrade = DraftGrade.EXCELLENT.name,
            draft = "የፍርድ ቤቱ ምርመራ፡ በይዞታ ማረጋገጫ ደብተርና በፍትሐብሔር ሕግ ቁጥር 1195 መሠረት ተወስኗል።",
        )

        val bundle = ArchivePrecedentMatcher.match(
            activeCaseId = "active_1",
            activeCategory = "ፍትሐብሔር",
            caseQueryText = "የመሬት ይዞታ ማረጋገጫ ደብተር ክርክር በፍትሐብሔር ሕግ 1195",
            allStyleDocs = listOf(unrelatedDoc, civilDoc),
            allCases = listOf(activeCase, pastExcellentCase),
        )

        assertTrue(bundle.styleExemplars.any { it.id == "case_excellent" && it.isExcellentCase })
        assertFalse(bundle.similarPrecedents.any { it.id == "case_active_1" })
        assertTrue(bundle.similarPrecedents.any { it.id == "doc_land" })

        val matchedLand = bundle.similarPrecedents.first { it.id == "doc_land" }
        assertTrue(matchedLand.legalReasoningExcerpt.contains("ምርመራ"))
        assertTrue(matchedLand.legalReasoningExcerpt.contains("1195"))
    }
}
