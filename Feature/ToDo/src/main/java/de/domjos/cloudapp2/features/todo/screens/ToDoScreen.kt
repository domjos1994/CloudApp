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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import de.domjos.cloudapp2.core.ui.extensions.toHumanAlarmText
import de.domjos.cloudapp2.core.ui.model.CAActionItem
import de.domjos.cloudapp2.core.ui.model.CAListViewConfig
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem
import de.domjos.cloudapp2.features.todo.model.Alarm
import de.domjos.cloudapp2.features.todo.model.AlarmType
import io.github.koalaplot.core.pie.PieChart
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
import kotlinx.serialization.json.Json
import java.util.Date

@Composable
fun ToDoScreen(
    viewModel: ToDoViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    toAuths: () -> Unit,
    onSyncFinished: (() -> Unit) -> Unit,
    toGroups: () -> Unit,
    id: Int
) {

    val lists by viewModel.groups.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val selected by viewModel.group.collectAsStateWithLifecycle()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()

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
        onCopy = {item, onResult -> viewModel.copyToDo(item, onResult)},
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        hasNoAuthentications = {viewModel.hasNoAuthentications()},
        hasNotificationPermission = hasNotificationPermission,
        toAuths = toAuths,
        toGroups = toGroups,
        syncFinished = syncFinished,
        id = id
    )
}

@Composable
fun ToDoScreen(
    groups: List<Group>,
    selected: Group?,
    items: List<ToDoItem>,
    onInsertOrUpdateToDo: (ToDoItem?) -> Unit,
    onCopy: (ToDoItem, (ToDoItem) -> Unit) -> Unit,
    onDeleteToDo: (ToDoItem) -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    hasNoAuthentications: () -> Boolean,
    hasNotificationPermission: Boolean,
    toAuths: () -> Unit,
    toGroups: () -> Unit,
    syncFinished: Boolean,
    id: Int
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
                id = id,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onDelete = onDeleteToDo,
                onClick = {
                    item.value = it
                    dialog.value = true
                },
                onCopy = {
                    onCopy(it) { r ->
                        item.value = r
                        dialog.value = true
                    }
                },
                toGroups = toGroups,
                syncFinished = syncFinished,
                hasNotificationPermission = hasNotificationPermission
            )
        }
    }
}

@OptIn(ExperimentalKoalaPlotApi::class)
@Composable
fun ToDoList(
    items: List<ToDoItem>,
    lists: List<Group>,
    id: Int,
    colorBackground: Color,
    colorForeground: Color,
    onDelete: (ToDoItem) -> Unit,
    onClick: (ToDoItem?) -> Unit,
    onCopy: (ToDoItem) -> Unit,
    toGroups: () -> Unit,
    syncFinished: Boolean,
    hasNotificationPermission: Boolean
) {

    var searchId by remember { mutableLongStateOf(id.toLong()) }
    var selectedGroup by remember { mutableStateOf<Group?>(null) }
    var caItems by remember { mutableStateOf<List<CAListItem>>(listOf()) }

    LaunchedEffect(selectedGroup, items, syncFinished) {
        caItems = items.filter {
            selectedGroup == null || it.groupId == selectedGroup?.id
        }.map { item ->
            val lst = mutableListOf(
                @Composable {
                    val value = item.completed.toFloat()
                    PieChart(
                        values = listOf(value, 100.0f - value),
                        holeSize = 0.75F,
                        holeContent = {
                            Text(
                                text = "${value.toInt()}%",
                                textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.Center),
                                color = colorForeground,
                                fontSize = 10.sp
                            )
                        },
                        minPieDiameter = 1.dp
                    )
                }
            )
            if(item.alarms.isNotBlank()) {
                try {
                    val alarms = json.decodeFromString<List<Alarm>>(item.alarms)
                    if(alarms.isNotEmpty()) {
                        lst.add {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = stringResource(R.string.calendar_alarm),
                                tint = if(hasNotificationPermission) colorForeground else Color.Gray
                            )
                        }
                    }
                } catch (_: Exception) {}
            }

            val list = lists.find { it.id == item.groupId }
            CAListItem(
                id = item.id.toString() + ":" + item.groupId.toString(),
                title = item.summary,
                description = list?.label ?: item.status.toString(),
                composeIcon = {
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
                },
                icons = lst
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
                selectedFilter = selectedGroup?.label ?: "",
                title = list.label,
                count = count,
                colorForeground = colorForeground,
                isFiltered = isFiltered,
                updateFilter = { f ->
                    selectedGroup = lists.find { it.label == f }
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

    key(caItems, searchId) {
        CAListView(
            items = caItems,
            onLoadList = {},
            onLoadDetails = {
                items.find { i -> it.id == "${i.id}:${i.groupId}" }
            },
            detailsPane = {
                val ite = items.find { i -> it.id == i.id }
                if(ite != null) {
                    ToDoItemView(ite, lists, colorForeground, colorBackground)
                }
            },
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            config = CAListViewConfig(customFilter = true, defaultActionOnClick = true),
            initialFilter = selectedGroup?.label ?: "",
            filters = filterItems,
            selectedId = if(searchId > 0L) "$searchId:" else "-1:",
            toolbarMenu = listOf(
                CAToolbarItem(
                    name = "Add",
                    icon = Icons.Default.Add,
                    action = {
                        searchId = 0
                        onClick(null)
                        true
                    },
                    default = true
                )
            ),
            contextMenu = listOf(
                CAActionItem(
                    name = stringResource(R.string.sys_list_edit),
                    icon = Icons.Default.Edit,
                    default = false,
                    action = { l ->
                        searchId = 0
                        val item = items.find { l.id == "${it.id}:${it.groupId}" }
                        if (item != null) {
                            onClick(item)
                        }
                        true
                    }
                ),
                CAActionItem(
                    name = stringResource(R.string.sys_list_copy),
                    painter = painterResource(R.drawable.outline_content_copy_24),
                    default = false,
                    action = { l ->
                        searchId = 0
                        val item = items.find { l.id == "${it.id}:${it.groupId}" }
                        if (item != null) {
                            onCopy(item)
                        }
                        true
                    }
                ),
                CAActionItem(
                    name = stringResource(R.string.sys_list_delete),
                    icon = Icons.Default.Delete,
                    default = false,
                    action = { l ->
                        searchId = 0
                        val item = items.find { l.id == "${it.id}:${it.groupId}" }
                        if (item != null) {
                            onDelete(item)
                        }
                        true
                    }
                )
            )
        )
    }
}

private val json = Json {ignoreUnknownKeys = true}

@OptIn(ExperimentalKoalaPlotApi::class)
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
            if(toDoItem.alarms.isNotEmpty()) {
                val list = json.decodeFromString<List<Alarm>>(toDoItem.alarms)
                list.forEach { a ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .basicMarquee()
                            .padding(5.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val date = a.timestamp?.let { ts -> Date(ts).frontend() }
                        val humanReadable = a.duration?.toHumanAlarmText()
                        val text = date ?: humanReadable

                        val icon = when(a.type) {
                            AlarmType.DISPLAY -> "\uD83D\uDD14 "
                            AlarmType.EMAIL -> "\u2709 "
                            AlarmType.AUDIO -> "\uD83D\uDD0A "
                        }

                        Text("$icon$text: ${a.description}", color = colorForeground)
                    }
                }
                HorizontalDivider()
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val value = toDoItem.completed.toFloat()
                PieChart(
                    values = listOf(value, 100.0f - value),
                    holeSize = 0.75F,
                    holeContent = {
                        Text(
                            text = "${value.toInt()}%",
                            textAlign = TextAlign.Center,
                            modifier = Modifier.align(Alignment.Center),
                            color = colorForeground,
                            fontSize = 12.sp
                        )
                    },
                    minPieDiameter = 60.dp,
                    maxPieDiameter = 65.dp,
                    forceCenteredPie = true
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
                    modifier = Modifier.weight(4f).basicMarquee()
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
                    modifier = Modifier.weight(4f).basicMarquee()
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
                        modifier = Modifier.weight(4f).basicMarquee()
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
                        modifier = Modifier.weight(4f).basicMarquee()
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
                            modifier = Modifier.weight(4f).basicMarquee()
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
                            modifier = Modifier.weight(4f).basicMarquee()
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

@Preview
@Composable
fun ToDoListPreview() {
    CloudAppTheme {
        val toDoLists = mutableListOf<ToDoItem>()
        toDoLists.add(ToDoItem(1L, "", "", completed = 10))
        toDoLists.add(ToDoItem(2L, "", "", completed = 30))
        toDoLists.add(ToDoItem(3L, "", "", completed = 50))

        ToDoList(
            items = toDoLists,
            lists = listOf(),
            colorBackground = Color.Blue,
            colorForeground = Color.White,
            hasNotificationPermission = false,
            onClick = {},
            onDelete = {},
            onCopy = {},
            toGroups = {},
            syncFinished = false,
            id = 0
        )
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

        ToDoScreen(
            groups = listTuples,
            selected = listTuples[0],
            items = toDoLists,
            onInsertOrUpdateToDo = {},
            onDeleteToDo = {},
            colorBackground = Color.Blue,
            colorForeground = Color.White,
            hasNoAuthentications = {false},
            hasNotificationPermission = false,
            toAuths = {},
            toGroups = {},
            syncFinished = false,
            onCopy = {_,_->},
            id = 0
        )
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
            start = Date(),
            end = Date(),
            status = Status.IN_PROCESS,
            completed = 30,
            priority = 5,
            location = "Somewhere",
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