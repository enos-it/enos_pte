package com.enos.enospte.ui.meters.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Gumb na vnosu števcev, ki odpre pregled neposlanih odčitkov prijavljenega uporabnika. */
@Composable
fun ReviewEntryButton(
    unsentCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = unsentCount > 0,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (unsentCount > 0) Icons.Default.Visibility else Icons.Default.CloudDone,
                contentDescription = null
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (unsentCount > 0) "Pregled popisa ($unsentCount)"
                else "Vsi odčitki so poslani"
            )
        }
    }
}
