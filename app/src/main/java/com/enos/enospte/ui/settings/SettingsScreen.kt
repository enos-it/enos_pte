package com.enos.enospte.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enos.enospte.data.datastore.MeterRoutineConfig
import com.enos.enospte.data.datastore.MeterRoutineDefinition
import com.enos.enospte.viewmodel.MeterRoutineViewModel
import com.enos.enospte.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    userId: String,
    enteredBy: String,
    showRoutineSettings: Boolean = true,
    onBack: () -> Unit,
    onMeterOrder: (String) -> Unit = {},
    onInspectionOrder: (() -> Unit)? = null,
    mainVm: MainViewModel
) {
    var showRoutines by rememberSaveable { mutableStateOf(false) }

    var showAddRoutineDialog by remember { mutableStateOf(false) }
    var newRoutineName by rememberSaveable(showAddRoutineDialog) { mutableStateOf("") }
    var newRoutineError by rememberSaveable(showAddRoutineDialog) { mutableStateOf<String?>(null) }

    var routineToDelete by remember { mutableStateOf<MeterRoutineDefinition?>(null) }

    val routineVm: MeterRoutineViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val referenceLoading by mainVm.referenceLoading.collectAsState()
    var referenceMessage by remember { mutableStateOf<String?>(null) }

    val routineConfig by routineVm.observeConfig(userId).collectAsState(
        initial = MeterRoutineConfig()
    )

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Nastavitve") },
                actions = { com.enos.enospte.ui.dashboard.EnosTopLogo() },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazaj")
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Person, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Prijavljen uporabnik", style = MaterialTheme.typography.labelLarge)
                        Text(enteredBy, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            Text("Nastavitve", style = MaterialTheme.typography.titleMedium)

            Button(enabled = !referenceLoading, onClick = {
                scope.launch {
                    val result = mainVm.refreshReferenceData()
                    referenceMessage = result.exceptionOrNull()?.message ?: "Šifranti so uspešno preneseni."
                }
            }) { Text(if (referenceLoading) "Prenašanje šifrantov..." else "Prenesi šifrante") }
            referenceMessage?.let { Text(it) }

            Text("Za spremembo PIN-a se obrni na administratorja; PIN-e upravlja v spletnem vmesniku.")

            if (showRoutineSettings) {
                SettingsItem(
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    title = "Rutine",
                    subtitle = "Izbor in vrstni red števcev pri vpisu (samodejni prehod na naslednji števec).",
                    onClick = { showRoutines = !showRoutines }
                )
            }

            if (onInspectionOrder != null) {
                SettingsItem(
                    icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                    title = "Vrstni red obhoda",
                    subtitle = "Vrstni red postavk pri obhodu biomasne kotlovnice.",
                    onClick = onInspectionOrder
                )
            }

            if (showRoutineSettings && showRoutines) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Rutine", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Dodaj, uredi ali izbriši rutine števcev.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            TextButton(onClick = { showAddRoutineDialog = true }) {
                                Text("+ Dodaj")
                            }
                        }

                        if (routineConfig.routines.isEmpty()) {
                            Text("Ni še ustvarjenih rutin.")
                        } else {
                            routineConfig.routines.forEach { routine ->
                                RoutinePreviewItem(
                                    name = routine.name,
                                    count = routine.meterIds.size,
                                    isActive = routine.id == routineConfig.activeRoutineId,
                                    onOpen = { onMeterOrder(routine.id) },
                                    onSetActive = {
                                        routineVm.setActiveRoutine(userId, routine.id)
                                    },
                                    onDelete = {
                                        routineToDelete = routine
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = "ENOS PTE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (routineToDelete != null) {
        val routine = routineToDelete!!

        AlertDialog(
            onDismissRequest = { routineToDelete = null },
            title = { Text("Izbriši rutino") },
            text = {
                Text("Ali želiš izbrisati rutino \"${routine.name}\"?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        routineVm.deleteRoutine(userId, routine.id)
                        routineToDelete = null
                    }
                ) {
                    Text("Izbriši")
                }
            },
            dismissButton = {
                TextButton(onClick = { routineToDelete = null }) {
                    Text("Prekliči")
                }
            }
        )
    }

    if (showAddRoutineDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddRoutineDialog = false
                newRoutineName = ""
                newRoutineError = null
            },
            title = { Text("Dodaj rutino") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newRoutineName,
                        onValueChange = {
                            newRoutineName = it
                            newRoutineError = null
                        },
                        label = { Text("Ime rutine") },
                        singleLine = true,
                        isError = newRoutineError != null,
                        modifier = Modifier.fillMaxWidth()
                    )

                    newRoutineError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = newRoutineName.trim()

                        if (name.isBlank()) {
                            newRoutineError = "Vpiši ime rutine."
                            return@TextButton
                        }

                        if (routineConfig.routines.any { it.name.equals(name, ignoreCase = true) }) {
                            newRoutineError = "Rutina s tem imenom že obstaja."
                            return@TextButton
                        }

                        val id = "routine_" + UUID.randomUUID().toString()

                        routineVm.upsertRoutine(
                            userId = userId,
                            routineId = id,
                            routineName = name,
                            ids = emptyList()
                        )

                        showAddRoutineDialog = false
                        newRoutineName = ""
                        newRoutineError = null
                    }
                ) {
                    Text("Dodaj")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddRoutineDialog = false
                        newRoutineName = ""
                        newRoutineError = null
                    }
                ) {
                    Text("Prekliči")
                }
            }
        )
    }

}

@Composable
private fun RoutinePreviewItem(
    name: String,
    count: Int,
    isActive: Boolean,
    onOpen: () -> Unit,
    onSetActive: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (isActive) {
                        "$count števcev • aktivna"
                    } else {
                        "$count števcev"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!isActive) {
                    TextButton(onClick = onSetActive) {
                        Text("Nastavi")
                    }
                }

                TextButton(onClick = onOpen) {
                    Text("Uredi")
                }

                TextButton(onClick = onDelete) {
                    Text("Briši")
                }
            }
        }
    }
}

@Composable
private fun SettingsItem(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        ListItem(
            leadingContent = icon,
            headlineContent = { Text(title) },
            supportingContent = { Text(subtitle) },
            trailingContent = {
                Icon(Icons.Default.ChevronRight, contentDescription = null)
            }
        )
    }
}