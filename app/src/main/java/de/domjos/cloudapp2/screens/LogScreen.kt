/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.R
import de.domjos.cloudapp2.core.db.model.Log
import java.text.SimpleDateFormat
import androidx.compose.ui.platform.LocalLocale

@Composable
fun LogScreen(
    viewModel: LogViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color) {
    val logs by viewModel.logs.collectAsStateWithLifecycle()

    LaunchedEffect(true) {
        viewModel.loadLogs()
    }

    LogScreen(
        logs,
        {a:String?,b:String? -> viewModel.loadLogs(a ?: "", b ?: "")},
        {a:String? -> viewModel.deleteLogs(a ?: "")},
        colorBackground,
        colorForeground
    )
}

@Composable
fun LogScreen(
    logs: List<Log>,
    onItemTypeChange: (String?, String?) -> Unit,
    onDeleteLog: (String?) -> Unit,
    colorBackground: Color,
    colorForeground: Color) {

    var itemType by remember { mutableStateOf(TextFieldValue("")) }
    var itemTypeDropDown by remember { mutableStateOf(false) }
    var msgType by remember { mutableStateOf(TextFieldValue("")) }
    var msgTypeDropDown by remember { mutableStateOf(false) }

    val calendar = stringResource(de.domjos.cloudapp2.core.ui.R.string.services_caldav_calendars_title)
    val todo = stringResource(de.domjos.cloudapp2.core.ui.R.string.services_caldav_todos_title)
    val contact = stringResource(de.domjos.cloudapp2.core.ui.R.string.services_cardav_title)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(5.dp)) {
            Column(Modifier.weight(1f)) {
                OutlinedTextField(
                    value = itemType,
                    onValueChange = {
                        itemType = it
                        onItemTypeChange(it.text, "")
                        itemTypeDropDown = false
                    },
                    label = {Text("Item-Type")},
                    trailingIcon = {
                        IconButton({itemTypeDropDown=!itemTypeDropDown}) {
                            Icon(Icons.Default.ArrowDropDown, "Open Item-Types")
                        }
                    }
                )
                DropdownMenu(itemTypeDropDown, {itemTypeDropDown=false}) {
                    DropdownMenuItem({Text("")}, {itemType = TextFieldValue("")})
                    DropdownMenuItem({Text(calendar)}, {itemType = TextFieldValue(calendar)})
                    DropdownMenuItem({Text(todo)}, {itemType = TextFieldValue(todo)})
                    DropdownMenuItem({Text(contact)}, {itemType = TextFieldValue(contact)})
                }
            }
        }
        Row(Modifier.padding(5.dp)) {
            Column(Modifier.weight(1f)) {
                OutlinedTextField(
                    value = msgType,
                    onValueChange = {
                        msgType = it
                        onItemTypeChange("", it.text)
                        msgTypeDropDown = false
                    },
                    label = {Text("Message-Type")},
                    trailingIcon = {
                        IconButton({msgTypeDropDown=!msgTypeDropDown}) {
                            Icon(Icons.Default.ArrowDropDown, "Open Message-Types")
                        }
                    }
                )
                DropdownMenu(msgTypeDropDown, {msgTypeDropDown=false}) {
                    DropdownMenuItem({Text("")}, {msgType = TextFieldValue("")})
                    DropdownMenuItem({Text("Error")}, {msgType = TextFieldValue("error")})
                    DropdownMenuItem({Text("Info")}, {msgType = TextFieldValue("info")})
                }
            }
        }
        Row(
            Modifier.padding(5.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.Center) {
            IconButton({onDeleteLog(itemType.text)}) {
                Icon(Icons.Default.Delete, "Delete log")
            }
        }
        logs.filter { (itemType.text == "" || it.itemType==itemType.text) && (msgType.text == "" || it.messageType == msgType.text) }.forEach { log ->
            Row(Modifier.background(colorBackground).padding(5.dp)) {
                Column(Modifier.weight(1f)) {
                    if(log.messageType == "error") {
                        Icon(
                            painter = painterResource(R.drawable.baseline_error_outline_24),
                            contentDescription = log.message,
                            tint = colorForeground
                        )
                    } else {
                        Icon(Icons.Default.Info, log.message, tint = colorForeground)
                    }
                }
                Column(Modifier.weight(1f)) {
                    val contactTitle = stringResource(de.domjos.cloudapp2.core.ui.R.string.services_cardav_title)
                    val calendarTitle = stringResource(de.domjos.cloudapp2.core.ui.R.string.services_caldav_calendars_title)
                    val todoTitle = stringResource(de.domjos.cloudapp2.core.ui.R.string.services_caldav_todos_title)
                    val noteTitle = stringResource(de.domjos.cloudapp2.core.ui.R.string.services_rest_notes_title)
                    when(log.itemType) {
                        contactTitle -> Icon(Icons.Default.Person, log.message, tint = colorForeground)
                        calendarTitle -> Icon(
                            painter = painterResource(R.drawable.baseline_calendar_month_24),
                            contentDescription = log.message,
                            tint = colorForeground)
                        todoTitle -> Icon(Icons.Default.Check, log.message, tint = colorForeground)
                        noteTitle -> Icon(
                            painter = painterResource(R.drawable.baseline_note_24),
                            contentDescription = log.message,
                            tint = colorForeground
                        )
                    }
                }
                Column(Modifier.weight(8f)) {
                    Row {
                        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", LocalLocale.current.platformLocale)
                        Text(sdf.format(log.date), color = colorForeground)
                    }
                    Row {
                        Text(log.message, maxLines = 100, modifier = Modifier.basicMarquee(), color = colorForeground)
                    }
                }
                Column(Modifier.weight(2f)) {
                    Row {
                        Text(log.object1 ?: "", Modifier.basicMarquee(), color = colorForeground)
                    }
                    Row {
                        Text(log.object2 ?: "", Modifier.basicMarquee(), color = colorForeground)
                    }
                }
            }
        }

    }
}