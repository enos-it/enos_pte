package com.enos.enospte.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enos.enospte.data.network.ReadingApiService
import com.enos.enospte.ui.dashboard.DashboardItem
import com.enos.enospte.ui.dashboard.EnosTopLogo
import com.enos.enospte.ui.settings.ServerUrlDialog
import com.enos.enospte.ui.theme.EnosBackground
import com.enos.enospte.ui.woodchips.DEFAULT_CONTAINER_TARES
import com.enos.enospte.ui.woodchips.WoodchipStore
import com.enos.enospte.viewmodel.SettingsViewModel

/** Skupen okvir admin podmenijev: puščica nazaj, naslov, logotip, kartice. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdminSubmenu(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    EnosBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text(title, fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazaj")
                        }
                    },
                    actions = { EnosTopLogo() },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { inset ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(inset)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }
    }
}

/** ADMIN → ZGODOVINA: števci in sekanci. */
@Composable
fun AdminHistoryMenuScreen(
    onEvents: () -> Unit,
    onMeters: () -> Unit,
    onWoodchips: () -> Unit,
    onInspections: () -> Unit,
    onBack: () -> Unit
) {
    AdminSubmenu(title = "ZGODOVINA", onBack = onBack) {
        DashboardItem("DOGODKI", "Prijave, spremembe nastavitev, opozorila in administrativni dogodki", { Icon(Icons.Default.Event, null) }, onEvents)
        DashboardItem("ŠTEVCI", "Vpisi odčitkov", { Icon(Icons.Default.Speed, null) }, onMeters)
        DashboardItem("SEKANCI", "Zgodovina dostav in statistika dobaviteljev", { Icon(Icons.Default.Forest, null) }, onWoodchips)
        DashboardItem("OBHODI", "Obhodi biomasne kotlovnice – ogled, popravki, izbris", { Icon(Icons.Default.CheckCircle, null) }, onInspections)
    }
}

/** ADMIN → NASTAVITVE: naslov strežnika, začetna stanja, teže posod. */
@Composable
fun AdminSettingsMenuScreen(
    enteredBy: String,
    onInitialReadings: () -> Unit,
    onContainerTares: () -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
    onRefreshReferenceData: () -> Unit,
    referenceMessage: String
) {
    val settingsVm: SettingsViewModel = viewModel()
    val serverUrl by settingsVm.serverUrl.collectAsState(initial = ReadingApiService.DEFAULT_BASE_URL)
    var showServerDialog by remember { mutableStateOf(false) }

    if (showServerDialog) {
        ServerUrlDialog(
            currentUrl = serverUrl,
            onSave = { url ->
                settingsVm.setServerUrl(url, enteredBy)
                showServerDialog = false
            },
            onReset = {
                settingsVm.setServerUrl("", enteredBy)
                showServerDialog = false
            },
            onDismiss = { showServerDialog = false }
        )
    }

    AdminSubmenu(title = "NASTAVITVE", onBack = onBack) {
        DashboardItem("PRENESI ŠIFRANTE", referenceMessage, { Icon(Icons.Default.Dns, null) }, onRefreshReferenceData)
        DashboardItem("NASLOV STREŽNIKA", serverUrl, { Icon(Icons.Default.Dns, null) }) { showServerDialog = true }
        DashboardItem("ZAČETNA STANJA (TEST)", "Vrednosti vseh števcev za pregled in pošiljanje v bazo", { Icon(Icons.Default.PlaylistAdd, null) }, onInitialReadings)
        DashboardItem("TEŽE POSOD ZA SEKANCE", "Tare praznih posod 1–12 za izračun vlage", { Icon(Icons.Default.MonitorWeight, null) }, onContainerTares)
        DashboardItem("PONASTAVITEV", "Izbris podatkov (števci, sekanci, obhodi) ali ponastavitev aplikacije", { Icon(Icons.Default.DeleteForever, null) }, onReset)
    }
}

/** ADMIN → NASTAVITVE → TEŽE POSOD ZA SEKANCE: tare praznih posod 1–12 (4 kompleti po 3). */
@Composable
fun AdminContainerTaresScreen(
    store: WoodchipStore,
    onBack: () -> Unit
) {
    val tares = remember { mutableStateListOf(*(1..12).map { store.containerTare(it) }.toTypedArray()) }
    var message by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    fun isValid(value: String): Boolean =
        value.isBlank() || (value.replace(',', '.').toDoubleOrNull()?.let { it > 0.0 } == true)

    fun sameNumber(a: String, b: String): Boolean =
        a.replace(',', '.').toDoubleOrNull() == b.replace(',', '.').toDoubleOrNull()

    AdminSubmenu(title = "TEŽE POSOD", onBack = onBack) {
        Text(
            "Tara prazne posode v gramih. Uporabi se pri suhem tehtanju za izračun vlage. " +
                "Prazno polje pomeni privzeto vrednost. " +
                "Spremembe veljajo za nova suha tehtanja – zaključene dostave obdržijo tare, s katerimi so bile izračunane.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        (1..4).forEach { set ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Komplet $set", fontWeight = FontWeight.SemiBold)
                    (0..2).forEach { i ->
                        val number = (set - 1) * 3 + i + 1
                        val index = number - 1
                        OutlinedTextField(
                            value = tares[index],
                            onValueChange = { tares[index] = it.trim(); message = "" },
                            label = { Text("Posoda $number – tara (g)") },
                            supportingText = { Text("Privzeto: ${DEFAULT_CONTAINER_TARES[number].orEmpty()} g") },
                            isError = !isValid(tares[index]),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (message.isNotEmpty()) {
            Text(
                message,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Button(
            onClick = {
                val invalid = (1..12).filter { !isValid(tares[it - 1]) }
                if (invalid.isNotEmpty()) {
                    isError = true
                    message = "Preveri taro posod: ${invalid.joinToString(", ")} (število, večje od 0)."
                } else {
                    runCatching {
                        // prazno ali enako privzeti → privzeta vrednost; drugače shranjena lastna vrednost
                        val custom = (1..12).filter { n ->
                            val v = tares[n - 1]
                            v.isNotBlank() && !sameNumber(v, DEFAULT_CONTAINER_TARES[n].orEmpty())
                        }
                        (1..12).filter { it !in custom }.forEach { store.resetContainerTare(it) }
                        store.saveContainerTares(custom.associateWith { tares[it - 1] })
                        (1..12).forEach { n -> tares[n - 1] = store.containerTare(n) }
                    }.onSuccess {
                        isError = false
                        message = "Teže posod shranjene."
                    }.onFailure {
                        isError = true
                        message = "Shranjevanje ni uspelo: ${it.message}"
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text("SHRANI") }
    }
}
