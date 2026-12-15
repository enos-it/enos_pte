package com.enos.enospte.ui.inspection

import com.enos.enospte.data.source.ReferenceInspectionPoint

data class InspectionPoint(val id: String, val text: String)

data class InspectionStep(
    val id: String,
    val area: String,
    val component: String? = null,
    val points: List<InspectionPoint>
)

class InspectionChecklist(points: List<ReferenceInspectionPoint>) {
    val steps: List<InspectionStep> = run {
        val groups = linkedMapOf<Triple<String, String?, String>, MutableList<ReferenceInspectionPoint>>()
        points.filter { it.active == true }.sortedBy { it.sortOrder }.forEach { point ->
            val key = Triple(point.area!!, point.component, if (point.component == null) point.id!! else "")
            groups.getOrPut(key) { mutableListOf() }.add(point)
        }
        groups.values.map { group ->
            val first = group.first()
            InspectionStep(
                id = first.id!!,
                area = first.area!!,
                component = first.component,
                points = group.map { InspectionPoint(it.id!!, it.text!!) }
            )
        }
    }

    val pointCount: Int get() = steps.sumOf { it.points.size }
    val pointIds: Set<String> get() = steps.flatMap { it.points }.map { it.id }.toSet()

    fun ordered(savedOrder: List<String>): List<InspectionStep> {
        val known = savedOrder.mapNotNull { id ->
            steps.firstOrNull { step ->
                step.id == id || step.points.any { it.id == id } ||
                    (step.component != null && step.points.any { it.id.startsWith("${id}_") })
            }
        }.distinctBy { it.id }
        return known + steps.filter { it !in known }
    }
}
