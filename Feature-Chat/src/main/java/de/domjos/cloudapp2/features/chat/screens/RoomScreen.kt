package de.domjos.cloudapp2.features.chat.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.rest.model.msg.Message
import de.domjos.cloudapp2.core.rest.model.room.Room
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.views.CANoAuthenticationItem
import de.domjos.cloudapp2.core.ui.views.CANoInternetItem
import de.domjos.cloudapp2.core.ui.dialogs.CADeleteDialog
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.features.chat.dialogs.RoomDialog
import de.domjos.cloudapp2.core.rest.model.room.RoomInput
import de.domjos.cloudapp2.core.ui.model.CAActionItem
import de.domjos.cloudapp2.core.ui.components.CAFilterElement
import de.domjos.cloudapp2.core.ui.model.CAListItem
import de.domjos.cloudapp2.core.ui.components.CAListView
import de.domjos.cloudapp2.core.ui.model.CAListViewConfig
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem

@Composable
fun RoomScreen(
    viewModel: RoomViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    toAuths: () -> Unit,
    onChatScreen: (Int, String) -> Unit) {

    val rooms by viewModel.rooms.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()

    LaunchedEffect(true) {
        viewModel.reload()
    }

    ConnectivityViewModel.Init(viewModel)

    RoomScreen(
        onSaveClick = {
            viewModel.insertRoom(it)
        },
        onUpdateClick = {token, roomInput ->
            viewModel.updateRoom(token, roomInput)
        },
        onDeleteClick = {
            viewModel.deleteRoom(it)
        },
        rooms = rooms,
        loading = loading,
        users = users,
        groups = groups,
        isConnected = viewModel.isConnected(),
        hasAuths = viewModel.hasAuthentications(),
        toAuths = toAuths,
        onChatScreen = onChatScreen,
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        user = viewModel.getUser()
    )
}

@Composable
fun RoomScreen(
    onSaveClick: (RoomInput) -> Unit,
    onUpdateClick: (String, RoomInput) -> Unit,
    onDeleteClick: (Room) -> Unit,
    rooms: List<Room>,
    loading: Boolean,
    users: List<String>,
    groups: List<String>,
    isConnected: Boolean,
    hasAuths: Boolean,
    toAuths: () -> Unit,
    onChatScreen: (Int, String) -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    user: String) {

    val showDialog =  remember { mutableStateOf(false) }
    val showDeleteDialog = remember { mutableStateOf(false) }
    val selectedItem = remember { mutableStateOf<Room?>(null) }
    val selectedFilter = remember { mutableStateOf("") }
    val listItems = remember { mutableStateOf(listOf<CAListItem>()) }

    if(showDialog.value) {
        RoomDialog(
            room = selectedItem.value,
            users, groups, user,
            setShowDialog = { showDialog.value = it },
            onSaveClick = onSaveClick,
            onUpdateClick = onUpdateClick,
            onDeleteClick = {
                selectedItem.value = it
                showDeleteDialog.value = true
            },
            colorBackground = colorBackground,
            colorForeground = colorForeground
        )
    }
    if(showDeleteDialog.value) {
        CADeleteDialog({showDeleteDialog.value = it}, {onDeleteClick(selectedItem.value!!)})
    }

    val read = stringResource(R.string.chats_rooms_filter_read)
    val unread = stringResource(R.string.chats_rooms_filter_unread)
    val readCount = remember { mutableIntStateOf(0) }
    val unReadCount = remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedFilter.value, rooms) {
        val items = mutableListOf<CAListItem>()
        readCount.intValue = rooms.count { it.unreadMessages == 0 }
        unReadCount.intValue = rooms.count { it.unreadMessages != 0 }
        rooms.filter {
            if(selectedFilter.value.isEmpty()) {
                true
            } else {
                if(selectedFilter.value == read) {
                    it.unreadMessages == 0
                } else {
                    it.unreadMessages != 0
                }

            }
        }.forEach {
            var icon: ImageVector? = null
            var image: ImageBitmap? = null
            if(it.icon != null) {
                image = it.icon!!.asImageBitmap()
            } else {
                icon = Icons.Default.AccountBox
            }

            val msg = it.lastMessage
            val description = if(msg.actorDisplayName.isEmpty()) {
                msg.getParameterizedMessage()
            } else {
                "${msg.actorDisplayName}: ${msg.getParameterizedMessage()}"
            }

            val item = CAListItem(it.id.toString(), it.name ?: "", description, icon = icon, image = image)
            item.descriptionBold = it.unreadMessages != 0
            items.add(item)
        }
        listItems.value = items
    }

    val mp = mutableMapOf<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>()
    mp[read] = { isFiltered, updateFilter ->
        CAFilterElement(
            selectedFilter = selectedFilter.value,
            title = read,
            count = readCount.intValue,
            colorForeground = colorForeground,
            isFiltered = isFiltered,
            updateFilter = { f ->
                selectedFilter.value = f
                updateFilter(f)
            }
        )
    }
    mp[unread] = { isFiltered, updateFilter ->
        CAFilterElement(
            selectedFilter = selectedFilter.value,
            title = unread,
            count = unReadCount.intValue,
            colorForeground = colorForeground,
            isFiltered = isFiltered,
            updateFilter = { f ->
                selectedFilter.value = f
                updateFilter(f)
            }
        )
    }

    ConstraintLayout(modifier = Modifier
        .fillMaxSize()) {
        val (list) = createRefs()

        Column(
            Modifier
                .constrainAs(list) {
                    top.linkTo(parent.top)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    bottom.linkTo(parent.bottom)
                    height = Dimension.fillToConstraints
                    width = Dimension.fillToConstraints
                }) {
            if(hasAuths) {
                if(isConnected) {
                    key(rooms) {
                        val painter = painterResource(R.drawable.ic_eye)
                        CAListView(
                            items = listItems.value,
                            onLoadList = {},
                            onLoadDetails = {
                                rooms.find { r -> r.id == it.id.toLong() }!!
                            },
                            colorBackground = colorBackground,
                            colorForeground = colorForeground,
                            config = CAListViewConfig(customFilter = true),
                            initialFilter = selectedFilter.value,
                            loading = loading,
                            filters = mp,
                            modifier = Modifier
                                .fillMaxSize(),
                            toolbarMenu = listOf(
                                CAToolbarItem(
                                    name = "Add",
                                    icon = Icons.Default.Add,
                                    action = {
                                        selectedItem.value = null
                                        showDialog.value = true
                                        true
                                    },
                                    default = true
                                )
                            ),
                            contextMenu = listOf(
                                CAActionItem(
                                    name = stringResource(R.string.sys_list_show),
                                    painter = painter,
                                    default = true,
                                    action = { item ->
                                        val room = rooms.find { item.id.toLong() == it.id }
                                        if(room != null) {
                                            selectedItem.value = room
                                            onChatScreen(0, room.token)
                                            true
                                        } else { false }
                                    }
                                ),
                                CAActionItem(
                                    name = stringResource(R.string.sys_list_edit),
                                    icon = Icons.Default.Edit,
                                    action = { item ->
                                        val room = rooms.find { item.id.toLong() == it.id }
                                        if (room != null) {
                                            selectedItem.value = room
                                            showDialog.value = true
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                )
                            )
                        )
                    }
                } else {
                    CANoInternetItem(colorForeground, colorBackground)
                }
            } else {
                CANoAuthenticationItem(colorForeground, colorBackground, toAuths)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RoomScreenPreview() {
    RoomScreen(
        onUpdateClick = {_,_->},
        onSaveClick = {},
        onDeleteClick = {},
        loading = false,
        rooms = listOf(fakeRoom(0), fakeRoom(1), fakeRoom(2)),
        groups = listOf(),
        users = listOf(),
        isConnected = true,
        hasAuths = true,
        toAuths = {},
        onChatScreen = { _, _->},
        colorBackground = Color.Blue,
        colorForeground = Color.White,
        user =""
    )
}

fun fakeRoom(no: Int): Room {
    val msg =
        Message(
            no,
            no.toString(),
            no.toString(),
            no.toString(),
            "test$no",
            no.toLong(),
            "",
            "This is a test$no!",
            ""
        )
    return Room(
        no.toLong(),
        "token$no",
        no, "",
        "Chat$no",
        "Group-Chat$no",
        "description$no",
        1,
        no,
        "version 1",
        msg
    )
}