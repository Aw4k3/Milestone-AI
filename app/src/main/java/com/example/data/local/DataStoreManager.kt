package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class DataStoreManager(private val context: Context) {

    companion object {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACTIVE_ROADMAP_ID = stringPreferencesKey("active_roadmap_id")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_NAME = stringPreferencesKey("user_name")
        val SHOWN_FEATURE_FLYER = booleanPreferencesKey("shown_feature_flyer")
    }

    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[ONBOARDING_COMPLETED] ?: false
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED] = completed
        }
    }

    val isLoggedIn: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[IS_LOGGED_IN] ?: false
    }

    val userEmail: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[USER_EMAIL]
    }

    val userName: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[USER_NAME]
    }

    val hasShownFeatureFlyer: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[SHOWN_FEATURE_FLYER] ?: false
    }

    suspend fun setLoggedIn(loggedIn: Boolean, email: String? = null, name: String? = null) {
        context.dataStore.edit { preferences ->
            preferences[IS_LOGGED_IN] = loggedIn
            if (loggedIn && email != null) {
                preferences[USER_EMAIL] = email
                preferences[USER_NAME] = name ?: email.split("@")[0]
            } else {
                preferences.remove(USER_EMAIL)
                preferences.remove(USER_NAME)
                preferences.remove(SHOWN_FEATURE_FLYER)
            }
        }
    }

    suspend fun setShownFeatureFlyer(shown: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SHOWN_FEATURE_FLYER] = shown
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }

    val themeMode: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[THEME_MODE] ?: "Dark" // Default to Dark as per styling requirements
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[THEME_MODE] = mode
        }
    }

    val activeRoadmapId: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[ACTIVE_ROADMAP_ID]
    }

    suspend fun setActiveRoadmapId(id: String?) {
        context.dataStore.edit { preferences ->
            if (id == null) {
                preferences.remove(ACTIVE_ROADMAP_ID)
            } else {
                preferences[ACTIVE_ROADMAP_ID] = id
            }
        }
    }
}
