package com.enos.enospte.ui.admin

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enos.enospte.data.db.ActivityLogEntity
import com.enos.enospte.data.db.DatabaseProvider
import com.enos.enospte.ui.inspection.InspectionStore
import com.enos.enospte.ui.woodchips.WoodchipStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/** Koliko podatkov je na napravi (za prikaz ob izbiri). */
private data class ResetCounts(
    val readings: Int = 0,
    val unsentReadings: Int = 0,
    val log: Int = 0,
    val deliveries: Int = 0,
    val inspections: Int = 0
)

private suspend fun loadCounts(context: Context): ResetCounts = withContext(Dispatchers.IO) {
    val db = DatabaseProvider.get(context)
    ResetCounts(
        readings = db.readingDao().countAll(),
        unsentReadings = db.readingDao().countUnsent(),
        log = db.activityLogDao().countAll(),
        deliveries = WoodchipStore(context).all().size,
        inspections = InspectionStore(context).all().size
    )
}

/**
 * ADMIN → NASTAVITVE → PONASTAVITEV
 * 1) Izbris izbranih podatkov (nastavitve ostanejo).
 * 2) Popolna ponastavitev aplikacije (kot „Počisti shrambo“ v nastavitvah Androida).
 */
@Composable
fun AdminResetScreen(
    adminUserId: String,
    adminName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var refresh by remember { mutableStateOf(0) }
    var counts by remember { mutableStateOf(ResetCounts()) }
    LaunchedEffect(refresh) { counts = loadCounts(context) }

    var deleteReadings by remember { mutableStateOf(false) }
    var deleteDeliveries by remember { mutableStateOf(false) }
    var deleteInspections by remember { mutableStateOf(false) }
    var deleteLog by remember { mutableStateOf(false) }
    var deleteCache by remember { mutableStateOf(true) }

    var confirmPartial by remember { mutableStateOf(false) }
    var confirmFull by remember { mutableStateOf(0) } // 0 = ne, 1 = prva potrditev, 2 = druga potrditev
    var message by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }

    val anySelected = deleteReadings || deleteDeliveries || deleteInspections || deleteLog || deleteCache

    // ---------------- Potrditev: izbris izbranih podatkov ----------------
    if (confirmPartial) {
        AlertDialog(
            onDismissRequest = { confirmPartial = false },
            title = { Text("Izbrišem izbrane podatke?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Izbrisano bo:")
                    if (deleteReadings) Text("• odčitki števcev (${counts.readings})")
                    if (deleteDeliveries) Text("• dostave sekancev (${counts.deliveries})")
                    if (deleteInspections) Text("• obhodi biomasne kotlovnice (${counts.inspections})")
                    if (deleteLog) Text("• dnevnik dogodkov (${counts.log})")
                    if (deleteCache) Text("• predpomnilnik")
                    if (deleteReadings && counts.unsentReadings > 0) {
                        Text(
                            "POZOR: ${counts.unsentReadings} odčitkov še ni poslanih na strežnik – izgubljeni bodo.",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text("Tega ni mogoče razveljaviti.", fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmPartial = false
                    working = true
                    scope.launch {
                        val done = mutableListOf<String>()
                        withContext(Dispatchers.IO) {
                            val db = DatabaseProvider.get(context)
                            if (deleteReadings) {
                                val n = db.readingDao().countAll()
                                val unsent = db.readingDao().countUnsent()
                                db.readingDao().deleteAll()
                                context.getSharedPreferences("enos_meter_position", Context.MODE_PRIVATE).edit().clear().apply()
                                done += "odčitki števcev ($n" + (if (unsent > 0) ", od tega $unsent neposlanih)" else ")")
                            }
                            if (deleteDeliveries) {
                                val store = WoodchipStore(context)
                                val n = store.all().size
                                store.clearDeliveries()
                                done += "dostave sekancev ($n)"
                            }
                            if (deleteInspections) {
                                val store = InspectionStore(context)
                                val n = store.all().size
                                store.clearAll()
                                done += "obhodi ($n)"
                            }
                            if (deleteLog) {
                                val n = db.activityLogDao().countAll()
                                db.activityLogDao().deleteAll()
                                done += "dnevnik dogodkov ($n)"
                            }
                            if (deleteCache) { context.cacheDir.deleteRecursively(); done += "predpomnilnik" }
                            // Zapis v dnevnik (tudi po izbrisu dnevnika – kot prvi nov vpis).
                            db.activityLogDao().insert(
                                ActivityLogEntity(
                                    id = UUID.randomUUID().toString(),
                                    timestampMs = System.currentTimeMillis(),
                                    userId = adminUserId,
                                    userName = adminName,
                                    type = "DATA_RESET",
                                    message = "Izbrisano: " + done.joinToString(", ")
                                )
                            )
                        }
                        deleteReadings = false; deleteDeliveries = false; deleteInspections = false; deleteLog = false
                        message = "Izbrisano: " + done.joinToString(", ") + "."
                        working = false
                        refresh++
                    }
                }) { Text("IZBRIŠI", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmPartial = false }) { Text("Prekliči") } }
        )
    }

    // ---------------- Potrditev: popolna ponastavitev (dvakrat) ----------------
    if (confirmFull == 1) {
        AlertDialog(
            onDismissRequest = { confirmFull = 0 },
            title = { Text("Popolna ponastavitev aplikacije?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Izbrisani bodo VSI podatki in nastavitve aplikacije na tej napravi – enako kot „Počisti shrambo“ v nastavitvah Androida.")
                    if (counts.unsentReadings > 0) {
                        Text(
                            "POZOR: ${counts.unsentReadings} odčitkov še ni poslanih na strežnik – izgubljeni bodo.",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { confirmFull = 2 }) { Text("Nadaljuj", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmFull = 0 }) { Text("Prekliči") } }
        )
    }
    if (confirmFull == 2) {
        AlertDialog(
            onDismissRequest = { confirmFull = 0 },
            title = { Text("Res ponastavim aplikacijo?") },
            text = { Text("Aplikacija se bo zaprla. Ob naslednjem zagonu bo kot na novo nameščena s privzetim naslovom strežnika. Uporabniki in PIN-i na strežniku ostanejo nespremenjeni. Tega ni mogoče razveljaviti.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmFull = 0
                    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                    // Android izbriše vse podatke aplikacije in jo zapre.
                    if (!am.clearApplicationUserData()) {
                        message = "Ponastavitev ni uspela. Uporabi Nastavitve Androida → Aplikacije → ENOS PTE → Shramba → Počisti shrambo."
                    }
                }) { Text("PONASTAVI", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmFull = 0 }) { Text("Prekliči") } }
        )
    }

    AdminSubmenu(title = "PONASTAVITEV", onBack = onBack) {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------------- 1) Izbris izbranih podatkov ----------------
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("1) Izbriši izbrane podatke", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Izbriše označene podatke na tej napravi. Rutine, vrstni red obhoda, naslov strežnika in teže posod OSTANEJO. Podatkov, uporabnikov in PIN-ov na strežniku to ne briše.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ResetOption(
                        checked = deleteReadings, onChecked = { deleteReadings = it },
                        title = "Odčitki števcev (${counts.readings})",
                        detail = if (counts.unsentReadings > 0) "Od tega ${counts.unsentReadings} še NI poslanih na strežnik!" else "Vsi odčitki so poslani.",
                        warn = counts.unsentReadings > 0
                    )
                    ResetOption(
                        checked = deleteDeliveries, onChecked = { deleteDeliveries = it },
                        title = "Dostave sekancev (${counts.deliveries})",
                        detail = "Vse dostave, vzorčenja in zgodovina. Evidenčna številka nato začne znova pri 1."
                    )
                    ResetOption(
                        checked = deleteInspections, onChecked = { deleteInspections = it },
                        title = "Obhodi biomasne kotlovnice (${counts.inspections})",
                        detail = "Vsi obhodi, tudi nedokončani."
                    )
                    ResetOption(
                        checked = deleteLog, onChecked = { deleteLog = it },
                        title = "Dnevnik dogodkov (${counts.log})",
                        detail = "Zgodovina prijav, vpisov, opozoril in sprememb (Admin → Zgodovina → Števci)."
                    )
                    ResetOption(
                        checked = deleteCache, onChecked = { deleteCache = it },
                        title = "Predpomnilnik",
                        detail = "Začasne datoteke. Varno – ne vsebuje podatkov."
                    )
                    Button(
                        onClick = { confirmPartial = true },
                        enabled = anySelected && !working,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (working) "Brišem …" else "IZBRIŠI IZBRANO") }
                }
            }

            if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.primary)

            // ---------------- 2) Popolna ponastavitev ----------------
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("2) Ponastavi aplikacijo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Izbriše VSE na tej napravi: odčitke, sekance, obhode, dnevnik, prijavo, rutine, naslov strežnika, teže posod in predpomnilnik. Uporabniki in PIN-i na strežniku ostanejo. " +
                            "Enako kot „Počisti shrambo“ v nastavitvah Androida. Aplikacija se zapre; ob naslednjem zagonu je kot na novo nameščena.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { confirmFull = 1 },
                        enabled = !working,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("PONASTAVI APLIKACIJO", color = MaterialTheme.colorScheme.error) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ResetOption(
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    title: String,
    detail: String,
    warn: Boolean = false
) {
    Row(
        Modifier.fillMaxWidth().clickable { onChecked(!checked) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = if (warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
