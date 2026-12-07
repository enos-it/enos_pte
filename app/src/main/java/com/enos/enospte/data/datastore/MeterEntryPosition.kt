package com.enos.enospte.data.datastore

import android.content.Context
import java.time.LocalDate

/** Kje je uporabnik ostal pri popisu (lokacija + števec) – velja samo za današnji dan. */
data class MeterEntryResume(val site: String, val meterId: String)

class MeterEntryPosition(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("enos_meter_position", Context.MODE_PRIVATE)

    fun load(userId: String, today: LocalDate = LocalDate.now()): MeterEntryResume? {
        val raw = prefs.getString("pos_$userId", null) ?: return null
        val parts = raw.split('|')
        if (parts.size != 3 || parts[0] != today.toString()) return null
        return MeterEntryResume(site = parts[1], meterId = parts[2])
    }

    fun save(userId: String, site: String, meterId: String, today: LocalDate = LocalDate.now()) {
        prefs.edit().putString("pos_$userId", "$today|$site|$meterId").apply()
    }
}
