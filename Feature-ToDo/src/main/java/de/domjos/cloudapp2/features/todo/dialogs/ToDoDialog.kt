/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.todo.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CADatePickerDocked
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.todo.Status
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import de.domjos.cloudapp2.core.ui.extensions.isColorValid
import de.domjos.cloudapp2.core.ui.extensions.toColor
import java.util.Date
import kotlin.math.roundToInt

@Composable
fun ToDoDialog(
    onShowDialog: (Boolean) -> Unit,
    groups: List<Group>,
    group: Group?,
    toDoItem: ToDoItem?,
    onSave: (ToDoItem) -> Unit,
    colorBackground: Color,
    colorForeground: Color) {
    val context = LocalContext.current

    var summary by remember { mutableStateOf(TextFieldValue(toDoItem?.summary ?: "")) }
    var isSummaryValid by remember { mutableStateOf(summary.text.isNotEmpty()) }
    val label = groups.find { it.id == (toDoItem?.groupId ?: (group?.id ?: 0 )) }?.label ?: ""
    var list by remember { mutableStateOf(TextFieldValue(label))}
    var isListValid by remember { mutableStateOf(list.text.isNotEmpty()) }
    var showListDropDown by remember { mutableStateOf(false) }
    var start by remember { mutableStateOf(toDoItem?.start) }
    var end by remember { mutableStateOf(toDoItem?.end) }
    var status by remember { mutableStateOf(toDoItem?.status?.getLabel(context) ?: "") }
    val rStatus = remember { mutableStateOf(toDoItem?.status ?: Status.IN_PROCESS) }

    val priority = rememberSliderState(
        value = toDoItem?.priority?.toFloat() ?: 4f,
        steps = 10,
        trackRange = 0f..9f
    )
    val completed = rememberSliderState(
        value = toDoItem?.completed?.toFloat() ?: 30f,
        steps = 101,
        trackRange = 0f..100f
    )
    var location by remember { mutableStateOf(TextFieldValue(toDoItem?.location ?: "")) }
    var url by remember { mutableStateOf(TextFieldValue(toDoItem?.url ?: "")) }
    var categories by remember { mutableStateOf(TextFieldValue(toDoItem?.categories ?: "")) }

    CADialogWrapper(
        stringResource(R.string.todos),
        onShowDialog,
        {
            val selectedList = groups.find { it.label == list.text }?.id ?: 0

            val id = toDoItem?.id ?: 0L
            val uid = toDoItem?.uid ?: ""
            val path = toDoItem?.path ?: ""

            val intCompleted = completed.value.roundToInt()
            val intPriority = priority.value.roundToInt()

            val item = ToDoItem(
                id = id,
                uid = uid,
                summary = summary.text,
                start = start,
                end = end,
                status = rStatus.value,
                completed = intCompleted,
                priority = intPriority,
                location = location.text,
                url = url.text,
                categories = categories.text,
                path = path,
                groupId = selectedList
            )
            onSave(item)
            onShowDialog(false)},
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        enabled = isSummaryValid && isListValid
    ) { scheme ->
        Row {
            OutlinedTextField(
                value = summary,
                onValueChange = {
                    summary = it
                    isSummaryValid = it.text.isNotEmpty()
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(stringResource(R.string.todos_summary), color = colorForeground)
                },
                colors = scheme,
                isError = !isSummaryValid
            )
        }
        if((group?.id ?: 0).toInt() == 0) {
            Row {
                OutlinedTextField(
                    value = list,
                    trailingIcon = {
                        IconButton(onClick = { showListDropDown = !showListDropDown }) {
                            Icon(Icons.Default.ArrowDropDown,
                                contentDescription = stringResource(R.string.todos_list)
                            )
                        }
                    },
                    onValueChange = {
                        list = it
                        isListValid = it.text.isNotEmpty()
                    },
                    label = {Text(stringResource(id = R.string.todos_list))},
                    isError = !isListValid,
                    modifier = Modifier.fillMaxWidth(),
                    colors = scheme
                )
                DropdownMenu(showListDropDown, {showListDropDown = false}) {
                    groups
                        .filter { it.label.isNotEmpty() && it.writeContent==1 }
                        .associate { it.label to it.color }.forEach { (key, value) ->
                            DropdownMenuItem(
                                text = { Text(text = key) },
                                leadingIcon = if(value.isColorValid()) {
                                    {
                                        Row(
                                            modifier = Modifier.width(30.dp).height(30.dp)
                                                .background(value.toColor()),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {}
                                    }
                                } else null,
                                onClick = {
                                    list = TextFieldValue(key)
                                    isListValid = list.text.isNotEmpty()
                                    showListDropDown = false
                                }
                            )
                        }
                }
            }
        }
        Row {
            CADatePickerDocked(
                date = start,
                onValueChange = { start = it!! },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(stringResource(R.string.todos_start), color = colorForeground)
                },
                colors = scheme,
                showTime = false
            )
        }
        Row {
            CADatePickerDocked(
                date = end,
                onValueChange = { end = it!! },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(stringResource(R.string.todos_end), color = colorForeground)
                },
                colors = scheme,
                showTime = false
            )
        }
        Row {
            var showStatusDropdown by remember { mutableStateOf(false) }

            OutlinedTextField(
                value = status,
                onValueChange = {
                    status = it
                },
                label = { Text(stringResource(R.string.todos_status))},
                modifier = Modifier
                    .fillMaxWidth(),
                colors = scheme,
                trailingIcon = {
                    IconButton(onClick = {
                        showStatusDropdown = true
                    }) {
                        Icon(Icons.Default.ArrowDropDown, "Open Status")
                    }
                },
                isError = !isListValid
            )
            DropdownMenu(showStatusDropdown, { showStatusDropdown = false }) {
                Status.entries.forEach { s ->
                    val lbl = s.getLabel(context)
                    DropdownMenuItem(
                        text = {Text(lbl)},
                        onClick = {
                            status = s.getLabel(context)
                            rStatus.value = s
                            showStatusDropdown = false
                        }
                    )
                }
            }
        }
        Row {
            Text(stringResource(R.string.todos_priority), color = colorForeground)
        }
        HorizontalDivider(
            Modifier.fillMaxWidth(),
            color = colorForeground
        )
        Row {
            Column(
                Modifier.weight(8f).height(40.dp)
            ) {
                Slider(
                    state = priority,
                    onValueChange = {
                        priority.value = it
                    },
                    modifier = Modifier,
                    enabled = true,
                    onValueChangeFinished = null,
                    colors = SliderDefaults.colors(),
                    interactionSource = remember { MutableInteractionSource() }
                )
            }
            Column(
                Modifier.weight(2f).height(40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("%.0f".format(priority.value), color = colorForeground)
            }
        }
        Row {
            Text(stringResource(R.string.todos_completed), color = colorForeground)
        }
        HorizontalDivider(
            Modifier.fillMaxWidth(),
            color = colorForeground
        )
        Row {
            Column(
                Modifier.weight(8f).height(40.dp)
            ) {
                Slider(
                    state = completed,
                    onValueChange = { completed.value = it },
                    modifier = Modifier,
                    enabled = true,
                    onValueChangeFinished = null,
                    colors = SliderDefaults.colors(),
                    interactionSource = remember { MutableInteractionSource() }
                )
            }
            Column(
                Modifier.weight(2f).height(40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("%.0f".format(completed.value) + "%", color = colorForeground)
            }
        }
        Row {
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(stringResource(R.string.todos_location), color = colorForeground)
                },
                colors = scheme
            )
        }
        Row {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(stringResource(R.string.todos_url), color = colorForeground)
                },
                colors = scheme
            )
        }
        Row {
            OutlinedTextField(
                value = categories,
                onValueChange = { categories = it },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(stringResource(R.string.todos_categories), color = colorForeground)
                },
                colors = scheme
            )
        }
    }
}

@PreviewFontScale
@PreviewScreenSizes
@Composable
private fun ToDoDialogPreview()  {
    CloudAppTheme {
        ToDoDialog(
            {},
            listOf(),
            Group(0, "", "", ""),
            ToDoItem(
                id = 0L,
                uid = "",
                summary = "",
                start = Date(),
                end = Date(),
                status = Status.IN_PROCESS,
                completed = 2,
                priority = 5,
                location = "",
                url =  "",
                categories = ""
            ),
            {},
            Color.Blue,
            Color.White
        )
    }
}