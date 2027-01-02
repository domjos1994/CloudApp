/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.dialogs

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CADatePickerDocked
import java.time.Period
import kotlin.time.Duration
import java.util.Date

@Composable
fun CAAlarmDialog(
    onShowDialog: (Boolean) -> Unit,
    alarm: CAAlarm?,
    onUpdate: (CAAlarm)-> Unit,
    onDelete: (CAAlarm) -> Unit,
    colorForeground: Color,
    colorBackground: Color,
    showDuration: Boolean = true
) {
    val resDisplay = stringResource(R.string.calendar_alarm_type_notification)
    val resEmail = stringResource(R.string.calendar_alarm_type_email)
    val resAudio = stringResource(R.string.calendar_alarm_type_audio)
    val resBefore = stringResource(R.string.alarm_before)

    val map = mutableMapOf(
        d to resDisplay,
        e to resEmail,
        a to resAudio
    )
    val context = LocalContext.current

    var type by remember { mutableStateOf(alarm?.type ?: d) }
    var description by remember { mutableStateOf(alarm?.description ?: "") }
    var isDescriptionValid by remember { mutableStateOf(description.isNotBlank()) }

    var date by remember { mutableStateOf(if((alarm?.timestamp ?: 0L) == 0L) null else Date(alarm?.timestamp ?: 0L)) }

    var duration by remember { mutableStateOf(nearestDuration(alarm?.duration)) }
    var durationUnit by remember { mutableStateOf(nearestUnit(alarm?.duration)) }
    var durationBeforeAfter by remember { mutableStateOf(beforeOrAfter(alarm?.duration, context)) }
    var isDurationValid by remember { mutableStateOf(isNumber(duration)) }

    var isTimespanValid by remember { mutableStateOf(isTSValid(date, duration, durationUnit, durationBeforeAfter, context)) }

    var showTypeDropdown by remember { mutableStateOf(false) }
    var showDurationUnitDropDown by remember { mutableStateOf(false) }
    var showDurationBeforeAfterDropDown by remember { mutableStateOf(false) }

    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(message) {
        if(message != null) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    CADialogWrapper(
        title = stringResource(R.string.calendar_alarm),
        onShowDialog = onShowDialog,
        onSave = {
            try {
                val dur = if(showDuration) {
                    val dbl = duration.toIntOrNull()
                    if(dbl != null) {
                        val prefix = if(durationBeforeAfter == resBefore) "-" else ""
                        when (durationUnit) {
                            "d" -> {
                                "${prefix}P${dbl}D"
                            }
                            "w" -> {
                                "${prefix}P${dbl * 7}D"
                            }
                            else -> {
                                "${prefix}PT${dbl}${durationUnit.uppercase()}"
                            }
                        }
                    } else { null }
                } else { null }

                val alarm = CAAlarm(type, description, date?.time ?: 0L, dur)
                onUpdate(alarm)
                onShowDialog(false)
            } catch (ex: Exception) {
                message = ex.message
            }
        },
        buttons = { colors ->
            IconButton(
                onClick = {
                    try {
                        val alarm = CAAlarm(type, description, date?.time ?: 0L, duration)
                        onDelete(alarm)
                        onShowDialog(false)
                    } catch (ex: Exception) {
                        message = ex.message
                    }
                },
                colors = colors
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.calendar_alarm_delete)
                )
            }
        },
        enabled = isDescriptionValid && isDurationValid && isTimespanValid,
        colorBackground = colorBackground,
        colorForeground = colorForeground
    ) { scheme ->
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
            OutlinedTextField(
                value = when(type) {
                    d -> resDisplay
                    e -> resEmail
                    else -> resAudio
                },
                onValueChange = {},
                readOnly = true,
                label = { Text(text = stringResource(R.string.calendar_alarm_type)) },
                modifier = Modifier.fillMaxWidth(),
                colors = scheme,
                trailingIcon = {
                    Column {
                        IconButton(
                            onClick = {
                                showTypeDropdown = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = stringResource(R.string.calendar_alarm_type)
                            )
                        }
                    }
                }
            )
            DropdownMenu(
                expanded = showTypeDropdown,
                onDismissRequest = { showTypeDropdown = false }
            ) {
                map.forEach { (key, value) ->
                    DropdownMenuItem(
                        text = { Text(value) },
                        onClick = {
                            type = key
                            showTypeDropdown = false
                        }
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
            OutlinedTextField(
                value = description,
                onValueChange = {
                    description = it
                    isDescriptionValid = description.isNotBlank()
                },
                label = { Text(text = stringResource(R.string.calendar_alarm_description)) },
                modifier = Modifier.fillMaxWidth(),
                colors = scheme,
                isError = !isDescriptionValid
            )
        }
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
            CADatePickerDocked(
                date = date,
                onValueChange = {
                    date = it
                    isTimespanValid = isTSValid(date, duration, durationUnit, durationBeforeAfter, context)
                },
                label = { Text(text = stringResource(R.string.calendar_alarm_date)) },
                isError = !isTimespanValid,
                modifier = Modifier.fillMaxWidth(),
                colors = scheme
            )
        }
        if(showDuration) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                OutlinedTextField(
                    value = duration,
                    onValueChange = {
                        duration = it
                        isDurationValid = isNumber(duration)
                        isTimespanValid = isTSValid(date, duration, durationUnit, durationBeforeAfter, context)
                    },
                    label = { Text(text = stringResource(R.string.calendar_alarm_duration)) },
                    isError = !isTimespanValid || !isDurationValid,
                    leadingIcon = {
                        Row(
                            modifier = Modifier.height(50.dp).clickable {
                                showDurationBeforeAfterDropDown = true
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = durationBeforeAfter
                            )
                            Text(durationBeforeAfter)
                            VerticalDivider(Modifier.padding(start = 2.dp, end = 2.dp))
                        }
                        DropdownMenu(
                            expanded = showDurationBeforeAfterDropDown,
                            onDismissRequest = {
                                showDurationBeforeAfterDropDown = false
                            }
                        ) {
                            listOf(stringResource(R.string.alarm_before), stringResource(R.string.alarm_after)).forEach { beforeAfter ->
                                DropdownMenuItem(
                                    text = { Text(beforeAfter) },
                                    onClick = {
                                        durationBeforeAfter = beforeAfter
                                        isTimespanValid = isTSValid(date, duration, durationUnit, durationBeforeAfter, context)
                                        showDurationBeforeAfterDropDown = false
                                    }
                                )
                            }
                        }
                    },
                    trailingIcon = {
                        Row(
                            modifier = Modifier.height(50.dp).clickable {
                                showDurationUnitDropDown= true
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerticalDivider(Modifier.padding(start = 2.dp, end = 2.dp))
                            Text(durationUnit)
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = durationUnit
                            )
                        }
                        DropdownMenu(
                            expanded = showDurationUnitDropDown,
                            onDismissRequest = {
                                showDurationUnitDropDown = false
                            }
                        ) {
                            listOf("s", "m", "h", "d", "w").forEach { unit ->
                                DropdownMenuItem(
                                    text = { Text(unit) },
                                    onClick = {
                                        durationUnit = unit
                                        isTimespanValid = isTSValid(date, duration, durationUnit, durationBeforeAfter, context)
                                        showDurationUnitDropDown = false
                                    }
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = scheme
                )
            }
        }
    }

}

private fun isNumber(text: String): Boolean {
    try {
        if(text.isNotBlank()) {
            val n = text.toDouble()
            return n > 0.0
        }
        return true
    } catch (_: Exception) {}
    return false
}

private fun isTSValid(date: Date?, text: String, unit: String, beforeAfter: String, context: Context): Boolean {
    try {
        if(text.isNotBlank() && unit.isNotBlank()) {
            val prefix = if(beforeAfter == context.getString(R.string.alarm_before)) "-" else ""
            if(unit == "d" || unit == "w") {
                Period.parse("${prefix}P${text}${unit.uppercase()}")
            } else {
                Duration.parse("${prefix}PT${text}${unit.uppercase()}")
            }
            return true
        } else {
            return date != null
        }
    } catch (_: Exception) {}
    return false
}

private fun nearestUnit(duration: String?): String {
    try {
        val dur = if(duration?.isBlank() == true) null else Duration.parse(duration ?: "")
        if(dur != null) {
            if(dur.inWholeSeconds < 0) {
                if((dur.inWholeDays * -1 > 7) && (dur.inWholeDays * -1) % 7 == 0L) return "w"
                if(dur.inWholeDays * -1 > 1) return "d"
                if(dur.inWholeHours * -1 > 1) return "h"
                if(dur.inWholeMinutes * -1 > 1) return "m"
                if(dur.inWholeSeconds * -1 > 1) return "s"
            } else {
                if((dur.inWholeDays > 7) && dur.inWholeDays % 7 == 0L) return "w"
                if(dur.inWholeDays > 1) return "d"
                if(dur.inWholeHours > 1) return "h"
                if(dur.inWholeMinutes > 1) return "m"
                if(dur.inWholeSeconds > 1) return "s"
            }
        }
    } catch (_: Exception) {}
    return "h"
}

private fun nearestDuration(duration: String?): String {
    try {
        val dur = if(duration?.isBlank() == true) null else Duration.parse(duration ?: "")
        if(dur != null) {
            if(dur.inWholeSeconds < 0) {
                if ((dur.inWholeDays * -1 > 7) && (dur.inWholeDays * -1) % 7 == 0L) return ((dur.inWholeDays * -1) % 7).toString()
                if (dur.inWholeDays * -1 > 1) return (dur.inWholeDays * -1).toString()
                if (dur.inWholeHours * -1 > 1) return (dur.inWholeHours * -1).toString()
                if (dur.inWholeMinutes * -1 > 1) return (dur.inWholeMinutes * -1).toString()
                if (dur.inWholeSeconds * -1 > 1) return (dur.inWholeSeconds * -1).toString()
            } else {
                if ((dur.inWholeDays > 7) && dur.inWholeDays % 7 == 0L) return (dur.inWholeDays % 7).toString()
                if (dur.inWholeDays > 1) return dur.inWholeDays.toString()
                if (dur.inWholeHours > 1) return dur.inWholeHours.toString()
                if (dur.inWholeMinutes > 1) return dur.inWholeMinutes.toString()
                if (dur.inWholeSeconds > 1) return dur.inWholeSeconds.toString()
            }
        }
    } catch (_: Exception) {}
    return ""
}

private fun beforeOrAfter(duration: String?, context: Context): String {
    try {
        val dur = if(duration?.isBlank() == true) null else Duration.parse(duration ?: "")
        if(dur != null) {
            return if (dur.inWholeSeconds < 0) {
                context.getString(R.string.alarm_before)
            } else {
                context.getString(R.string.alarm_after)
            }
        }
    } catch (_: Exception) {}
    return context.getString(R.string.alarm_before)
}

data class CAAlarm(val type: String, val description: String, val timestamp: Long? = 0L, val duration: String? = "")

private const val d = "DISPLAY"
private const val e = "EMAIL"
private const val a = "AUDIO"