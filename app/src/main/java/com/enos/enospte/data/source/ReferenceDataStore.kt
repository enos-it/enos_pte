package com.enos.enospte.data.source

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.enos.enospte.data.network.ReadingApiService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.referenceDataStore by preferencesDataStore(name = "reference_data")

class ReferenceDataStore(private val context: Context) {
    private val urlKey = stringPreferencesKey("url")
    private val jsonKey = stringPreferencesKey("json")

    suspend fun load(url: String): ReferenceData? {
        val prefs = context.referenceDataStore.data.first()
        if (prefs[urlKey] != ReadingApiService.normalizeBaseUrl(url)) return null
        val json = prefs[jsonKey] ?: return null
        return ReferenceData.parse(json)
    }

    suspend fun refresh(url: String): ReferenceData = mutex.withLock {
        val normalized = ReadingApiService.normalizeBaseUrl(url)
        val response = ReadingApiService.create(normalized).getReferenceData()
        check(response.isSuccessful) { "Prenos šifrantov ni uspel (HTTP ${response.code()})." }
        val json = requireNotNull(response.body()) { "Prazen odgovor šifrantov." }.toString()
        val data = ReferenceData.parse(json)
        context.referenceDataStore.edit {
            it[urlKey] = normalized
            it[jsonKey] = json
        }
        data
    }

    companion object {
        private val mutex = Mutex()
    }
}
