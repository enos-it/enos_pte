package com.enos.enospte.ui.woodchips

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enos.enospte.ui.dashboard.EnosTopLogo
import com.enos.enospte.ui.theme.EnosBackground
import com.enos.enospte.viewmodel.MainViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WoodchipsHistoryScreen(store: WoodchipStore, onBack: () -> Unit, onEdit: (String) -> Unit, onDryWeighing: (String) -> Unit, enteredBy: String, vm: MainViewModel) {
    var refresh by remember { mutableStateOf(0) }
    var pendingDelete by remember { mutableStateOf<ChipDelivery?>(null) }
    var isSending by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val items = remember(refresh) { store.all().filter { it.isFinished && !it.isDeleted }.reversed() }
    pendingDelete?.let { target ->
        AlertDialog(onDismissRequest = { pendingDelete = null }, title = { Text("Izbriši dostavo?") },
            text = { Text("Dostava ${target.number} bo odstranjena iz strojniškega prikaza. V ADMIN → SEKANCI bo ostala shranjena.") },
            confirmButton = { TextButton(onClick = { store.softDelete(target.uid, enteredBy); pendingDelete = null; refresh++ }) { Text("IZBRIŠI", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Prekliči") } })
    }
    EnosBackground {
        Scaffold(containerColor = Color.Transparent, snackbarHost = { SnackbarHost(snackbar) }, topBar = {
            TopAppBar(title = { Text("ZGODOVINA DOSTAV", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazaj") } },
                actions = { EnosTopLogo() }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Zaključene dostave", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Dostave z zaključenim suhim tehtanjem. Za popravek odpri dostavo.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(
                    enabled = items.isNotEmpty() && !isSending,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        isSending = true
                        scope.launch {
                            try {
                                val result = vm.sendWoodchipDeliveries(store, enteredBy)
                                isSending = false
                                result.fold(
                                    onSuccess = { sent ->
                                        val message = buildString {
                                            append("Poslano na strežnik: ${sent.sent}.")
                                            if (sent.skippedSuppliers.isNotEmpty()) {
                                                append(" Neznani dobavitelji: ${sent.skippedSuppliers.joinToString(", ")}.")
                                            }
                                        }
                                        snackbar.showSnackbar(message)
                                    },
                                    onFailure = { error ->
                                        snackbar.showSnackbar("Pošiljanje ni uspelo. ${error.message.orEmpty()}")
                                    }
                                )
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                isSending = false
                                snackbar.showSnackbar("Pošiljanje ni uspelo. ${e.message.orEmpty()}")
                            }
                        }
                    }
                ) { Text(if (isSending) "Pošiljam..." else "Pošlji (${items.size})") }
                if (items.isEmpty()) Text("Ni še zaključenih dostav.")
                items.forEach { d ->
                    OutlinedCard(onClick = { onEdit(d.uid) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(d.number, fontWeight = FontWeight.Bold)
                            Text("${d.supplier} · ${d.plate}")
                            Text((if (d.weighings.size > 1) "Tehtanj: ${d.weighings.size} · " else "") + "ID: ${d.weighingIdsText} · ${d.arrivedAt}", style = MaterialTheme.typography.bodySmall)
                            Text("Neto: ${d.netKg?.let { String.format(Locale("sl", "SI"), "%.2f", it) } ?: "—"} kg", fontWeight = FontWeight.SemiBold)
                            Text("Vlaga: ${store.moisture(d)?.average()?.let { String.format(Locale("sl", "SI"), "%.2f %%", it) } ?: "—"}")
                            TextButton(onClick = { onDryWeighing(d.uid) }) { Text("Uredi suho tehtanje") }
                            if (d.changes.isNotEmpty()) {
                                HorizontalDivider()
                                var showChanges by androidx.compose.runtime.remember(d.uid) { androidx.compose.runtime.mutableStateOf(false) }
                                TextButton(onClick = { showChanges = !showChanges }) {
                                    Text(if (showChanges) "Skrij potek dostave ▲" else "Potek dostave ▼")
                                }
                                if (showChanges) d.changes.asReversed().forEach { change ->
                                    Text("${change.at} · ${change.user} — ${change.action}" +
                                        if (change.details.isNotBlank()) "\n${change.details}" else "",
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            TextButton(onClick = { pendingDelete = d }) { Text("Izbriši dostavo", color = MaterialTheme.colorScheme.error) }
                            Text("Odpri podatke dostave →", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
