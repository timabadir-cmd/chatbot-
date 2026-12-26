package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiLegalRepository
import com.example.data.model.JudicialTemplateType
import com.example.data.model.LegalCase
import com.example.data.model.StyleDoc
import com.example.util.HearingReminder
import com.example.util.HearingReminderManager
import com.example.util.LocalOfflineCache
import com.example.util.ZemeniNotificationHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Zemeni ዘመናይ", appName)
  }

  @Test
  fun `notification helper creates alert channel`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ZemeniNotificationHelper.ensureChannel(context)
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertNotNull(manager.getNotificationChannel(ZemeniNotificationHelper.CHANNEL_ID))
  }

  @Test
  fun `case readiness parser extracts score template and missing items`() {
    val fencedJson = """
      ```json
      {
        "score": 84,
        "suggestedTemplate": "APPEAL_JUDGMENT",
        "summaryNote": "Record is nearly complete.",
        "missingItems": ["Witness signature page"]
      }
      ```
    """.trimIndent()
    val parsed = AiLegalRepository.parseReadinessAssessmentJson(
      rawText = fencedJson,
      fallbackTemplate = JudicialTemplateType.DIRECT_JUDGMENT,
    )
    assertEquals(84, parsed.score)
    assertEquals(JudicialTemplateType.APPEAL_JUDGMENT, parsed.suggestedTemplate)
    assertEquals("Record is nearly complete.", parsed.summaryNote)
    assertEquals(listOf("Witness signature page"), parsed.missingItems)

    val fallback = AiLegalRepository.parseReadinessAssessmentJson(
      rawText = "plain text response",
      fallbackTemplate = JudicialTemplateType.RULING,
    )
    assertEquals(50, fallback.score)
    assertEquals(JudicialTemplateType.RULING, fallback.suggestedTemplate)
  }

  @Test
  fun `hearing reminder manager persists and reloads reminders`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val items = listOf(
      HearingReminder(
        id = "rem_test_1",
        caseNumber = "31513",
        ethiopianDateText = "12/04/2019 ዓ.ም.",
        hour24 = 9,
        minute = 30,
        note = "ለውሳኔ",
        triggerAtMillis = 1_900_000_000_000L,
      )
    )
    HearingReminderManager.saveReminders(context, items)
    val loaded = HearingReminderManager.loadReminders(context)
    assertEquals(1, loaded.size)
    assertEquals("31513", loaded.first().caseNumber)
    assertEquals("09:30", loaded.first().timeLabel)
    assertEquals("ለውሳኔ", loaded.first().note)
  }

  @Test
  fun `local offline cache persists and reloads cases and style docs`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cases = listOf(
      LegalCase(id = "c_1", title = "ፍ/መ/ቁ 1001", category = "ፍትሐብሔር", draft = "ረቂቅ ውሳኔ")
    )
    val docs = listOf(
      StyleDoc(id = "d_1", name = "ናሙና 1", content = "የአጻጻፍ ናሙና", caseType = "ይግባኝ", styleReference = true)
    )
    LocalOfflineCache.saveSnapshot(context, cases, docs)
    val snap = LocalOfflineCache.loadSnapshot(context)
    assertEquals(1, snap.cases.size)
    assertEquals("ፍ/መ/ቁ 1001", snap.cases.first().title)
    assertEquals(1, snap.styleDocs.size)
    assertEquals(true, snap.styleDocs.first().styleReference)
  }
}
