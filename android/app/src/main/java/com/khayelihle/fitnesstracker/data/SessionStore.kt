package com.khayelihle.fitnesstracker.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

data class Session(val token: String, val displayName: String)

private val Context.sessionDataStore by preferencesDataStore(name = "session")

class SessionStore(private val context: Context) {
    private val tokenKey = stringPreferencesKey("auth_token")
    private val nameKey = stringPreferencesKey("display_name")

    suspend fun read(): Session? {
        val prefs = context.sessionDataStore.data.first()
        val token = prefs[tokenKey] ?: return null
        return Session(token, prefs[nameKey] ?: "")
    }

    suspend fun save(session: Session) {
        context.sessionDataStore.edit { prefs ->
            prefs[tokenKey] = session.token
            prefs[nameKey] = session.displayName
        }
    }

    suspend fun clear() {
        context.sessionDataStore.edit { it.clear() }
    }
}