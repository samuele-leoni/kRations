package com.example.krations.shoppinglist.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Calendar_today
import com.composables.icons.materialsymbols.rounded.Schedule
import com.example.krations.core.ui.utils.formatDate
import com.example.krations.shoppinglist.domain.model.ShoppingListItem
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock.System.now

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListReminder(
    items: List<ShoppingListItem>,
    onDismiss: () -> Unit,
    onConfirm: (itemNames: List<String>, reminderDate: LocalDateTime) -> Unit,
) {
    var selectedIds by remember { mutableStateOf(items.map { it.id }.toSet()) }
    var date by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var time by rememberSaveable { mutableStateOf<String?>(null) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    val reminderDate = date?.let { d ->
        time?.let { t -> LocalDateTime(LocalDate.parse(d), LocalTime.parse(t)) }
    }
    val canConfirm = selectedIds.isNotEmpty() &&
            reminderDate != null &&
            reminderDate > now().toLocalDateTime(TimeZone.currentSystemDefault())

    FormBottomSheet(title = "Shopping reminder", onDismiss = onDismiss) {
        LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
            items(items, key = { it.id }) { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = item.id in selectedIds,
                        onCheckedChange = { checked ->
                            selectedIds =
                                if (checked) selectedIds + item.id else selectedIds - item.id
                        })
                    Text(
                        item.name
                    )
                }
            }
        }
        OutlinedTextField(
            value = date ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text("Date") },
            trailingIcon = {
                IconButton(onClick = { showDatePicker = true }) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Calendar_today,
                        contentDescription = "Choose date"
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (showDatePicker) {
            val datePickerState = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let { date = it.formatDate() }
                        showDatePicker = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                },
            ) {
                DatePicker(state = datePickerState)
            }
        }
        OutlinedTextField(
            value = time ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text("Time") },
            trailingIcon = {
                IconButton(onClick = { showTimePicker = true }) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Schedule,
                        contentDescription = "Choose time"
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (showTimePicker) {
            val timePickerState = rememberTimePickerState(is24Hour = true)
            AlertDialog(
                onDismissRequest = { showTimePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        time = LocalTime(timePickerState.hour, timePickerState.minute).toString()
                        showTimePicker = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
                },
                text = { TimePicker(state = timePickerState) },
            )
        }
        Button(
            onClick = {
                reminderDate?.let { reminder ->
                    onConfirm(
                        items.filter {
                            it.id in selectedIds
                        }.map {
                            it.name
                        },
                        reminder
                    )
                }
            },
            enabled = canConfirm,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Confirm") }
    }
}