package com.enos.enospte.ui.woodchips

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

private val DATE_TIME_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT)

/**
 * Polje za datum in uro (oblika DD.MM.LLLL UU:MM) brez tipkanja:
 * dotik odpre koledar, nato izbirnik ure.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val current = remember(value) {
        runCatching { LocalDateTime.parse(value.trim(), DATE_TIME_FORMAT) }.getOrNull() ?: LocalDateTime.now()
    }
    var showDate by remember { mutableStateOf(false) }
    var pickedDate by remember { mutableStateOf<LocalDate?>(null) }

    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Default.Event, contentDescription = "Izberi datum in uro") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        // Prozoren sloj nad poljem: dotik kjerkoli odpre koledar.
        Box(
            Modifier
                .matchParentSize()
                .padding(top = 8.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showDate = true }
        )
    }

    if (showDate) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = current.toLocalDate().atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        pickedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDate = false
                }) { Text("Naprej") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Prekliči") } }
        ) {
            DatePicker(state = dateState)
        }
    }

    pickedDate?.let { date ->
        val timeState = rememberTimePickerState(
            initialHour = current.hour,
            initialMinute = current.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { pickedDate = null },
            title = { Text("Ura") },
            text = { Column { TimePicker(state = timeState) } },
            confirmButton = {
                TextButton(onClick = {
                    val result = LocalDateTime.of(date, LocalTime.of(timeState.hour, timeState.minute))
                    onValueChange(result.format(DATE_TIME_FORMAT))
                    pickedDate = null
                }) { Text("V redu") }
            },
            dismissButton = { TextButton(onClick = { pickedDate = null }) { Text("Prekliči") } }
        )
    }
}

/** Registrska tablica v obliki XX-YY-YYY (X = črka, Y = črka ali številka). */
val PLATE_PATTERN = Regex("^\\p{L}{2}-[\\p{L}\\d]{2}-[\\p{L}\\d]{3}$")

/**
 * Sproti oblikuje vnos tablice: velike črke, samo črke in številke, prva dva znaka črki,
 * pomišljaja se vstavita sama (XX-YY-YYY), največ 7 znakov.
 */
fun formatPlate(input: String): String {
    val chars = StringBuilder()
    for (c in input.uppercase()) {
        if (chars.length >= 7) break
        val ok = if (chars.length < 2) c.isLetter() else c.isLetterOrDigit()
        if (ok) chars.append(c)
    }
    val s = chars.toString()
    return buildString {
        s.forEachIndexed { i, c ->
            if (i == 2 || i == 4) append('-')
            append(c)
        }
    }
}

/** Polje za registrsko tablico s samodejnim oblikovanjem; kurzor ostane na koncu. */
@Composable
fun PlateField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = if (field.text == value) field else TextFieldValue(value, TextRange(value.length))
    val invalid = value.isNotEmpty() && !PLATE_PATTERN.matches(value)
    OutlinedTextField(
        value = shown,
        onValueChange = { new ->
            val formatted = formatPlate(new.text)
            field = TextFieldValue(formatted, TextRange(formatted.length))
            onValueChange(formatted)
        },
        label = { Text("Registrska tablica") },
        supportingText = { Text("Oblika: XX-YY-YYY (npr. KR-AB-123)") },
        isError = invalid,
        singleLine = true,
        modifier = modifier.fillMaxWidth()
    )
}

/** Teža tehtanja (kg) mora imeti 4 ali 5 mest: 1000–99999 kg. */
fun isTruckWeightInRange(value: Double): Boolean = value >= 1000.0 && value < 100000.0
