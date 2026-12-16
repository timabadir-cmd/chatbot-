package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiLegalRepository
import com.example.data.model.JudicialTemplateType
import com.example.util.ZemeniNotificationHelper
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
}
