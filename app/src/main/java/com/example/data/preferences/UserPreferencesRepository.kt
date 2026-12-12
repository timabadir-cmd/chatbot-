package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.ZemeniModelOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.zemeniDataStore: DataStore<Preferences> by preferencesDataStore(name = "zemeni_prefs")

data class KnownGoogleAccount(
    val uid: String,
    val email: String,
    val displayName: String,
)

data class LocalAppPreferences(
    val language: AppLanguage = AppLanguage.AMHARIC,
    val model: ZemeniModelOption = ZemeniModelOption.HYDROGEN,
    val courtName: String = "",
    val activeCaseId: String = "",
    val geminiApiKey: String = "",
    val knownAccounts: List<KnownGoogleAccount> = emptyList(),
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val MODEL = stringPreferencesKey("model")
        val COURT_NAME = stringPreferencesKey("court_name")
        val ACTIVE_CASE_ID = stringPreferencesKey("active_case_id")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val KNOWN_ACCOUNTS_JSON = stringPreferencesKey("known_accounts_json")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.zemeniDataStore.data.map { prefs ->
        LocalAppPreferences(
            language = AppLanguage.fromRaw(prefs[Keys.LANGUAGE]),
            model = ZemeniModelOption.fromModelId(prefs[Keys.MODEL]),
            courtName = prefs[Keys.COURT_NAME].orEmpty(),
            activeCaseId = prefs[Keys.ACTIVE_CASE_ID].orEmpty(),
            geminiApiKey = prefs[Keys.GEMINI_API_KEY].orEmpty(),
            knownAccounts = decodeAccounts(prefs[Keys.KNOWN_ACCOUNTS_JSON].orEmpty()),
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.zemeniDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setModel(model: ZemeniModelOption) {
        context.zemeniDataStore.edit { it[Keys.MODEL] = model.modelId }
    }

    suspend fun setCourtName(courtName: String) {
        context.zemeniDataStore.edit { it[Keys.COURT_NAME] = courtName.take(120) }
    }

    suspend fun setActiveCaseId(caseId: String) {
        context.zemeniDataStore.edit { it[Keys.ACTIVE_CASE_ID] = caseId }
    }

    suspend fun setGeminiApiKey(apiKey: String) {
        context.zemeniDataStore.edit { it[Keys.GEMINI_API_KEY] = apiKey.trim().take(256) }
    }

    suspend fun recordSignedInAccount(uid: String, email: String?, displayName: String?) {
        val cleanUid = uid.trim()
        val cleanEmail = email.orEmpty().trim()
        val cleanName = displayName.orEmpty().trim()
        if (cleanUid.isEmpty() || cleanEmail.isEmpty()) return

        context.zemeniDataStore.edit { prefs ->
            val current = decodeAccounts(prefs[Keys.KNOWN_ACCOUNTS_JSON].orEmpty())
                .filterNot { it.uid == cleanUid || it.email.equals(cleanEmail, ignoreCase = true) }
            val updated = listOf(
                KnownGoogleAccount(
                    uid = cleanUid,
                    email = cleanEmail,
                    displayName = cleanName,
                )
            ) + current
            prefs[Keys.KNOWN_ACCOUNTS_JSON] = encodeAccounts(updated.take(6))
        }
    }

    private fun decodeAccounts(raw: String): List<KnownGoogleAccount> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val uid = obj.optString("uid", "").trim()
                    val email = obj.optString("email", "").trim()
                    val displayName = obj.optString("displayName", "").trim()
                    if (uid.isNotEmpty() && email.isNotEmpty()) {
                        add(KnownGoogleAccount(uid = uid, email = email, displayName = displayName))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeAccounts(accounts: List<KnownGoogleAccount>): String {
        val arr = JSONArray()
        accounts.forEach { acc ->
            arr.put(
                JSONObject()
                    .put("uid", acc.uid)
                    .put("email", acc.email)
                    .put("displayName", acc.displayName)
            )
        }
        return arr.toString()
    }
}
