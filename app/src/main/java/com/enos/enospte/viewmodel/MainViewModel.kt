package com.enos.enospte.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.enos.enospte.data.datastore.UserPrefsStorage
import com.enos.enospte.data.db.DatabaseProvider
import com.enos.enospte.data.model.ActivityLog
import com.enos.enospte.data.model.Reading
import com.enos.enospte.data.repository.ActivityLogRepository
import com.enos.enospte.data.repository.ReadingRepository
import com.enos.enospte.data.repository.SendResult
import com.enos.enospte.data.repository.WoodchipRepository
import com.enos.enospte.data.repository.WoodchipSendResult
import com.enos.enospte.ui.woodchips.WoodchipStore
import com.enos.enospte.data.source.TestInitialReadings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val db by lazy { DatabaseProvider.get(app) }

    private val readingRepo: ReadingRepository by lazy {
        ReadingRepository(db.readingDao(), db.activityLogDao())
    }

    private val activityRepo: ActivityLogRepository by lazy {
        ActivityLogRepository(db.activityLogDao())
    }

    private val prefs by lazy { UserPrefsStorage(app) }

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
    suspend fun sendToServer(enteredBy: String): Result<SendResult> =
        readingRepo.sendUnsentToServer(prefs.getServerUrl(), enteredBy)

    suspend fun sendWoodchipDeliveries(store: WoodchipStore, enteredBy: String): Result<WoodchipSendResult> =
        WoodchipRepository(store).sendFinished(prefs.getServerUrl(), enteredBy)
}
