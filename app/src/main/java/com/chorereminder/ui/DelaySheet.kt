package com.chorereminder.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chorereminder.domain.DELAY_REMINDER_TIME
import com.chorereminder.domain.DelayOption
import com.chorereminder.ui.theme.glassCardTint
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/**
 * Shared duration picker for delaying a chore -- used from Home (swipe/long-press),
 * the notification-tap confirmation screen, and the Delay action on the notification
 * itself. One sheet, one place that knows the available durations.
 *
 * [dueDate] keeps every option from landing before the chore is actually due --
 * the date picker can't select on/before it, matching [com.chorereminder.domain.resolve]'s
 * own anchor for the preset durations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DelaySheet(
    dueDate: LocalDate,
    today: LocalDate,
    onSelect: (DelayOption) -> Unit,
    onDismiss: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    // Date picked but time not yet chosen -- the time step opens immediately after.
    var dateAwaitingTime by remember { mutableStateOf<LocalDate?>(null) }
    val earliestSelectable = maxOf(today, dueDate)

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = glassCardTint) {
        Column(Modifier.padding(horizontal = 8.dp).padding(bottom = 16.dp)) {
            Text(
                "Delay this chore",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (dueDate.isAfter(today)) {
                Text(
                    "Not due until ${formatDate(dueDate)} -- delays land after that.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                )
            }
            DelayOptionRow("1 hour") { onSelect(DelayOption.OneHour) }
            DelayOptionRow("3 hours") { onSelect(DelayOption.ThreeHours) }
            DelayOptionRow("Tomorrow") { onSelect(DelayOption.Tomorrow) }
            DelayOptionRow("Pick a date & time") { showDatePicker = true }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = earliestSelectable.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isAfter(earliestSelectable)
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        dateAwaitingTime = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("Next") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = state)
        }
    }

    dateAwaitingTime?.let { date ->
        val timeState = rememberTimePickerState(
            initialHour = DELAY_REMINDER_TIME.hour,
            initialMinute = DELAY_REMINDER_TIME.minute,
        )
        TimePickerDialog(
            onDismissRequest = { dateAwaitingTime = null },
            title = { Text("Delay until", style = MaterialTheme.typography.labelMedium) },
            confirmButton = {
                TextButton(onClick = {
                    dateAwaitingTime = null
                    onSelect(DelayOption.PickedDate(date, LocalTime.of(timeState.hour, timeState.minute)))
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { dateAwaitingTime = null }) { Text("Cancel") }
            },
        ) {
            TimePicker(state = timeState)
        }
    }
}

@Composable
private fun DelayOptionRow(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
    }
}
