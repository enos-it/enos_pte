package com.enos.enospte.data.source

import com.enos.enospte.data.network.ReadingApiService
import com.enos.enospte.data.db.ReadingEntity
import com.enos.enospte.data.repository.toServerReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.http.GET

class ReferenceDataTest {
    private val json = """
        {
          "sites":[{"id":2,"name":"BELA"}],
          "groups":[{"id":3,"name":"GLAVNI"}],
          "subGroups":[{"id":14,"name":"TOPLOTA"}],
          "units":[{"id":7,"name":"MWh"}],
          "meterNames":[{"id":42,"name":"Naziv meritve"}],
          "chipSuppliers":[{"id":27,"name":"Dobavitelj"}],
          "meters":[{"id":99,"code":"bela_glavni_toplota","reportCode":"ST-043",
            "siteId":2,"groupId":3,"subGroupId":14,"unitId":7,"meterNameId":42,
            "name":"Toplotni števec","decimals":1,"cumulative":true}]
        }
    """.trimIndent()

    @Test
    fun mapsCodesNamesAndSuppliersFromServer() {
        val data = ReferenceData.parse(json)
        val meter = data.appMeters().single()
        assertEquals("bela_glavni_toplota", meter.id)
        assertEquals("Toplotni števec", meter.name)
        assertEquals("BELA", meter.site)
        assertEquals("GLAVNI", meter.group)
        assertEquals("TOPLOTA", meter.subgroup)
        assertEquals("MWh", meter.unit)
        assertEquals(42, data.meters!!.single().meterNameId)
        val reading = ReadingEntity(
            id = "reading", meterId = meter.id, value = 12.5,
            timestampMs = 100L, enteredBy = "user"
        ).toServerReading(data.meters.single())!!
        assertEquals(42, reading.meterNameId)
        assertEquals(14, reading.subGroupId)
        assertEquals(7, reading.unitId)
        assertEquals(27, data.supplierId("  dobavitelj "))
        assertNull(data.supplierId("Neznan"))
        assertEquals("api/reference-data",
            ReadingApiService::class.java.getDeclaredMethod("getReferenceData",
                kotlin.coroutines.Continuation::class.java).getAnnotation(GET::class.java)?.value)
    }

    @Test
    fun rejectsMissingOrInvalidReferences() {
        assertThrows(IllegalArgumentException::class.java) {
            ReferenceData.parse(json.replace("\"meterNameId\":42,", ""))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ReferenceData.parse(json.replace("\"unitId\":7", "\"unitId\":8"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ReferenceData.parse(json.replace("\"chipSuppliers\":[{\"id\":27,\"name\":\"Dobavitelj\"}]",
                "\"chipSuppliers\":[{\"id\":27,\"name\":\"A\"},{\"id\":28,\"name\":\"a\"}]"))
        }
    }

    @Test
    fun nullableCumulativeIsNotCumulativeAndEmptySuppliersAreAllowed() {
        val data = ReferenceData.parse(json.replace("\"cumulative\":true", "\"cumulative\":null")
            .replace("\"chipSuppliers\":[{\"id\":27,\"name\":\"Dobavitelj\"}]", "\"chipSuppliers\":[]"))
        assertFalse(data.appMeters().single().cumulative)
        assertNull(data.supplierId("Dobavitelj"))
    }

    @Test
    fun parsesAndValidatesInspectionPoints() {
        val point = """{"id":"ks_shema","area":"Soba","component":null,"text":"Shema","sortOrder":1,"active":true}"""
        val withPoints = json.replace("\"sites\":", "\"inspectionPoints\":[$point], \"sites\":")
        val parsed = ReferenceData.parse(withPoints).inspectionPoints!!.single()
        assertEquals("ks_shema", parsed.id)
        assertEquals("Shema", parsed.text)
        assertEquals(true, parsed.active)
        assertThrows(IllegalArgumentException::class.java) {
            ReferenceData.parse(withPoints.replace("[$point]", "[$point,$point]"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ReferenceData.parse(withPoints.replace("\"sortOrder\":1,", ""))
        }
    }
}
