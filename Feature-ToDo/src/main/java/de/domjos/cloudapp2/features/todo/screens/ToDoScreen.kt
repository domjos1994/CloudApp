/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.todo.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.views.CANoAuthenticationItem
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.features.todo.dialogs.ToDoDialog
import androidx.core.graphics.toColorInt
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.todo.Status
import de.domjos.cloudapp2.core.ui.components.CAFilterElement
import de.domjos.cloudapp2.core.ui.model.CAListItem
import de.domjos.cloudapp2.core.ui.components.CAListView
import de.domjos.cloudapp2.core.ui.extensions.frontend
import de.domjos.cloudapp2.core.ui.model.CAActionItem
import de.domjos.cloudapp2.core.ui.model.CAListViewConfig
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem

@Composable
fun ToDoScreen(
    viewModel: ToDoViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    toAuths: () -> Unit,
    onSyncFinished: (() -> Unit) -> Unit,
    toGroups: () -> Unit
) {

    val lists by viewModel.groups.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val selected by viewModel.group.collectAsStateWithLifecycle()

    var syncFinished by remember { mutableStateOf(false) }

    LaunchedEffect(true) {
        viewModel.loadGroups()
        viewModel.loadToDos()
        onSyncFinished {
            syncFinished = true
            viewModel.loadGroups()
            viewModel.loadToDos()
            syncFinished = false
        }
    }

    LogViewModel.Init(viewModel)

    ToDoScreen(
        groups = lists,
        selected = selected,
        items = items,
        onInsertOrUpdateToDo = {todo:ToDoItem? -> viewModel.insertOrUpdateToDo(todo)},
        onDeleteToDo = { todo:ToDoItem -> viewModel.deleteToDo(todo) },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        hasNoAuthentications = {viewModel.hasNoAuthentications()},
        toAuths = toAuths,
        toGroups = toGroups,
        syncFinished = syncFinished
    )
}

@Composable
fun ToDoScreen(
    groups: List<Group>,
    selected: Group?,
    items: List<ToDoItem>,
    onInsertOrUpdateToDo: (ToDoItem?) -> Unit,
    onDeleteToDo: (ToDoItem) -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    hasNoAuthentications: () -> Boolean,
    toAuths: () -> Unit,
    toGroups: () -> Unit,
    syncFinished: Boolean
) {

    val dialog = remember { mutableStateOf(false) }
    val item = remember { mutableStateOf<ToDoItem?>(null) }

    if(dialog.value) {
        ToDoDialog(
            { dialog.value = it },
            groups,
            selected,
            item.value,
            onInsertOrUpdateToDo,
            colorBackground,
            colorForeground
        )
    }

    Column(Modifier.fillMaxSize()) {
        if(hasNoAuthentications()) {
            CANoAuthenticationItem(colorForeground, colorBackground, toAuths)
        } else {
            ToDoList(
                items = items,
                lists = groups,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onDelete = onDeleteToDo,
                onClick = {
                    item.value = it
                    dialog.value = true
                },
                toGroups = toGroups,
                syncFinished = syncFinished
            )
        }
    }
}

@Composable
fun ToDoList(
    items: List<ToDoItem>,
    lists: List<Group>,
    colorBackground: Color,
    colorForeground: Color,
    onDelete: (ToDoItem) -> Unit,
    onClick: (ToDoItem?) -> Unit,
    toGroups: () -> Unit,
    syncFinished: Boolean
) {
    val selectedGroup = remember { mutableStateOf<Group?>(null) }
    val caItems = remember { mutableStateOf<List<CAListItem>>(listOf()) }

    LaunchedEffect(selectedGroup.value, items, syncFinished) {
        caItems.value = items.filter {
            if(selectedGroup.value == null) {
                true
            } else {
                it.groupId == selectedGroup.value?.id
            }
        }.map { item ->
            CAListItem(
                id = item.id.toString() + item.groupId.toString(),
                title = item.summary,
                description = item.location ?: "",
                composeIcon = {
                    val list = lists.find { it.id == item.groupId }
                    if (list == null) {
                        if (item.status == Status.COMPLETED) {
                            Icon(Icons.Default.Check, item.summary, tint = colorForeground)
                        } else {
                            Icon(Icons.Default.Close, item.summary, tint = colorForeground)
                        }
                    } else {
                        if (list.color.isNotEmpty()) {
                            val color = if (list.color.isEmpty()) {
                                colorForeground
                            } else {
                                stringToColor(list.color)
                            }
                            if(item.status == Status.COMPLETED) {
                                Icon(Icons.Default.Check, item.summary, tint = color)
                            } else {
                                Icon(Icons.Default.Close, item.summary, tint = color)
                            }
                        } else {
                            if (item.status == Status.COMPLETED) {
                                Icon(
                                    Icons.Default.Check,
                                    item.summary,
                                    tint = colorForeground
                                )
                            } else {
                                Icon(
                                    Icons.Default.Close,
                                    item.summary,
                                    tint = colorForeground
                                )
                            }
                        }
                    }
                },
                icons = listOf(
                    {
                        CircularProgressIndicator(
                            { (item.completed.toFloat() / 100.0).toFloat() },
                            trackColor = colorBackground,
                            color = colorForeground
                        )
                    },
                    {
                        IconButton({ onDelete(item) }) {
                            Icon(
                                Icons.Default.Delete,
                                stringResource(R.string.sys_delete_item),
                                tint = colorForeground
                            )
                        }
                    }
                ),
            )
        }
    }

    val filterItems = mutableMapOf<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>()
    lists.forEach { list ->
        val count = items.count { c ->
            c.groupId == list.id
        }

        filterItems[list.label] = { isFiltered, updateFilter ->
            CAFilterElement(
                selectedFilter = selectedGroup.value?.label ?: "",
                title = list.label,
                count = count,
                colorForeground = colorForeground,
                isFiltered = isFiltered,
                updateFilter = { f ->
                    selectedGroup.value = lists.find { it.label == f }
                    updateFilter(f)
                }
            )
        }
    }
    filterItems["toGroups"] = { _,_ ->
        Button(
            onClick = {toGroups()},
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.sys_groups))
        }
    }

    key(caItems) {
        CAListView(
            items = caItems.value,
            onLoadList = {},
            onLoadDetails = {
                items.find { i -> it.id == "${i.id}${i.groupId}" }
            },
            detailsPane = {
                val ite = items.find { i -> (it?.id ?: 1) == i.id }
                if(ite != null) {
                    ToDoItemView(ite, lists, colorForeground, colorBackground)
                }
            },
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            config = CAListViewConfig(customFilter = true, defaultActionOnClick = true),
            initialFilter = selectedGroup.value?.label ?: "",
            filters = filterItems,
            toolbarMenu = listOf(
                CAToolbarItem(
                    name = "Add",
                    icon = Icons.Default.Add,
                    action = {
                        onClick(null)
                        true
                    },
                    default = true
                )
            ),
            contextMenu = listOf(
                CAActionItem(
                    name = "Click",
                    default = true,
                    action = { l ->
                        val item = items.find { l.id == "${it.id}${it.groupId}" }
                        if (item != null) {
                            onClick(item)
                        }
                        true
                    }
                )
            )
        )
    }
}

@Composable
fun ToDoItemView(toDoItem: ToDoItem, groups: List<Group>, colorForeground: Color, colorBackground: Color) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorBackground)) {
        val context = LocalContext.current
        val uriHandler = LocalUriHandler.current

        Column(modifier = Modifier.padding(5.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = toDoItem.summary,
                    color = colorForeground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.basicMarquee()
                )
            }
            HorizontalDivider(thickness = 2.dp, color = colorForeground)
            val groupName = groups.find { it.id == toDoItem.groupId }?.label ?: ""
            val color = try {
                val color = groups.find { it.id == toDoItem.groupId }?.color
                Color(color?.toColorInt() ?: -1)
            } catch (_: Exception) { colorForeground }
            if(groupName.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = groupName,
                        color = color,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = colorForeground)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    { (toDoItem.completed.toFloat() / 100.0).toFloat() },
                    trackColor = colorBackground,
                    color = colorForeground
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(25.dp)
            ) {
                Text(
                    text = stringResource(R.string.todos_priority),
                    color = colorForeground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(4f)
                )

                val c = when(toDoItem.priority) {
                    1, 2, 3, 4 -> Color.Red
                    5 -> Color.Yellow
                    else -> colorForeground
                }

                Text(
                    text = toDoItem.priority.toString(),
                    color = c,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(6f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(25.dp)
            ) {
                Text(
                    text = stringResource(R.string.todos_status),
                    color = colorForeground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(4f)
                )

                Text(
                    text = toDoItem.status.getLabel(context),
                    color = colorForeground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(6f)
                )
            }

            if(toDoItem.start != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(25.dp)
                ) {
                    Text(
                        text = stringResource(R.string.todos_start),
                        color = colorForeground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(4f)
                    )

                    Text(
                        text = toDoItem.start?.frontend()!!,
                        color = colorForeground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.weight(6f)
                    )
                }
            }

            if(toDoItem.end != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(25.dp)
                ) {
                    Text(
                        text = stringResource(R.string.todos_end),
                        color = colorForeground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(4f)
                    )

                    Text(
                        text = toDoItem.end?.frontend()!!,
                        color = colorForeground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.weight(6f)
                    )
                }
            }

            if(toDoItem.location != null) {
                if(toDoItem.location!!.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(25.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.todos_location),
                            color = colorForeground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(4f)
                        )

                        Text(
                            text = toDoItem.location!!,
                            color = colorForeground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.weight(6f).basicMarquee()
                        )
                    }
                }
            }

            if(toDoItem.url != null) {
                if(toDoItem.url!!.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(25.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.todos_url),
                            color = colorForeground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(4f)
                        )

                        Text(
                            text = toDoItem.url!!,
                            color = colorForeground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier
                                .weight(6f)
                                .basicMarquee()
                                .clickable {
                                    uriHandler.openUri(toDoItem.url!!)
                                }
                        )
                    }
                }
            }
        }
    }
}

private fun stringToColor(color: String): Color {
    return try {
        Color(color.toColorInt())
    } catch (_: Exception) { Color.Transparent}
}

@Preview
@Composable
fun ToDoListPreview() {
    CloudAppTheme {
        val toDoLists = mutableListOf<ToDoItem>()
        toDoLists.add(ToDoItem(1L, "", "", completed = 10))
        toDoLists.add(ToDoItem(2L, "", "", completed = 30))
        toDoLists.add(ToDoItem(3L, "", "", completed = 50))

        ToDoList(toDoLists, listOf(), Color.Blue, Color.White, {}, {}, {}, false)
    }
}

@Preview
@Composable
fun ToDoScreenPreview() {
    CloudAppTheme {
        val listTuples = mutableListOf<Group>()
        listTuples.add(Group(0, "", "List 1", "#ff0000"))
        listTuples.add(Group(0, "", "List 2", "#ffff00"))

        val toDoLists = mutableListOf<ToDoItem>()
        toDoLists.add(ToDoItem(1L, "", "Test 1", completed = 10))
        toDoLists.add(ToDoItem(2L, "", "Test 2", completed = 30))
        toDoLists.add(ToDoItem(3L, "", "Test 3", completed = 50))

        ToDoScreen(listTuples, listTuples[0], toDoLists, {}, {}, Color.Blue, Color.White, {false}, {}, {}, false)
    }
}

@Preview
@Composable
fun ToDoItemViewPreview() {
    CloudAppTheme {
        val listTuples = mutableListOf<Group>()
        listTuples.add(Group(0, "", "List 1", "#ff0000"))
        listTuples.add(Group(1, "", "List 2", "#ffff00"))

        val toDoItem = ToDoItem(
            id = 1L,
            uid = "",
            summary = "This is a Test!",
            start = null,
            end = null,
            status = Status.IN_PROCESS,
            completed = 30,
            priority = 5,
            location = "",
            url = "https://google.com",
            categories = "test1, test2",
            path = "",
            groupId = 0
        )

        ToDoItemView(
            toDoItem = toDoItem,
            groups = listTuples,
            colorBackground = Color.Blue,
            colorForeground = Color.White
        )
    }
}