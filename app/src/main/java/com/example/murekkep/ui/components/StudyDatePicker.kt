package com.example.murekkep.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.logic.MILLIS_PER_DAY
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val RecordsLocale = Locale.forLanguageTag("tr-TR")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudyDatePicker(day: Long, today: Long? = null, onSelect: (Long) -> Unit, onDismiss: () -> Unit) {
    val currentConfiguration = LocalConfiguration.current
    val turkish = remember(currentConfiguration) {
        Configuration(currentConfiguration).apply { setLocale(RecordsLocale) }
    }
    val selectableDays = remember(today) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                today == null || Math.floorDiv(utcTimeMillis, MILLIS_PER_DAY) <= today
        }
    }
    CompositionLocalProvider(LocalConfiguration provides turkish) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = day * MILLIS_PER_DAY,
            initialDisplayedMonthMillis = day * MILLIS_PER_DAY,
            selectableDates = selectableDays
        )
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    onClick = { picker.selectedDateMillis?.let { onSelect(Math.floorDiv(it, MILLIS_PER_DAY)) } },
                    enabled = picker.selectedDateMillis != null
                ) { Text(stringResource(R.string.records_select_date)) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(
                state = picker,
                showModeToggle = false,
                title = {
                    Text(stringResource(R.string.records_choose_date), modifier = Modifier.padding(start = 24.dp, top = 16.dp))
                },
                headline = {
                    val selection = picker.selectedDateMillis?.let { formatStudyDate(Math.floorDiv(it, MILLIS_PER_DAY)) }
                    if (selection != null) {
                        Text(selection, modifier = Modifier.padding(horizontal = 24.dp))
                    }
                }
            )
        }
    }
}

internal fun formatStudyDate(day: Long, includeWeekday: Boolean = true): String =
    SimpleDateFormat(if (includeWeekday) "d MMMM yyyy, EEEE" else "d MMMM yyyy", RecordsLocale).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date(day * MILLIS_PER_DAY))
