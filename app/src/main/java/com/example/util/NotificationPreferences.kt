package com.example.util

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class NotificationPrefsState(
    val isLoaded: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val permissionPromptShown: Boolean = false,
    val baselineUid: String = "",
    val baselineInitialized: Boolean = false,
    val lastSeenCreatedAtMillis: Long = 0L,
    val recentSeenIds: Set<String> = emptySet()
)

private val Context.notificationDataStore by preferencesDataStore(name = "rafiqraju_notification_prefs")

class NotificationPreferences(context: Context) {
    private val appContext = context.applicationContext

    val stateFlow: Flow<NotificationPrefsState> = appContext.notificationDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            NotificationPrefsState(
                isLoaded = true,
                notificationsEnabled = prefs[KEY_NOTIFICATIONS_ENABLED] ?: true,
                permissionPromptShown = prefs[KEY_PERMISSION_PROMPT_SHOWN] ?: false,
                baselineUid = prefs[KEY_BASELINE_UID].orEmpty(),
                baselineInitialized = prefs[KEY_BASELINE_INITIALIZED] ?: false,
                lastSeenCreatedAtMillis = prefs[KEY_LAST_SEEN_CREATED_AT] ?: 0L,
                recentSeenIds = prefs[KEY_RECENT_SEEN_IDS].orEmpty()
            )
        }

    suspend fun getSnapshot(): NotificationPrefsState = stateFlow.first()

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        appContext.notificationDataStore.edit { prefs ->
            prefs[KEY_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setPermissionPromptShown(shown: Boolean) {
        appContext.notificationDataStore.edit { prefs ->
            prefs[KEY_PERMISSION_PROMPT_SHOWN] = shown
        }
    }

    suspend fun saveBaseline(
        uid: String,
        lastSeenCreatedAtMillis: Long,
        recentSeenIds: Set<String>
    ) {
        appContext.notificationDataStore.edit { prefs ->
            prefs[KEY_BASELINE_UID] = uid
            prefs[KEY_BASELINE_INITIALIZED] = true
            prefs[KEY_LAST_SEEN_CREATED_AT] = lastSeenCreatedAtMillis
            prefs[KEY_RECENT_SEEN_IDS] = recentSeenIds.take(MAX_RECENT_IDS).toSet()
        }
    }

    suspend fun recordSeenStudents(
        uid: String,
        lastSeenCreatedAtMillis: Long,
        newlySeenIds: Collection<String>
    ) {
        appContext.notificationDataStore.edit { prefs ->
            val currentUid = prefs[KEY_BASELINE_UID].orEmpty()
            val existing = if (currentUid == uid) prefs[KEY_RECENT_SEEN_IDS].orEmpty() else emptySet()
            val merged = (newlySeenIds + existing)
                .filter { it.isNotBlank() }
                .distinct()
                .take(MAX_RECENT_IDS)
                .toSet()
            val prevTs = if (currentUid == uid) (prefs[KEY_LAST_SEEN_CREATED_AT] ?: 0L) else 0L

            prefs[KEY_BASELINE_UID] = uid
            prefs[KEY_BASELINE_INITIALIZED] = true
            prefs[KEY_LAST_SEEN_CREATED_AT] = maxOf(prevTs, lastSeenCreatedAtMillis)
            prefs[KEY_RECENT_SEEN_IDS] = merged
        }
    }

    private companion object {
        const val MAX_RECENT_IDS = 500
        val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val KEY_PERMISSION_PROMPT_SHOWN = booleanPreferencesKey("permission_prompt_shown")
        val KEY_BASELINE_UID = stringPreferencesKey("baseline_uid")
        val KEY_BASELINE_INITIALIZED = booleanPreferencesKey("baseline_initialized")
        val KEY_LAST_SEEN_CREATED_AT = longPreferencesKey("last_seen_created_at_millis")
        val KEY_RECENT_SEEN_IDS = stringSetPreferencesKey("recent_seen_student_ids")
    }
}
