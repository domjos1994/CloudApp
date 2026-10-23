/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import de.domjos.cloudapp2.components.Screen
import de.domjos.cloudapp2.core.data.repository.SearchableItem
import de.domjos.cloudapp2.core.dav.model.web.Item
import de.domjos.cloudapp2.core.db.model.bookmark.Bookmark
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.notes.Note
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import de.domjos.cloudapp2.core.rest.model.room.Room
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CADropDown
import de.domjos.cloudapp2.core.ui.components.CATextBox
import de.domjos.cloudapp2.core.ui.effects.caTurnAround
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import kotlin.reflect.KClass

@Composable
fun SearchDialog(
    onDismiss: () -> Unit,
    cls: KClass<*>? = null,
    id: String? = null,
    nacController: NavController,
    colorForeground: Color,
    colorBackground: Color,
    viewModel: SearchDialogViewModel = hiltViewModel()
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()

    ConnectivityViewModel.Init(viewModel)

    Dialog(
        onDismissRequest = onDismiss
    ) {
        Surface {
            SearchDialog(
                onDismiss = onDismiss,
                loading = loading,
                items = items,
                cls = cls,
                id = id,
                onSearch = viewModel::search,
                nacController = nacController,
                colorBackground = colorBackground,
                colorForeground = colorForeground
            )
        }
    }
}

@Composable
private fun SearchDialog(
    onDismiss: () -> Unit,
    items: List<SearchableItem>,
    loading: Boolean,
    cls: KClass<*>?,
    id: String? = null,
    onSearch: (String, Boolean, KClass<*>?) -> Unit,
    nacController: NavController,
    colorForeground: Color,
    colorBackground: Color,
) {
    var search by remember { mutableStateOf(TextFieldValue("")) }
    var showDeleted by remember { mutableStateOf(false) }
    var selectedClass by remember { mutableStateOf(cls) }

    val supportedTypes = mutableMapOf<String, KClass<*>>()
    supportedTypes[stringResource(R.string.notifications)] = Notification::class
    supportedTypes[stringResource(R.string.data)] = Item::class
    supportedTypes[stringResource(R.string.notes)] = Note::class
    supportedTypes[stringResource(R.string.calendars)] = CalendarEvent::class
    supportedTypes[stringResource(R.string.contacts)] = Contact::class
    supportedTypes[stringResource(R.string.bookmarks)] = Bookmark::class
    supportedTypes[stringResource(R.string.todos)] = ToDoItem::class
    supportedTypes[stringResource(R.string.chats_room)] = Room::class

    val lblInfo = stringResource(R.string.search_info)
    val lblDefault = stringResource(R.string.search_default)

    val getFields: (String) -> String = { type ->
        var defaultField = ""
        var fields = listOf<String>()

        when(type) {
            CalendarEvent::class.simpleName -> {
                defaultField = "title"
                fields = listOf("from", "to", "title", "categories", "location", "description")
            }
            Item::class.simpleName -> {
                defaultField = "name"
                fields = listOf("name", "type", "path")
            }
            Contact::class.simpleName -> {
                defaultField = "name"
                fields = listOf("name", "birthDate", "address", "numbers", "email")
            }
            Note::class.simpleName -> {
                defaultField = "content"
                fields = listOf("title", "content", "category")
            }
            Notification::class.simpleName -> {
                defaultField = "subject"
                fields = listOf("subject", "message", "app", "datetime", "user")
            }
            Bookmark::class.simpleName -> {
                defaultField = "title"
                fields = listOf("title", "url", "description", "folder")
            }
            ToDoItem::class.simpleName -> {
                defaultField = "summary"
                fields = listOf("summary", "start", "end", "location", "categories", "completed", "priority")
            }
            Room::class.simpleName -> {
                defaultField = "displayName"
                fields = listOf("displayName", "name", "description")
            }
        }

        "${lblDefault}: $defaultField\n${fields.joinToString(",")}"
    }
    var info by remember(selectedClass) { mutableStateOf(lblInfo + "\n\n" + selectedClass?.simpleName?.let { getFields(it) }) }

    Column(
        modifier = Modifier
            .background(colorBackground)
            .fillMaxSize()
            .padding(5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(2.dp)
        ) {
            CATextBox(
                value = search,
                onValueChange = { search = it },
                label = stringResource(R.string.search),
                colorForeground = colorForeground,
                colorBackground = colorBackground,
                info = info,
                leadingIcon = {
                    IconButton(
                        onClick = {
                            if(selectedClass == String::class) {
                                nacController.navigate("${Screen.ChatScreen.id}/0/$id?search=${search.text}")
                                onDismiss()
                            } else {
                                onSearch(search.text, showDeleted, selectedClass)
                            }
                        },
                        enabled = !loading
                    ) {
                        if(loading) {
                            Icon(
                                Icons.Default.Refresh,
                                stringResource(R.string.search),
                                modifier = Modifier.caTurnAround()
                            )
                        } else {
                            Icon(
                                Icons.Default.Search,
                                stringResource(R.string.search)
                            )
                        }
                    }
                }
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .padding(2.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Checkbox(
                    checked = showDeleted,
                    onCheckedChange = {showDeleted = it}
                )
            }
            Column(
                modifier = Modifier
                    .weight(9f)
                    .height(26.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.search_deleted),
                    color = colorForeground
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(2.dp)
        ) {
            CADropDown(
                items = supportedTypes.keys.toList(),
                initial = if(selectedClass == null) supportedTypes.keys.firstOrNull() ?: "" else supportedTypes.filter { it.value == selectedClass }.keys.firstOrNull() ?: "",
                label = stringResource(R.string.search_type),
                onSelected = {
                    selectedClass = supportedTypes[it]
                    info = lblInfo + "\n\n" + selectedClass?.simpleName?.let { i -> getFields(i) }
                },
                colorBackground = colorBackground,
                colorForeground = colorForeground
            )
        }
        Row {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                HorizontalDivider(color = colorForeground)
                items.forEach { item ->
                    Row(
                        modifier = Modifier.padding(top = 5.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                painter = painterResource(
                                    when (item.type) {
                                        Note::class.simpleName -> R.drawable.baseline_note_24
                                        Notification::class.simpleName -> R.drawable.baseline_notifications_24
                                        CalendarEvent::class.simpleName -> R.drawable.baseline_calendar_month_24
                                        Contact::class.simpleName -> R.drawable.baseline_person_24
                                        Bookmark::class.simpleName -> R.drawable.baseline_bookmark_24
                                        ToDoItem::class.simpleName -> R.drawable.baseline_check_24
                                        Item::class.simpleName -> R.drawable.baseline_insert_drive_file_24
                                        Room::class.simpleName -> de.domjos.cloudapp2.R.drawable.outline_chat_24
                                        else -> R.drawable.outline_info_24
                                    }
                                ),
                                contentDescription = item.title,
                                tint = colorForeground
                            )
                        }
                        Column(
                            modifier = Modifier.weight(8f)
                        ) {
                            Row {
                                Text(
                                    item.title,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (item.isDeleted) TextDecoration.LineThrough else TextDecoration.None,
                                    fontSize = 16.sp,
                                    modifier = Modifier.basicMarquee(),
                                    color = colorForeground
                                )
                            }
                            Row {
                                Text(
                                    item.description,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 12.sp,
                                    modifier = Modifier.basicMarquee(),
                                    color = colorForeground
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = {
                                    selectedClass?.let {
                                        when(selectedClass!!.simpleName) {
                                            Notification::class.simpleName -> nacController.navigate("${Screen.NotificationScreen.id}?id=${item.id}")
                                            Note::class.simpleName -> nacController.navigate("${Screen.NoteScreen.id}?id=${item.id}")
                                            CalendarEvent::class.simpleName -> nacController.navigate("${Screen.CalendarScreen.id}?id=${item.id}")
                                            Contact::class.simpleName -> nacController.navigate("${Screen.ContactScreen.id}?id=${item.id}")
                                            Bookmark::class.simpleName -> nacController.navigate("${Screen.BookmarkScreen.id}?id=${item.id}")
                                            ToDoItem::class.simpleName -> nacController.navigate("${Screen.ToDoScreen.id}?id=${item.id}")
                                            Item::class.simpleName -> nacController.navigate("${Screen.DataScreen.id}?path=${item.description}")
                                            Room::class.simpleName -> nacController.navigate("${Screen.ChatScreen.id}/${item.data ?: ""}")
                                        }
                                    }
                                    onDismiss()
                                }
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    "Select",
                                    tint = colorForeground
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}