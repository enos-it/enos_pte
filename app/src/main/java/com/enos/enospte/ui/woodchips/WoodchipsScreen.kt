package com.enos.enospte.ui.woodchips

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enos.enospte.ui.dashboard.EnosTopLogo
import com.enos.enospte.ui.theme.EnosBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WoodchipsScreen(store: WoodchipStore, onBack: () -> Unit, onNewDelivery: () -> Unit, onHistory: () -> Unit, onEdit: (String) -> Unit, onSampling: (String) -> Unit, onDryWeighing: (String) -> Unit, enteredBy: String, onAddWeighing: (String) -> Unit = onEdit) {
    var refresh by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<ChipDelivery?>(null) }
    val deliveries = remember(refresh) { store.all().filter { !it.isDeleted && !it.isFinished }.reversed() }
    pendingDelete?.let { target ->
        AlertDialog(onDismissRequest = { pendingDelete = null }, title = { Text("Izbriši dostavo?") },
            text = { Text("Dostava ${target.number} bo ostala v ADMIN evidenci, ne pa v strojniškem prikazu.") },
            confirmButton = { TextButton(onClick = { store.softDelete(target.uid, enteredBy); pendingDelete = null; refresh++ }) { Text("IZBRIŠI", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Prekliči") } })
    }
    val expandedCards = remember { mutableStateMapOf<String, Boolean>() }
    EnosBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("SEKANCI", fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazaj")
                        }
                    },
                    actions = { EnosTopLogo() },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(innerPadding)
                    .navigationBarsPadding().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text("Dostave sekancev", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Pregled dostav, vzorčenja in sušenja.", color = MaterialTheme.colorScheme.onSurfaceVariant)

                Button(
                    onClick = onNewDelivery,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("NOVA DOSTAVA", fontWeight = FontWeight.SemiBold)
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Aktivne dostave", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(deliveries.size.toString(), modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }

                if (deliveries.isEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 34.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(46.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Ni aktivnih dostav", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Nova dostava se bo prikazala tukaj.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    deliveries.forEach { delivery ->
                        val expanded = expandedCards[delivery.uid] == true
                        val multiple = delivery.weighings.size > 1
                        val pendingIndex = delivery.weighings.indexOfFirst { !it.isComplete }
                        val waitingExit = delivery.weighingPending
                        val status = when {
                            waitingExit -> "Čaka izhodno težo" + if (multiple && pendingIndex >= 0) " · tehtanje ${pendingIndex + 1}" else ""
                            delivery.sampleSet == null -> "Čaka vzorčenje"
                            else -> "Čaka suho tehtanje"
                        }
                        // Sampling may start as soon as the first trailer is fully weighed.
                        val canSampleEarly = waitingExit && delivery.sampleSet == null && delivery.hasCompleteWeighing
                        OutlinedCard(
                            onClick = { expandedCards[delivery.uid] = !expanded },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(delivery.number, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Icon(
                                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (expanded) "Strni dostavo" else "Razširi dostavo",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (expanded) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text("${delivery.supplier} · ${delivery.plate}")
                                    delivery.weighings.forEachIndexed { index, w ->
                                        Text(
                                            (if (multiple) "Tehtanje ${index + 1} · " else "") + "ID tehtanja: ${w.weighingId} · ${w.arrivedAt}",
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            w.netKg?.let { "Neto: ${formatKg(it)}" } ?: "Vhodna teža: ${w.grossKg} kg · čaka izhodno",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    if (multiple) {
                                        Text(
                                            delivery.netKg?.let { "Skupaj neto: ${formatKg(it)}" } ?: "Do zdaj stehtano: ${formatKg(delivery.weighedNetKg)}",
                                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (delivery.sampleSet != null) {
                                        Text("Posode: ${delivery.sampleSet * 3 - 2}–${delivery.sampleSet * 3} · Začetek sušenja: ${delivery.dryingStartedAt}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Button(
                                        onClick = {
                                            when {
                                                waitingExit -> onEdit(delivery.uid)
                                                delivery.sampleSet == null -> onSampling(delivery.uid)
                                                else -> onDryWeighing(delivery.uid)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(when {
                                            waitingExit -> "Dopolni izhodno težo"
                                            delivery.sampleSet == null -> "Vzorčenje"
                                            else -> "Suho tehtanje"
                                        }, fontWeight = FontWeight.SemiBold)
                                    }
                                    if (canSampleEarly) {
                                        OutlinedButton(
                                            onClick = { onSampling(delivery.uid) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp)
                                        ) { Text("Vzorčenje") }
                                    }
                                    if (!waitingExit) {
                                        OutlinedButton(
                                            onClick = { onAddWeighing(delivery.uid) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Dodaj tehtanje (prikolica)")
                                        }
                                    }
                                    if (delivery.sampleSet != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onEdit(delivery.uid) },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                                shape = RoundedCornerShape(14.dp)
                                            ) { Text("Uredi dostavo", fontSize = 12.sp, maxLines = 1) }
                                            OutlinedButton(
                                                onClick = { onSampling(delivery.uid) },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                                shape = RoundedCornerShape(14.dp)
                                            ) { Text("Uredi vzorce", fontSize = 12.sp, maxLines = 1) }
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onEdit(delivery.uid) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp)
                                        ) { Text("Uredi dostavo") }
                                    }
                                    TextButton(onClick = { pendingDelete = delivery }) { Text("Izbriši dostavo", color = MaterialTheme.colorScheme.error) }
                                    if (delivery.changes.isNotEmpty()) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        var showChanges by remember(delivery.uid) { mutableStateOf(false) }
                                        TextButton(onClick = { showChanges = !showChanges }) {
                                            Text(if (showChanges) "Skrij potek dostave ▲" else "Potek dostave ▼")
                                        }
                                        if (showChanges) delivery.changes.asReversed().forEach { change ->
                                            Text(
                                                "${change.at} · ${change.user}\n${change.action}" +
                                                    if (change.details.isNotBlank()) "\n${change.details}" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedCard(
                    onClick = onHistory,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) {
                            Text("ZGODOVINA DOSTAV", fontWeight = FontWeight.SemiBold)
                            Text("Pregled zaključenih dostav", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WoodchipsPlaceholderScreen(title: String, message: String, onBack: () -> Unit) {
    EnosBackground {
        Scaffold(containerColor = Color.Transparent, topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazaj") } },
                actions = { EnosTopLogo() },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Forest, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(54.dp))
                Spacer(Modifier.height(16.dp))
                Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun formatKg(value: Double): String = String.format(java.util.Locale("sl", "SI"), "%.2f kg", value)
