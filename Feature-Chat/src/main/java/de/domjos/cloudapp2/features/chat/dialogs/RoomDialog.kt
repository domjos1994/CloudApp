/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */
package de.domjos.cloudapp2.features.chat.dialogs

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CAAutocompleteTextField
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.features.chat.screens.fakeRoom
import de.domjos.cloudapp2.core.rest.model.room.Room
import de.domjos.cloudapp2.core.rest.model.room.RoomInput
import de.domjos.cloudapp2.core.rest.model.room.Type
import de.domjos.cloudapp2.core.ui.components.CAPasswordBox
import kotlin.text.ifEmpty

@Composable
fun RoomDialog(
    room: Room?,
    users: List<String>,
    groups: List<String>,
    user: String,
    setShowDialog: (Boolean) -> Unit,
    onSaveClick: (RoomInput) -> Unit,
    onUpdateClick: (String, RoomInput) -> Unit,
    onDeleteClick: (Room) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    var token by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(TextFieldValue("")) }
    var description by remember { mutableStateOf(TextFieldValue("")) }
    var sharedUsers by remember { mutableStateOf(TextFieldValue("")) }
    var sharedGroups by remember { mutableStateOf(TextFieldValue("")) }
    var password by remember { mutableStateOf(TextFieldValue("")) }
    var hasUser by remember { mutableStateOf(false) }

    if(room != null) {
        token = room.token
        name = TextFieldValue(room.displayName!!)
        description = TextFieldValue(room.description!!)
    }

    CADialogWrapper(
        title = stringResource(R.string.chats_room),
        onShowDialog = setShowDialog,
        onSave = {
            val type = if(hasUser) {
                if(sharedUsers.text.contains(",")) {
                    Type.Group
                } else {
                    if(sharedUsers.text == user) {
                        Type.NoteToSelf
                    } else {
                        Type.OneToOne
                    }
                }
            } else {
                Type.Group
            }
            val invite = when (type) {
                Type.Group -> { sharedGroups.text }
                Type.OneToOne -> { sharedUsers.text }
                else -> { "" }
            }
            val pwd = password.text.ifEmpty { null }

            val input = RoomInput(
                roomType = type.value,
                invite = invite.trim(),
                source = "",
                roomName = name.text,
                objectType = "room",
                objectId = "",
                password = pwd
            )
            if(token != "") {
                onUpdateClick(token, input)
            } else {
                onSaveClick(input)
            }
            setShowDialog(false)
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        enabled = true,
        buttons = { scheme ->
            IconButton(
                onClick = {
                    onDeleteClick(room!!)
                    setShowDialog(false)
                },
                enabled = room?.token != null,
                modifier = Modifier
                    .height(50.dp)
                    .width(50.dp),
                colors = scheme) {
                Icon(Icons.Default.Delete, stringResource(R.string.login_delete))
            }
        },
    ) { scheme ->
        Row {
            OutlinedTextField(
                value = name,
                onValueChange = {name = it},
                label = { Text(stringResource(id = R.string.chats_rooms_name)) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                colors = scheme
            )
        }
        Row {
            OutlinedTextField(
                value = description,
                onValueChange = {description = it},
                label = {Text(stringResource(id = R.string.chats_rooms_description))},
                modifier = Modifier.fillMaxWidth(),
                maxLines = 5,
                colors = scheme
            )
        }
        if(users.isNotEmpty()) {
            Row {
                CAAutocompleteTextField(
                    value = sharedUsers,
                    initValues = users,
                    onValueChange = {
                        sharedUsers = it
                        hasUser = sharedUsers.text.isNotEmpty()
                    },
                    label = {Text(stringResource(R.string.chats_rooms_users))},
                    onAutoCompleteChange = {
                        users.filter { item -> item.contains(it.text) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    multi = true,
                    colors = scheme
                )
            }
        }
        if(groups.isNotEmpty()) {
            Row {
                CAAutocompleteTextField(
                    value = sharedGroups,
                    initValues = groups,
                    onValueChange = { sharedGroups = it },
                    label = { Text(stringResource(R.string.chats_rooms_groups)) },
                    onAutoCompleteChange = { groups.filter { item -> item.contains(it.text) } },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !hasUser,
                    multi = true,
                    colors = scheme
                )
            }
        }
        Row {
            CAPasswordBox(
                value = password,
                onValueChange = {password = it},
                label = stringResource(R.string.chats_rooms_password),
                colorForeground = colorForeground,
                colorBackground = colorBackground,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DialogNewPreview() {
    CloudAppTheme {
        RoomDialog(null, listOf(), listOf(), "", {}, {}, { _, _ -> }, {}, Color.White, Color.Blue)
    }
}

@Preview(showBackground = true)
@Composable
private fun DialogUpdatePreview() {
    CloudAppTheme {
        RoomDialog(fakeRoom(1), listOf(), listOf(), "", {}, {}, { _, _ -> }, {}, Color.White, Color.Blue)
    }
}

@Preview(showBackground = true)
@Composable
private fun DarkDialogNewPreview() {
    CloudAppTheme {
        RoomDialog(null, listOf(), listOf(), "", {}, {}, { _, _ -> }, {}, Color.White, Color.Blue)
    }
}

@Preview(showBackground = true)
@Composable
private fun DarkDialogUpdatePreview() {
    CloudAppTheme {
        RoomDialog(fakeRoom(1), listOf(), listOf(), "", {}, {}, { _, _ -> }, {}, Color.White, Color.Blue)
    }
}