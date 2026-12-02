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
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DryWeighingScreen(store: WoodchipStore, deliveryId: String?, enteredBy: String, onBack: () -> Unit) {
    val delivery = remember(deliveryId) { store.all().firstOrNull { it.uid == deliveryId } }
    val set = delivery?.sampleSet
    val dry = remember(deliveryId) { mutableStateListOf(*(0..2).map { delivery?.dryWeights?.getOrNull(it).orEmpty() }.toTypedArray()) }
    val tares = remember(deliveryId) { mutableStateListOf(*(0..2).map { i -> set?.let { store.containerTare((it - 1) * 3 + i + 1) }.orEmpty() }.toTypedArray()) }
    var driedAt by remember(deliveryId) { mutableStateOf(delivery?.driedAt?.ifBlank { store.nowText() } ?: store.nowText()) }
    var error by remember { mutableStateOf("") }
    val wet = (0..2).map { delivery?.wetWeights?.getOrNull(it)?.replace(',', '.')?.toDoubleOrNull() }
    val dryNumbers = (0..2).map { dry[it].replace(',', '.').toDoubleOrNull() }
    val tareNumbers = (0..2).map { tares[it].replace(',', '.').toDoubleOrNull() }
    val moisture = (0..2).map { i ->
        val w = wet[i]; val d = dryNumbers[i]; val t = tareNumbers[i]
        if (w != null && d != null && t != null && t > 0.0 && d > t && w >= d) 100.0 * (w - d) / (w - t) else null
    }
    val fmt = remember { DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT) }
    EnosBackground {
        Scaffold(containerColor = Color.Transparent, topBar = {
            TopAppBar(title = { Text("SUHO TEHTANJE", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazaj") } },
                actions = { EnosTopLogo() }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        }) { inset ->
            Column(Modifier.fillMaxSize().padding(inset).navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (delivery == null || set == null || delivery.wetWeights.size != 3) {
                    Text("Najprej shrani vzorčenje in vse tri mokre teže.")
                } else {
                    Text("Dostava ${delivery.number}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${delivery.supplier} · komplet $set · posode ${(set - 1) * 3 + 1}–${set * 3}")
                    Text("Začetek sušenja: ${delivery.dryingStartedAt}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Suho tehtanje", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Vnesi maso posode s suhimi sekanci. Tare praznih posod vnesi po dejanskem tehtanju; shranijo se tudi za prihodnje dostave.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    (0..2).forEach { i ->
                        val number = (set - 1) * 3 + i + 1
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Text("Posoda $number", fontWeight = FontWeight.SemiBold)
                                Text("Mokra teža: ${delivery.wetWeights[i]} g")
                                OutlinedTextField(value = dry[i], onValueChange = { dry[i] = it }, label = { Text("Suha teža s posodo (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = tares[i], onValueChange = { tares[i] = it }, label = { Text("Tara prazne posode (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                                Text("Vlaga: ${moisture[i]?.let { String.format(Locale("sl", "SI"), "%.2f %%", it) } ?: "—"}", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    OutlinedTextField(value = driedAt, onValueChange = { driedAt = it }, label = { Text("Datum in ura suhega tehtanja") },
                        supportingText = { Text("DD.MM.LLLL UU:MM") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text("Povprečna vlaga treh vzorcev")
                            Text(if (moisture.all { it != null }) String.format(Locale("sl", "SI"), "%.2f %%", moisture.filterNotNull().average()) else "Čaka veljavne teže in tare",
                                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                    Button(onClick = {
                        val parsedDate = runCatching { LocalDateTime.parse(driedAt.trim(), fmt) }.getOrNull()
                        val startedDate = runCatching { LocalDateTime.parse(delivery.dryingStartedAt.trim(), fmt) }.getOrNull()
                        error = when {
                            delivery.netKg == null -> "Najprej dopolni izhodne teže vseh tehtanj tovornjaka."
                            moisture.any { it == null } -> "Preveri vse tri suhe teže in tare. Velja: mokra ≥ suha > tara > 0."
                            parsedDate == null -> "Preveri datum in uro suhega tehtanja."
                            startedDate == null -> "Začetek sušenja ni veljaven. Popravi ga pri vzorčenju."
                            parsedDate.isBefore(startedDate) -> "Suho tehtanje ne more biti pred začetkom sušenja."
                            else -> ""
                        }
                        if (error.isEmpty()) {
                            runCatching {
                                store.saveContainerTares((0..2).associate { i -> ((set - 1) * 3 + i + 1) to tares[i] })
                                store.save(delivery.copy(dryWeights = dry.toList(), driedAt = driedAt.trim(), driedBy = enteredBy, updatedBy = enteredBy))
                            }.onSuccess { onBack() }.onFailure { error = "Shranjevanje ni uspelo: ${it.message}" }
                        }
                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(14.dp)) {
                        Text(if (delivery.dryingComplete) "SHRANI POPRAVKE" else "ZAKLJUČI SUHO TEHTANJE")
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}
