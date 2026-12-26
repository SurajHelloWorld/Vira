package dev.vira.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.vira.app.domain.model.AutoDeleteHistory
import dev.vira.app.domain.model.CacheFreshness
import dev.vira.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vira_preferences")

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val oledMode: Boolean = false,
    val dynamicColors: Boolean = false,
    val hapticFeedback: Boolean = true,
    val animationsEnabled: Boolean = true,
    val hashLookupOnly: Boolean = false,
    val wifiOnlyUploads: Boolean = false,
    val completionNotifications: Boolean = true,
    val cacheFreshness: CacheFreshness = CacheFreshness.ONE_DAY,
    val historyEnabled: Boolean = true,
    val autoDeleteHistory: AutoDeleteHistory = AutoDeleteHistory.NEVER,
    val onboardingCompleted: Boolean = false,
    val apiUsageDateKey: String = "",
    val apiUsageDailyCount: Int = 0
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val OLED_MODE = booleanPreferencesKey("oled_mode")
        val DYNAMIC_COLORS = booleanPreferencesKey("dynamic_colors")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val HASH_LOOKUP_ONLY = booleanPreferencesKey("hash_lookup_only")
        val WIFI_ONLY_UPLOADS = booleanPreferencesKey("wifi_only_uploads")
        val COMPLETION_NOTIFICATIONS = booleanPreferencesKey("completion_notifications")
        val CACHE_FRESHNESS = stringPreferencesKey("cache_freshness")
        val HISTORY_ENABLED = booleanPreferencesKey("history_enabled")
        val AUTO_DELETE_HISTORY = stringPreferencesKey("auto_delete_history")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val API_USAGE_DATE = stringPreferencesKey("api_usage_date")
        val API_USAGE_COUNT = intPreferencesKey("api_usage_count")
    }

    val settings: Flow<UserSettings> = context.dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            UserSettings(
                themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.DARK,
                oledMode = prefs[Keys.OLED_MODE] ?: false,
                dynamicColors = prefs[Keys.DYNAMIC_COLORS] ?: false,
                hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
                animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
                hashLookupOnly = prefs[Keys.HASH_LOOKUP_ONLY] ?: false,
                wifiOnlyUploads = prefs[Keys.WIFI_ONLY_UPLOADS] ?: false,
                completionNotifications = prefs[Keys.COMPLETION_NOTIFICATIONS] ?: true,
                cacheFreshness = prefs[Keys.CACHE_FRESHNESS]?.let {
                    runCatching { CacheFreshness.valueOf(it) }.getOrNull()
                } ?: CacheFreshness.ONE_DAY,
                historyEnabled = prefs[Keys.HISTORY_ENABLED] ?: true,
                autoDeleteHistory = prefs[Keys.AUTO_DELETE_HISTORY]?.let {
                    runCatching { AutoDeleteHistory.valueOf(it) }.getOrNull()
                } ?: AutoDeleteHistory.NEVER,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                apiUsageDateKey = prefs[Keys.API_USAGE_DATE].orEmpty(),
                apiUsageDailyCount = prefs[Keys.API_USAGE_COUNT] ?: 0
            )
        }

    suspend fun current(): UserSettings = settings.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setOledMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OLED_MODE] = enabled }
    }

    suspend fun setDynamicColors(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLORS] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setHashLookupOnly(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HASH_LOOKUP_ONLY] = enabled }
    }

    suspend fun setWifiOnlyUploads(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WIFI_ONLY_UPLOADS] = enabled }
    }

    suspend fun setCompletionNotifications(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COMPLETION_NOTIFICATIONS] = enabled }
    }

    suspend fun setCacheFreshness(freshness: CacheFreshness) {
        context.dataStore.edit { it[Keys.CACHE_FRESHNESS] = freshness.name }
    }

    suspend fun setHistoryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HISTORY_ENABLED] = enabled }
    }

    suspend fun setAutoDeleteHistory(policy: AutoDeleteHistory) {
        context.dataStore.edit { it[Keys.AUTO_DELETE_HISTORY] = policy.name }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun saveApiUsage(dateKey: String, count: Int) {
        context.dataStore.edit {
            it[Keys.API_USAGE_DATE] = dateKey
            it[Keys.API_USAGE_COUNT] = count
        }
    }
}
