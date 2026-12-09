package com.enos.enospte.data.repository

import com.enos.enospte.data.network.ReadingApiService
import com.enos.enospte.data.network.ServerCodes
import com.enos.enospte.ui.woodchips.ChipChange
import com.enos.enospte.ui.woodchips.ChipDelivery
import com.enos.enospte.ui.woodchips.ChipWeighing
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.POST
import retrofit2.Response
import java.time.LocalDateTime
import java.time.ZoneId

class WoodchipRepositoryTest {
    private val delivery = ChipDelivery(
        uid = "delivery-1", number = "12-26-1", supplier = "GAJ LES", plate = "KR-AB-123",
        weighings = listOf(
            ChipWeighing("1", "08.12.2026 10:00", "20000,5", "10000,25"),
            ChipWeighing("2", "08.12.2026 11:00", "22000", "12000")
        ),
        createdBy = "A", updatedBy = "B", sampleSet = 1,
        wetWeights = listOf("500,5", "510", "520"), dryingStartedAt = "08.12.2026 12:00",
        sampledBy = "C", dryWeights = listOf("400", "410", "420"),
        driedAt = "09.12.2026 12:00", driedBy = "D",
        changes = listOf(ChipChange("09.12.2026 13:15", "B", "Popravek"))
    )
    private val tares = listOf("280", "281", "282")
    private val moisture = listOf(45.0, 44.0, 43.0)

    @Test
    fun mapsDeliveryAndPreservesDecimalWeights() {
        val result = delivery.toServerDelivery(1, "E", tares, moisture)
        assertEquals("delivery-1", result.id)
        assertEquals(1, result.supplierId)
        assertEquals(20000.25, result.netKg, 0.00001)
        assertEquals(20000.5, result.weighings[0].grossKg, 0.00001)
        assertEquals(10000.25, result.weighings[0].netKg, 0.00001)
        assertEquals(listOf(500.5, 510.0, 520.0), result.wetG)
        assertEquals(listOf(280.0, 281.0, 282.0), result.tareG)
        assertEquals(moisture, result.moisture)
        assertEquals(44.0, result.moistureAvg, 0.0)
        assertEquals("FINISHED", result.status)
        assertEquals("E", result.sentBy)
        assertEquals(0L, result.deletedMs)
        val updated = LocalDateTime.of(2026, 12, 9, 13, 15)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals(updated, result.updatedMs)
        val json = Gson().toJsonTree(result).asJsonObject
        assertEquals(2, json.getAsJsonArray("weighings").size())
        assertEquals(1, json.get("supplierId").asInt)
        assertEquals(20000.25, json.get("netKg").asDouble, 0.0)
    }

    @Test
    fun supplierCodesAndEndpointMatchContract() {
        assertEquals(1, ServerCodes.supplierId("GAJ LES"))
        assertEquals(2, ServerCodes.supplierId("ERŽEN"))
        assertEquals(3, ServerCodes.supplierId("MEGALES"))
        assertEquals(4, ServerCodes.supplierId("TISA"))
        assertNull(ServerCodes.supplierId("Neznan"))
        val method = ReadingApiService::class.java.declaredMethods.first { it.name == "postWoodchipDeliveries" }
        assertEquals("api/chip/deliveries", method.getAnnotation(POST::class.java)?.value)
    }

    @Test
    fun rejectsInvalidOrUnfinishedDeliveries() {
        assertThrows(IllegalArgumentException::class.java) {
            delivery.copy(driedAt = "").toServerDelivery(1, "E", tares, moisture)
        }
        assertThrows(IllegalArgumentException::class.java) {
            delivery.copy(deletedAt = "09.12.2026 14:00").toServerDelivery(1, "E", tares, moisture)
        }
        val error = assertThrows(IllegalArgumentException::class.java) {
            delivery.copy(dryingStartedAt = "napačen datum").toServerDelivery(1, "E", tares, moisture)
        }
        assertTrue(error.message.orEmpty().contains("datum"))
        assertThrows(IllegalArgumentException::class.java) {
            delivery.toServerDelivery(1, "E", listOf("280"), moisture)
        }
    }

    @Test
    fun sendsOnlyKnownFinishedDeliveriesAndReportsSkippedSuppliers() = runBlocking {
        var postedIds = emptyList<String>()
        val result = sendFinishedDeliveries(
            listOf(
                delivery,
                delivery.copy(uid = "unknown", supplier = "Neznan"),
                delivery.copy(uid = "unfinished", driedAt = ""),
                delivery.copy(uid = "deleted", deletedAt = "09.12.2026 14:00")
            ),
            "E", { tares }, { moisture }
        ) { payload ->
            postedIds = payload.map { it.id }
            Response.success(ResponseBody.create(null, "ok"))
        }
        assertEquals(listOf("delivery-1"), postedIds)
        assertEquals(1, result.sent)
        assertEquals(setOf("Neznan"), result.skippedSuppliers)
    }

    @Test
    fun surfacesServerRejectionAndDoesNotPostEmptyPayload() = runBlocking {
        var posted = false
        val empty = sendFinishedDeliveries(listOf(delivery.copy(supplier = "Neznan")), "E", { tares }, { moisture }) {
            posted = true
            Response.success(ResponseBody.create(null, "ok"))
        }
        assertEquals(0, empty.sent)
        assertTrue(!posted)
        val error = assertThrows(ServerSyncException::class.java) {
            runBlocking {
                sendFinishedDeliveries(listOf(delivery), "E", { tares }, { moisture }) {
                    Response.error(400, ResponseBody.create(null, "Invalid delivery"))
                }
            }
        }
        assertTrue(error.message.orEmpty().contains("400"))
        assertTrue(error.message.orEmpty().contains("Invalid delivery"))
    }
}
