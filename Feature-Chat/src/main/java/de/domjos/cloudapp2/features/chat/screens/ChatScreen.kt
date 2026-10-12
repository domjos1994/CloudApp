package de.domjos.cloudapp2.features.chat.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.emoji2.emojipicker.EmojiPickerView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.dialogs.CAInputDialog
import de.domjos.cloudapp2.core.ui.components.CASearchableText
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.ui.helper.txtDefaults
import de.domjos.cloudapp2.features.data.screens.DataDialog
import de.domjos.cloudapp2.core.rest.model.msg.Message


@Composable
fun ChatScreen(
    viewModel: ChatViewModel = hiltViewModel(),
    token: String,
    search: String,
    colorBackground: Color,
    colorForeground: Color
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val readOnly by viewModel.readOnly.collectAsStateWithLifecycle()

    LogViewModel.Init(viewModel)

    LaunchedEffect(token) {
        viewModel.initChats(token)
    }

    val context = LocalContext.current
    val userName = viewModel.getUserName()

    ChatScreen(
        messages = messages,
        users = users,
        readOnly = readOnly,
        search = search,
        userName = userName,
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        onDate = {viewModel.getDate(it, context)},
        onSend = {viewModel.sendMessage(it)},
        onShare = {path, label -> viewModel.shareFile(path, label)},
        onEdit = {
            viewModel.updateMessage("${it.id}", it.message)
        }
    )
}


@Composable
fun ChatScreen(
    messages: List<Message>,
    users: List<String>,
    readOnly: Boolean,
    search: String,
    userName: String,
    colorBackground: Color,
    colorForeground: Color,
    onDate: (Long) -> String,
    onSend: (String) -> Unit,
    onShare: (String, String) -> Unit,
    onEdit: (Message) -> Unit
) {

    var msg by remember { mutableStateOf(TextFieldValue("")) }
    var showUsersDropdown by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages) {
        if(messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size -1)
        }
    }
    LaunchedEffect(search) {
        if(search.isNotEmpty()) {
            var first = false
            messages.forEachIndexed { index, msg ->
                if(msg.message.trim().lowercase().contains(search.trim().lowercase()) && !first) {
                    listState.animateScrollToItem(index)
                    first = true
                }
            }
        }
    }

    if(showShareDialog) {
        DataDialog(
            onShowDialog = { showShareDialog = it },
            onFinish = { path ->
                onShare(path, msg.text)
                msg = TextFieldValue("")
            },
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }

    if(showEmojiPicker) {
        Dialog(
            onDismissRequest = {showEmojiPicker = false}
        ) {
            Surface {
                AndroidView(
                    factory = { context ->
                        EmojiPickerView(context).apply {
                            setOnEmojiPickedListener { emojiViewItem ->
                                val value = msg.text + emojiViewItem.emoji
                                msg = TextFieldValue(value, selection = TextRange(value.length))
                                showEmojiPicker = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    ConstraintLayout(Modifier.fillMaxSize()) {
        val (list, control) = createRefs()

        Row(Modifier.constrainAs(list) {
            top.linkTo(parent.top)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
            bottom.linkTo(control.top)
            height = Dimension.fillToConstraints
            width = Dimension.fillToConstraints
        }) {
            LazyColumn(state = listState, modifier =  Modifier.fillMaxHeight()) {
                itemsIndexed(messages, {_, item -> item.id}) { _, message ->
                    ChatItem(userName, colorBackground, colorForeground, message, search, onDate, onEdit)
                }
            }
            
        }

        HorizontalDivider(color = colorForeground)
        Row(
            Modifier
                .wrapContentHeight()
                .constrainAs(control) {
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    bottom.linkTo(parent.bottom)
                    top.linkTo(list.bottom)
                    width = Dimension.fillToConstraints
                    height = Dimension.wrapContent
                }
                .background(colorBackground),
            verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(5.dp)) {
                OutlinedTextField(
                    value = msg,
                    enabled = !readOnly,
                    onValueChange = {
                        if(it.text.endsWith("@")) {
                            showUsersDropdown = true
                        }
                        msg = it
                    },
                    label = {
                        Text(stringResource(R.string.chats_msg),
                            fontSize = 12.sp,
                            color = colorForeground
                        )
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth(),
                    colors = txtDefaults(colorForeground),
                    leadingIcon = {
                        Row {
                            Column {
                                IconButton(
                                    onClick = {
                                        showShareDialog = true
                                    },
                                    enabled = !readOnly
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.outline_attach_file_24),
                                        contentDescription = "Attach File",
                                        tint = colorForeground
                                    )
                                }
                            }
                            Column {
                                IconButton(
                                    onClick = {
                                        showEmojiPicker = true
                                    },
                                    enabled = !readOnly
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Face,
                                        contentDescription = "Emoji-Menu",
                                        tint = colorForeground
                                    )
                                }
                            }
                        }
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSend(msg.text)
                                msg = TextFieldValue("")
                            },
                            enabled = !readOnly
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, stringResource(R.string.chats_send), tint = colorForeground)
                        }
                    }
                )

                DropdownMenu(
                    expanded = showUsersDropdown,
                    onDismissRequest = { showUsersDropdown = false }
                ) {
                    val index = msg.text.lastIndexOf("@")

                    users.filter {
                        val subst = msg.text.substring(index + 1)
                        it.startsWith(subst)
                    }.forEach {
                        DropdownMenuItem(
                            onClick = {
                                msg = TextFieldValue(msg.text.substring(0, index + 1) + it)
                                showUsersDropdown = false
                            },
                            text = {Text(it)}
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatItem(userName: String, colorBackground: Color, colorForeground: Color, message: Message, search: String, onDate: (Long) -> String, onEdit: (Message) -> Unit) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .wrapContentHeight()
        .padding(2.dp)) {
        if(message.actorType == "bots" || message.actorType == "system") {
            Column(modifier =
            Modifier
                .weight(3f)
                .clip(RoundedCornerShape(5.dp))
                .background(colorBackground)
                .padding(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                MsgItem(message, search, colorForeground, onDate)
            }
        } else {
            if(message.actorId == userName) {
                var showEditDialog by remember { mutableStateOf(false) }

                if(showEditDialog) {
                    CAInputDialog(
                        onShowDialog = { showEditDialog = it },
                        initial = message.message,
                        title = stringResource(R.string.chats_msg_edit),
                        colorForeground = colorForeground,
                        colorBackground = colorBackground,
                        onFinish = { data ->
                            message.message = data
                            onEdit(message)
                        }
                    )
                }

                Column(modifier =
                Modifier
                    .weight(2f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(colorBackground)
                    .padding(2.dp)
                    .clickable {
                        showEditDialog = true
                    },
                    horizontalAlignment = Alignment.Start) {
                    MsgItem(message, search, colorForeground, onDate)
                }
                Column(modifier = Modifier.weight(1f)) {}
            } else {
                Column(modifier = Modifier.weight(1f)) {}
                Column(modifier =
                Modifier
                    .weight(2f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(colorBackground)
                    .padding(2.dp),
                    horizontalAlignment = Alignment.End) {
                    MsgItem(message, search, colorForeground, onDate)
                }
            }
        }
    }
}

@Composable
fun MsgItem(message: Message, search: String, colorForeground: Color, onDate: (Long) -> String) {
    Row {
        Text(if(message.actorDisplayName=="") "System" else message.actorDisplayName, fontWeight = FontWeight.Bold, color = colorForeground)
    }

    if(message.message.contains("http") && message.message.contains("|")) {
        val link = message.message.replace("\"", "")
        Row {
            val data = link.split("|")
            val url = data[0]
            val auth = data[1]

            val request = ImageRequest.Builder(LocalContext.current)
                .data(url)
                .addHeader("Authorization", auth)
                .build()
            AsyncImage(
                model = request,
                contentDescription = message.message
            )
        }
    } else {
        Row {
            CASearchableText(
                text = message.message,
                search = search,
                color = colorForeground
            )
        }
    }
    Row {
        Text(
            onDate(message.timestamp),
            modifier = Modifier.padding(2.dp),
            fontSize = 10.sp,
            fontStyle = FontStyle.Italic,
            color = colorForeground
        )
    }
}

@PreviewFontScale
@Composable
fun ChatScreenPreview() {
    val list = mutableListOf(fakeMessage(1), fakeMessage(2), fakeMessage(3, true))
    ChatScreen(
        messages = list,
        users = listOf(""),
        readOnly = false,
        "",
        "",
        Color.Blue,
        Color.White,
        { "2023-03-19 11:24:36" },
        onShare = { _, _ -> },
        onSend = {
            list.add(Message(6, "", "", "", "", 0, "", it, ""))
        },
        onEdit = {}
    )
}

@Preview(showBackground = true)
@Composable
fun OwnChatItemPreview() {
    ChatItem("Test1", Color.Blue, Color.White, fakeMessage(1), "", { "2023-03-19 11:24:36" }, onEdit = {})
}

@Preview(showBackground = true)
@Composable
fun ForeignChatItemPreview() {
    ChatItem("Test1", Color.Blue, Color.White, fakeMessage(2), "",  { "2023-03-19 11:24:36" }, onEdit = {})
}

@Preview(showBackground = true)
@Composable
fun BotChatItemPreview() {
    ChatItem("Test1", Color.Blue, Color.White, fakeMessage(2, true), "", { "2023-03-19 11:24:36" }, onEdit = {})
}

fun fakeMessage(no: Int, isBot: Boolean = false): Message {
    return Message(no, "Test$no", if(isBot) "bots" else "person", " $no", "Test$no", 0L, "", "This is a test $no!", "")
}