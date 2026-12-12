package com.ikshana.vikiran.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.welcomePreferences by preferencesDataStore(name = "vikiran_welcome")

private val WELCOME_SEEN = booleanPreferencesKey("welcome_seen")

/** Remembers that the welcome screens have been finished on this phone. */
class OnboardingStore(private val context: Context) {
    val seen: Flow<Boolean> = context.welcomePreferences.data.map { prefs ->
        prefs[WELCOME_SEEN] ?: false
    }

    suspend fun markSeen() {
        context.welcomePreferences.edit { prefs ->
            prefs[WELCOME_SEEN] = true
        }
    }
}
