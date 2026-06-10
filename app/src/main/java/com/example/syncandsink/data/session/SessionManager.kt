package com.example.syncandsink.data.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_session")

class SessionManager(private val context: Context) {

    companion object {
        private val ACTIVE_USER_ID = intPreferencesKey("active_user_id")
        
        @Volatile
        private var INSTANCE: SessionManager? = null

        fun getInstance(context: Context): SessionManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SessionManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    val activeUserIdFlow: Flow<Int?> = context.dataStore.data
        .map { preferences ->
            preferences[ACTIVE_USER_ID]
        }

    suspend fun saveActiveUserId(userId: Int) {
        context.dataStore.edit { preferences ->
            preferences[ACTIVE_USER_ID] = userId
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { preferences ->
            preferences.remove(ACTIVE_USER_ID)
        }
    }
}
