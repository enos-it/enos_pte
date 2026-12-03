package com.enos.enospte.ui.admin

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enos.enospte.R
import com.enos.enospte.data.network.ReadingApiService
import com.enos.enospte.ui.dashboard.DashboardItem
import com.enos.enospte.ui.settings.ServerUrlDialog
import com.enos.enospte.ui.theme.EnosBackground
import com.enos.enospte.ui.theme.EnosRed
import com.enos.enospte.viewmodel.SettingsViewModel

/** Glavni meni administratorja – v enakem slogu kot glavni meni uporabnika. */
@Composable
fun AdminHomeScreen(
    enteredBy: String,
    onUsers: () -> Unit,
    onHistory: () -> Unit,
    onWoodchips: () -> Unit,
    onInitialReadings: () -> Unit,
    onLogout: () -> Unit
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

    EnosBackground {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(32.dp))
                Image(
                    painterResource(R.drawable.enos_logo_icon),
                    contentDescription = "ENOS",
                    modifier = Modifier.size(100.dp)
                )
                Text("ENOS PTE", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "ADMINISTRACIJA",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(28.dp))
                Text("Pozdravljen, $enteredBy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(30.dp))

                DashboardItem("UPORABNIKI", "Dodajanje, brisanje in PIN-i uporabnikov", { Icon(Icons.Default.People, null) }, onUsers)
                Spacer(Modifier.height(12.dp))
                DashboardItem("ZGODOVINA", "Pregled vpisov in administrativnih dogodkov", { Icon(Icons.Default.History, null) }, onHistory)
                Spacer(Modifier.height(12.dp))
                DashboardItem("SEKANCI", "Zgodovina dostav in statistika dobaviteljev", { Icon(Icons.Default.Forest, null) }, onWoodchips)
                Spacer(Modifier.height(12.dp))
                DashboardItem("NASLOV STREŽNIKA", serverUrl, { Icon(Icons.Default.Dns, null) }) { showServerDialog = true }
                Spacer(Modifier.height(12.dp))
                DashboardItem("ZAČETNA STANJA (TEST)", "Vrednosti vseh števcev za pregled in pošiljanje v bazo", { Icon(Icons.Default.PlaylistAdd, null) }, onInitialReadings)
                Spacer(Modifier.height(12.dp))
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AdminPanelSettings, null)
                    Spacer(Modifier.width(8.dp))
                    Text(enteredBy)
                }
                OutlinedButton(
                    onClick = onLogout,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EnosRed)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Odjava")
                }
            }
        }
    }
}
