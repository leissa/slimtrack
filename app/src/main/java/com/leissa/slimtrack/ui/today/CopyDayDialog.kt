@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.leissa.slimtrack.ui.today

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Asks for the day whose meals are copied to [target], starting at the day before it. */
@Composable
fun CopyDayDialog(
    target: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onCopy: (LocalDate) -> Unit,
) {
    val selectable = remember(target, today) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val date = pickerDate(utcTimeMillis)
                return date != target && !date.isAfter(today)
            }

            override fun isSelectableYear(year: Int): Boolean = year <= today.year
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = target.minusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = selectable,
    )
    val source = state.selectedDateMillis?.let(::pickerDate)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { source?.let(onCopy) }, enabled = source != null) { Text("Copy") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(
            state = state,
            title = { Text("Copy all meals from", Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)) },
            modifier = Modifier.verticalScroll(rememberScrollState()),
        )
    }
}

/** The date picker works in UTC midnights, whatever the device's time zone is. */
private fun pickerDate(utcMillis: Long): LocalDate =
    Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
