package com.enos.enospte.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.enos.enospte.data.datastore.UserPrefsStorage
import com.enos.enospte.data.db.DatabaseProvider
import com.enos.enospte.data.model.ActivityLog
import com.enos.enospte.data.model.Reading
import com.enos.enospte.data.repository.ActivityLogRepository
import com.enos.enospte.data.repository.InspectionRepository
import com.enos.enospte.data.repository.ReadingRepository
import com.enos.enospte.data.repository.SendResult
import com.enos.enospte.data.repository.WoodchipRepository
import com.enos.enospte.data.repository.WoodchipSendResult
import com.enos.enospte.ui.woodchips.WoodchipStore
import com.enos.enospte.ui.inspection.InspectionStore
import com.enos.enospte.data.source.TestInitialReadings
import com.enos.enospte.data.source.ReferenceData
import com.enos.enospte.data.source.ReferenceDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val db by lazy { DatabaseProvider.get(app) }
    private val prefs by lazy { UserPrefsStorage(app) }
    private val referenceStore = ReferenceDataStore(app)
    private val _referenceData = MutableStateFlow<ReferenceData?>(null)
    val referenceData: StateFlow<ReferenceData?> = _referenceData
    private var referenceUrl: String? = null
    private val _referenceError = MutableStateFlow<String?>(null)
    val referenceError: StateFlow<String?> = _referenceError
    private val _referenceLoading = MutableStateFlow(true)
    val referenceLoading: StateFlow<Boolean> = _referenceLoading

    init {
        viewModelScope.launch {
            UserPrefsStorage(app).observeServerUrl().collectLatest { url ->
                _referenceData.value = null
                referenceUrl = null
                _referenceLoading.value = true
                try {
                    val cached = referenceStore.load(url)
                    referenceUrl = if (cached != null) url else null
                    _referenceData.value = cached
                    refreshReferenceData()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _referenceError.value = "Šifrantov ni mogoče naložiti: ${e.message}"
                } finally {
                    _referenceLoading.value = false
                }
            }
        }
    }

    suspend fun refreshReferenceData(): Result<Unit> {
        _referenceLoading.value = true
        return try {
            val url = prefs.getServerUrl()
            val data = referenceStore.refresh(url)
            check(prefs.getServerUrl() == url) { "Naslov strežnika se je med prenosom spremenil." }
            referenceUrl = url
            _referenceData.value = data
            _referenceError.value = null
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val error = "Prenos šifrantov ni uspel: ${e.message}"
            _referenceError.value = error
            Result.failure(IllegalStateException(error, e))
        } finally {
            _referenceLoading.value = false
        }
    }

    private val readingRepo: ReadingRepository by lazy {
        ReadingRepository(db.readingDao(), db.activityLogDao()) { _referenceData.value }
    }

    private val activityRepo: ActivityLogRepository by lazy {
        ActivityLogRepository(db.activityLogDao())
    }

    val readings: StateFlow<List<Reading>> =
        readingRepo.readings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activityLogs: StateFlow<List<ActivityLog>> =
        activityRepo.events.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addReading(reading: Reading, overriddenWarning: String? = null, site: String? = null) {
        viewModelScope.launch { readingRepo.addReading(reading, overriddenWarning, site) }
    }

    fun deleteReading(id: String) {
        viewModelScope.launch { readingRepo.deleteReading(id) }
    }

    fun updateReading(reading: Reading) {
        viewModelScope.launch { readingRepo.updateReading(reading) }
    }

    fun deleteAllReadings() {
        viewModelScope.launch { readingRepo.deleteAllReadings() }
    }

    // ---- strežnik ----

    fun unsentCount(enteredBy: String): Flow<Int> = readingRepo.unsentCount(enteredBy)

    /** Testna začetna stanja vseh števcev (admin). */
    suspend fun importTestInitialReadings(actorName: String): Int =
        readingRepo.importInitialReadings(
            values = TestInitialReadings.values,
            enteredBy = TestInitialReadings.ENTERED_BY,
            actorName = actorName
        )

    fun unsentReadings(enteredBy: String): Flow<List<Reading>> = readingRepo.unsentReadings(enteredBy)

    /** Pošlje neposlane odčitke prijavljenega uporabnika. */
    suspend fun sendToServer(enteredBy: String): Result<SendResult> {
        val refreshed = refreshReferenceData()
        if (refreshed.isFailure) return Result.failure(refreshed.exceptionOrNull()!!)
        val url = referenceUrl ?: return Result.failure(IllegalStateException("Šifranti niso naloženi."))
        val data = _referenceData.value ?: return Result.failure(IllegalStateException("Šifranti niso naloženi."))
        return readingRepo.sendUnsentToServer(url, enteredBy, data)
    }

    suspend fun sendWoodchipDeliveries(store: WoodchipStore, enteredBy: String): Result<WoodchipSendResult> {
        val refreshed = refreshReferenceData()
        if (refreshed.isFailure) return Result.failure(refreshed.exceptionOrNull()!!)
        val url = referenceUrl ?: return Result.failure(IllegalStateException("Šifranti niso naloženi."))
        val data = _referenceData.value ?: return Result.failure(IllegalStateException("Šifranti niso naloženi."))
        return WoodchipRepository(store, data).sendFinished(url, enteredBy)
    }

    suspend fun sendInspections(store: InspectionStore, enteredBy: String): Result<Int> = try {
        InspectionRepository(store).sendFinished(prefs.getServerUrl(), enteredBy)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
