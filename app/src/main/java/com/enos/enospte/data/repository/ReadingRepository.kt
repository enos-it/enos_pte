package com.enos.enospte.data.repository

import com.enos.enospte.data.db.ActivityLogDao
import com.enos.enospte.data.db.ActivityLogEntity
import com.enos.enospte.data.db.ReadingDao
import com.enos.enospte.data.db.ReadingEntity
import com.enos.enospte.data.model.ActivityEventType
import com.enos.enospte.data.model.Reading
import com.enos.enospte.data.network.ReadingApiService
import com.enos.enospte.data.network.ServerReading
import com.enos.enospte.data.source.ReferenceData
import com.enos.enospte.data.source.ReferenceMeter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID

/** Rezultat pošiljanja na strežnik. */
data class SendResult(
    val sent: Int,
    /** Števci, ki jih strežnik (še) ne pozna – njihovi odčitki ostanejo neposlani. */
    val skippedMeterIds: Set<String>
)

class ServerSyncException(message: String, cause: Throwable? = null) : Exception(message, cause)

class ReadingRepository(
    private val dao: ReadingDao,
    private val activityDao: ActivityLogDao,
    private val referenceData: () -> ReferenceData?
) {
    val readings: Flow<List<Reading>> =
        dao.observeAll().map { list -> list.map { it.toModel() } }

    /** Število odčitkov uporabnika, ki še niso bili poslani na strežnik. */
    fun unsentCount(enteredBy: String): Flow<Int> = dao.observeUnsentCountByUser(enteredBy)

    /** Neposlani odčitki uporabnika (za pregled popisa). */
    fun unsentReadings(enteredBy: String): Flow<List<Reading>> =
        dao.observeUnsentByUser(enteredBy).map { list -> list.map { it.toModel() } }

    /**
     * @param overriddenWarning plausibility warning the user confirmed with "Shrani vseeno";
     *        logged as a separate READING_WARNING_OVERRIDDEN event for later review.
     */
    suspend fun addReading(reading: Reading, overriddenWarning: String? = null, site: String? = null) {
        dao.upsert(reading.toEntity())

        if (overriddenWarning != null) {
            activityDao.insert(
                ActivityLogEntity(
                    id = UUID.randomUUID().toString(),
                    timestampMs = System.currentTimeMillis(),
                    userId = reading.enteredBy,
                    userName = reading.enteredBy,
                    type = ActivityEventType.READING_WARNING_OVERRIDDEN,
                    message = "${reading.meterId} = ${reading.value}",
                    detailsJson = JSONObject().apply {
                        put("readingId", reading.id)
                        if (site != null) put("site", site)
                        put("warning", overriddenWarning)
                    }.toString()
                )
            )
        }

        activityDao.insert(
            ActivityLogEntity(
                id = UUID.randomUUID().toString(),
                timestampMs = System.currentTimeMillis(),
                userId = reading.enteredBy,
                userName = reading.enteredBy,
                type = ActivityEventType.READING_SAVED,
                message = "${reading.meterId} = ${reading.value}"
            )
        )
    }

    suspend fun deleteReading(readingId: String, actorUserId: String = "admin") {
        dao.deleteById(readingId)
        activityDao.insert(
            ActivityLogEntity(
                id = UUID.randomUUID().toString(),
                timestampMs = System.currentTimeMillis(),
                userId = actorUserId,
                userName = actorUserId,
                type = ActivityEventType.READING_DELETED,
                message = "Deleted reading id=$readingId"
            )
        )
    }

    suspend fun updateReading(updated: Reading) {
        dao.upsert(updated.toEntity())
        activityDao.insert(
            ActivityLogEntity(
                id = UUID.randomUUID().toString(),
                timestampMs = System.currentTimeMillis(),
                userId = updated.enteredBy,
                userName = updated.enteredBy,
                type = ActivityEventType.READING_UPDATED,
                message = "${updated.meterId} = ${updated.value}"
            )
        )
    }

    suspend fun deleteAllReadings(actorUserId: String = "admin") {
        dao.deleteAll()
        activityDao.insert(
            ActivityLogEntity(
                id = UUID.randomUUID().toString(),
                timestampMs = System.currentTimeMillis(),
                userId = actorUserId,
                userName = actorUserId,
                type = ActivityEventType.READINGS_DELETE_ALL,
                message = "Deleted ALL readings"
            )
        )
    }

    /**
     * Zapiše začetna stanja števcev kot neposlane odčitke (za pregled in pošiljanje).
     * Vrne število zapisanih odčitkov. Števci, ki jih ni v katalogu, se preskočijo.
     */
    suspend fun importInitialReadings(
        values: Map<String, Double>,
        enteredBy: String,
        actorName: String
    ): Int = withContext(Dispatchers.IO) {
        val known = requireNotNull(referenceData()) { "Šifranti niso naloženi." }.meters!!.map { it.code }.toSet()
        val now = System.currentTimeMillis()
        val entities = values
            .filterKeys { it in known }
            .map { (meterId, value) ->
                ReadingEntity(
                    id = UUID.randomUUID().toString(),
                    meterId = meterId,
                    value = value,
                    timestampMs = now,
                    enteredBy = enteredBy
                )
            }
        dao.upsertAll(entities)
        activityDao.insert(
            ActivityLogEntity(
                id = UUID.randomUUID().toString(),
                timestampMs = now,
                userId = actorName,
                userName = actorName,
                type = ActivityEventType.READINGS_IMPORTED,
                message = "Imported ${entities.size} initial readings as $enteredBy"
            )
        )
        entities.size
    }

    // ---- strežnik (SQL baza informatikov) ----

    /**
     * Pošlje neposlane odčitke prijavljenega uporabnika (enteredBy). Na strežnik gre tudi
     * kdo je vpisal (enteredBy) in čas vpisa v aplikacijo (timestampMs). Po vsakem uspešnem paketu se odčitki označijo kot poslani,
     * zato se ob prekinjeni povezavi ob naslednjem poskusu pošljejo samo preostali.
     */
    suspend fun sendUnsentToServer(baseUrl: String, enteredBy: String, data: ReferenceData): Result<SendResult> =
        withContext(Dispatchers.IO) {
            try {
                val api = ReadingApiService.create(baseUrl)
                val metersById = data.meters!!.associateBy { it.code }

                val skipped = mutableSetOf<String>()
                val payload = dao.getUnsentByUser(enteredBy).mapNotNull { entity ->
                    entity.toServerReading(metersById[entity.meterId]).also {
                        if (it == null) skipped += entity.meterId
                    }
                }

                payload.chunked(SEND_BATCH_SIZE).forEach { batch ->
                    val response = api.postReadings(batch)
                    if (!response.isSuccessful) {
                        val detail = runCatching { response.errorBody()?.string() }
                            .getOrNull()
                            ?.replace(Regex("\\s+"), " ")
                            ?.trim()
                            ?.take(300)
                            .orEmpty()
                        throw ServerSyncException(
                            buildString {
                                append("Strežnik je zavrnil podatke (napaka ${response.code()}).")
                                if (detail.isNotEmpty()) append(" Odgovor strežnika: $detail")
                            }
                        )
                    }
                    dao.markSent(batch.map { it.id }, System.currentTimeMillis())
                }

                if (payload.isNotEmpty()) {
                    activityDao.insert(
                        ActivityLogEntity(
                            id = UUID.randomUUID().toString(),
                            timestampMs = System.currentTimeMillis(),
                            userId = enteredBy,
                            userName = enteredBy,
                            type = ActivityEventType.READINGS_SENT,
                            message = "Sent ${payload.size} readings to server",
                            detailsJson = JSONObject().apply {
                                put("count", payload.size)
                                if (skipped.isNotEmpty()) put("skippedMeterIds", skipped.joinToString(","))
                            }.toString()
                        )
                    )
                }

                Result.success(SendResult(sent = payload.size, skippedMeterIds = skipped))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e.toServerSyncException())
            }
        }

    private companion object {
        const val SEND_BATCH_SIZE = 200
    }
}

private fun ReadingEntity.toModel(): Reading = Reading(
    id = id,
    meterId = meterId,
    value = value,
    timestampMs = timestampMs,
    enteredBy = enteredBy
)

private fun Reading.toEntity(): ReadingEntity = ReadingEntity(
    id = id,
    meterId = meterId,
    value = value,
    timestampMs = timestampMs,
    enteredBy = enteredBy
)

/** Pretvori odčitek v obliko za strežnik; null, če števca strežnik ne pozna. */
internal fun ReadingEntity.toServerReading(meter: ReferenceMeter?): ServerReading? {
    if (meter == null) return null
    return ServerReading(
        id = id,
        siteId = requireNotNull(meter.siteId),
        groupId = requireNotNull(meter.groupId),
        subGroupId = requireNotNull(meter.subGroupId),
        unitId = requireNotNull(meter.unitId),
        meterNameId = requireNotNull(meter.meterNameId),
        value = value,
        timestampMs = timestampMs,
        enteredBy = enteredBy
    )
}

/** Razumljivo sporočilo za uporabnika. */
internal fun Exception.toServerSyncException(): ServerSyncException = when (this) {
    is ServerSyncException -> this
    is UnknownHostException, is ConnectException ->
        ServerSyncException("Strežnik ni dosegljiv. Ali je naprava v službenem omrežju?", this)
    is SocketTimeoutException ->
        ServerSyncException("Strežnik se ni odzval pravočasno.", this)
    is IOException ->
        ServerSyncException("Napaka povezave: ${message ?: javaClass.simpleName}", this)
    else ->
        ServerSyncException("Napaka: ${message ?: javaClass.simpleName}", this)
}
