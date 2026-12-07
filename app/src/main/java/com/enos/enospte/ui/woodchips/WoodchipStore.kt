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
    /** Tare treh posod (g), s katerimi je bilo zaključeno suho tehtanje – kasnejše spremembe tar je ne spremenijo. */
    val containerTares: List<String> = emptyList(),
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

/** Privzete tare praznih posod (g), stanje 03. 12. 2026. */
val DEFAULT_CONTAINER_TARES: Map<Int, String> = mapOf(
    1 to "282", 2 to "280,8", 3 to "281", 4 to "282,4", 5 to "281,6", 6 to "282,7",
    7 to "282", 8 to "282,1", 9 to "283", 10 to "282", 11 to "546,8", 12 to "544,6"
)

data class ChipChange(val at: String, val user: String, val action: String, val details: String = "")

/** Local shared device data; separate from per-user settings and meter database. */
class WoodchipStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("enos_woodchips_v2", Context.MODE_PRIVATE)

    /** PONASTAVITEV: izbriše vse dostave (tudi zgodovino). Teže posod ostanejo. */
    fun clearDeliveries() {
        check(prefs.edit().putString("deliveries", "[]").commit()) { "Brisanje dostav ni uspelo" }
    }

    init {
        migrateNumberFormat()
        snapshotTaresOfFinishedDeliveries()
    }

    /**
     * Enkratna nadgradnja: zaključene dostave brez shranjenih tar dobijo trenutne tare posod,
     * da se jim vlaga ne spremeni, ko admin kasneje spremeni tare.
     */
    private fun snapshotTaresOfFinishedDeliveries() {
        if (prefs.getBoolean("container_tares_snapshot_v1", false)) return
        runCatching {
            val items = all()
            var changed = false
            val updated = items.map { d ->
                val set = d.sampleSet
                if (d.dryingComplete && d.containerTares.size != 3 && set != null) {
                    val tares = (0..2).map { containerTare((set - 1) * 3 + it + 1) }
                    if (tares.all { it.isNotBlank() }) {
                        changed = true
                        d.copy(containerTares = tares)
                    } else d
                } else d
            }
            if (changed) persist(updated)
            prefs.edit().putBoolean("container_tares_snapshot_v1", true).apply()
        }
    }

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
                containerTares = o.optJSONArray("containerTares")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(),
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
                put("containerTares", JSONArray(d.containerTares))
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
     * Evidenčna številka v obliki mesec-leto-zaporedna (npr. 1-27-15).
     * Mesec in leto sta iz današnjega datuma (ob novem mesecu/letu se zamenjata sama).
     * Zaporedna številka se nadaljuje od ZADNJE vnesene dostave (ne od najvišje), zato
     * ročna sprememba velja naprej: 11-26-22 → ročno 11-26-40 → naslednja 11-26-41;
     * ponastavitev (npr. ob začetku kurilne sezone) 1-27-240 → ročno 1-27-1 → naslednja 1-27-2.
     * Izbrisana dostava brez izhodne teže ne zasede številke.
     */
    fun nextNumber(date: LocalDate = LocalDate.now()): String {
        val items = all() // vrstni red = vrstni red vnosa (nove dostave se dodajo na konec)
        val lastReserved = items.lastOrNull(::identifiersReserved)?.let { sequenceOf(it.number) }
        val lastSequence = items.lastOrNull()?.let { sequenceOf(it.number) }
        val next = when {
            lastReserved != null -> lastReserved + 1
            lastSequence != null -> lastSequence // vse dostave izbrisane pred izhodnim tehtanjem
            else -> 1
        }
        return "${date.monthValue}-${date.year % 100}-$next"
    }

    /** Zaporedna številka je vedno zadnji del (velja za staro in novo obliko). */
    private fun sequenceOf(number: String): Int? =
        Regex("^\\d{1,2}-\\d{1,2}-(\\d+)$").matchEntire(number.trim())?.groupValues?.get(1)?.toIntOrNull()

    /**
     * Enkratna nadgradnja: stara oblika leto-mesec-zaporedna (npr. 26-11-22) → mesec-leto-zaporedna (11-26-22).
     * Stara oblika se prepozna po tem, da je prvi del leto (> 12).
     */
    private fun migrateNumberFormat() {
        if (prefs.getBoolean("number_format_month_year_v1", false)) return
        runCatching {
            val old = Regex("^(\\d{2})-(\\d{1,2})-(\\d+)$")
            val at = nowText()
            var changed = false
            val updated = all().map { d ->
                val m = old.matchEntire(d.number.trim())
                val year = m?.groupValues?.get(1)?.toIntOrNull()
                val month = m?.groupValues?.get(2)?.toIntOrNull()
                if (m != null && year != null && month != null && year > 12 && month in 1..12) {
                    changed = true
                    val newNumber = "$month-$year-${m.groupValues[3]}"
                    d.copy(
                        number = newNumber,
                        changes = d.changes + ChipChange(at, "Sistem", "Nova oblika evidenčne številke", "${d.number} → $newNumber")
                    )
                } else d
            }
            if (changed) persist(updated)
            prefs.edit().putBoolean("number_format_month_year_v1", true).apply()
        }
    }

    /** A set stays occupied until the dry-weighing stage releases it (v4). */
    fun occupiedSampleSets(excludingUid: String? = null): Set<Int> =
        all().filter { it.uid != excludingUid && !it.isDeleted && !it.dryingComplete }.mapNotNull { it.sampleSet }.toSet()

    /** Nastavljena tara posode (g); če je admin ni nastavil, privzeta vrednost. */
    fun containerTare(number: Int): String =
        prefs.getString("container_tare_$number", null)?.takeIf { it.isNotBlank() }
            ?: DEFAULT_CONTAINER_TARES[number].orEmpty()

    /** Ponastavi taro posode na privzeto vrednost. */
    fun resetContainerTare(number: Int) {
        check(prefs.edit().remove("container_tare_$number").commit()) { "Shranjevanje tar ni uspelo" }
    }

    /** Tare posod, ki veljajo za dostavo: shranjene ob zaključku ali trenutne nastavitve. */
    fun taresFor(delivery: ChipDelivery): List<String> {
        if (delivery.containerTares.size == 3) return delivery.containerTares
        val set = delivery.sampleSet ?: return emptyList()
        return (0..2).map { containerTare((set - 1) * 3 + it + 1) }
    }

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
        delivery.sampleSet ?: return null
        if (!delivery.dryingComplete || delivery.wetWeights.size != 3) return null
        val tares = taresFor(delivery)
        if (tares.size != 3) return null
        return (0..2).map { index ->
            val tare = tares[index].replace(',', '.').toDoubleOrNull() ?: return null
            val wet = delivery.wetWeights[index].replace(',', '.').toDoubleOrNull() ?: return null
            val dry = delivery.dryWeights[index].replace(',', '.').toDoubleOrNull() ?: return null
            if (tare <= 0.0 || dry <= tare || wet < dry) return null
            100.0 * (wet - dry) / (wet - tare)
        }
    }

    fun knownPlates(): List<String> = all().map { it.plate.trim().uppercase() }.filter { it.isNotEmpty() }.distinct().sorted()

    fun nowText(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
}
