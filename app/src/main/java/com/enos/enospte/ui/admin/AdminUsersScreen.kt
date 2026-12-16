package com.enos.enospte.ui.admin

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun AdminUsersScreen(onBack: () -> Unit) {
    AdminSubmenu(title = "UPORABNIKI", onBack = onBack) {
        Text("Uporabnike in njihove PIN-e upravlja administrator v spletnem vmesniku strežnika.")
    }
}
