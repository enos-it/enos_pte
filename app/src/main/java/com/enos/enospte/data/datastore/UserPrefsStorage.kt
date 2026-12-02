package com.enos.enospte.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.enos.enospte.data.network.ReadingApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore by preferencesDataStore(name = "user_prefs")

class UserPrefsStorage(private val context: Context) {

    private fun pinKey(userId: String) =
        stringPreferencesKey("pin_${userId.uppercase()}")

    fun observePin(userId: String): Flow<String?> {
        val key = pinKey(userId)
        return context.userPrefsDataStore.data.map { prefs -> prefs[key] }
    }

    suspend fun setPin(userId: String, newPin: String) {
        val key = pinKey(userId)

        context.userPrefsDataStore.edit { prefs ->
            prefs[key] = newPin
        }
    }

    suspend fun removePin(userId: String) {
        val key = pinKey(userId)

        context.userPrefsDataStore.edit { prefs ->
            prefs.remove(key)
        }
    }

    // ---- strežnik (SQL baza informatikov) ----

    private val serverUrlKey = stringPreferencesKey("server_base_url")

    fun observeServerUrl(): Flow<String> =
        context.userPrefsDataStore.data.map { prefs ->
            prefs[serverUrlKey] ?: ReadingApiService.DEFAULT_BASE_URL
        }

    suspend fun getServerUrl(): String = observeServerUrl().first()

    suspend fun setServerUrl(url: String) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[serverUrlKey] = ReadingApiService.normalizeBaseUrl(url)
        }
    }

    suspend fun resetServerUrl() {
        context.userPrefsDataStore.edit { prefs -> prefs.remove(serverUrlKey) }
    }
}
