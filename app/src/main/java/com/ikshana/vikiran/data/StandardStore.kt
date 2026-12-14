package com.ikshana.vikiran.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ikshana.vikiran.domain.StandardChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.standardPreferences by preferencesDataStore(name = "vikiran_standard")

private val STANDARD_CHOICE = stringPreferencesKey("standard_choice")

/** Auto follows the country. An explicit FCC or India choice overrides that. */
class StandardStore(private val context: Context) {
    val choice: Flow<StandardChoice> = context.standardPreferences.data.map { prefs ->
        when (prefs[STANDARD_CHOICE]) {
            "fcc" -> StandardChoice.FCC
            "india" -> StandardChoice.INDIA_DOT
            else -> StandardChoice.AUTO
        }
    }

    suspend fun setChoice(choice: StandardChoice) {
        context.standardPreferences.edit { prefs ->
            prefs[STANDARD_CHOICE] = when (choice) {
                StandardChoice.AUTO -> "auto"
                StandardChoice.FCC -> "fcc"
                StandardChoice.INDIA_DOT -> "india"
            }
        }
    }
}
