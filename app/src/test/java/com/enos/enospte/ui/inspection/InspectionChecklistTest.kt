package com.enos.enospte.ui.inspection

import com.enos.enospte.data.source.ReferenceInspectionPoint
import org.junit.Assert.assertEquals
import org.junit.Test

class InspectionChecklistTest {
    private val points = listOf(
        ReferenceInspectionPoint("hs_vodi", "Boiler", "Hydraulics", "Pipes", 3, true),
        ReferenceInspectionPoint("single", "Room", null, "Check", 1, true),
        ReferenceInspectionPoint("old", "Room", null, "Old", 0, false),
        ReferenceInspectionPoint("hs_olje", "Boiler", "Hydraulics", "Oil", 2, true),
        ReferenceInspectionPoint("new", "Boiler", null, "New", 4, true)
    )

    @Test
    fun buildsActiveSortedAndGroupedChecklist() {
        val checklist = InspectionChecklist(points)
        assertEquals(4, checklist.pointCount)
        assertEquals(listOf("single", "hs_olje", "new"), checklist.steps.map { it.id })
        assertEquals(listOf("hs_olje", "hs_vodi"), checklist.steps[1].points.map { it.id })
        assertEquals("Boiler", checklist.steps[1].area)
        assertEquals("Hydraulics", checklist.steps[1].component)
    }

    @Test
    fun preservesLegacyAndPointBasedOrderAndAppendsNewSteps() {
        val checklist = InspectionChecklist(points)
        assertEquals(listOf("hs_olje", "single", "new"), checklist.ordered(listOf("hs", "single")).map { it.id })
        val changed = InspectionChecklist(points.filterNot { it.id == "hs_olje" })
        assertEquals(listOf("hs_vodi", "single", "new"),
            changed.ordered(listOf("hs_olje", "hs_vodi", "single")).map { it.id })
    }
}
