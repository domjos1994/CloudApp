/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import androidx.emoji2.emojipicker.EmojiPickerView
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.txtDefaults

@Composable
fun CAChatBox(
    users: List<String>,
    onSend: (String) -> Unit,
    readOnly: Boolean,
    colorForeground: Color,
    colorBackground: Color,
    onShare: (String, String) -> Unit,
    dataDialog: @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var showUsersDropdown by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf(TextFieldValue("")) }

    UsersDropdown(
        content = message,
        onContentChange = { message = it },
        users = users,
        showUsersDropdown = showUsersDropdown,
        onDismiss = { showUsersDropdown = it }
    )

    if(!expanded) {
        OutlinedTextField(
            value = message,
            enabled = !readOnly,
            onValueChange = {
                if(it.text.endsWith("@")) {
                    showUsersDropdown = true
                }
                message = it
            },
            label = {
                Text(stringResource(R.string.chats_msg),
                    fontSize = 12.sp,
                    color = colorForeground
                )
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(2.dp),
            colors = txtDefaults(colorForeground),
            leadingIcon = {
                Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    IconButton(
                        onClick = {
                            expanded = !expanded
                        },
                        enabled = !readOnly,
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = colorForeground
                        )
                    ) {
                        Icon(
                            painter = painterResource(if (expanded) R.drawable.chat_less else R.drawable.chat_more),
                            contentDescription = "Expand"
                        )
                    }
                    AttachmentButton(
                        content = message,
                        onContentChange = { message = it },
                        readOnly = readOnly,
                        colorForeground = colorForeground,
                        onShare = onShare,
                        dataDialog = dataDialog
                    )
                    EmojiButton(
                        content = message,
                        onContentChange = { message = it },
                        readOnly = readOnly,
                        colorForeground = colorForeground
                    )
                }
            },
            trailingIcon = {
                IconButton(
                    onClick = {
                        onSend(message.text)
                        message = TextFieldValue("")
                    },
                    enabled = !readOnly
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, stringResource(R.string.chats_send), tint = colorForeground)
                }
            }
        )
    } else {
        CARTEChatBox(
            value = message.text,
            onSend = onSend,
            onLess = { expanded = false },
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }
}


@Composable
private fun EmojiButton(
    content: TextFieldValue,
    onContentChange: (TextFieldValue) -> Unit,
    readOnly: Boolean,
    colorForeground: Color
) {
    var showEmojiPicker by remember { mutableStateOf(false) }

    if(showEmojiPicker) {
        Dialog(
            onDismissRequest = {showEmojiPicker = false}
        ) {
            Surface {
                AndroidView(
                    factory = { context ->
                        EmojiPickerView(context).apply {
                            setOnEmojiPickedListener { emojiViewItem ->
                                val value = content.text + emojiViewItem.emoji
                                onContentChange(TextFieldValue(value, selection = TextRange(value.length)))
                                showEmojiPicker = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    IconButton(
        onClick = {
            showEmojiPicker = true
        },
        enabled = !readOnly,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = colorForeground
        )
    ) {
        Icon(
            imageVector = Icons.Default.Face,
            contentDescription = "Emoji-Menu"
        )
    }
}

@Composable
private fun AttachmentButton(
    content: TextFieldValue,
    onContentChange: (TextFieldValue) -> Unit,
    readOnly: Boolean,
    colorForeground: Color,
    onShare: (String, String) -> Unit,
    dataDialog: @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit
) {
    var showShareDialog by remember { mutableStateOf(false) }

    if(showShareDialog) {
        dataDialog(
            {
                showShareDialog = it
            },
            {
                onShare(it, content.text)
                onContentChange(TextFieldValue(""))
            }
        )
    }

    IconButton(
        onClick = {
            showShareDialog = true
        },
        enabled = !readOnly,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = colorForeground
        )
    ) {
        Icon(
            painter = painterResource(R.drawable.outline_attach_file_24),
            contentDescription = "Attach File"
        )
    }
}


@Composable
private fun UsersDropdown(
    content: TextFieldValue,
    onContentChange: (TextFieldValue) -> Unit,
    users: List<String>,
    showUsersDropdown: Boolean,
    onDismiss: (Boolean) -> Unit
) {
    DropdownMenu(
        expanded = showUsersDropdown,
        onDismissRequest = { onDismiss(false) }
    ) {
        val index = content.text.lastIndexOf("@")

        users.filter {
            val subst = content.text.substring(index + 1)
            it.startsWith(subst)
        }.forEach {
            DropdownMenuItem(
                onClick = {
                    onContentChange(TextFieldValue(content.text.substring(0, index + 1) + it))
                    onDismiss(false)
                },
                text = {Text(it)}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CAChatBoxPreview() {
    CloudAppTheme {
        Row(
            modifier = Modifier
                .padding(top = 5.dp)
                .fillMaxWidth()
                .background(Color.Blue)
        ) {
            CAChatBox(
                users = listOf(),
                onSend =  {  },
                readOnly = false,
                onShare = {_,_->},
                dataDialog = {_,_->},
                colorForeground = Color.White,
                colorBackground = Color.Blue
            )
        }
    }
}