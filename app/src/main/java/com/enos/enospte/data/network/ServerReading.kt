package com.enos.enospte.data.network

import com.google.gson.annotations.SerializedName

/**
 * Odčitek v obliki, kot ga pričakuje strežnik informatikov (POST/GET api/measures).
 * Imena polj morajo ostati enaka kot na strežniku (DatabaseReading v njihovi verziji).
 */
data class ServerReading(
    @SerializedName("id") val id: String,
    @SerializedName("siteId") val siteId: Int,
    @SerializedName("groupId") val groupId: Int,
    @SerializedName("subGroupId") val subGroupId: Int,
    @SerializedName("unitId") val unitId: Int,
    @SerializedName("meterNameId") val meterNameId: Int,
    @SerializedName("value") val value: Double,
    @SerializedName("timestampMs") val timestampMs: Long,
    @SerializedName("enteredBy") val enteredBy: String
)

data class ServerReadingChipWeighing(
    @SerializedName("weighingId") val weighingId: String,
    @SerializedName("arrivedMs") val arrivedMs: Long,
    @SerializedName("grossKg") val grossKg: Double,
    @SerializedName("tareKg") val tareKg: Double,
    @SerializedName("netKg") val netKg: Double,
)

data class ServerReadingChip(
    @SerializedName("id") val id: String,
    @SerializedName("number") val number: String,
    @SerializedName("supplierId") val supplierId: Int,
    @SerializedName("plate") val plate: String,
    @SerializedName("netKg") val netKg: Double,
    @SerializedName("sampleSet") val sampleSet: Int,
    @SerializedName("wetG") val wetG: List<Double>,
    @SerializedName("dryG") val dryG: List<Double>,
    @SerializedName("tareG") val tareG: List<Double>,
    @SerializedName("moisture") val moisture: List<Double>,
    @SerializedName("moistureAvg") val moistureAvg: Double,
    @SerializedName("dryingStartedMs") val dryingStartedMs: Long,
    @SerializedName("driedMs") val driedMs: Long,
    @SerializedName("status") val status: String,
    @SerializedName("createdBy") val createdBy: String,
    @SerializedName("sampledBy") val sampledBy: String,
    @SerializedName("driedBy") val driedBy: String,
    @SerializedName("updatedBy") val updatedBy: String,
    @SerializedName("sentBy") val sentBy: String,
    @SerializedName("deletedBy") val deletedBy: String,
    @SerializedName("deletedMs") val deletedMs: Long,
    @SerializedName("updatedMs") val updatedMs: Long,
    @SerializedName("weighings") val weighings: List<ServerReadingChipWeighing>
)

data class ServerReadingInspectionItem(
    @SerializedName("id") val id: String,
    @SerializedName("pointId") val pointId: String,
    @SerializedName("pointText") val pointText: String,
    @SerializedName("ok") val value: Boolean,
    @SerializedName("comment") val comment: String?,
    @SerializedName("answeredMs") val answeredMs: Long
)

data class ServerReadingInspection(
    @SerializedName("id") val id: String,
    @SerializedName("performedBy") val performedBy: String,
    @SerializedName("startedMs") val startedMs: Long,
    @SerializedName("finishedMs") val finishedMs: Long,
    @SerializedName("okCount") val okCount: Int,
    @SerializedName("failCount") val failCount: Int,
    @SerializedName("status") val status: String,
    @SerializedName("updatedBy") val updatedBy: String,
    @SerializedName("updatedMs") val updatedMs: Long,
    @SerializedName("sentBy") val sentBy: String,
    @SerializedName("deletedBy") val deletedBy: String,
    @SerializedName("deletedMs") val deletedMs: Long,
    @SerializedName("items") val items: List<ServerReadingInspectionItem>,
)
