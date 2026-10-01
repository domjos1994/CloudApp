/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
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
import de.domjos.cloudapp2.core.db.model.bookmark.Bookmark
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.notes.Note
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CADropDown
import de.domjos.cloudapp2.core.ui.components.CATextBox
import kotlin.reflect.KClass

@Composable
fun SearchDialog(
    onDismiss: () -> Unit,
    cls: KClass<*>? = null,
    nacController: NavController,
    colorForeground: Color,
    colorBackground: Color,
    viewModel: SearchDialogViewModel = hiltViewModel()
) {
    val items by viewModel.items.collectAsStateWithLifecycle()

    Dialog(
        onDismissRequest = onDismiss
    ) {
        Surface {
            SearchDialog(
                onDismiss = onDismiss,
                items = items,
                cls = cls,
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
    cls: KClass<*>?,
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
    supportedTypes[stringResource(R.string.notes)] = Note::class
    supportedTypes[stringResource(R.string.calendars)] = CalendarEvent::class
    supportedTypes[stringResource(R.string.contacts)] = Contact::class
    supportedTypes[stringResource(R.string.bookmarks)] = Bookmark::class
    supportedTypes[stringResource(R.string.todos)] = ToDoItem::class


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
                label = "Search",
                colorForeground = colorForeground,
                colorBackground = colorBackground,
                leadingIcon = {
                    IconButton(
                        onClick = {
                            onSearch(search.text, showDeleted, selectedClass)
                        }
                    ) {
                        Icon(
                            Icons.Default.Search,
                            "Search"
                        )
                    }
                }
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(2.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
            ) {
                Checkbox(
                    checked = showDeleted,
                    onCheckedChange = {showDeleted = it}
                )
            }
            Column(
                modifier = Modifier
                    .weight(9f)
            ) {
                Text("Include deleted Items")
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(2.dp)
        ) {
            CADropDown(
                items = supportedTypes.keys.toList(),
                initial = if(selectedClass == null) supportedTypes.keys.first() else supportedTypes.filter { it.value == selectedClass }.keys.first(),
                label = "Type",
                onSelected = {
                    selectedClass = supportedTypes[it]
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