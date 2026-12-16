package com.enos.enospte.data.repository

import com.enos.enospte.data.network.ReadingApiService
import com.enos.enospte.ui.inspection.Inspection
import com.enos.enospte.ui.inspection.InspectionAnswer
import com.enos.enospte.ui.inspection.markUnchangedInspectionsSent
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import retrofit2.http.POST

class InspectionRepositoryTest {
    private val inspection = Inspection(
        uid = "inspection-1", userId = "user-1", user = "Ana", startedMs = 100L,
        finishedMs = 200L, updatedMs = 210L, updatedBy = "Admin",
        answers = listOf(
            InspectionAnswer("ks_shema", "Shema", true, atMs = 120L),
            InspectionAnswer("hs_olje", "Hidravlika - olje", false, "Preveri", 150L)
        )
    )

    @Test
    fun mapsInspectionAndUsesStableStringPointIds() {
        val result = inspection.toServerInspection("Boris")
        val json = Gson().toJsonTree(result).asJsonObject
        assertEquals("inspection-1", result.id)
        assertEquals("Ana", result.performedBy)
        assertEquals("Boris", result.sentBy)
        assertEquals("Admin", result.updatedBy)
        assertEquals(210L, result.updatedMs)
        assertEquals(1, result.okCount)
        assertEquals(1, result.failCount)
        assertEquals("FINISHED", result.status)
        assertEquals("ks_shema", json.getAsJsonArray("items")[0].asJsonObject.get("pointId").asString)
        assertTrue(json.getAsJsonArray("items")[0].asJsonObject.get("ok").asBoolean)
        assertEquals("Preveri", result.items[1].comment)
        assertEquals(150L, result.items[1].answeredMs)
        assertEquals(result.items.map { it.id }, inspection.toServerInspection("Boris").items.map { it.id })
        assertFalse(result.items[0].id == result.items[1].id)
        assertEquals("/api/inspections", ReadingApiService::class.java.declaredMethods
            .first { it.name == "postInspections" }.getAnnotation(POST::class.java)?.value)
    }

    @Test
    fun sendsOnlyUnsentFinishedAndNonDeletedInspections() = runBlocking {
        var posted = emptyList<String>()
        val result = sendFinishedInspections(
            listOf(inspection, inspection.copy(uid = "sent", sentAtMs = 300),
                inspection.copy(uid = "open", finishedMs = null),
                inspection.copy(uid = "deleted", deletedMs = 300)),
            "Boris"
        ) { payload ->
            posted = payload.map { it.id }
            Response.success(ResponseBody.create(null, "ok"))
        }
        assertEquals(listOf("inspection-1"), posted)
        assertEquals(listOf(inspection), result)
    }

    @Test
    fun skipsEmptyPayloadAndSurfacesServerRejection() = runBlocking {
        var posted = false
        assertTrue(sendFinishedInspections(listOf(inspection.copy(sentAtMs = 300)), "Boris") {
            posted = true
            Response.success(ResponseBody.create(null, "ok"))
        }.isEmpty())
        assertFalse(posted)
        val error = assertThrows(ServerSyncException::class.java) {
            runBlocking {
                sendFinishedInspections(listOf(inspection), "Boris") {
                    Response.error(400, ResponseBody.create(null, "Invalid inspection"))
                }
            }
        }
        assertTrue(error.message.orEmpty().contains("400"))
        assertTrue(error.message.orEmpty().contains("Invalid inspection"))
    }

    @Test
    fun marksOnlySnapshotsThatDidNotChangeDuringSend() {
        val modified = inspection.copy(uid = "modified")
        val changed = modified.copy(updatedMs = 220L)
        val result = markUnchangedInspectionsSent(
            listOf(inspection, changed, inspection.copy(uid = "new")),
            listOf(inspection, modified), 300L
        )
        assertEquals(300L, result[0].sentAtMs)
        assertNull(result[1].sentAtMs)
        assertNull(result[2].sentAtMs)
    }
}
