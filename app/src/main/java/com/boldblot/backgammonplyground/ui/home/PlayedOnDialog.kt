package com.boldblot.backgammonplyground.ui.home

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.data.dayOf
import java.time.LocalDate
import java.time.ZoneOffset

private const val DAY_MS = 86_400_000L

/** The day an imported match was played ([playedAt], null when not known); [onSave] gets the day picked, null for "Not known". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayedOnDialog(playedAt: Long?, onDismiss: () -> Unit, onSave: (LocalDate?) -> Unit) {
    val today = LocalDate.now()
    // The picker counts days in UTC.
    val state = rememberDatePickerState(
        initialSelectedDateMillis = playedAt?.let { dayOf(it).toEpochDay() * DAY_MS },
        yearRange = 1970..today.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today.toEpochDay() * DAY_MS
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis != null,
                onClick = { state.selectedDateMillis?.let { onSave(java.time.Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } },
            ) { Text("Save") }
        },
        dismissButton = {
            if (playedAt != null) TextButton(onClick = { onSave(null) }) { Text("Not known") }
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    ) {
        // Scrolls where the phone lies on its side and the calendar is higher than the screen.
        DatePicker(
            state, Modifier.verticalScroll(rememberScrollState()),
            title = { Text("When was this match played?", Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)) },
        )
    }
}
