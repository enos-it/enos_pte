package com.enos.enospte.ui.inspection

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

/** Odgovor na eno kontrolno točko. Besedilo točke se shrani zraven (zgodovina ostane pravilna). */
data class InspectionAnswer(
    val pointId: String,
    val text: String,
    val ok: Boolean,
    val comment: String = "",
    val atMs: Long
)

/** En obhod biomasne kotlovnice – vedno vezan na enega uporabnika. */
data class Inspection(
    val uid: String = UUID.randomUUID().toString(),
    val userId: String,
    val user: String,
    val startedMs: Long,
    val finishedMs: Long? = null,
    val updatedMs: Long = startedMs,
    val answers: List<InspectionAnswer> = emptyList(),
    /** Za kasnejše pošiljanje v SQL; poslanega obhoda uporabnik ne more več popravljati. */
    val sentAtMs: Long? = null,
    /** Kdo je obhod nazadnje spremenil, če to ni bil izvajalec (npr. admin). */
    val updatedBy: String = "",
    /** Izbris uporabnika (obhod ostane viden adminu). */
    val deletedMs: Long? = null,
    val deletedBy: String = ""
) {
    val isDeleted: Boolean get() = deletedMs != null
    val isFinished: Boolean get() = finishedMs != null
    val isSent: Boolean get() = sentAtMs != null
    val answeredCount: Int get() = answers.size
    val failedAnswers: List<InspectionAnswer> get() = answers.filter { !it.ok }
    fun answer(pointId: String): InspectionAnswer? = answers.firstOrNull { it.pointId == pointId }
    /** Izvajalec lahko ureja in briše do pošiljanja; admin vedno. */
    fun canEdit(userId: String?, isAdmin: Boolean = false): Boolean =
        !isDeleted && (isAdmin || (!isSent && userId != null && userId == this.userId))
}

private val ZONE: ZoneId = ZoneId.of("Europe/Ljubljana")
private val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
private val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun formatDateTime(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZONE).format(DATE_TIME)
fun formatTime(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZONE).format(TIME)

internal fun markUnchangedInspectionsSent(
    current: List<Inspection>, sent: List<Inspection>, sentAtMs: Long
): List<Inspection> {
    val snapshots = sent.associateBy { it.uid }
    return current.map { inspection ->
        if (snapshots[inspection.uid] == inspection) inspection.copy(sentAtMs = sentAtMs) else inspection
    }
}

/** Lokalna shramba obhodov (na napravi) in vrstnega reda obhoda po uporabnikih. */
class InspectionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("enos_inspections_v1", Context.MODE_PRIVATE)

    fun all(): List<Inspection> = runCatching {
        val array = JSONArray(prefs.getString("inspections", "[]"))
        (0 until array.length()).map { index ->
            val o = array.getJSONObject(index)
            Inspection(
                uid = o.getString("uid"),
                userId = o.optString("userId"),
                user = o.optString("user"),
                startedMs = o.getLong("startedMs"),
                finishedMs = if (o.has("finishedMs")) o.getLong("finishedMs") else null,
                updatedMs = o.optLong("updatedMs", o.getLong("startedMs")),
                sentAtMs = if (o.has("sentAtMs")) o.getLong("sentAtMs") else null,
                updatedBy = o.optString("updatedBy"),
                deletedMs = if (o.has("deletedMs")) o.getLong("deletedMs") else null,
                deletedBy = o.optString("deletedBy"),
                answers = o.optJSONArray("answers")?.let { a ->
                    (0 until a.length()).map { i ->
                        val x = a.getJSONObject(i)
                        InspectionAnswer(
                            pointId = x.getString("pointId"),
                            text = x.optString("text"),
                            ok = x.getBoolean("ok"),
                            comment = x.optString("comment"),
                            atMs = x.optLong("atMs")
                        )
                    }
                } ?: emptyList()
            )
        }
    }.getOrDefault(emptyList())

    private fun persist(items: List<Inspection>) {
        val array = JSONArray()
        items.forEach { i ->
            array.put(JSONObject().apply {
                put("uid", i.uid); put("userId", i.userId); put("user", i.user)
                put("startedMs", i.startedMs); put("updatedMs", i.updatedMs)
                i.finishedMs?.let { put("finishedMs", it) }
                i.sentAtMs?.let { put("sentAtMs", it) }
                put("updatedBy", i.updatedBy)
                i.deletedMs?.let { put("deletedMs", it) }
                put("deletedBy", i.deletedBy)
                put("answers", JSONArray().apply {
                    i.answers.forEach { a ->
                        put(JSONObject().apply {
                            put("pointId", a.pointId); put("text", a.text); put("ok", a.ok)
                            put("comment", a.comment); put("atMs", a.atMs)
                        })
                    }
                })
            })
        }
        check(prefs.edit().putString("inspections", array.toString()).commit()) { "Shranjevanje obhoda ni uspelo" }
    }

    fun get(uid: String): Inspection? = all().firstOrNull { it.uid == uid }

    /** Označi samo obhode, ki se med pošiljanjem niso spremenili. */
    fun markSent(sent: List<Inspection>, sentAtMs: Long) {
        val items = all()
        val updated = markUnchangedInspectionsSent(items, sent, sentAtMs)
        if (updated != items) persist(updated)
    }

    /** PONASTAVITEV: izbriše vse obhode. Vrstni redi obhoda uporabnikov ostanejo. */
    fun clearAll() {
        persist(emptyList())
    }

    /** Nedokončan obhod uporabnika (če obstaja) – za nadaljevanje. */
    fun openFor(userId: String): Inspection? = all().lastOrNull { it.userId == userId && !it.isFinished && !it.isDeleted }

    /** Zadnji zaključen obhod danes (kdorkoli) – za opozorilo pred novim obhodom. */
    fun finishedToday(now: Long = System.currentTimeMillis()): Inspection? {
        val today = Instant.ofEpochMilli(now).atZone(ZONE).toLocalDate()
        return all().lastOrNull { it.isFinished && !it.isDeleted && localDate(it.startedMs) == today }
    }

    private fun localDate(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZONE).toLocalDate()

    fun start(userId: String, user: String): Inspection {
        val now = System.currentTimeMillis()
        val inspection = Inspection(userId = userId, user = user, startedMs = now)
        persist(all() + inspection)
        return inspection
    }

    /**
     * Sprememba obhoda. [editor] = kdo spreminja; [isAdmin] lahko spremeni tudi poslan obhod
     * (takrat postane spet neposlan, da se ob pošiljanju posodobi).
     */
    private fun update(uid: String, editor: String, isAdmin: Boolean, change: (Inspection) -> Inspection): Inspection? {
        val items = all().toMutableList()
        val index = items.indexOfFirst { it.uid == uid }
        if (index < 0) return null
        val old = items[index]
        if (old.isDeleted || (old.isSent && !isAdmin)) return old
        val changed = change(old)
        val updated = changed.copy(
            updatedMs = System.currentTimeMillis(),
            updatedBy = if (editor.isNotBlank() && editor != old.user) editor else changed.updatedBy,
            sentAtMs = if (changed.answers != old.answers) null else changed.sentAtMs
        )
        items[index] = updated
        persist(items)
        return updated
    }

    /** ✔ / ✖ za točko. Pri ✔ se komentar pobriše, pri ✖ ostane, če je že bil vpisan. */
    fun setAnswer(uid: String, pointId: String, text: String, ok: Boolean, editor: String, isAdmin: Boolean): Inspection? = update(uid, editor, isAdmin) { i ->
        val now = System.currentTimeMillis()
        val previous = i.answer(pointId)
        val answer = InspectionAnswer(
            pointId = pointId,
            text = text,
            ok = ok,
            comment = if (ok) "" else previous?.comment.orEmpty(),
            atMs = now
        )
        i.copy(answers = i.answers.filter { it.pointId != pointId } + answer)
    }

    fun setComment(uid: String, pointId: String, comment: String, editor: String, isAdmin: Boolean): Inspection? = update(uid, editor, isAdmin) { i ->
        i.copy(answers = i.answers.map { if (it.pointId == pointId && !it.ok) it.copy(comment = comment) else it })
    }

    fun finish(uid: String, editor: String): Inspection? = update(uid, editor, false) { i ->
        if (i.isFinished) i else i.copy(finishedMs = System.currentTimeMillis())
    }

    /** Zavrže nedokončan obhod (dokončno). */
    fun discard(uid: String) {
        val items = all()
        if (items.any { it.uid == uid && !it.isFinished }) persist(items.filter { it.uid != uid })
    }

    /** Izvajalec izbriše svoj (neposlan) obhod – skrije se, admin ga še vidi. */
    fun softDelete(uid: String, user: String) {
        val items = all().toMutableList()
        val index = items.indexOfFirst { it.uid == uid }
        if (index < 0 || items[index].isSent) return
        items[index] = items[index].copy(deletedMs = System.currentTimeMillis(), deletedBy = user)
        persist(items)
    }

    /** Admin: dokončen izbris kateregakoli obhoda. */
    fun deletePermanently(uid: String) {
        persist(all().filter { it.uid != uid })
    }

    /** Admin: obnovi obhod, ki ga je uporabnik izbrisal. */
    fun restore(uid: String) {
        val items = all().toMutableList()
        val index = items.indexOfFirst { it.uid == uid }
        if (index < 0) return
        items[index] = items[index].copy(deletedMs = null, deletedBy = "")
        persist(items)
    }

    // ---------------- Vrstni red obhoda (en na uporabnika) ----------------

    fun savedOrder(userId: String): List<String> =
        prefs.getString("order_$userId", null)?.split(',')?.filter { it.isNotBlank() } ?: emptyList()

    fun orderedSteps(userId: String, checklist: InspectionChecklist): List<InspectionStep> = checklist.ordered(savedOrder(userId))

    fun hasCustomOrder(userId: String): Boolean = savedOrder(userId).isNotEmpty()

    fun saveOrder(userId: String, stepIds: List<String>) {
        prefs.edit().putString("order_$userId", stepIds.joinToString(",")).apply()
    }

    fun resetOrder(userId: String) {
        prefs.edit().remove("order_$userId").apply()
    }
}
