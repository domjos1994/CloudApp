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
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.compose.ui.platform.LocalLocale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CADatePickerDocked(date: Date?, onValueChange: (Date?) -> Unit, modifier: Modifier = Modifier, label: @Composable (() -> Unit)? = null, isError: Boolean = false, showTime: Boolean = true, colors: TextFieldColors = OutlinedTextFieldDefaults.colors()) {
    var cal: Calendar? =  Calendar.getInstance(LocalLocale.current.platformLocale)
    if(date != null) {
        cal?.time = date
    } else {
       cal = null
    }
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val initialDateMillisForPicker = remember(date) {
        date?.let {
            // Get the local date from the input 'date'
            val localDate = it.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
            // Convert that local date's start of day to milliseconds in the system's default zone
            localDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDateMillisForPicker
    )

    val timePickerState = if(cal != null && showTime) {
        rememberTimePickerState(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true)
    } else {
        rememberTimePickerState(0, 0, true)
    }
    val selectedDate = datePickerState.selectedDateMillis?.let { millis ->
        val tzm = millis + TimeZone.getDefault().rawOffset + 1
        val zoneId = ZoneId.systemDefault()
        val localDate = Instant.ofEpochMilli(tzm).atZone(zoneId).toLocalDate()

        val zonedDateTime = localDate
            .atTime(timePickerState.hour, timePickerState.minute)
            .atZone(zoneId)

        val correctedMillis = zonedDateTime.toInstant().toEpochMilli()

        onValueChange(Date(correctedMillis))
        convertMillisToDate(context, correctedMillis, showTime)
    } ?: ""

    Box(
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedDate,
            onValueChange = {
                onValueChange(convertStringToDate(context, it, showTime))
            },
            label = label,
            placeholder = {
                if(showTime) {
                    Text(stringResource(R.string.sys_dt_format))
                } else {
                    Text(stringResource(R.string.sys_d_format))
                }
            },
            readOnly = true,
            trailingIcon = {
                if(showTime) {
                    IconButton(onClick = { showTimePicker = !showTimePicker }) {
                        Icon(
                            painterResource(id = R.drawable.ic_time),
                            contentDescription = stringResource(R.string.date_picker_time),
                            tint = colors.focusedTextColor
                        )
                    }
                }
            },
            leadingIcon = {
                IconButton(onClick = { showDatePicker = !showDatePicker }) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = stringResource(R.string.date_picker_date),
                        tint = colors.focusedTextColor
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth(),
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
    val formatter = if(showTime) {
        SimpleDateFormat(context.getString(R.string.sys_format), Locale.getDefault())
    } else {
        SimpleDateFormat(context.getString(R.string.sys_format_date), Locale.getDefault())
    }
    return formatter.format(Date(millis))
}

private fun convertStringToDate(context: Context, date: String, showTime: Boolean): Date {
    val formatter = if(showTime) {
        SimpleDateFormat(context.getString(R.string.sys_format), Locale.getDefault())
    } else {
        SimpleDateFormat(context.getString(R.string.sys_format_date), Locale.getDefault())
    }
    return formatter.parse(date) ?: Date()
}

@PreviewFontScale
@Composable
private fun CADatePickerPreview() {
    CloudAppTheme {
        CADatePickerDocked(Date(), {})
    }
}