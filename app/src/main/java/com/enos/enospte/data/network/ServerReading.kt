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
