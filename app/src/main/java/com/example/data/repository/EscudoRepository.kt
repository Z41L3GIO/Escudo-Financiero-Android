package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.FraudCatalogData
import com.example.data.model.LoanAppRecord
import com.example.data.model.SipresEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.text.Normalizer

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "escudo_settings")

class EscudoRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val darkThemeKey = booleanPreferencesKey("dark_theme_override")
    private val hasThemeOverrideKey = booleanPreferencesKey("has_theme_override")

    val darkThemePreference: Flow<Boolean?> = context.settingsDataStore.data.map { prefs ->
        if (prefs[hasThemeOverrideKey] == true) prefs[darkThemeKey] else null
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[hasThemeOverrideKey] = true
            prefs[darkThemeKey] = dark
        }
    }

    suspend fun clearPreferences() {
        context.settingsDataStore.edit { it.clear() }
    }

    suspend fun loadSipresDatabase(): List<SipresEntity> = withContext(Dispatchers.IO) {
        val raw = context.assets.open("sipres_db.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        json.decodeFromString<List<SipresEntity>>(raw)
    }

    suspend fun loadLoanAppsDatabase(): List<LoanAppRecord> = withContext(Dispatchers.IO) {
        val raw = context.assets.open("apps_prestamo_db.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        json.decodeFromString<List<LoanAppRecord>>(raw)
    }

    suspend fun loadFraudCatalog(): FraudCatalogData = withContext(Dispatchers.IO) {
        val raw = context.assets.open("escudo_fraud_catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        json.decodeFromString<FraudCatalogData>(raw)
    }

    companion object {
        private val COMBINING_MARKS_RE = Regex("\\p{InCombiningDiacriticalMarks}+")

        fun normalizeText(input: String): String {
            val decomposed = Normalizer.normalize(input.trim().lowercase(), Normalizer.Form.NFD)
            return decomposed.replace(COMBINING_MARKS_RE, "")
        }
    }
}
