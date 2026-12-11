package com.enos.enospte.ui.meters

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.enos.enospte.data.model.Meter
import com.enos.enospte.data.model.Reading
import com.enos.enospte.data.model.displayName
import com.enos.enospte.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Pregled popisa: neposlani odčitki prijavljenega uporabnika po lokacijah in skupinah.
 * Odčitek se lahko še popravi ali izbriše, nato se vse pošlje na strežnik.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeterReviewScreen(
    enteredBy: String,
    onBack: () -> Unit,
    vm: MainViewModel,
    title: String = "Pregled popisa",
    /** Vsebina, prikazana, ko ni neposlanih odčitkov (npr. gumb za nalaganje začetnih stanj). */
    emptyContent: (@Composable () -> Unit)? = null
) {
    val unsent by remember(enteredBy) { vm.unsentReadings(enteredBy) }
        .collectAsState(initial = emptyList())

    val referenceData by vm.referenceData.collectAsState()
    val meters = remember(referenceData) { referenceData?.appMeters().orEmpty() }
    if (meters.isEmpty()) return
    val meterById = remember(meters) { meters.associateBy { it.id } }
    val catalogIndex = remember(meters) { meters.withIndex().associate { (i, m) -> m.id to i } }
    val sites = remember(meters) { meters.map { it.site }.distinct() }

    var selectedSiteIndex by rememberSaveable { mutableStateOf(0) }
    val safeSiteIndex = selectedSiteIndex.coerceIn(sites.indices)
    val selectedSite = sites[safeSiteIndex]

    var editing by remember { mutableStateOf<Reading?>(null) }
    var isSending by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Skupine v vrstnem redu kataloga, števci znotraj skupine prav tako.
    val groupsForSite: List<Pair<String, List<Reading>>> = remember(unsent, selectedSite, meterById, catalogIndex, sites) {
        unsent
            .filter { meterById[it.meterId]?.site == selectedSite ||
                (meterById[it.meterId] == null && selectedSite == sites.first()) }
            .sortedWith(compareBy({ catalogIndex[it.meterId] ?: Int.MAX_VALUE }, { it.timestampMs }))
            .groupBy { meterById[it.meterId]?.group ?: "Števci, ki jih ni v šifrantu" }
            .toList()
    }

    com.enos.enospte.ui.theme.EnosBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazaj")
                        }
                    },
                    actions = {
                        // Pošiljanje desno od naslova – na dnu ga je zakrivala tipkovnica / navigacija.
                        Button(
                            enabled = unsent.isNotEmpty() && !isSending,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.padding(end = 8.dp),
                            onClick = {
                                isSending = true
                                scope.launch {
                                    val result = vm.sendToServer(enteredBy)
                                    isSending = false
                                    result.fold(
                                        onSuccess = { r ->
                                            val skipped = r.skippedMeterIds
                                                .map { id -> meterById[id]?.displayName ?: id }
                                            snackbarHostState.showSnackbar(
                                                buildString {
                                                    append("Poslano na strežnik: ${r.sent}.")
                                                    if (skipped.isNotEmpty()) {
                                                        append(" Strežnik še ne pozna: ${skipped.joinToString(", ")}")
                                                    }
                                                }
                                            )
                                        },
                                        onFailure = { e ->
                                            snackbarHostState.showSnackbar("Pošiljanje ni uspelo. ${e.message.orEmpty()}")
                                        }
                                    )
                                }
                            }
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Pošiljam")
                            } else {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pošlji (${unsent.size})")
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                TabRow(
                    selectedTabIndex = safeSiteIndex,
                    containerColor = Color.Transparent
                ) {
                    sites.forEachIndexed { index, site ->
                        val count = unsent.count { meterById[it.meterId]?.site == site }
                        Tab(
                            selected = index == safeSiteIndex,
                            onClick = { selectedSiteIndex = index },
                            text = { Text(if (count > 0) "$site ($count)" else site) }
                        )
                    }
                }

                if (unsent.isEmpty() && emptyContent != null) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        emptyContent()
                    }
                } else if (groupsForSite.isEmpty()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Ni neposlanih odčitkov za lokacijo $selectedSite.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        groupsForSite.forEach { (group, readings) ->
                            item(key = "group_$group") {
                                Text(
                                    text = group,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
                                )
                            }
                            items(readings, key = { it.id }) { reading ->
                                val meter = meterById[reading.meterId]
                                ListItem(
                                    modifier = Modifier.clickable { editing = reading },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    headlineContent = { Text(meter?.displayName ?: reading.meterId) },
                                    trailingContent = {
                                        Text(
                                            text = formatReviewValue(meter, reading.value),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { reading ->
        val meter = meterById[reading.meterId]
        ReviewEditDialog(
            reading = reading,
            meter = meter,
            onDismiss = { editing = null },
            onSave = { newValue ->
                vm.updateReading(reading.copy(value = newValue))
                editing = null
            },
            onDelete = {
                vm.deleteReading(reading.id)
                editing = null
            }
        )
    }
}

@Composable
private fun ReviewEditDialog(
    reading: Reading,
    meter: Meter?,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
    onDelete: () -> Unit
) {
    val decimals = meter?.decimals ?: 3
    var text by remember(reading.id) { mutableStateOf(formatPlain(reading.value, decimals)) }
    var confirmDelete by remember(reading.id) { mutableStateOf(false) }

    val regex = remember(decimals) {
        if (decimals <= 0) Regex("""^\d+$""") else Regex("""^\d+(\.\d{1,$decimals})?$""")
    }
    val isValid = regex.matches(text.trim())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(meter?.displayName ?: reading.meterId) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (confirmDelete) {
                    Text("Odčitek bo izbrisan in ne bo poslan na strežnik.")
                } else {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.replace(',', '.') },
                        singleLine = true,
                        isError = !isValid,
                        label = { Text(if (meter?.unit.isNullOrBlank()) "Vrednost" else "Vrednost (${meter?.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (confirmDelete) {
                TextButton(onClick = onDelete) {
                    Text("Izbriši", color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(
                    enabled = isValid,
                    onClick = { text.trim().toDoubleOrNull()?.let(onSave) }
                ) { Text("Shrani") }
            }
        },
        dismissButton = {
            if (confirmDelete) {
                TextButton(onClick = { confirmDelete = false }) { Text("Prekliči") }
            } else {
                Row {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Izbriši", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = onDismiss) { Text("Prekliči") }
                }
            }
        }
    )
}

private fun formatPlain(value: Double, decimals: Int): String =
    BigDecimal(value).setScale(decimals.coerceAtLeast(0), RoundingMode.HALF_UP).toPlainString()

private fun formatReviewValue(meter: Meter?, value: Double): String {
    val number = formatPlain(value, meter?.decimals ?: 3)
    val unit = meter?.unit.orEmpty()
    return if (unit.isBlank()) number else "$number $unit"
}
