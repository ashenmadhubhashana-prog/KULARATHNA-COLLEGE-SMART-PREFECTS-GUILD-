package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import com.example.i18n.LoginPortal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kcspb_prefs")

class AppPreferences(private val context: Context) {
    private val keyLang = stringPreferencesKey("language_code")
    private val keyDarkMode = booleanPreferencesKey("dark_mode_override")
    private val keyHasDarkOverride = booleanPreferencesKey("has_dark_override")
    private val keyPortal = stringPreferencesKey("selected_portal")

    val language: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        if (prefs[keyLang] == AppLanguage.SI.code) AppLanguage.SI else AppLanguage.EN
    }

    val selectedPortal: Flow<LoginPortal> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyPortal]
        LoginPortal.entries.firstOrNull { it.id == raw } ?: LoginPortal.PREFECT_PORTAL
    }

    val darkThemeOverride: Flow<Boolean?> = context.dataStore.data.map { prefs ->
        if (prefs[keyHasDarkOverride] == true) prefs[keyDarkMode] else null
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[keyLang] = lang.code
        }
    }

    suspend fun setSelectedPortal(portal: LoginPortal) {
        context.dataStore.edit { prefs ->
            prefs[keyPortal] = portal.id
        }
    }

    suspend fun setDarkThemeOverride(enabled: Boolean?) {
        context.dataStore.edit { prefs ->
            if (enabled == null) {
                prefs[keyHasDarkOverride] = false
            } else {
                prefs[keyHasDarkOverride] = true
                prefs[keyDarkMode] = enabled
            }
        }
    }
}
