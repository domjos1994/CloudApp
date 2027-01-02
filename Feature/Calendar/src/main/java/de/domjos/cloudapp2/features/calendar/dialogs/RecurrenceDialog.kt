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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.key
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import java.util.Date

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

    val map = viewModel.getDayList()

    val recurrence = viewModel.getRecurrence(recurrenceString)

    val validateInterval: (String) -> Boolean = { i ->
        var result = false
        if(i.isNotBlank()) {
            try {
                val number = i.toInt()

                result = number > 0
            } catch (_: Exception) {}
        }
        result
    }
    val intervalOrDefault: (String) -> Int = { i ->
        var result = -1
        if(i.isNotBlank()) {
            try {
                val number = i.toInt()

                if(number > 0) {
                    result = number
                }
            } catch (_: Exception) {}
        }
        result
    }

    val validateCount: (String, end: RecurrenceEnd) -> Boolean = { c, e ->
        var result = false
        if(c.isNotBlank()) {
            try {
                val number = c.toInt()
                result = e != RecurrenceEnd.AFTER || number > 0
            } catch (_: Exception) {}
        }
        result
    }
    val countOrDefault: (String) -> Int = { i ->
        var result = -1
        if(i.isNotBlank()) {
            try {
                val number = i.toInt()

                if(number > 0) {
                    result = number
                }
            } catch (_: Exception) {}
        }
        result
    }


    val validateUntil: (Long, end: RecurrenceEnd) -> Boolean = { u, e ->
        var result = false
        if(e == RecurrenceEnd.DATE) {
            try {
                result = u > 0L
            } catch (_: Exception) {}
        } else {
            result = true
        }
        result
    }
    val validateByMonth: (List<Int>, type: RecurrenceType) -> Boolean = {m, t ->
        var result = false
        if(t == RecurrenceType.YEARLY) {
            if(m.isNotEmpty()) {
                result = m.all { it in (0..11) }
            }
        } else {
            result = true
        }
        result
    }
    val validateByMonthDay: (List<Int>, List<String>, type: RecurrenceType) -> Boolean = { m, b, t ->
        var result = false
        if((t == RecurrenceType.YEARLY || t == RecurrenceType.MONTHLY) && b.isEmpty()) {
            if(m.isNotEmpty()) {
                result = m.all { it in (1..31) }
            }
        } else {
            result = true
        }
        result
    }
    val validateBySetPos: (List<String>, type: RecurrenceType) -> Boolean = { m, t ->
        var result = false
        if(t == RecurrenceType.YEARLY || t == RecurrenceType.MONTHLY) {
            if(m.isNotEmpty()) {
                result = m.all {
                    try {
                        it.toInt() > 0
                    } catch (_: Exception) {false}
                }
            }
        } else {
            result = true
        }
        result
    }
    val validateByDay: (List<String>, List<Int>, type: RecurrenceType) -> Boolean = { m, b, t ->
        var result = false
        if(t != RecurrenceType.DAILY && t != RecurrenceType.NEVER  &&  (b.isEmpty() || t == RecurrenceType.WEEKLY)) {
            if(m.isNotEmpty()) {
                result = m.all { it in map.keys }
            }
        } else {
            result = true
        }
        result
    }

    var type by remember { mutableStateOf(recurrence.type) }
    var interval by remember { mutableStateOf(((recurrence.interval ?: 1).coerceAtLeast(1)).toString()) }
    var count by remember { mutableStateOf((recurrence.count?.takeIf { it > 0 } ?: -1).toString()) }
    var until by remember { mutableLongStateOf(recurrence.until ?: 0L) }
    var end by remember { mutableStateOf(
        try {
            if(until > 0) RecurrenceEnd.DATE else if(count.toInt() > 0) RecurrenceEnd.AFTER else RecurrenceEnd.NEVER
        } catch (_: Exception) {
            RecurrenceEnd.NEVER
        }
    ) }

    var byMonth by remember { mutableStateOf(recurrence.byMonth.orEmpty()) }
    var byMonthDay by remember { mutableStateOf(recurrence.byMonthDay.orEmpty()) }
    var byDay by remember { mutableStateOf(recurrence.byDay.orEmpty().ifEmpty { listOf("FR") }) }
    var bySetPos by remember { mutableStateOf(recurrence.bySetPos.orEmpty().ifEmpty { listOf("1") }.map { it.toString() }) }
    var dayNumber by remember { mutableStateOf(byMonthDay.isNotEmpty()) }


    var intervalValid by remember { mutableStateOf(validateInterval(interval)) }
    var countValid by remember { mutableStateOf(validateCount(count, end)) }
    var untilValid by remember { mutableStateOf(validateUntil(until, end)) }
    var byMonthValid by remember { mutableStateOf(validateByMonth(byMonth, type)) }
    var byMonthDayValid by remember { mutableStateOf(validateByMonthDay(byMonthDay, byDay, type)) }
    var bySetPosValid by remember { mutableStateOf(validateBySetPos(bySetPos, type)) }
    var byDayValid by remember { mutableStateOf(validateByDay(byDay, byMonthDay, type)) }

    val validate: () -> Unit = {
        intervalValid = validateInterval(interval)
        countValid = validateCount(count, end)
        untilValid = validateUntil(until, end)
        byMonthValid = validateByMonth(byMonth, type)
        byMonthDayValid = validateByMonthDay(byMonthDay, byDay, type)
        bySetPosValid = validateBySetPos(bySetPos, type)
        byDayValid = validateByDay(byDay, byMonthDay, type)
    }

    val context = LocalContext.current

    var showTypeDropdown by remember { mutableStateOf(false) }
    var showEndDropdown by remember { mutableStateOf(false) }
    var showDayDropdown by remember { mutableStateOf(false) }

    CADialogWrapper(
        title = stringResource(R.string.calendar_recurrence),
        onShowDialog = onDismiss,
        onSave = {
            var rec = Recurrence(type = type)

            if(rec.type != RecurrenceType.NEVER) {
                rec = rec.copy(interval = intervalOrDefault(interval))
                if(end == RecurrenceEnd.AFTER) {
                    rec = rec.copy(count = countOrDefault(count))
                } else if(end == RecurrenceEnd.DATE) {
                    rec = rec.copy(until = until)
                }
            }

            if(rec.type == RecurrenceType.WEEKLY) {
                rec = rec.copy(byDay = byDay)
            }
            if(rec.type == RecurrenceType.MONTHLY || rec.type == RecurrenceType.YEARLY) {
                rec = if(byMonthDay.isNotEmpty()) {
                    rec.copy(byMonthDay = byMonthDay)
                } else {
                    rec.copy(
                        bySetPos = bySetPos.map { it.toInt() },
                        byDay = byDay
                    )
                }
            }
            if(rec.type == RecurrenceType.YEARLY) {
                rec = rec.copy(byMonth = byMonth)
            }

            val data = viewModel.save(rec)
            onChange(data)
            onDismiss(false)
        },
        enabled = intervalValid && countValid && untilValid && byMonthValid && byMonthDayValid && bySetPosValid && byDayValid,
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
                                interval = "1"
                                count = "-1"
                                until = 0L
                                byDay = if(type == RecurrenceType.MONTHLY || type == RecurrenceType.YEARLY) listOf("FR") else listOf()
                                byMonth = listOf()
                                byMonthDay = listOf()
                                bySetPos = if(type == RecurrenceType.MONTHLY || type == RecurrenceType.YEARLY) listOf("1") else listOf()

                                validate()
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
                        value = interval,
                        onValueChange = {
                            interval = it
                            validate()
                        },
                        label = { Text(stringResource(R.string.calendar_recurrence_repeat)) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = scheme,
                        isError = !intervalValid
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
                    items = viewModel.getMonthNames(),
                    selectedItems = byMonth.map { viewModel.getMonthName(it - 1) },
                    onSelectionChange = { list ->
                        byMonth = list.mapNotNull { viewModel.monthNameToCalendarMonth(it)?.plus(1) }
                        validate()
                    },
                    getLabel = { it },
                    colorForeground = colorForeground,
                    isError = !byMonthValid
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
                    items = map.keys.toList(),
                    selectedItems = byDay,
                    onSelectionChange = { list ->
                        byDay = list
                        validate()
                    },
                    getLabel = { map[it] ?: "" },
                    colorForeground = colorForeground,
                    isError = !byDayValid
                )
            }
        }
        if(type == RecurrenceType.MONTHLY || type == RecurrenceType.YEARLY) {
            Row(modifier = Modifier.padding(top = 2.dp)) {
                Column(modifier = Modifier.weight(1f).padding(end = 2.dp)) {
                    RadioButton(
                        selected = dayNumber,
                        onClick = {
                            if(!dayNumber) {
                                dayNumber = true
                                bySetPos = listOf("1")
                                byDay = listOf()
                            } else {
                                dayNumber = false
                                byMonthDay = listOf()
                            }
                            validate()
                        }
                    )
                }
                Column(modifier = Modifier.weight(10f)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        key(byMonthDay) {
                            CAChipList(
                                items = (1..31).map { it.toString() },
                                selectedItems = byMonthDay.map { it.toString() },
                                onSelectionChange = { list ->
                                    byMonthDay = list.map { it.toInt() }
                                    validate()
                                },
                                getLabel = { it },
                                colorForeground = colorForeground,
                                enabled = dayNumber,
                                isError = !byMonthDayValid
                            )
                        }
                    }
                }
            }
        }
        if(type == RecurrenceType.MONTHLY || type == RecurrenceType.YEARLY) {
            Row(modifier = Modifier.padding(top = 2.dp)) {
                Column(modifier = Modifier.weight(1f).padding(end = 2.dp)) {
                    RadioButton(
                        selected = !dayNumber,
                        onClick = {
                            if(!dayNumber) {
                                dayNumber = true
                                bySetPos = listOf("1")
                                byDay = listOf()
                            } else {
                                dayNumber = false
                                byMonthDay = listOf()
                            }
                            validate()
                        }
                    )
                }
                Column(modifier = Modifier.weight(3f).padding(end = 2.dp)) {
                    OutlinedTextField(
                        value = bySetPos.firstOrNull() ?: "1",
                        onValueChange = {
                            bySetPos = listOf(it)
                            validate()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = scheme,
                        enabled = !dayNumber,
                        isError = !bySetPosValid
                    )
                }
                Column(modifier = Modifier.weight(7f)) {
                    OutlinedTextField(
                        value = map[byDay.firstOrNull() ?: "FR"] ?: "",
                        onValueChange = {},
                        readOnly = true,
                        enabled = !dayNumber,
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
                        },
                        isError = !byDayValid
                    )
                    DropdownMenu(
                        expanded = showDayDropdown,
                        onDismissRequest = { showDayDropdown = false }
                    ) {
                        map.forEach { entry ->
                            DropdownMenuItem(
                                onClick = {
                                    byDay = listOf(entry.key)
                                    showDayDropdown = false
                                    validate()
                                },
                                text = {
                                    Text(entry.value)
                                }
                            )
                        }
                    }
                }
            }
        }
        if(type != RecurrenceType.NEVER) {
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
                                            count = "-1"
                                            until = 0L
                                        }
                                        RecurrenceEnd.DATE -> {
                                            count = "-1"
                                        }
                                        else -> {
                                            until = 0L
                                        }
                                    }
                                    showEndDropdown = false
                                    validate()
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
                                value = count,
                                onValueChange = {
                                    count = it
                                    validate()
                                },
                                label = { Text(stringResource(R.string.calendar_recurrence_repeat_after)) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = scheme,
                                isError = !countValid
                            )
                        } else if(end == RecurrenceEnd.DATE) {
                            CADatePickerDocked(
                                date = Date(until),
                                onValueChange = { dt ->
                                    until = dt?.time ?: 0L
                                    validate()
                                },
                                showTime = false,
                                colors = scheme,
                                isError = !untilValid
                            )
                        }
                    }
                }
            }
        }
    }
}