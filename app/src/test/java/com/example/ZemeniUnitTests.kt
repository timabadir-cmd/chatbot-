package com.example

import com.example.data.ai.GeminiRestClient
import com.example.data.model.AppLanguage
import com.example.data.model.StyleDoc
import com.example.ui.i18n.ZemeniI18n
import com.example.util.AmharicNormalizer
import com.example.util.LegalSearchScope
import com.example.voice.PreparedAudio
import com.example.voice.parseSampleRateFromMime
import com.example.voice.pcm16ToWavBytes
import com.example.voice.prepareAudioForPlayback
import com.example.voice.preparePlayableAudio
import com.example.voice.splitZemenaiChunks
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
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
        assertEquals(listOf("gemini-4-hydrogen", "gemini-2.5-flash", "gemini-2.5-flash-lite"), hydrogenCandidates)

        val am = ZemeniI18n.get(AppLanguage.AMHARIC)
        val en = ZemeniI18n.get(AppLanguage.ENGLISH)
        assertTrue(am.switchAccountButton.isNotBlank())
        assertTrue(am.geminiApiKeyLabel.isNotBlank())
        assertTrue(am.voiceEnterApiKeyBtn.isNotBlank())
        assertTrue(en.switchAccountButton.isNotBlank())
        assertTrue(en.geminiApiKeyLabel.isNotBlank())
        assertTrue(en.voiceEnterApiKeyBtn.isNotBlank())
    }
}
