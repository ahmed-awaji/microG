package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mas_guide_prefs")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.AR,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val notifyOnUpdate: Boolean = false,
    val hasSeenWalkthrough: Boolean = false,
    val googleAccountManuallyVerified: Boolean = false
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFY_ON_UPDATE = booleanPreferencesKey("notify_on_update")
        val HAS_SEEN_WALKTHROUGH = booleanPreferencesKey("has_seen_walkthrough")
        val GOOGLE_ACCOUNT_VERIFIED = booleanPreferencesKey("google_account_verified")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val lang = when (prefs[Keys.LANGUAGE]) {
            AppLanguage.EN.code -> AppLanguage.EN
            else -> AppLanguage.AR
        }
        val theme = when (prefs[Keys.THEME_MODE]) {
            ThemeMode.DARK.name -> ThemeMode.DARK
            ThemeMode.SYSTEM.name -> ThemeMode.SYSTEM
            else -> ThemeMode.LIGHT
        }
        UserPreferences(
            language = lang,
            themeMode = theme,
            notifyOnUpdate = prefs[Keys.NOTIFY_ON_UPDATE] ?: false,
            hasSeenWalkthrough = prefs[Keys.HAS_SEEN_WALKTHROUGH] ?: false,
            googleAccountManuallyVerified = prefs[Keys.GOOGLE_ACCOUNT_VERIFIED] ?: false
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setNotifyOnUpdate(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_ON_UPDATE] = enabled }
    }

    suspend fun setHasSeenWalkthrough(seen: Boolean) {
        context.dataStore.edit { it[Keys.HAS_SEEN_WALKTHROUGH] = seen }
    }

    suspend fun setGoogleAccountManuallyVerified(verified: Boolean) {
        context.dataStore.edit { it[Keys.GOOGLE_ACCOUNT_VERIFIED] = verified }
    }
}
