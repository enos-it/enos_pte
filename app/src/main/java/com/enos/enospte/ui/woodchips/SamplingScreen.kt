package com.enos.enospte.ui.woodchips

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.enos.enospte.ui.dashboard.EnosTopLogo
import com.enos.enospte.ui.theme.EnosBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SamplingScreen(store: WoodchipStore, deliveryId: String?, enteredBy: String, onBack: () -> Unit) {
    val delivery = remember(deliveryId) { store.all().firstOrNull { it.uid == deliveryId } }
    var chosenSet by remember(deliveryId) { mutableIntStateOf(delivery?.sampleSet ?: 0) }
    val weights = remember(deliveryId) { mutableStateListOf(*(0..2).map { delivery?.wetWeights?.getOrNull(it).orEmpty() }.toTypedArray()) }
    var startedAt by remember(deliveryId) { mutableStateOf(delivery?.dryingStartedAt?.ifBlank { store.nowText() } ?: store.nowText()) }
    var error by remember { mutableStateOf("") }
    val occupied = remember(deliveryId) { store.occupiedSampleSets(deliveryId) }
    EnosBackground {
        Scaffold(containerColor = Color.Transparent, topBar = {
            TopAppBar(title = { Text("VZORČENJE", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazaj") } },
                actions = { EnosTopLogo() }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        }) { inset ->
            Column(Modifier.fillMaxSize().padding(inset).navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (delivery == null) {
                    Text("Dostave ni mogoče najti.")
                } else {
                    Text("Dostava ${delivery.number}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${delivery.supplier} · ${delivery.plate}")
                    Text("Izberi komplet posod", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    (1..4).forEach { set ->
                        val unavailable = set in occupied
                        OutlinedCard(onClick = { chosenSet = set }, enabled = !unavailable, modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.outlinedCardColors(containerColor = if (chosenSet == set) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Row(Modifier.fillMaxWidth().padding(15.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Komplet $set · posode ${set * 3 - 2}, ${set * 3 - 1}, ${set * 3}", fontWeight = FontWeight.Medium)
                                Text(if (unavailable) "Zaseden" else if (chosenSet == set) "Izbran" else "Prost", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (chosenSet in 1..4) {
                        if (delivery.dryingComplete) Text("Pozor: sprememba mokrih tež, posod ali začetka sušenja razveljavi zaključeno suho tehtanje.", color = MaterialTheme.colorScheme.error)
                        Text("Mokro tehtanje", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        (0..2).forEach { i ->
                            OutlinedTextField(value = weights[i], onValueChange = { weights[i] = it },
                                label = { Text("Posoda ${chosenSet * 3 - 2 + i} · mokra teža (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        DateTimePickerField(value = startedAt, onValueChange = { startedAt = it }, label = "Začetek sušenja (datum in ura)")
                        Text("Teže vključujejo posodo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                        Button(onClick = {
                            val parsed = weights.map { it.replace(',', '.').toDoubleOrNull() }
                            error = when {
                                chosenSet in store.occupiedSampleSets(delivery.uid) -> "Komplet je že zaseden."
                                parsed.any { it == null || it <= 0.0 } -> "Vnesi vse tri veljavne mokre teže."
                                !Regex("\\d{2}\\.\\d{2}\\.\\d{4} \\d{2}:\\d{2}").matches(startedAt.trim()) -> "Preveri obliko datuma in ure."
                                else -> ""
                            }
                            if (error.isEmpty()) {
                                runCatching { store.save(delivery.copy(sampleSet = chosenSet, wetWeights = weights.toList(), dryingStartedAt = startedAt.trim(), sampledBy = enteredBy, updatedBy = enteredBy,
                                    dryWeights = if (delivery.sampleSet == chosenSet && delivery.wetWeights == weights.toList() && delivery.dryingStartedAt == startedAt.trim()) delivery.dryWeights else emptyList(),
                                    driedAt = if (delivery.sampleSet == chosenSet && delivery.wetWeights == weights.toList() && delivery.dryingStartedAt == startedAt.trim()) delivery.driedAt else "",
                                    driedBy = if (delivery.sampleSet == chosenSet && delivery.wetWeights == weights.toList() && delivery.dryingStartedAt == startedAt.trim()) delivery.driedBy else "",
                                    containerTares = if (delivery.sampleSet == chosenSet && delivery.wetWeights == weights.toList() && delivery.dryingStartedAt == startedAt.trim()) delivery.containerTares else emptyList())) }
                                    .onSuccess { onBack() }.onFailure { error = "Shranjevanje ni uspelo: ${it.message}" }
                            }
                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(14.dp)) {
                            Text("SHRANI VZORČENJE")
                        }
                    } else {
                        Text("Izberi prost komplet za nadaljevanje.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
