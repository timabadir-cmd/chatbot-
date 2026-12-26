package com.example.util

import android.content.Context
import android.util.Log
import com.example.data.model.LegalCase
import com.example.data.model.StyleDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class OfflineSnapshot(
    val cases: List<LegalCase> = emptyList(),
    val styleDocs: List<StyleDoc> = emptyList(),
    val updatedAtMillis: Long = 0L,
)

/**
 * Lightweight private-storage snapshot cache so Zemeni opens instantaneously
 * with recent cases and archives even when connectivity is slow or offline.
 */
object LocalOfflineCache {
    private const val TAG = "LocalOfflineCache"
    private const val CACHE_FILE = "zemeni_offline_snapshot.json"
    private const val MAX_CASES = 60
    private const val MAX_DOCS = 220

    suspend fun saveSnapshot(
        context: Context,
        cases: List<LegalCase>,
        styleDocs: List<StyleDoc>,
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().apply {
                put("updatedAtMillis", System.currentTimeMillis())
                put("cases", JSONArray().apply {
                    cases.take(MAX_CASES).forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("title", c.title)
                            put("category", c.category)
                            put("summary", c.summary)
                            put("draft", c.draft)
                            put("draftType", c.draftType)
                            put("draftGrade", c.draftGrade)
                            put("archived", c.archived)
                        })
                    }
                })
                put("styleDocs", JSONArray().apply {
                    styleDocs.take(MAX_DOCS).forEach { d ->
                        put(JSONObject().apply {
                            put("id", d.id)
                            put("name", d.name)
                            put("content", d.content)
                            put("caseType", d.caseType)
                            put("styleReference", d.styleReference)
                            put("sourceKind", d.sourceKind)
                        })
                    }
                })
            }
            val target = File(context.filesDir, CACHE_FILE)
            val tmp = File(context.filesDir, "$CACHE_FILE.tmp")
            tmp.writeText(root.toString(), Charsets.UTF_8)
            tmp.renameTo(target)
        }.onFailure { err ->
            Log.w(TAG, "Unable to persist offline snapshot", err)
        }
    }

    suspend fun loadSnapshot(context: Context): OfflineSnapshot = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.filesDir, CACHE_FILE)
            if (!file.exists()) return@withContext OfflineSnapshot()
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val updatedAt = root.optLong("updatedAtMillis", 0L)
            val casesJson = root.optJSONArray("cases") ?: JSONArray()
            val docsJson = root.optJSONArray("styleDocs") ?: JSONArray()

            val cases = buildList(casesJson.length()) {
                for (i in 0 until casesJson.length()) {
                    val o = casesJson.optJSONObject(i) ?: continue
                    add(
                        LegalCase(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            category = o.optString("category"),
                            summary = o.optString("summary"),
                            draft = o.optString("draft"),
                            draftType = o.optString("draftType"),
                            draftGrade = o.optString("draftGrade"),
                            archived = o.optBoolean("archived", false),
                        )
                    )
                }
            }
            val docs = buildList(docsJson.length()) {
                for (i in 0 until docsJson.length()) {
                    val o = docsJson.optJSONObject(i) ?: continue
                    add(
                        StyleDoc(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            content = o.optString("content"),
                            caseType = o.optString("caseType"),
                            styleReference = o.optBoolean("styleReference", false),
                            sourceKind = o.optString("sourceKind"),
                        )
                    )
                }
            }
            OfflineSnapshot(cases = cases, styleDocs = docs, updatedAtMillis = updatedAt)
        }.getOrElse {
            OfflineSnapshot()
        }
    }
}
