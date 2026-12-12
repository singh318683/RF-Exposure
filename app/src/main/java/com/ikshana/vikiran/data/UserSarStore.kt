package com.ikshana.vikiran.data

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.ikshana.vikiran.domain.CustomSar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sarPreferences by preferencesDataStore(name = "vikiran_sar")

private val HEAD = doublePreferencesKey("sar_head_wkg")
private val BODY = doublePreferencesKey("sar_body_wkg")

/** Head and body SAR the owner typed in from *#07#. Stays on the phone. */
class UserSarStore(private val context: Context) {
    val custom: Flow<CustomSar?> = context.sarPreferences.data.map { prefs ->
        val head = prefs[HEAD]
        val body = prefs[BODY]
        if (head == null || body == null) null else CustomSar(head, body)
    }

    suspend fun save(headWkg: Double, bodyWkg: Double) {
        context.sarPreferences.edit { prefs ->
            prefs[HEAD] = headWkg
            prefs[BODY] = bodyWkg
        }
    }

    suspend fun clear() {
        context.sarPreferences.edit { prefs ->
            prefs.remove(HEAD)
            prefs.remove(BODY)
        }
    }
}
