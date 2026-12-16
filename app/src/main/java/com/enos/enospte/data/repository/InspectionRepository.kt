package com.enos.enospte.data.repository

import com.enos.enospte.data.network.ReadingApiService
import com.enos.enospte.data.network.ServerReadingInspection
import com.enos.enospte.data.network.ServerReadingInspectionItem
import com.enos.enospte.ui.inspection.Inspection
import com.enos.enospte.ui.inspection.InspectionStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.Response
import java.util.UUID

class InspectionRepository(private val store: InspectionStore) {
    suspend fun sendFinished(baseUrl: String, sentBy: String): Result<Int> =
        sendMutex.withLock {
            try {
                val inspections = withContext(Dispatchers.Main) { store.all() }
                val sent = withContext(NonCancellable + Dispatchers.IO) {
                    val posted = sendFinishedInspections(inspections, sentBy) {
                        ReadingApiService.create(baseUrl).postInspections(it)
                    }
                    withContext(Dispatchers.Main) {
                        store.markSent(posted, System.currentTimeMillis())
                    }
                    posted
                }
                Result.success(sent.size)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e.toServerSyncException())
            }
        }

    private companion object {
        val sendMutex = Mutex()
    }
}

internal suspend fun sendFinishedInspections(
    inspections: List<Inspection>,
    sentBy: String,
    post: suspend (List<ServerReadingInspection>) -> Response<ResponseBody>
): List<Inspection> {
    val pending = inspections.filter { it.isFinished && !it.isDeleted && !it.isSent }
    if (pending.isEmpty()) return emptyList()
    val payload = pending.map { it.toServerInspection(sentBy) }
    val response = post(payload)
    if (!response.isSuccessful) {
        val detail = response.errorBody()?.string()
            ?.replace(Regex("\\s+"), " ")?.trim()?.take(300).orEmpty()
        throw ServerSyncException(
            "Strežnik je zavrnil podatke (napaka ${response.code()})." +
                if (detail.isNotEmpty()) " Odgovor strežnika: $detail" else ""
        )
    }
    return pending
}

internal fun Inspection.toServerInspection(sentBy: String): ServerReadingInspection {
    require(isFinished && !isDeleted && !isSent) { "Obhod ni zaključen ali je že poslan oziroma izbrisan." }
    require(answers.all { it.pointId.isNotBlank() } && answers.map { it.pointId }.distinct().size == answers.size) {
        "Obhod vsebuje neveljavne ali podvojene kontrolne točke."
    }
    return ServerReadingInspection(
        id = uid,
        performedBy = user,
        startedMs = startedMs,
        finishedMs = requireNotNull(finishedMs),
        okCount = answers.count { it.ok },
        failCount = answers.count { !it.ok },
        status = "FINISHED",
        updatedBy = updatedBy,
        updatedMs = updatedMs,
        sentBy = sentBy,
        deletedBy = "",
        deletedMs = 0L,
        items = answers.map { answer ->
            ServerReadingInspectionItem(
                id = UUID.nameUUIDFromBytes("$uid:${answer.pointId}".toByteArray(Charsets.UTF_8)).toString(),
                pointId = answer.pointId,
                pointText = answer.text,
                value = answer.ok,
                comment = answer.comment,
                answeredMs = answer.atMs
            )
        }
    )
}
