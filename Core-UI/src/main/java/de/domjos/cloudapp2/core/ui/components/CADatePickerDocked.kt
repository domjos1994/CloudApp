/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CADatePickerDocked(
    date: Date?,
    onValueChange: (Date?) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    showTime: Boolean = true,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors()
) {
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // 1. UTC-Millis berechnen, die Material3 DatePicker erwartet
    val initialDateMillisForPicker = remember(date) {
        date?.let {
            val localDate = it.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
            localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDateMillisForPicker
    )

    // 2. WICHTIG: Wenn sich `date` von außen ändert (z.B. API-Load), den Picker-State aktualisieren!
    LaunchedEffect(initialDateMillisForPicker) {
        if (datePickerState.selectedDateMillis != initialDateMillisForPicker) {
            datePickerState.selectedDateMillis = initialDateMillisForPicker
        }
    }

    val cal = remember(date) {
        if (date != null) {
            Calendar.getInstance().apply { time = date }
        } else null
    }

    val timePickerState = rememberTimePickerState(
        initialHour = cal?.get(Calendar.HOUR_OF_DAY) ?: 0,
        initialMinute = cal?.get(Calendar.MINUTE) ?: 0,
        is24Hour = true
    )

    // 3. Wenn der User ein Datum im DatePicker anklickt
    LaunchedEffect(datePickerState.selectedDateMillis, timePickerState.hour, timePickerState.minute) {
        val millis = datePickerState.selectedDateMillis
        if (millis != null) {
            // Aus UTC DatePicker Millis das lokale LocalDate machen
            val localDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
            val zonedDateTime = localDate
                .atTime(timePickerState.hour, timePickerState.minute)
                .atZone(ZoneId.systemDefault())

            val newDate = Date(zonedDateTime.toInstant().toEpochMilli())
            if (newDate != date) {
                onValueChange(newDate)
            }
        }
    }

    // Text für das Textfeld aufbereiten
    val formattedDisplayDate = remember(date, showTime) {
        date?.let { convertMillisToDate(context, it.time, showTime) } ?: ""
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = formattedDisplayDate,
            onValueChange = {
                if (it.isBlank()) {
                    onValueChange(null)
                } else {
                    onValueChange(convertStringToDate(context, it, showTime))
                }
            },
            label = label,
            placeholder = {
                if (showTime) {
                    Text(stringResource(R.string.sys_dt_format), color = colors.focusedTextColor)
                } else {
                    Text(stringResource(R.string.sys_d_format), color = colors.focusedTextColor)
                }
            },
            readOnly = true,
            trailingIcon = if (showTime) {
                {
                    IconButton(onClick = { showTimePicker = !showTimePicker }) {
                        Icon(
                            painterResource(id = R.drawable.ic_time),
                            contentDescription = stringResource(R.string.date_picker_time),
                            tint = colors.focusedTextColor
                        )
                    }
                }
            } else null,
            leadingIcon = {
                IconButton(onClick = { showDatePicker = !showDatePicker }) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = stringResource(R.string.date_picker_date),
                        tint = colors.focusedTextColor
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            isError = isError,
            colors = colors
        )

        if (showDatePicker) {
            Popup(
                onDismissRequest = { showDatePicker = false },
                alignment = Alignment.TopStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = 64.dp)
                        .shadow(elevation = 4.dp)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp)
                ) {
                    DatePicker(
                        state = datePickerState,
                        showModeToggle = true
                    )
                }
            }
        }

        if (showTimePicker) {
            Popup(
                onDismissRequest = { showTimePicker = false },
                alignment = Alignment.TopStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = 64.dp)
                        .shadow(elevation = 4.dp)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp)
                ) {
                    TimePicker(
                        state = timePickerState
                    )
                }
            }
        }
    }
}

private fun convertMillisToDate(context: Context, millis: Long, showTime: Boolean): String {
    val formatter = if (showTime) {
        SimpleDateFormat(context.getString(R.string.sys_format), Locale.getDefault())
    } else {
        SimpleDateFormat(context.getString(R.string.sys_format_date), Locale.getDefault())
    }
    return formatter.format(Date(millis))
}

private fun convertStringToDate(context: Context, date: String, showTime: Boolean): Date {
    return try {
        val formatter = if (showTime) {
            SimpleDateFormat(context.getString(R.string.sys_format), Locale.getDefault())
        } else {
            SimpleDateFormat(context.getString(R.string.sys_format_date), Locale.getDefault())
        }
        formatter.parse(date) ?: Date()
    } catch (_: Exception) {
        Date()
    }
}

@PreviewFontScale
@Composable
private fun CADatePickerPreview() {
    CloudAppTheme {
        CADatePickerDocked(Date(), {})
    }
}