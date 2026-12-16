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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enos.enospte.R
import com.enos.enospte.ui.dashboard.DashboardItem
import com.enos.enospte.ui.theme.EnosBackground
import com.enos.enospte.ui.theme.EnosRed

/** Glavni meni administratorja – v enakem slogu kot glavni meni uporabnika. */
@Composable
fun AdminHomeScreen(
    enteredBy: String,
    onUsers: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit
) {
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

                DashboardItem("UPORABNIKI", "Upravljanje uporabnikov in PIN-ov v spletnem vmesniku", { Icon(Icons.Default.People, null) }, onUsers)
                Spacer(Modifier.height(12.dp))
                DashboardItem("ZGODOVINA", "Dogodki, števci, sekanci in obhodi", { Icon(Icons.Default.History, null) }, onHistory)
                Spacer(Modifier.height(12.dp))
                DashboardItem("NASTAVITVE", "Naslov strežnika, začetna stanja, teže posod, ponastavitev", { Icon(Icons.Default.Settings, null) }, onSettings)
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
