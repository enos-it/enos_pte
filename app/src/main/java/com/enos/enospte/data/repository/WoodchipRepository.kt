package com.enos.enospte.data.repository

import com.enos.enospte.data.network.ReadingApiService
import com.enos.enospte.data.source.ReferenceData
import com.enos.enospte.data.network.ServerReadingChip
import com.enos.enospte.data.network.ServerReadingChipWeighing
import com.enos.enospte.ui.woodchips.ChipDelivery
import com.enos.enospte.ui.woodchips.WoodchipStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

data class WoodchipSendResult(val sent: Int, val skippedSuppliers: Set<String>)

class WoodchipRepository(private val store: WoodchipStore, private val referenceData: ReferenceData) {
    suspend fun sendFinished(baseUrl: String, enteredBy: String): Result<WoodchipSendResult> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(sendFinishedDeliveries(
                    store.all(), enteredBy, store::taresFor, store::moisture,
                    referenceData::supplierId
                ) { ReadingApiService.create(baseUrl).postWoodchipDeliveries(it) })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e.toServerSyncException())
            }
        }
}

internal suspend fun sendFinishedDeliveries(
    deliveries: List<ChipDelivery>,
    enteredBy: String,
    taresFor: (ChipDelivery) -> List<String>,
    moistureFor: (ChipDelivery) -> List<Double>?,
    supplierIdFor: (String) -> Int?,
    post: suspend (List<ServerReadingChip>) -> retrofit2.Response<okhttp3.ResponseBody>
): WoodchipSendResult {
    val skipped = mutableSetOf<String>()
    val payload = deliveries.filter { it.isFinished && !it.isDeleted }.mapNotNull { delivery ->
        val supplierId = supplierIdFor(delivery.supplier)
        if (supplierId == null) {
            skipped += delivery.supplier
            null
        } else {
            try {
                delivery.toServerDelivery(
                    supplierId, enteredBy, taresFor(delivery),
                    requireNotNull(moistureFor(delivery)) { "Neveljavne teže ali vlaga." }
                )
            } catch (e: IllegalArgumentException) {
                throw ServerSyncException("Dostava ${delivery.number}: ${e.message}", e)
            }
        }
    }
    if (payload.isNotEmpty()) {
        val response = post(payload)
        if (!response.isSuccessful) {
            val detail = response.errorBody()?.string()
                ?.replace(Regex("\\s+"), " ")?.trim()?.take(300).orEmpty()
            throw ServerSyncException(
                "Strežnik je zavrnil podatke (napaka ${response.code()})." +
                    if (detail.isNotEmpty()) " Odgovor strežnika: $detail" else ""
            )
        }
    }
    return WoodchipSendResult(payload.size, skipped)
}

private val deliveryDateFormat = DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm")
    .withResolverStyle(ResolverStyle.STRICT)

/** Pretvori zaključeno dostavo v obliko strežnika. */
internal fun ChipDelivery.toServerDelivery(
    supplierId: Int,
    sentBy: String,
    tares: List<String>,
    moisture: List<Double>
): ServerReadingChip {
    require(isFinished && !isDeleted) { "Dostava ni zaključena ali je izbrisana." }
    fun numbers(values: List<String>): List<Double> {
        require(values.size == 3) { "Manjkajo teže vzorcev." }
        return values.map {
            val value = it.trim().replace(',', '.').toDoubleOrNull()
            require(value != null && value.isFinite()) { "Neveljavna teža vzorca: $it" }
            value
        }
    }
    fun timestamp(value: String): Long = try {
        LocalDateTime.parse(value.trim(), deliveryDateFormat)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    } catch (e: java.time.DateTimeException) {
        throw IllegalArgumentException("Neveljaven datum in ura: $value", e)
    }
    require(moisture.size == 3 && moisture.all { it.isFinite() }) { "Neveljavna vlaga." }
    val serverWeighings = weighings.map { weighing ->
        val gross = weighing.grossKg.trim().replace(',', '.').toDoubleOrNull()
        val tare = weighing.tareKg.trim().replace(',', '.').toDoubleOrNull()
        require(gross != null && tare != null && gross.isFinite() && tare.isFinite() && gross >= tare) {
            "Neveljavne teže tehtanja ${weighing.weighingId}."
        }
        ServerReadingChipWeighing(weighing.weighingId, timestamp(weighing.arrivedAt), gross, tare, gross - tare)
    }
    val totalNet = requireNotNull(netKg) { "Manjka neto teža." }
    require(totalNet.isFinite()) { "Neveljavna neto teža." }
    return ServerReadingChip(
        id = uid, number = number, supplierId = supplierId, plate = plate, netKg = totalNet,
        sampleSet = requireNotNull(sampleSet), wetG = numbers(wetWeights), dryG = numbers(dryWeights),
        tareG = numbers(tares), moisture = moisture, moistureAvg = moisture.average(),
        dryingStartedMs = timestamp(dryingStartedAt), driedMs = timestamp(driedAt),
        status = "FINISHED", createdBy = createdBy, sampledBy = sampledBy, driedBy = driedBy,
        updatedBy = updatedBy, sentBy = sentBy, deletedBy = "", deletedMs = 0,
        updatedMs = timestamp(changes.lastOrNull()?.at ?: driedAt), weighings = serverWeighings
    )
}
