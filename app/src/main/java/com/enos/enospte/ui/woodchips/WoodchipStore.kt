package com.enos.enospte.ui.woodchips

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/** One truck weighing (one trailer). A delivery can have several weighings. */
data class ChipWeighing(
    val weighingId: String,
    val arrivedAt: String,
    val grossKg: String,
    val tareKg: String = ""
) {
    val netKg: Double? get() {
        val gross = grossKg.replace(',', '.').toDoubleOrNull()
        val tare = tareKg.replace(',', '.').toDoubleOrNull()
        return if (gross != null && tare != null && gross >= tare) gross - tare else null
    }
    val isComplete: Boolean get() = netKg != null
}

data class ChipDelivery(
    val uid: String = UUID.randomUUID().toString(),
    val number: String,
    val supplier: String,
    val plate: String,
    val weighings: List<ChipWeighing>,
    val createdBy: String = "",
    val updatedBy: String = "",
    val sampleSet: Int? = null,
    val wetWeights: List<String> = emptyList(),
    val dryingStartedAt: String = "",
    val sampledBy: String = "",
    val dryWeights: List<String> = emptyList(),
    val driedAt: String = "",
    val driedBy: String = "",
    val changes: List<ChipChange> = emptyList(),
    val deletedAt: String = "",
    val deletedBy: String = ""
) {
    val isDeleted: Boolean get() = deletedAt.isNotBlank()
    val dryingComplete: Boolean get() = sampleSet != null && dryWeights.size == 3 && driedAt.isNotBlank()

    /** Arrival of the first weighing; used for sorting and date filters. */
    val arrivedAt: String get() = weighings.firstOrNull()?.arrivedAt.orEmpty()
    val weighingIdsText: String get() = weighings.joinToString(", ") { it.weighingId }

    /** True while at least one weighing still waits for its exit weight. */
    val weighingPending: Boolean get() = weighings.isEmpty() || weighings.any { !it.isComplete }
    val hasCompleteWeighing: Boolean get() = weighings.any { it.isComplete }

    /** Net mass of all weighings; null until every weighing has its exit weight. */
    val netKg: Double? get() =
        if (weighingPending) null else weighings.sumOf { it.netKg ?: 0.0 }

    /** Net mass of the weighings completed so far (for partial display). */
    val weighedNetKg: Double get() = weighings.sumOf { it.netKg ?: 0.0 }

    /** Delivery moves to history only when drying is done AND every weighing is complete. */
    val isFinished: Boolean get() = dryingComplete && !weighingPending
}

data class ChipChange(val at: String, val user: String, val action: String, val details: String = "")

/** Local shared device data; separate from per-user settings and meter database. */
class WoodchipStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("enos_woodchips_v2", Context.MODE_PRIVATE)

    fun all(): List<ChipDelivery> = runCatching {
        val array = JSONArray(prefs.getString("deliveries", "[]"))
        (0 until array.length()).map { index ->
            val o = array.getJSONObject(index)
            ChipDelivery(
                uid = o.getString("uid"), number = o.getString("number"),
                supplier = o.optString("supplier"), plate = o.optString("plate"),
                weighings = parseWeighings(o),
                createdBy = o.optString("createdBy"), updatedBy = o.optString("updatedBy"),
                sampleSet = o.optInt("sampleSet", 0).takeIf { it in 1..4 },
                wetWeights = o.optJSONArray("wetWeights")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(),
                dryingStartedAt = o.optString("dryingStartedAt"), sampledBy = o.optString("sampledBy"),
                dryWeights = o.optJSONArray("dryWeights")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(),
                driedAt = o.optString("driedAt"), driedBy = o.optString("driedBy"),
                deletedAt = o.optString("deletedAt"), deletedBy = o.optString("deletedBy"),
                changes = o.optJSONArray("changes")?.let { a ->
                    (0 until a.length()).map { i ->
                        val change = a.getJSONObject(i)
                        ChipChange(change.optString("at"), change.optString("user"), change.optString("action"), change.optString("details"))
                    }
                } ?: emptyList()
            )
        }
    }.getOrDefault(emptyList())

    fun save(delivery: ChipDelivery) {
        val items = all().toMutableList()
        val existing = items.indexOfFirst { it.uid == delivery.uid }
        val previous = items.getOrNull(existing)
        val changes = mutableListOf<ChipChange>()
        fun record(action: String, actor: String, details: String = "") {
            changes.add(ChipChange(nowText(), actor.ifBlank { "Neznan uporabnik" }, action, details))
        }
        fun diff(label: String, before: String, after: String): String? =
            if (before != after) "$label: ${before.ifBlank { "—" }} → ${after.ifBlank { "—" }}" else null

        if (previous == null) {
            record("Ustvarjena dostava", delivery.createdBy,
                "Št. ${delivery.number}; dobavitelj ${delivery.supplier}; registracija ${delivery.plate}" +
                    if (delivery.weighings.size > 1) "; tehtanj: ${delivery.weighings.size}" else "")
        } else {
            val fields = listOfNotNull(
                diff("Številka", previous.number, delivery.number),
                diff("Dobavitelj", previous.supplier, delivery.supplier),
                diff("Registracija", previous.plate, delivery.plate)
            ) + weighingDiffs(previous.weighings, delivery.weighings)
            if (fields.isNotEmpty()) record("Spremenjeni podatki dostave", delivery.updatedBy, fields.joinToString("\n"))
            val sampling = listOfNotNull(
                diff("Komplet posod", previous.sampleSet?.toString().orEmpty(), delivery.sampleSet?.toString().orEmpty()),
                diff("Mokre teže (g)", previous.wetWeights.joinToString(", "), delivery.wetWeights.joinToString(", ")),
                diff("Začetek sušenja", previous.dryingStartedAt, delivery.dryingStartedAt)
            )
            if (sampling.isNotEmpty()) record(
                if (previous.sampleSet == null) "Vneseno vzorčenje" else "Popravljeno vzorčenje",
                delivery.sampledBy, sampling.joinToString("\n")
            )
            val drying = listOfNotNull(
                diff("Suhe teže (g)", previous.dryWeights.joinToString(", "), delivery.dryWeights.joinToString(", ")),
                diff("Suho tehtanje", previous.driedAt, delivery.driedAt)
            )
            if (drying.isNotEmpty()) record(
                if (!previous.dryingComplete && delivery.dryingComplete) "Zaključeno suho tehtanje" else "Popravljeno suho tehtanje",
                delivery.driedBy, drying.joinToString("\n")
            )
        }
        require(previous == null || !previous.isDeleted) { "Izbrisane dostave ni dovoljeno spreminjati." }
        require(!numberInUse(delivery.number, delivery.uid)) { "Evidenčna številka že obstaja." }
        require(delivery.weighings.isNotEmpty()) { "Dostava mora imeti vsaj eno tehtanje." }
        val ids = delivery.weighings.map { it.weighingId.trim() }
        require(ids.distinct().size == ids.size) { "ID tehtanja se v dostavi ponovi." }
        ids.forEach { id -> require(!weighingIdInUse(id, delivery.uid)) { "ID tehtanja $id že obstaja." } }
        val updated = delivery.copy(changes = (previous?.changes ?: delivery.changes) + changes)
        if (existing >= 0) items[existing] = updated else items.add(updated)
        persist(items)
    }

    /**
     * A delivery deleted BEFORE any exit weighing stays in the ADMIN audit history,
     * but releases its delivery number for a new entry.
     * Once an exit weight was recorded, the delivery number remains reserved.
     */
    private fun identifiersReserved(delivery: ChipDelivery): Boolean =
        !delivery.isDeleted || delivery.weighings.any { it.tareKg.isNotBlank() }

    /** Per weighing: a deleted delivery keeps only the IDs of exit-weighed trailers reserved. */
    private fun reservedWeighingIds(delivery: ChipDelivery): List<String> =
        delivery.weighings
            .filter { !delivery.isDeleted || it.tareKg.isNotBlank() }
            .map { it.weighingId.trim() }

    fun numberInUse(value: String, excludingUid: String? = null): Boolean =
        all().any { d ->
            d.uid != excludingUid && identifiersReserved(d) &&
                d.number.equals(value.trim(), ignoreCase = true)
        }

    fun weighingIdInUse(value: String, excludingUid: String? = null): Boolean =
        all().any { d -> d.uid != excludingUid && value.trim() in reservedWeighingIds(d) }

    /** Retain deleted records and the complete audit trail in ADMIN. */
    fun softDelete(uid: String, actor: String) {
        val items = all().toMutableList()
        val index = items.indexOfFirst { it.uid == uid }
        require(index >= 0) { "Dostava ne obstaja." }
        val old = items[index]
        if (old.isDeleted) return
        val at = nowText()
        items[index] = old.copy(
            deletedAt = at,
            deletedBy = actor.ifBlank { "Neznan uporabnik" },
            changes = old.changes + ChipChange(at, actor.ifBlank { "Neznan uporabnik" }, "Izbrisana dostava", "Dostava ${old.number} je odstranjena iz strojniškega prikaza.")
        )
        persist(items)
    }

    private fun persist(items: List<ChipDelivery>) {
        val array = JSONArray()
        items.forEach { d ->
            array.put(JSONObject().apply {
                put("uid", d.uid); put("number", d.number)
                put("supplier", d.supplier); put("plate", d.plate)
                put("weighings", JSONArray().apply {
                    d.weighings.forEach { w ->
                        put(JSONObject().apply {
                            put("weighingId", w.weighingId); put("arrivedAt", w.arrivedAt)
                            put("grossKg", w.grossKg); put("tareKg", w.tareKg)
                        })
                    }
                })
                // Legacy single-weighing fields (first weighing) so older app builds can still read the data.
                d.weighings.firstOrNull()?.let { w ->
                    put("weighingId", w.weighingId); put("arrivedAt", w.arrivedAt)
                    put("grossKg", w.grossKg); put("tareKg", w.tareKg)
                }
                put("deletedAt", d.deletedAt); put("deletedBy", d.deletedBy)
                put("createdBy", d.createdBy); put("updatedBy", d.updatedBy)
                if (d.sampleSet != null) put("sampleSet", d.sampleSet)
                put("wetWeights", JSONArray(d.wetWeights)); put("dryingStartedAt", d.dryingStartedAt); put("sampledBy", d.sampledBy)
                put("dryWeights", JSONArray(d.dryWeights)); put("driedAt", d.driedAt); put("driedBy", d.driedBy)
                put("changes", JSONArray().apply {
                    d.changes.forEach { change ->
                        put(JSONObject().apply {
                            put("at", change.at); put("user", change.user); put("action", change.action); put("details", change.details)
                        })
                    }
                })
            })
        }
        check(prefs.edit().putString("deliveries", array.toString()).commit()) { "Shranjevanje dostave ni uspelo" }
    }

    /** Exit-weighed weighings reserve their ID even after deletion. */
    fun nextWeighingId(alsoTaken: Collection<String> = emptyList()): String {
        val stored = all().flatMap(::reservedWeighingIds)
        val highest = (stored + alsoTaken).mapNotNull { it.trim().toIntOrNull() }.maxOrNull() ?: 0
        return (highest + 1).toString()
    }

    private fun parseWeighings(o: JSONObject): List<ChipWeighing> {
        val array = o.optJSONArray("weighings")
        if (array != null && array.length() > 0) {
            return (0 until array.length()).map { i ->
                val w = array.getJSONObject(i)
                ChipWeighing(w.optString("weighingId"), w.optString("arrivedAt"), w.optString("grossKg"), w.optString("tareKg"))
            }
        }
        // Data saved before multi-weighing support: one weighing in flat fields.
        return listOf(ChipWeighing(o.optString("weighingId"), o.optString("arrivedAt"), o.optString("grossKg"), o.optString("tareKg")))
    }

    private fun weighingDiffs(before: List<ChipWeighing>, after: List<ChipWeighing>): List<String> {
        val multiple = before.size > 1 || after.size > 1
        fun label(index: Int, field: String) = if (multiple) "Tehtanje ${index + 1} – $field" else field
        fun change(label: String, old: String, new: String): String? =
            if (old != new) "$label: ${old.ifBlank { "—" }} → ${new.ifBlank { "—" }}" else null
        val result = mutableListOf<String>()
        for (i in 0 until maxOf(before.size, after.size)) {
            val b = before.getOrNull(i)
            val a = after.getOrNull(i)
            when {
                b == null && a != null -> result.add("Dodano tehtanje ${i + 1}: ID ${a.weighingId}; vhodna ${a.grossKg.ifBlank { "—" }} kg")
                a == null && b != null -> result.add("Odstranjeno tehtanje ${i + 1}: ID ${b.weighingId}; vhodna ${b.grossKg.ifBlank { "—" }} kg; izhodna ${b.tareKg.ifBlank { "—" }} kg")
                a != null && b != null -> result.addAll(listOfNotNull(
                    change(label(i, "ID tehtanja"), b.weighingId, a.weighingId),
                    change(label(i, "Prihod"), b.arrivedAt, a.arrivedAt),
                    change(label(i, "Vhodna teža (kg)"), b.grossKg, a.grossKg),
                    change(label(i, "Izhodna teža (kg)"), b.tareKg, a.tareKg)
                ))
            }
        }
        return result
    }

    /**
     * Keep the month/year of the last recorded delivery (including manual changes).
     * A deleted, not-yet-exit-weighed delivery doesn't take up a sequence number.
     * Don't fill gaps behind later still-reserved deliveries.
     */
    fun nextNumber(date: LocalDate = LocalDate.now()): String {
        val items = all()
        val pattern = Regex("^(\\d{2})-(\\d{1,2})-(\\d+)$")
        val lastParts = items.lastOrNull()?.number?.let { pattern.matchEntire(it.trim()) }
        val year = lastParts?.groupValues?.get(1)?.toIntOrNull() ?: date.year % 100
        val month = lastParts?.groupValues?.get(2)?.toIntOrNull() ?: date.monthValue
        val lastSequence = lastParts?.groupValues?.get(3)?.toIntOrNull() ?: 1
        val highestReserved = items.asSequence()
            .filter(::identifiersReserved)
            .mapNotNull { pattern.matchEntire(it.number.trim()) }
            .filter { it.groupValues[1].toInt() == year && it.groupValues[2].toInt() == month }
            .map { it.groupValues[3].toInt() }
            .maxOrNull()
        val next = when {
            highestReserved != null -> highestReserved + 1
            lastParts != null -> lastSequence // all entries in this month are deleted before exit weighing
            else -> 1
        }
        return "$year-$month-$next"
    }

    /** A set stays occupied until the dry-weighing stage releases it (v4). */
    fun occupiedSampleSets(excludingUid: String? = null): Set<Int> =
        all().filter { it.uid != excludingUid && !it.isDeleted && !it.dryingComplete }.mapNotNull { it.sampleSet }.toSet()

    /** Measured empty-container mass in grams. Missing tare is never silently assumed. */
    fun containerTare(number: Int): String = prefs.getString("container_tare_$number", "").orEmpty()

    fun saveContainerTares(values: Map<Int, String>) {
        val editor = prefs.edit()
        values.forEach { (number, value) ->
            require(number in 1..12)
            val mass = value.replace(',', '.').toDoubleOrNull()
            require(mass != null && mass > 0.0) { "Vnesi pravilno taro posode $number." }
            editor.putString("container_tare_$number", value.trim())
        }
        check(editor.commit()) { "Shranjevanje tar ni uspelo" }
    }

    fun moisture(delivery: ChipDelivery): List<Double>? {
        val set = delivery.sampleSet ?: return null
        if (!delivery.dryingComplete || delivery.wetWeights.size != 3) return null
        return (0..2).map { index ->
            val number = (set - 1) * 3 + index + 1
            val tare = containerTare(number).replace(',', '.').toDoubleOrNull() ?: return null
            val wet = delivery.wetWeights[index].replace(',', '.').toDoubleOrNull() ?: return null
            val dry = delivery.dryWeights[index].replace(',', '.').toDoubleOrNull() ?: return null
            if (tare <= 0.0 || dry <= tare || wet < dry) return null
            100.0 * (wet - dry) / (wet - tare)
        }
    }

    fun knownPlates(): List<String> = all().map { it.plate.trim().uppercase() }.filter { it.isNotEmpty() }.distinct().sorted()

    fun nowText(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
}
