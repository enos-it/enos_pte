package com.enos.enospte.ui.woodchips

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.enos.enospte.ui.dashboard.EnosTopLogo
import com.enos.enospte.ui.theme.EnosBackground
import java.util.Locale

private val slLocale = Locale("sl", "SI")
private fun kg(value: Double): String = String.format(slLocale, "%.2f kg", value)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryFormScreen(
    store: WoodchipStore,
    deliveryId: String?,
    enteredBy: String,
    onBack: () -> Unit,
    startWithNewWeighing: Boolean = false,
    suppliers: List<String>
) {
    val existing = remember(deliveryId) { store.all().firstOrNull { it.uid == deliveryId } }
    var number by remember(deliveryId) { mutableStateOf(existing?.number ?: store.nextNumber()) }
    var supplier by remember(deliveryId) { mutableStateOf(existing?.supplier ?: suppliers.firstOrNull().orEmpty()) }
    var supplierExpanded by remember { mutableStateOf(false) }
    var plate by remember(deliveryId) { mutableStateOf(existing?.plate ?: "") }
    val weighings = remember(deliveryId) {
        val initial = existing?.weighings?.takeIf { it.isNotEmpty() }
            ?: listOf(ChipWeighing(weighingId = store.nextWeighingId(), arrivedAt = store.nowText(), grossKg = ""))
        mutableStateListOf<ChipWeighing>().apply {
            addAll(initial)
            // Opened via "+ Dodaj tehtanje" on the delivery card.
            if (existing != null && startWithNewWeighing) {
                add(ChipWeighing(store.nextWeighingId(initial.map { it.weighingId }), store.nowText(), ""))
            }
        }
    }
    var pendingRemove by remember { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf("") }
    val suggestions = remember(plate) { if (plate.isBlank()) emptyList() else store.knownPlates().filter { it.contains(plate.trim(), ignoreCase = true) && !it.equals(plate.trim(), true) }.take(5) }
    val multiple = weighings.size > 1
    val allComplete = weighings.all { it.isComplete }
    val weighedNet = weighings.sumOf { it.netKg ?: 0.0 }

    pendingRemove?.let { index ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("Odstrani tehtanje ${index + 1}?") },
            text = { Text("Tehtanje bo odstranjeno iz dostave, ko jo shraniš. Sprememba se zabeleži v potek dostave.") },
            confirmButton = { TextButton(onClick = { weighings.removeAt(index); pendingRemove = null }) { Text("ODSTRANI", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { pendingRemove = null }) { Text("Prekliči") } }
        )
    }

    EnosBackground {
        Scaffold(containerColor = Color.Transparent, topBar = {
            TopAppBar(title = { Text(if (existing == null) "NOVA DOSTAVA" else "UREDI DOSTAVO", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazaj") } },
                actions = { EnosTopLogo() }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Podatki o dostavi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Podatke lahko dopolniš po izhodnem tehtanju. Če tovornjak pripelje več prikolic, dodaj tehtanje za vsako prikolico.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("Evidenčna številka") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = supplierExpanded, onExpandedChange = { supplierExpanded = it }) {
                    OutlinedTextField(value = supplier, onValueChange = {}, readOnly = true, label = { Text("Dobavitelj") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = supplierExpanded) }, modifier = Modifier.fillMaxWidth().menuAnchor())
                    ExposedDropdownMenu(expanded = supplierExpanded, onDismissRequest = { supplierExpanded = false }) {
                        suppliers.forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = { supplier = option; supplierExpanded = false })
                        }
                    }
                }
                PlateField(value = plate, onValueChange = { plate = it })
                if (suggestions.isNotEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column { suggestions.forEach { suggestion ->
                            Text(suggestion, modifier = Modifier.fillMaxWidth().clickable { plate = suggestion }.padding(12.dp))
                        } }
                    }
                }

                weighings.forEachIndexed { index, w ->
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(if (multiple) "Tehtanje ${index + 1}" else "Tehtanje", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (index > 0) TextButton(onClick = { pendingRemove = index }) { Text("Odstrani", color = MaterialTheme.colorScheme.error) }
                    }
                    OutlinedTextField(value = w.weighingId, onValueChange = { weighings[index] = w.copy(weighingId = it) }, label = { Text("ID tehtanja") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    DateTimePickerField(value = w.arrivedAt, onValueChange = { weighings[index] = w.copy(arrivedAt = it) }, label = "Datum in ura prihoda")
                    val grossValue = w.grossKg.replace(',', '.').toDoubleOrNull()
                    val tareValue = w.tareKg.replace(',', '.').toDoubleOrNull()
                    val grossBad = w.grossKg.isNotBlank() && (grossValue == null || !isTruckWeightInRange(grossValue))
                    val tareBad = w.tareKg.isNotBlank() && (tareValue == null || !isTruckWeightInRange(tareValue) ||
                        (grossValue != null && tareValue >= grossValue))
                    OutlinedTextField(value = w.grossKg, onValueChange = { weighings[index] = w.copy(grossKg = it) }, label = { Text("Vhodna teža (kg)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = grossBad, supportingText = if (grossBad) { { Text("4 ali 5 mest (1000–99999 kg)") } } else null)
                    OutlinedTextField(value = w.tareKg, onValueChange = { weighings[index] = w.copy(tareKg = it) }, label = { Text("Izhodna teža (kg) — lahko kasneje") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = tareBad, supportingText = if (tareBad) { { Text(if (tareValue != null && grossValue != null && tareValue >= grossValue) "Izhodna teža mora biti nižja od vhodne" else "4 ali 5 mest (1000–99999 kg)") } } else null)
                    if (multiple) {
                        Text("Neto: ${w.netKg?.let(::kg) ?: "čaka izhodno tehtanje"}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                OutlinedButton(
                    onClick = { weighings.add(ChipWeighing(store.nextWeighingId(weighings.map { it.weighingId }), store.nowText(), "")) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("DODAJ TEHTANJE (PRIKOLICA)", fontWeight = FontWeight.SemiBold)
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(if (multiple) "Skupna neto teža sekancev" else "Neto teža sekancev", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (allComplete) kg(weighedNet) else "Čaka izhodno tehtanje", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        if (!allComplete && multiple && weighedNet > 0.0) {
                            Text("Do zdaj stehtano: ${kg(weighedNet)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                Button(onClick = {
                    error = validate(store, existing?.uid, number, plate, weighings, existing?.plate)
                    if (supplier !in suppliers) error = "Izberi veljavnega dobavitelja."
                    if (error.isEmpty()) {
                        runCatching {
                            store.save(ChipDelivery(
                                uid = existing?.uid ?: java.util.UUID.randomUUID().toString(),
                                number = number.trim(), supplier = supplier, plate = plate.trim(),
                                weighings = weighings.map { it.copy(weighingId = it.weighingId.trim(), arrivedAt = it.arrivedAt.trim(), grossKg = it.grossKg.trim(), tareKg = it.tareKg.trim()) },
                                createdBy = existing?.createdBy ?: enteredBy, updatedBy = enteredBy,
                                sampleSet = existing?.sampleSet, wetWeights = existing?.wetWeights ?: emptyList(),
                                dryingStartedAt = existing?.dryingStartedAt.orEmpty(), sampledBy = existing?.sampledBy.orEmpty(),
                                dryWeights = existing?.dryWeights ?: emptyList(), driedAt = existing?.driedAt.orEmpty(), driedBy = existing?.driedBy.orEmpty(),
                                containerTares = existing?.containerTares ?: emptyList()
                            ))
                        }.onSuccess { onBack() }.onFailure { error = "Shranjevanje ni uspelo: ${it.message}" }
                    }
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(14.dp)) {
                    Text("SHRANI DOSTAVO", fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun validate(store: WoodchipStore, uid: String?, number: String, plate: String, weighings: List<ChipWeighing>, originalPlate: String? = null): String {
    val parts = Regex("^(\\d{1,2})-(\\d{2})-(\\d+)$").matchEntire(number.trim())
    if (parts == null || parts.groupValues[1].toInt() !in 1..12) return "Preveri obliko evidenčne številke: mesec-leto-zaporedna (npr. 1-27-15)."
    if (plate.isBlank()) return "Vnesi registrsko tablico."
    // Obliko preverimo pri novih tablicah; obstoječa (starejša) tablica, ki je ne spreminjaš, ostane.
    if (plate.trim() != originalPlate?.trim() && !PLATE_PATTERN.matches(plate.trim())) return "Preveri registrsko tablico: oblika XX-YY-YYY (npr. KR-AB-123)."
    if (weighings.isEmpty()) return "Dodaj vsaj eno tehtanje."
    val multiple = weighings.size > 1
    weighings.forEachIndexed { index, w ->
        val prefix = if (multiple) "Tehtanje ${index + 1}: " else ""
        val gross = w.grossKg.replace(',', '.').toDoubleOrNull()
        val tare = w.tareKg.replace(',', '.').toDoubleOrNull()
        val problem = when {
            w.weighingId.isBlank() -> "vnesi ID tehtanja."
            w.arrivedAt.isBlank() -> "vnesi datum in uro."
            gross == null || gross <= 0 -> "vnesi veljavno vhodno težo."
            !isTruckWeightInRange(gross) -> "vhodna teža mora imeti 4 ali 5 mest (1000–99999 kg)."
            w.tareKg.isNotBlank() && (tare == null || tare < 0) -> "preveri izhodno težo."
            tare != null && !isTruckWeightInRange(tare) -> "izhodna teža mora imeti 4 ali 5 mest (1000–99999 kg)."
            tare != null && tare >= gross -> "izhodna teža mora biti nižja od vhodne."
            store.weighingIdInUse(w.weighingId, uid) -> "ID tehtanja ${w.weighingId.trim()} že obstaja."
            else -> null
        }
        if (problem != null) return prefix + problem.replaceFirstChar { if (prefix.isEmpty()) it.uppercaseChar() else it }
    }
    val ids = weighings.map { it.weighingId.trim() }
    if (ids.distinct().size != ids.size) return "ID tehtanja se v dostavi ponovi."
    if (store.numberInUse(number, uid)) return "Evidenčna številka že obstaja."
    return ""
}
