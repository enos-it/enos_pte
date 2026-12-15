package com.enos.enospte.data.source

import com.enos.enospte.data.model.Meter
import com.google.gson.Gson
import java.util.Locale

data class ReferenceItem(val id: Int?, val name: String?)

data class ReferenceMeter(
    val id: Int?, val code: String?, val reportCode: String?,
    val siteId: Int?, val groupId: Int?, val subGroupId: Int?, val unitId: Int?,
    val meterNameId: Int?, val name: String?, val decimals: Int?, val cumulative: Boolean?
)

data class ReferenceInspectionPoint(
    val id: String?, val area: String?, val component: String?, val text: String?,
    val sortOrder: Int?, val active: Boolean?
)

data class ReferenceData(
    val sites: List<ReferenceItem>?, val groups: List<ReferenceItem>?,
    val subGroups: List<ReferenceItem>?, val units: List<ReferenceItem>?,
    val meterNames: List<ReferenceItem>?, val chipSuppliers: List<ReferenceItem>?,
    val meters: List<ReferenceMeter>?,
    val inspectionPoints: List<ReferenceInspectionPoint>? = null
) {
    fun validate(): ReferenceData {
        fun items(label: String, values: List<ReferenceItem>?): Map<Int, String> {
            require(values != null) { "Manjka šifrant $label." }
            require(values.all { it.id != null && it.id > 0 && it.name != null }) { "Neveljaven šifrant $label." }
            require(values.map { it.id }.distinct().size == values.size) { "Podvojene šifre: $label." }
            return values.associate { it.id!! to it.name!! }
        }
        val siteMap = items("sites", sites)
        val groupMap = items("groups", groups)
        val subGroupMap = items("subGroups", subGroups)
        val unitMap = items("units", units)
        val meterNameMap = items("meterNames", meterNames)
        val suppliers = items("chipSuppliers", chipSuppliers)
        require(siteMap.values.all { it.isNotBlank() } &&
            siteMap.values.map { it.trim().uppercase(Locale.ROOT) }.distinct().size == siteMap.size) {
            "Neveljavna ali podvojena imena lokacij."
        }
        require(suppliers.values.all { it.isNotBlank() } &&
            suppliers.values.map { it.trim().uppercase(Locale.ROOT) }.distinct().size == suppliers.size) {
            "Neveljavna ali podvojena imena dobaviteljev."
        }
        require(!meters.isNullOrEmpty()) { "Manjka šifrant števcev." }
        require(meters.map { it.code }.distinct().size == meters.size &&
            meters.map { it.id }.distinct().size == meters.size) { "Podvojeni števci." }
        meters.forEach {
            require(it.id != null && it.id > 0 && !it.code.isNullOrBlank() &&
                !it.name.isNullOrBlank() && it.decimals != null && it.decimals in 0..9 &&
                it.siteId in siteMap && it.groupId in groupMap &&
                it.subGroupId in subGroupMap && it.unitId in unitMap && it.meterNameId in meterNameMap) {
                "Neveljaven števec ${it.code}; preveri tudi meterNameId."
            }
        }
        inspectionPoints?.let { points ->
            require(points.all {
                !it.id.isNullOrBlank() && !it.area.isNullOrBlank() && !it.text.isNullOrBlank() &&
                    (it.component == null || it.component.isNotBlank()) && it.sortOrder != null && it.active != null
            } && points.map { it.id }.distinct().size == points.size) {
                "Neveljaven šifrant kontrolnih točk obhoda."
            }
        }
        return this
    }

    fun appMeters(): List<Meter> {
        val siteMap = sites!!.associate { it.id!! to it.name!! }
        val groupMap = groups!!.associate { it.id!! to it.name!! }
        val subgroupMap = subGroups!!.associate { it.id!! to it.name!! }
        val unitMap = units!!.associate { it.id!! to it.name!! }
        return meters!!.map {
            Meter(id = it.code!!, reportCode = it.reportCode, site = siteMap.getValue(it.siteId!!),
                group = groupMap.getValue(it.groupId!!), subgroup = subgroupMap.getValue(it.subGroupId!!),
                unit = unitMap.getValue(it.unitId!!), name = it.name!!, decimals = it.decimals!!,
                cumulative = it.cumulative == true)
        }
    }

    fun supplierId(name: String): Int? =
        chipSuppliers!!.firstOrNull { it.name!!.trim().equals(name.trim(), ignoreCase = true) }?.id

    companion object {
        fun parse(json: String): ReferenceData =
            requireNotNull(Gson().fromJson(json, ReferenceData::class.java)) { "Prazen odgovor šifrantov." }.validate()
    }
}
