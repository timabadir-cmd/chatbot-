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

private val Context.zemeniDataStore: DataStore<Preferences> by preferencesDataStore(name = "zemeni_prefs")

data class LocalAppPreferences(
    val language: AppLanguage = AppLanguage.AMHARIC,
    val model: ZemeniModelOption = ZemeniModelOption.HYDROGEN,
    val courtName: String = "",
    val activeCaseId: String = "",
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val MODEL = stringPreferencesKey("model")
        val COURT_NAME = stringPreferencesKey("court_name")
        val ACTIVE_CASE_ID = stringPreferencesKey("active_case_id")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.zemeniDataStore.data.map { prefs ->
        LocalAppPreferences(
            language = AppLanguage.fromRaw(prefs[Keys.LANGUAGE]),
            model = ZemeniModelOption.fromModelId(prefs[Keys.MODEL]),
            courtName = prefs[Keys.COURT_NAME].orEmpty(),
            activeCaseId = prefs[Keys.ACTIVE_CASE_ID].orEmpty(),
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
}
