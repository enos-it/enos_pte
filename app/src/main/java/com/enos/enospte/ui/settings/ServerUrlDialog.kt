package com.enos.enospte.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.enos.enospte.data.network.ReadingApiService

/** Urejanje naslova strežnika, na katerega aplikacija pošilja odčitke (samo admin). */
@Composable
fun ServerUrlDialog(
    currentUrl: String,
    onSave: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(currentUrl) { mutableStateOf(currentUrl) }
    val isValid = text.startsWith("http://") || text.startsWith("https://")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Naslov strežnika") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.trim() },
                    singleLine = true,
                    isError = !isValid,
                    label = { Text("URL") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Privzeto: ${ReadingApiService.DEFAULT_BASE_URL}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(enabled = isValid, onClick = { onSave(text) }) { Text("Shrani") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReset) { Text("Privzeto") }
                TextButton(onClick = onDismiss) { Text("Prekliči") }
            }
        }
    )
}
