/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar.dialogs

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CADatePickerDocked
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.helper.Validator
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.components.CADropDown
import de.domjos.cloudapp2.core.ui.components.CASwitch
import de.domjos.cloudapp2.core.ui.extensions.isColorValid
import de.domjos.cloudapp2.core.ui.extensions.toColor
import de.domjos.cloudapp2.features.calendar.components.CAAttachmentItem
import de.domjos.cloudapp2.features.calendar.model.STATUS
import de.domjos.cloudapp2.features.calendar.screens.fakeEvent
import de.domjos.cloudapp2.features.calendar.toLabel
import java.io.File
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun EditDialog(
    onShowDialog: (Boolean) -> Unit,
    event: CalendarEvent?,
    date: Date,
    groups: List<Group>,
    group: Group?,
    onSave: (CalendarEvent) -> Unit,
    onDelete: (CalendarEvent) -> Unit,
    onCreateFile: (CalendarEvent) -> String,
    canSelectCalendar: Boolean,
    colorForeground: Color,
    colorBackground: Color
) {

    val id = event?.id ?: 0L
    val uid = event?.uid ?: ""
    val path = event?.path ?: ""

    val context = LocalContext.current

    @SuppressLint("LocalContextGetResourceValueCall")
    val getString: (Int) -> String = {
        context.getString(it)
    }

    var title by remember { mutableStateOf(TextFieldValue(event?.title ?: "")) }
    var isTitleValid by remember { mutableStateOf(event?.title?.isNotEmpty() == true) }

    val dtFrom = event?.from ?: date
    val dtTo= event?.to ?: date
    var from by remember { mutableStateOf(dtFrom) }
    var isFromValid by remember { mutableStateOf(true) }

    var to by remember { mutableStateOf(dtTo) }
    var isToValid by remember { mutableStateOf(true) }

    var description by remember { mutableStateOf(TextFieldValue(event?.description ?: "")) }
    var location by remember { mutableStateOf(TextFieldValue(event?.location ?: "")) }
    var confirmation by remember { mutableStateOf(event?.confirmation ?: "") }
    var categories by remember { mutableStateOf(TextFieldValue(event?.categories ?: "")) }
    var calendar by remember {
        mutableStateOf(
            TextFieldValue(groups.find { it.id == (event?.groupId ?: group?.id ?: 0L) }?.label ?: "")
        )
    }
    var recurrence by remember { mutableStateOf(event?.recurrence ?: "") }
    var isCalendarValid by remember { mutableStateOf(calendar.text.isNotEmpty()) }
    var showDropDown by remember { mutableStateOf(false) }
    var wholeDay by remember { mutableStateOf(dtTo == dtFrom) }

    var attachmentData by remember { mutableStateOf<ByteArray?>(null) }
    var attachmentPath by remember { mutableStateOf<String?>(null) }

    var showRecurrenceDialog by remember { mutableStateOf(false) }



    var label by remember { mutableStateOf(toLabel(recurrence, context)) }

    if(showRecurrenceDialog) {
        RecurrenceDialog(
            onDismiss = { showRecurrenceDialog = it },
            recurrenceString = recurrence,
            onChange = {
                recurrence = it
                label = toLabel(recurrence, context)
            },
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }

    CADialogWrapper(
        title = stringResource(R.string.calendars),
        onShowDialog = onShowDialog,
        onSave = {
            if(wholeDay) {
                val cal = Calendar.getInstance(Locale.getDefault())
                cal.timeInMillis = from.time
                cal.set(Calendar.HOUR, 0)
                cal.set(Calendar.MINUTE, 0)
                from = cal.time
                to  = cal.time
            }
            val eventId = event?.eventId ?: ""
            val authId = event?.authId ?: 0L
            val sequence = event?.sequence ?: 0
            val recurrenceId = event?.recurrenceId
            val lastUpdatedApp = event?.lastUpdatedEventApp ?: -1L
            val lastUpdatedPhone = event?.lastUpdatedEventPhone ?: -1L
            val lastUpdatedServer = event?.lastUpdatedEventServer ?: -1
            val groupId = groups.find { it.label == calendar.text }?.id ?: 0L

            val calendarEvent = CalendarEvent(
                id = id,
                uid = uid,
                from = from,
                to = to,
                title = title.text,
                location = location.text,
                description = description.text,
                confirmation = confirmation,
                categories = categories.text,
                recurrence = recurrence,
                attachmentPathServer = if(attachmentPath!=null) File(attachmentPath!!).name else "",
                attachmentPathLocal = attachmentPath,
                path = path,
                deleted = 0,
                eventId = eventId,
                lastUpdatedEventPhone = lastUpdatedPhone,
                lastUpdatedEventServer = lastUpdatedServer,
                lastUpdatedEventApp = lastUpdatedApp,
                authId = authId,
                groupId = groupId,
                sequence = sequence,
                recurrenceId = recurrenceId
            )
            calendarEvent.recurrence = recurrence

            try {
                calendarEvent.data = attachmentData
                calendarEvent.attachmentPathLocal = onCreateFile(calendarEvent)
            } catch (ex: Exception) {
                println(ex)
            }

            onSave(calendarEvent)
            onShowDialog(false)
        },
        enabled = isTitleValid && isFromValid && isToValid && isCalendarValid,
        colorForeground = colorForeground,
        colorBackground = colorBackground,
        buttons = { scheme ->
            IconButton(
                onClick = {
                    val eventId = event?.eventId ?: ""
                    val authId = event?.authId ?: 0L
                    val lastUpdatedApp = event?.lastUpdatedEventApp ?: -1L
                    val lastUpdatedPhone = event?.lastUpdatedEventPhone ?: -1L
                    val lastUpdatedServer = event?.lastUpdatedEventServer ?: -1
                    val groupId = groups.find { it.label == calendar.text }?.id ?: 0L

                    val calendarEvent = CalendarEvent(
                        id = id,
                        uid = uid,
                        from = from,
                        to = to,
                        title = title.text,
                        location = location.text,
                        description = description.text,
                        confirmation = confirmation,
                        categories = categories.text,
                        recurrence = "",
                        attachmentPathServer = if(attachmentPath!=null) File(attachmentPath!!).name else "",
                        attachmentPathLocal = "",
                        path = path,
                        deleted = 0,
                        eventId = eventId,
                        lastUpdatedEventPhone = lastUpdatedPhone,
                        lastUpdatedEventServer = lastUpdatedServer,
                        lastUpdatedEventApp = lastUpdatedApp,
                        authId = authId,
                        groupId = groupId
                    )

                    onDelete(calendarEvent)
                    onShowDialog(false)
                },
                enabled = id != 0L && uid.isNotEmpty() && isTitleValid && isFromValid && isToValid,
                colors = scheme) {
                Icon(Icons.Default.Delete, stringResource(R.string.sys_delete_item))
            }
        }
    ) { scheme ->
        CAAttachmentItem(
            event = event,
            onChange = { data, path ->
                attachmentData = data
                attachmentPath = path
            },
            colorForeground = colorForeground
        )
        Row {
            OutlinedTextField(
                value = title,
                trailingIcon = {
                    IconButton(onClick = { title = TextFieldValue("") }) {
                        Icon(Icons.Default.Clear,
                            contentDescription = stringResource(R.string.sys_clear_text)
                        )
                    }
                },
                onValueChange = {
                    title = it
                    isTitleValid = Validator.check(false, 3, 255, it.text)
                },
                label = { Text(stringResource(id = R.string.calendar_title)) },
                isError = !isTitleValid,
                modifier = Modifier.fillMaxWidth(),
                colors = scheme
            )
        }
        if(canSelectCalendar) {
            Row {
                OutlinedTextField(
                    value = calendar,
                    trailingIcon = {
                        IconButton(onClick = { showDropDown = !showDropDown }) {
                            Icon(Icons.Default.ArrowDropDown,
                                contentDescription = stringResource(R.string.calendars)
                            )
                        }
                    },
                    onValueChange = {
                        calendar = it
                        isCalendarValid = it.text.isNotEmpty()
                    },
                    label = {Text(stringResource(id = R.string.calendars))},
                    isError = !isCalendarValid,
                    modifier = Modifier.fillMaxWidth(),
                    colors = scheme
                )
                DropdownMenu(showDropDown, {showDropDown = false}) {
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
                                    calendar = TextFieldValue(key)
                                    isCalendarValid = calendar.text.isNotEmpty()
                                    showDropDown = false
                                }
                            )
                        }
                }
            }
        }
        Row {
            Button(
                onClick = {
                    showRecurrenceDialog = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.calendar_recurrence))
            }
        }
        Row(
            modifier = Modifier.basicMarquee().fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = label, color = colorForeground)
        }
        Row {
            CADatePickerDocked(
                date = from,
                onValueChange = {
                    from = it!!
                    isFromValid = wholeDay || from.before(to)
                    isToValid = wholeDay || to.after(from)
                },
                modifier = Modifier.fillMaxWidth(),
                label = {Text(stringResource(R.string.calendar_from))},
                isError = !isFromValid,
                colors = scheme,
                showTime = !wholeDay
            )
        }
        Row {
            if(!wholeDay) {
                CADatePickerDocked(
                    date = to,
                    onValueChange = {
                        to = it!!
                        isFromValid = wholeDay || from.before(to)
                        isToValid = wholeDay || to.after(from)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.calendar_to)) },
                    isError = !isToValid,
                    colors = scheme
                )
            } else {
                isToValid = true
            }
        }
        CASwitch(
            text = stringResource(R.string.calendar_whole_day),
            value = wholeDay,
            onValueChange = {
                wholeDay = it
            },
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
        Row {
            OutlinedTextField(
                value = description,
                trailingIcon = {
                    IconButton(onClick = { description = TextFieldValue("") }) {
                        Icon(Icons.Default.Clear,
                            contentDescription = stringResource(R.string.sys_clear_text)
                        )
                    }
                },
                onValueChange = {
                    description = it
                },
                label = { Text(stringResource(id = R.string.calendar_description)) },
                modifier = Modifier.fillMaxWidth(),
                colors = scheme
            )
        }
        Row {
            OutlinedTextField(
                value = location,
                trailingIcon = {
                    IconButton(onClick = { location = TextFieldValue("") }) {
                        Icon(Icons.Default.Clear,
                            contentDescription = stringResource(R.string.sys_clear_text)
                        )
                    }
                },
                onValueChange = {
                    location = it
                },
                label = { Text(stringResource(id = R.string.calendar_location)) },
                modifier = Modifier.fillMaxWidth(),
                colors = scheme
            )
        }
        Row {
            CADropDown(
                initial = STATUS.getValue(confirmation),
                items = STATUS.entries.toList(),
                propertyLabel = {getString(it.resId) },
                onSelected = { confirmation = it.name },
                label = stringResource(R.string.calendar_confirmation),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        Row {
            OutlinedTextField(
                value = categories,
                trailingIcon = {
                    IconButton(onClick = { categories = TextFieldValue("") }) {
                        Icon(Icons.Default.Clear,
                            contentDescription = stringResource(R.string.sys_clear_text)
                        )
                    }
                },
                onValueChange = {
                    categories = it
                },
                label = { Text(stringResource(id = R.string.calendar_categories)) },
                modifier = Modifier.fillMaxWidth(),
                colors = scheme
            )
        }
    }
}


@PreviewFontScale
@Composable
fun EditDialogPreview() {
    CloudAppTheme {
        EditDialog(
            onShowDialog = {},
            event = fakeEvent(0L),
            onSave = {},
            groups =
                listOf(
                    Group(0L, "Test1", "", ""),
                    Group(0L, "Test2", "", "")
                ), onDelete =  {

            },
            onCreateFile = {_->""},
            colorForeground = Color.White,
            colorBackground = Color.Blue,
            date = Date(),
            group = Group(0L, "", ""),
            canSelectCalendar = true
        )
    }
}