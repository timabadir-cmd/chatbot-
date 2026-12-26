package com.example.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class HearingReminder(
    val id: String,
    val caseNumber: String,
    val ethiopianDateText: String,
    val hour24: Int,
    val minute: Int,
    val note: String,
    val triggerAtMillis: Long,
) {
    val timeLabel: String
        get() = "${hour24.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
}

/**
 * Play-Policy-compliant hearing reminder store and scheduler using inexact
 * AlarmManager (zero SCHEDULE_EXACT_ALARM permission required).
 */
object HearingReminderManager {
    private const val TAG = "HearingReminderMgr"
    private const val FILE_NAME = "zemeni_hearing_reminders.json"
    const val EXTRA_TITLE = "zemeni_reminder_title"
    const val EXTRA_BODY = "zemeni_reminder_body"

    suspend fun loadReminders(context: Context): List<HearingReminder> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return@withContext emptyList()
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        HearingReminder(
                            id = o.optString("id"),
                            caseNumber = o.optString("caseNumber"),
                            ethiopianDateText = o.optString("ethiopianDateText"),
                            hour24 = o.optInt("hour24", 9),
                            minute = o.optInt("minute", 0),
                            note = o.optString("note"),
                            triggerAtMillis = o.optLong("triggerAtMillis", 0L),
                        )
                    )
                }
            }.sortedBy { it.triggerAtMillis }
        }.getOrElse {
            Log.w(TAG, "Failed loading reminders", it)
            emptyList()
        }
    }

    suspend fun saveReminders(context: Context, list: List<HearingReminder>) = withContext(Dispatchers.IO) {
        runCatching {
            val arr = JSONArray()
            list.forEach { r ->
                arr.put(JSONObject().apply {
                    put("id", r.id)
                    put("caseNumber", r.caseNumber)
                    put("ethiopianDateText", r.ethiopianDateText)
                    put("hour24", r.hour24)
                    put("minute", r.minute)
                    put("note", r.note)
                    put("triggerAtMillis", r.triggerAtMillis)
                })
            }
            val target = File(context.filesDir, FILE_NAME)
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            tmp.renameTo(target)
        }.onFailure {
            Log.w(TAG, "Failed saving reminders", it)
        }
    }

    fun scheduleAlarm(context: Context, reminder: HearingReminder) {
        if (reminder.triggerAtMillis <= System.currentTimeMillis()) return
        ZemeniNotificationHelper.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, HearingReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, "ቀጠሮ • መዝገብ ${reminder.caseNumber}")
            putExtra(
                EXTRA_BODY,
                buildString {
                    append("${reminder.ethiopianDateText} @ ${reminder.timeLabel}")
                    if (reminder.note.isNotBlank()) append(" — ${reminder.note}")
                },
            )
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                reminder.triggerAtMillis,
                pi,
            )
        }.onFailure {
            Log.w(TAG, "AlarmManager scheduling failed", it)
        }
    }

    fun cancelAlarm(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, HearingReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching { alarmManager.cancel(pi) }
    }
}

class HearingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(HearingReminderManager.EXTRA_TITLE)
            ?: "ዘመናይ • የችሎት ቀጠሮ ማስታወሻ"
        val body = intent.getStringExtra(HearingReminderManager.EXTRA_BODY)
            ?: "የተመዘገበ የችሎት ቀጠሮዎ ደርሷል።"
        ZemeniNotificationHelper.notifyDraftReady(
            context = context,
            title = title,
            body = body,
        )
    }
}
