package com.enos.enospte.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enos.enospte.ui.woodchips.ChipDelivery
import com.enos.enospte.ui.woodchips.WoodchipStore
import com.enos.enospte.ui.theme.EnosBackground
import java.text.SimpleDateFormat
import java.util.Locale

private val sl = Locale.forLanguageTag("sl-SI")
private fun number(value: Double?, decimals: Int = 2): String = value?.let { String.format(sl, "%1$.${decimals}f", it) } ?: "—"
private fun moisture(store: WoodchipStore, d: ChipDelivery): Double? = store.moisture(d)?.average()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminWoodchipsScreen(store: WoodchipStore, onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var supplier by remember { mutableStateOf("Vsi") }
    var status by remember { mutableStateOf("Vse") }
    var sort by remember { mutableStateOf("Datum ↓") }
    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf("") }
    val all = remember { store.all() }
    val suppliers = remember(all) { all.map { it.supplier }.distinct().sorted() }
    // SimpleDateFormat deluje tudi na Android API 24 (brez dodatne konfiguracije Gradle).
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", sl).apply { isLenient = false } }
    val keyFormat = remember { SimpleDateFormat("yyyy-MM-dd", sl) }
    // Filter datuma uporablja le dan, razvrščanje pa tudi uro in minuto.
    fun dateMillis(d: ChipDelivery): Long = runCatching {
        dateFormat.parse(d.arrivedAt.trim())?.time ?: Long.MIN_VALUE
    }.getOrDefault(Long.MIN_VALUE)
    fun dateKey(d: ChipDelivery): String = runCatching {
        dateFormat.parse(d.arrivedAt.trim())?.let { keyFormat.format(it) } ?: ""
    }.getOrDefault("")
    fun deliverySequence(d: ChipDelivery): Int = d.number.substringAfterLast('-').toIntOrNull() ?: 0
    val filtered = all.filter { d ->
        val q = search.trim()
        (q.isEmpty() || (listOf(d.number, d.supplier, d.plate) + d.weighings.map { it.weighingId }).any { it.contains(q, true) }) &&
        (supplier == "Vsi" || d.supplier == supplier) &&
        (status == "Vse" || when(status) { "Izbrisane" -> d.isDeleted; "Zaključene" -> d.isFinished && !d.isDeleted; else -> !d.isFinished && !d.isDeleted }) &&
        (fromDate.isBlank() || dateKey(d) >= fromDate.trim()) &&
        (toDate.isBlank() || dateKey(d) <= toDate.trim())
    }.let { items -> when(sort) {
        "Datum ↑" -> items.sortedWith(compareBy<ChipDelivery> { dateMillis(it) }.thenBy { deliverySequence(it) })
        "Neto ↑" -> items.sortedBy { it.netKg ?: Double.MAX_VALUE }
        "Neto ↓" -> items.sortedByDescending { it.netKg ?: -1.0 }
        "Vlaga ↑" -> items.sortedBy { moisture(store, it) ?: Double.MAX_VALUE }
        "Vlaga ↓" -> items.sortedByDescending { moisture(store, it) ?: -1.0 }
        "Dobavitelj" -> items.sortedBy { it.supplier }
        else -> items.sortedWith(compareByDescending<ChipDelivery> { dateMillis(it) }.thenByDescending { deliverySequence(it) })
    } }
    EnosBackground {
        Scaffold(topBar = { TopAppBar(title = { Text("ADMIN · SEKANCI") }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Nazaj") }
        }) }, containerColor = androidx.compose.ui.graphics.Color.Transparent) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("ZGODOVINA") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("STATISTIKA") })
                }
                if (tab == 0) {
                    OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Išči št., dobavitelja, registracijo, ID") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Choice("Dobavitelj", supplier, listOf("Vsi") + suppliers) { supplier = it }
                    Choice("Status", status, listOf("Vse", "Aktivne", "Zaključene", "Izbrisane")) { status = it }
                    Choice("Razvrsti", sort, listOf("Datum ↓", "Datum ↑", "Neto ↑", "Neto ↓", "Vlaga ↑", "Vlaga ↓", "Dobavitelj")) { sort = it }
                    Text("Obdobje: vnesi datum v obliki LLLL-MM-DD (npr. 2026-11-01)", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(fromDate, { fromDate = it }, label = { Text("Od") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(toDate, { toDate = it }, label = { Text("Do") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Text("Najdenih dostav: ${filtered.size}", fontWeight = FontWeight.SemiBold)
                    filtered.forEach { d -> DeliveryCard(store, d) }
                    if (filtered.isEmpty()) Text("Ni dostav za izbrane filtre.")
                } else {
                    var statSort by remember { mutableStateOf("Dobavitelj") }
                    Choice("Razvrsti statistiko", statSort, listOf("Dobavitelj", "Dostave ↓", "Masa ↓", "Min. vlaga ↑", "Povp. vlaga ↑", "Tehtana vlaga ↑")) { statSort = it }
                    val groups = all.filter { !it.isDeleted && it.isFinished }.groupBy { it.supplier }.map { (name, deliveries) ->
                        val measured = deliveries.mapNotNull { d -> moisture(store, d)?.let { m -> d to m } }
                        val mass = deliveries.sumOf { it.netKg ?: 0.0 }
                        val massMeasured = measured.sumOf { it.first.netKg ?: 0.0 }
                        val weighted = if (massMeasured > 0) measured.sumOf { (d, m) -> (d.netKg ?: 0.0) * m } / massMeasured else null
                        SupplierStats(name, deliveries.size, mass, measured.minOfOrNull { it.second }, measured.maxOfOrNull { it.second }, measured.map { it.second }.takeIf { it.isNotEmpty() }?.average(), weighted)
                    }.let { groups -> when(statSort) {
                        "Dostave ↓" -> groups.sortedByDescending { it.count }
                        "Masa ↓" -> groups.sortedByDescending { it.mass }
                        "Min. vlaga ↑" -> groups.sortedBy { it.min ?: Double.MAX_VALUE }
                        "Povp. vlaga ↑" -> groups.sortedBy { it.avg ?: Double.MAX_VALUE }
                        "Tehtana vlaga ↑" -> groups.sortedBy { it.weighted ?: Double.MAX_VALUE }
                        else -> groups.sortedBy { it.name }
                    } }
                    groups.forEach { st ->
                        OutlinedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(st.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Dostave: ${st.count} · Skupna masa: ${number(st.mass / 1000)} t")
                            Text("Vlaga: min ${number(st.min)} % · max ${number(st.max)} %")
                            Text("Povprečna vlaga: ${number(st.avg)} %")
                            Text("Tehtano povprečje: ${number(st.weighted)} %")
                        } }
                    }
                    if (groups.isEmpty()) Text("Še ni zaključenih dostav.")
                }
            }
        }
    }
}

private data class SupplierStats(val name: String, val count: Int, val mass: Double, val min: Double?, val max: Double?, val avg: Double?, val weighted: Double?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Choice(label: String, selected: String, options: List<String>, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        OutlinedTextField(value = selected, onValueChange = {}, readOnly = true, label = { Text(label) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) }, modifier = Modifier.fillMaxWidth().menuAnchor())
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { onSelect(item); open = false }) }
        }
    }
}

@Composable
private fun DeliveryCard(store: WoodchipStore, d: ChipDelivery) {
    var expanded by remember(d.uid) { mutableStateOf(false) }
    var showChanges by remember(d.uid) { mutableStateOf(false) }
    OutlinedCard(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("${d.number} · ${d.supplier}", fontWeight = FontWeight.Bold)
            Text("${d.plate} · ID ${d.weighingIdsText} · ${d.arrivedAt}", style = MaterialTheme.typography.bodySmall)
            Text(if (d.isDeleted) "IZBRISANO · ${d.deletedBy} · ${d.deletedAt}" else if (d.isFinished) "Zaključena" else "Aktivna", color = if (d.isDeleted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            Text("Neto: ${number(d.netKg)} kg · Vlaga: ${number(moisture(store, d))} %")
            if (expanded) {
                HorizontalDivider()
                d.weighings.forEachIndexed { i, w ->
                    Text((if (d.weighings.size > 1) "Tehtanje ${i + 1} (ID ${w.weighingId}, ${w.arrivedAt}): " else "") +
                        "Vhodna: ${w.grossKg} kg · Izhodna: ${w.tareKg.ifBlank { "—" }} kg · Neto: ${number(w.netKg)} kg")
                }
                Text("Posode: ${d.sampleSet ?: "—"} · Mokre: ${d.wetWeights.joinToString()} g · Suhe: ${d.dryWeights.joinToString()} g")
                Text("Začetek sušenja: ${d.dryingStartedAt.ifBlank { "—" }} · Suho tehtanje: ${d.driedAt.ifBlank { "—" }}")
                Text("Vnos: ${d.createdBy} · Vzorčenje: ${d.sampledBy} · Suho tehtanje: ${d.driedBy}")
                TextButton(onClick = { showChanges = !showChanges }) { Text(if (showChanges) "Skrij potek dostave ▲" else "Potek dostave ▼") }
                if (showChanges) d.changes.asReversed().forEach { c -> Text("${c.at} · ${c.user} — ${c.action}" + if (c.details.isNotBlank()) "\n${c.details}" else "", style = MaterialTheme.typography.bodySmall) }
            } else Text("Dotakni se za podrobnosti", style = MaterialTheme.typography.bodySmall)
        }
    }
}
