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
import com.example.util.CourtDecisionData
import com.example.util.CourtDecisionDocxExporter
import com.example.util.CourtHeaderType
import com.example.util.DraftHistoryStack
import com.example.util.EthiopianCalendarHelper
import com.example.util.EthiopianDate
import com.example.util.LegalSearchScope
import com.example.util.QuickCitationsBank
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
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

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

    @Test
    fun courtDecisionDocxExporter_producesValidOoxmlWithExactMarginsFontAndLayout() {
        assertEquals("ውሳኔ_ፍ-መ-ቁ-33143.docx", CourtDecisionDocxExporter.suggestedFileName("ፍ/መ/ቁ-33143"))
        assertEquals("ውሳኔ_33143.docx", CourtDecisionDocxExporter.suggestedFileName("33143"))

        val data = CourtDecisionData(
            caseNumber = "33143",
            date = "12/04/2019 ዓ.ም",
            judges = listOf("አብራሂም ረሺድ፣", "ኑህ መሀመድ፣", "ቲማጅ አ/ቃድር"),
            plaintiffs = listOf("ከሳሽ፤ አቶ አበበ <ጠበቃ>"),
            defendants = listOf("ተከሳሽ፤ ወ/ሮ ፋጡማ"),
            headerType = CourtHeaderType.JUDGMENT,
            bodyParagraphs = listOf("የከሳሽና የተከሳሽ ክርክር ቀርቧል።"),
            issues = listOf("ውሉ ሕጋዊ ነው ወይ?"),
            analysisAfterIssues = listOf("በፍትሐብሔር ሕግ 1731 መሠረት ተመርምሯል።"),
            decisionItems = listOf("የከሳሽ ክስ ተቀባይነት አግኝቷል።"),
            closingLines = listOf("መዝገቡ ተዘግቷል፤ ወደ መዝገብ ቤት ይመለስ።"),
        )

        val bytes = CourtDecisionDocxExporter.buildDocxBytes(data)
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                zis.closeEntry()
            }
        }

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("word/_rels/document.xml.rels"))
        assertTrue(entries.containsKey("word/styles.xml"))
        assertTrue(entries.containsKey("word/numbering.xml"))
        assertTrue(entries.containsKey("word/document.xml"))

        val docXml = entries.getValue("word/document.xml")
        assertTrue(docXml.contains("Power Geez Unicode1"))
        assertTrue(docXml.contains("""<w:sz w:val="24"/>"""))
        assertTrue(docXml.contains("""w:top="2880""""))
        assertTrue(docXml.contains("""w:bottom="1440""""))
        assertTrue(docXml.contains("""w:left="1008""""))
        assertTrue(docXml.contains("""w:right="1008""""))
        assertTrue(docXml.contains("የመ/ቁ: 33143"))
        assertTrue(docXml.contains("ቀን: 12/04/2019 ዓ.ም"))
        assertTrue(docXml.contains("ዳኞች፤"))
        assertTrue(docXml.contains("&lt;ጠበቃ&gt;"))
        assertTrue(docXml.contains("መዝገቡ የተቀጠረው ለውሳኔ ሲሆን ተመርምሮ የሚከተለው ተወስኗል።"))
        assertTrue(docXml.contains("ፍ ር ድ"))
        assertTrue(docXml.contains("ው ሳ ኔ"))
        assertTrue(docXml.contains("""<w:numId w:val="1"/>"""))
        assertTrue(docXml.contains("የማይነበብ የዳኞች ፊርማ አለበት።"))

        val parsed = CourtDecisionDocxExporter.parseFromDraft(
            rawDraft = """
                የመ/ቁ: 33143
                ቀን: 12/04/2019 ዓ.ም
                ዳኞች፤
                አብራሂም ረሺድ
                ኑህ መሀመድ
                ከሳሽ፤ አቶ አበበ
                ተከሳሽ፤ ወ/ሮ ፋጡማ
                ፍ ር ድ
                የክርክሩ አጭር ይዘት።
                ጭብጦች:
                - የውል መፍረስ ጉዳይ
                ፍርድ ቤቱ መርምሮታል።
                ው ሳ ኔ
                - ክሱ ተቀባይነት አግኝቷል።
                መዝገቡ ተዘግቷል፤ ወደ መዝገብ ቤት ይመለስ።
            """.trimIndent(),
            meta = null,
            activeCase = LegalCase(id = "c1", title = "33143"),
            fallbackDraftType = DraftType.JUDGMENT,
        )
        assertEquals("33143", parsed.caseNumber)
        assertEquals(CourtHeaderType.JUDGMENT, parsed.headerType)
        assertEquals(listOf("አብራሂም ረሺድ፣", "ኑህ መሀመድ"), parsed.judges)
        assertEquals(listOf("የውል መፍረስ ጉዳይ"), parsed.issues)
        assertEquals(listOf("ክሱ ተቀባይነት አግኝቷል።"), parsed.decisionItems)
        assertEquals(listOf("መዝገቡ ተዘግቷል፤ ወደ መዝገብ ቤት ይመለስ።"), parsed.closingLines)
    }

    @Test
    fun ethiopianCalendarHelper_convertsRoundTripAcrossEnkutatashAndLeapYears() {
        // Non-leap Enkutatash: 2025-09-11 == Meskerem 1, 2018
        val enkutatash2018 = EthiopianCalendarHelper.fromGregorian(2025, 9, 11)
        assertEquals(EthiopianDate(2018, 1, 1), enkutatash2018)
        assertEquals(Triple(2025, 9, 11), EthiopianCalendarHelper.toGregorian(enkutatash2018))
        assertFalse(EthiopianCalendarHelper.isEthiopianLeapYear(2018))
        assertEquals(5, EthiopianCalendarHelper.daysInMonth(2018, 13))

        // Leap year: 2019 E.C. (2019 mod 4 == 3) has 6 days in Pagume
        assertTrue(EthiopianCalendarHelper.isEthiopianLeapYear(2019))
        assertEquals(6, EthiopianCalendarHelper.daysInMonth(2019, 13))
        val pagume6 = EthiopianDate(2019, 13, 6)
        val (gy, gm, gd) = EthiopianCalendarHelper.toGregorian(pagume6)
        assertEquals(pagume6, EthiopianCalendarHelper.fromGregorian(gy, gm, gd))

        // Formatting and parsing round-trip
        val formatted = pagume6.formatted()
        assertEquals("06/13/2019 ዓ.ም.", formatted)
        assertEquals(pagume6, EthiopianCalendarHelper.parseEthiopianDate(formatted))
    }

    @Test
    fun draftHistoryStack_handlesPushUndoRedoBranchingAndMaxCap() {
        val stack = DraftHistoryStack(maxEntries = 3)
        assertFalse(stack.canUndo())
        assertFalse(stack.canRedo())

        assertTrue(stack.push("v1", "First draft text", 100L))
        assertFalse(stack.push("dup", "First draft text", 101L))
        assertTrue(stack.push("v2", "Second draft text", 200L))
        assertTrue(stack.push("v3", "Third draft text", 300L))

        assertTrue(stack.canUndo())
        assertEquals("Second draft text", stack.undo()?.text)
        assertTrue(stack.canRedo())
        assertEquals("Third draft text", stack.redo()?.text)

        // Branching truncates redo tail
        assertEquals("Second draft text", stack.undo()?.text)
        assertTrue(stack.push("branch", "Branched text", 400L))
        assertFalse(stack.canRedo())
        assertEquals(listOf("First draft text", "Second draft text", "Branched text"), stack.snapshot().map { it.text })

        // Max cap evicts oldest
        assertTrue(stack.push("v4", "Fourth text", 500L))
        assertEquals(3, stack.snapshot().size)
        assertEquals("Second draft text", stack.snapshot().first().text)

        // jumpTo
        assertEquals("Branched text", stack.jumpTo(1)?.text)
        assertEquals(1, stack.currentIndex())
    }

    @Test
    fun quickCitationsBank_hasUniqueIdsAndNonEmptyCategories() {
        val ids = QuickCitationsBank.ALL.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(QuickCitationsBank.ALL.all { it.citationText.isNotBlank() && it.titleAm.isNotBlank() && it.titleEn.isNotBlank() })
        com.example.util.CitationCategory.entries.forEach { cat ->
            assertTrue("Category $cat must have snippets", QuickCitationsBank.byCategory(cat).isNotEmpty())
        }
    }

    @Test
    fun archivePrecedentMatcher_returnsIdenticalResultsOnRepeatedCachedCall() {
        val doc = StyleDoc(
            id = "cached_doc",
            name = "ፍ/መ/ቁ 5501 — ውልና ክፍያ",
            caseType = "ፍትሐብሔር",
            styleReference = false,
            content = "የፍርድ ቤቱ ምርመራ፡ በፍትሐብሔር ሕግ ቁጥር 1731 መሠረት ውል በተዋዋዮች መካከል እንደ ሕግ ነው።",
        )
        val first = ArchivePrecedentMatcher.match(
            activeCaseId = "c_new",
            activeCategory = "ፍትሐብሔር",
            caseQueryText = "የውል ክፍያ ክርክር 1731",
            allStyleDocs = listOf(doc),
            allCases = emptyList(),
        )
        val second = ArchivePrecedentMatcher.match(
            activeCaseId = "c_new",
            activeCategory = "ፍትሐብሔር",
            caseQueryText = "የውል ክፍያ ክርክር 1731",
            allStyleDocs = listOf(doc),
            allCases = emptyList(),
        )
        assertEquals(first.similarPrecedents.map { it.id }, second.similarPrecedents.map { it.id })
        assertEquals(first.similarPrecedents.map { it.similarityScore }, second.similarPrecedents.map { it.similarityScore })
    }

    @Test
    fun powerToolsStrings_areNonBlankInBothLanguages() {
        listOf(AppLanguage.AMHARIC, AppLanguage.ENGLISH).forEach { lang ->
            val s = ZemeniI18n.get(lang)
            assertTrue(s.shareDocxBtn.isNotBlank())
            assertTrue(s.sharePdfBtn.isNotBlank())
            assertTrue(s.printButton.isNotBlank())
            assertTrue(s.scanEnhanceLabel.isNotBlank())
            assertTrue(s.ethDatePickerTitle.isNotBlank())
            assertTrue(s.ethDateApplyBtn.isNotBlank())
            assertTrue(s.historyDialogTitle.isNotBlank())
            assertTrue(s.historyRestoreBtn.isNotBlank())
            assertTrue(s.remindersDialogTitle.isNotBlank())
            assertTrue(s.reminderAddBtn.isNotBlank())
            assertTrue(s.citationsDialogTitle.isNotBlank())
            assertTrue(s.citationsInsertBtn.isNotBlank())
            assertTrue(s.offlineCacheLoadedNotice.isNotBlank())
        }
    }
}
