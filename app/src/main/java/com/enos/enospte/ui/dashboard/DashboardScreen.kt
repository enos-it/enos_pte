package com.enos.enospte.ui.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enos.enospte.R
import com.enos.enospte.ui.theme.EnosBackground
import com.enos.enospte.ui.theme.EnosRed

@Composable
fun EnosTopLogo() {
    Image(painterResource(R.drawable.enos_logo_appbar), contentDescription = "ENOS", modifier = Modifier.size(48.dp))
}

@Composable
fun DashboardScreen(enteredBy: String, onMeters: () -> Unit, onWoodchips: () -> Unit, onInspection: () -> Unit, onSettings: () -> Unit, onLogout: () -> Unit) {
    EnosBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(32.dp))
                Image(painterResource(R.drawable.enos_logo_icon), contentDescription = "ENOS", modifier = Modifier.size(100.dp))
                Text("ENOS PTE", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(28.dp))
                Text("Pozdravljen, $enteredBy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(30.dp))
                DashboardItem("ŠTEVCI", "Vpis, pregled in pošiljanje odčitkov", { Icon(Icons.Default.Speed, null) }, onMeters)
                Spacer(Modifier.height(12.dp))
                DashboardItem("SEKANCI", "Dostave, vzorčenje, suho tehtanje in zgodovina", { Icon(Icons.Default.Forest, null) }, onWoodchips)
                Spacer(Modifier.height(12.dp))
                DashboardItem("OBHOD", "Obhod biomasne kotlovnice in zgodovina obhodov", { Icon(Icons.Default.CheckCircle, null) }, onInspection)
                Spacer(Modifier.height(12.dp))
                DashboardItem("NASTAVITVE", "PIN, rutine števcev in vrstni red obhoda", { Icon(Icons.Default.Settings, null) }, onSettings)
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, null)
                    Spacer(Modifier.width(8.dp))
                    Text(enteredBy)
                }
                OutlinedButton(onClick = onLogout, colors = ButtonDefaults.outlinedButtonColors(contentColor = EnosRed)) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Odjava")
                }
            }
        }
    }
}

@Composable
fun DashboardItem(title: String, subtitle: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 86.dp), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .91f)), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) { Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { icon() } }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, null)
        }
    }
}

