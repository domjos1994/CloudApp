/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.dav.model.web.Item
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CALoadingIcon
import de.domjos.cloudapp2.core.ui.components.CARTEEditor
import de.domjos.cloudapp2.core.ui.components.Format
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.helper.Validator
import de.domjos.cloudapp2.core.ui.views.TakePictureView
import de.domjos.cloudapp2.core.ui.views.TakeVideoView
import java.io.File

@Composable
fun FileDialog(
    file: Item? = null,
    openTextContent: (Item, (String) -> Unit) -> Unit,
    saveTextFile: (String, String, String, String, () -> Unit) -> Unit,
    saveImageFile: (String, String, String, ByteArray, () -> Unit) -> Unit,
    showDialog: (Boolean) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    var extension by remember { mutableStateOf("md") }
    var mode by remember { mutableIntStateOf(1) }

    var name by remember { mutableStateOf(TextFieldValue("newFile")) }
    var content by remember { mutableStateOf("") }
    var imgContent by remember { mutableStateOf(ByteArray(0)) }
    var videoContent by remember { mutableStateOf(ByteArray(0)) }
    var isNameValid by remember { mutableStateOf(Validator.check(false, 2, 255, name.text)) }
    var showDropDown by remember { mutableStateOf(false) }
    var header = R.string.data_file_add

    LaunchedEffect(file) {
        if(file != null) {
            val f = File(file.name)
            header = R.string.data_file_update
            name = TextFieldValue(f.nameWithoutExtension)
            extension = f.extension

            isNameValid = Validator.check(false, 2, 255, name.text)
        }
    }

    LaunchedEffect(extension) {
        mode = when (extension) {
            "md", "html", "txt" -> {
                1
            }
            "jpg" -> {
                2
            }
            "mp4" -> {
                3
            }
            else -> {
                -1
            }
        }

        if(file != null) {
            openTextContent(file) {
                content = it
            }
        }
    }

    var saving by remember { mutableStateOf(false) }

    CADialogWrapper(
        title = stringResource(header),
        onShowDialog = showDialog,
        onSave = {
            saving = true
            if(mode == 1) {
                saveTextFile(name.text, extension, file?.name ?: "", content) {
                    saving = false
                    showDialog(false)
                }
            }
            if(mode == 2) {
                saveImageFile(name.text, extension, file?.name ?: "", imgContent) {
                    saving = false
                    showDialog(false)
                }
            }
            if(mode == 3) {
                saveImageFile(name.text, extension, file?.name ?: "", videoContent) {
                    saving = false
                    showDialog(false)
                }
            }
        },
        colorForeground = colorForeground,
        colorBackground = colorBackground,
        enabled = isNameValid
    ) { scheme ->
        if(!saving) {
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        isNameValid = Validator.check(false, 2, 255, it.text)
                    },
                    label = { Text(stringResource(R.string.data_folder_name)) },
                    isError = !isNameValid,
                    colors = scheme,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        Row {
                            Column {
                                Text(extension, color = colorForeground)
                            }
                            Column {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = extension,
                                    modifier = Modifier.clickable {
                                        showDropDown = !showDropDown
                                    }
                                )

                                DropdownMenu(
                                    expanded = showDropDown,
                                    onDismissRequest = { showDropDown = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {Text("md")},
                                        onClick = {
                                            extension = "md"
                                            showDropDown = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {Text("txt")},
                                        onClick = {
                                            extension = "txt"
                                            showDropDown = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {Text("html")},
                                        onClick = {
                                            extension = "html"
                                            showDropDown = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {Text("jpg")},
                                        onClick = {
                                            extension = "jpg"
                                            showDropDown = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {Text("mp4")},
                                        onClick = {
                                            extension = "mp4"
                                            showDropDown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                if(mode == 1) {
                    CARTEEditor(
                        value = content,
                        onValueChange = { content = it },
                        isReadOnly = false,
                        colorForeground = colorForeground,
                        colorBackground = colorBackground,
                        format = if(extension == "txt") Format.Text else if(extension == "html") Format.Html else Format.Markdown
                    )
                }
                if(mode == 2) {
                    TakePictureView(
                        modifier = Modifier.fillMaxWidth().height(410.dp).padding(5.dp),
                        colorForeground = colorForeground,
                        colorBackground = colorBackground,
                        onSuccess = {
                            imgContent = it
                        }
                    )
                }
                if(mode == 3) {
                    TakeVideoView(
                        modifier = Modifier.fillMaxWidth().height(410.dp).padding(5.dp),
                        colorForeground = colorForeground,
                        colorBackground = colorBackground,
                        onSuccess = {
                            videoContent = it
                        }
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().height(410.dp).padding(5.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CALoadingIcon(colorForeground)
            }
        }
    }
}