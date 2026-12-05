/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar.dialogs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CAChipList
import de.domjos.cloudapp2.core.ui.components.CADatePickerDocked
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.features.calendar.model.Recurrence
import de.domjos.cloudapp2.features.calendar.model.RecurrenceEnd
import de.domjos.cloudapp2.features.calendar.model.RecurrenceType
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun RecurrenceDialog(
    onDismiss: (Boolean) -> Unit,
    recurrenceString: String,
    onChange: (String) -> Unit,
    colorForeground: Color,
    colorBackground: Color,
    viewModel: RecurrenceDialogViewModel = hiltViewModel()
) {
    LogViewModel.Init(viewModel)

    val recurrence = viewModel.getRecurrence(recurrenceString)

    var type by remember { mutableStateOf(recurrence.type) }
    var interval by remember { mutableIntStateOf((recurrence.interval ?: 1).coerceAtLeast(1)) }
    var count by remember { mutableIntStateOf(recurrence.count?.takeIf { it > 0 } ?: -1) }
    var until by remember { mutableLongStateOf(recurrence.until ?: 0L) }
    var end by remember { mutableStateOf(
        if(until > 0) RecurrenceEnd.DATE else if(count > 0) RecurrenceEnd.AFTER else RecurrenceEnd.NEVER
    ) }

    var byMonth by remember { mutableStateOf(recurrence.byMonth.orEmpty()) }
    var byMonthDay by remember { mutableStateOf(recurrence.byMonthDay.orEmpty()) }
    var byDay by remember { mutableStateOf(recurrence.byDay.orEmpty()) }
    var bySetPos by remember { mutableStateOf(recurrence.bySetPos.orEmpty()) }
    val context = LocalContext.current

    var showTypeDropdown by remember { mutableStateOf(false) }
    var showEndDropdown by remember { mutableStateOf(false) }
    var showDayDropdown by remember { mutableStateOf(false) }

    CADialogWrapper(
        title = stringResource(R.string.calendar_recurrence),
        onShowDialog = onDismiss,
        onSave = {
            val rec = if(type == RecurrenceType.NEVER) {
                Recurrence(type)
            } else {
                recurrence.copy(
                    type = type,
                    interval = interval,
                    count = count,
                    until = until,
                    byMonth = byMonth,
                    byMonthDay = byMonthDay,
                    byDay = byDay,
                    bySetPos = bySetPos
                )
            }

            val data = viewModel.save(rec)
            onChange(data)
            onDismiss(false)
        },
        enabled = when (type) {
            RecurrenceType.YEARLY -> {
                byMonth.isNotEmpty() && interval > 0 && (byMonthDay.isNotEmpty() || (bySetPos.isNotEmpty() && byDay.isNotEmpty()))
            }
            RecurrenceType.MONTHLY -> {
                interval > 0 && (byMonthDay.isNotEmpty() || (bySetPos.isNotEmpty() && byDay.isNotEmpty()))
            }
            RecurrenceType.WEEKLY -> {
                interval > 0 && byDay.isNotEmpty()
            }
            RecurrenceType.DAILY -> {
                interval > 0
            }
            else -> {
                true
            }
        },
        colorForeground = colorForeground,
        colorBackground = colorBackground
    ) { scheme ->
        Row {
            Column(
                modifier = Modifier.weight(6f)
            ) {
                OutlinedTextField(
                    value = type.toLocaleString(context),
                    onValueChange = {},
                    label = { Text(stringResource(R.string.calendar_recurrence_type)) },
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = scheme,
                    trailingIcon = {
                        IconButton(
                            onClick = { showTypeDropdown = !showTypeDropdown }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = stringResource(R.string.calendar_recurrence_type)
                            )
                        }
                    }
                )
                DropdownMenu(
                    expanded = showTypeDropdown,
                    onDismissRequest = { showTypeDropdown = false }
                ) {
                    RecurrenceType.entries.forEach { entry ->
                        DropdownMenuItem(
                            onClick = {
                                type = entry
                                showTypeDropdown = false
                            },
                            text = {
                                Text(entry.toLocaleString(context))
                            }
                        )
                    }
                }
            }
            if(type != RecurrenceType.NEVER) {
                Column(
                    modifier = Modifier.weight(4f).padding(start = 2.dp)
                ) {
                    OutlinedTextField(
                        value = interval.toString(),
                        onValueChange = {
                            try {
                                interval = it.toInt()
                            } catch (_: Exception) {}
                        },
                        label = { Text(stringResource(R.string.calendar_recurrence_repeat)) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = scheme
                    )
                }
            }
        }
        if(type == RecurrenceType.YEARLY) {
            Row(modifier = Modifier.padding(top = 2.dp)) {
                Text(
                    text = stringResource(R.string.calendar_recurrence_at_month),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = colorForeground
                )
            }
            Row(modifier = Modifier.padding(top = 2.dp).horizontalScroll(rememberScrollState())) {
                CAChipList(
                    items = getMonthNames(),
                    selectedItems = byMonth.map { getMonthName(it - 1) },
                    onSelectionChange = { list ->
                        byMonth = list.mapNotNull { monthNameToCalendarMonth(it)?.plus(1) }
                    },
                    getLabel = { it },
                    colorForeground = colorForeground
                )
            }
        }
        if(type == RecurrenceType.WEEKLY) {
            Row(modifier = Modifier.padding(top = 2.dp)) {
                Text(
                    text = stringResource(R.string.calendar_recurrence_at_day),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = colorForeground
                )
            }
            Row(modifier = Modifier.padding(top = 2.dp).horizontalScroll(rememberScrollState())) {
                CAChipList(
                    items = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"),
                    selectedItems = byDay,
                    onSelectionChange = { list ->
                        byDay = list
                    },
                    getLabel = { it },
                    colorForeground = colorForeground
                )
            }
        }
        if(type == RecurrenceType.MONTHLY || type == RecurrenceType.YEARLY) {
            Row(modifier = Modifier.padding(top = 2.dp).horizontalScroll(rememberScrollState())) {
                CAChipList(
                    items = (1..31).map { it.toString() },
                    selectedItems = byMonthDay.map { it.toString() },
                    onSelectionChange = { list ->
                        byMonthDay = list.map { it.toInt() }
                    },
                    getLabel = { it },
                    colorForeground = colorForeground
                )
            }
        }
        if(type == RecurrenceType.MONTHLY || type == RecurrenceType.YEARLY) {
            Row(modifier = Modifier.padding(top = 2.dp)) {
                Column(modifier = Modifier.weight(3f).padding(end = 2.dp)) {
                    OutlinedTextField(
                        value = bySetPos.firstOrNull()?.toString() ?: "1",
                        onValueChange = {
                            try {
                                bySetPos = listOf(it.toInt())
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = scheme
                    )
                }
                Column(modifier = Modifier.weight(7f)) {
                    OutlinedTextField(
                        value = byDay.firstOrNull() ?: "Fr",
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = scheme,
                        trailingIcon = {
                            IconButton(
                                onClick = { showDayDropdown = !showDayDropdown }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = stringResource(R.string.calendar_recurrence_type)
                                )
                            }
                        }
                    )
                    DropdownMenu(
                        expanded = showDayDropdown,
                        onDismissRequest = { showDayDropdown = false }
                    ) {
                        listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach { entry ->
                            DropdownMenuItem(
                                onClick = {
                                    byDay = listOf(entry)
                                    showDayDropdown = false
                                },
                                text = {
                                    Text(entry)
                                }
                            )
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.padding(top = 2.dp)) {
            Column(
                modifier = Modifier.weight(3f)
            ) {
                OutlinedTextField(
                    value = end.toLocaleString(context),
                    onValueChange = {},
                    label = { Text(stringResource(R.string.calendar_recurrence_repeat_end)) },
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = scheme,
                    trailingIcon = {
                        IconButton(
                            onClick = { showEndDropdown = !showEndDropdown }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = stringResource(R.string.calendar_recurrence_type)
                            )
                        }
                    }
                )
                DropdownMenu(
                    expanded = showEndDropdown,
                    onDismissRequest = { showEndDropdown = false }
                ) {
                    RecurrenceEnd.entries.forEach { entry ->
                        DropdownMenuItem(
                            onClick = {
                                end = entry
                                when (end) {
                                    RecurrenceEnd.NEVER -> {
                                        count = -1
                                        until = 0L
                                    }
                                    RecurrenceEnd.DATE -> {
                                        count = -1
                                    }
                                    else -> {
                                        until = 0L
                                    }
                                }
                                showEndDropdown = false
                            },
                            text = {
                                Text(entry.toLocaleString(context))
                            }
                        )
                    }
                }
            }
            if(end != RecurrenceEnd.NEVER) {
                Column(
                    modifier = Modifier.weight(5f).padding(start = 2.dp)
                ) {
                    if(end == RecurrenceEnd.AFTER) {
                        OutlinedTextField(
                            value = count.toString(),
                            onValueChange = {
                                try {
                                    count = it.toInt()
                                } catch (_: Exception) {}
                            },
                            label = { Text(stringResource(R.string.calendar_recurrence_repeat_after)) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = scheme
                        )
                    } else if(end == RecurrenceEnd.DATE) {
                        CADatePickerDocked(
                            date = Date(until),
                            onValueChange = { dt ->
                                until = dt?.time ?: 0L
                            },
                            showTime = false,
                            colors = scheme
                        )
                    }
                }
            }
        }
    }
}

fun getMonthNames(): List<String> {
    val names = mutableListOf<String>()
    for(index in 0..11) {
        names.add(getMonthName(index))
    }

    return names.filter { it.isNotBlank() }
}

fun getMonthName(index: Int): String {
    val locale = Locale.getDefault()
    val style = Calendar.SHORT
    val cal = Calendar.getInstance(locale).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.MONTH, index)
    }
    return cal.getDisplayName(Calendar.MONTH, style, locale).orEmpty()
}

fun monthNameToCalendarMonth(monthName: String): Int? {
    val locale = Locale.getDefault()
    val style = Calendar.SHORT
    val normalized = monthName.trim().lowercase(locale)
    if (normalized.isEmpty()) return null

    val cal = Calendar.getInstance(locale)

    val displayNames = cal.getDisplayNames(Calendar.MONTH, style, locale) ?: return null
    for ((name, monthIndex) in displayNames) {
        if (name.trim().lowercase(locale) == normalized) {
            return monthIndex // 0..11 (Calendar.JANUARY..Calendar.DECEMBER)
        }
    }
    return null
}