/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.bookmark.dialogs

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import de.domjos.cloudapp2.core.ui.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.data.model.bookmarks.Folder

@Composable
fun FolderDialog(
    onShowDialog: (Boolean) -> Unit,
    folder: Folder?,
    parent: Folder?,
    onSave: (Folder) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    // create title of dialog
    val header = if(folder == null)
        stringResource(R.string.bookmarks_folder_new)
    else
        stringResource(R.string.bookmarks_folder_edit)

    // properties
    var title by remember { mutableStateOf(TextFieldValue(folder?.title ?: "")) }
    var titleValid by remember { mutableStateOf(title.text.isNotEmpty()) }

    // cloud-app dialog
    CADialogWrapper(
        title = header,
        onShowDialog = onShowDialog,
        onSave = {
            val f = Folder(
                id = folder?.id ?: 0L,
                title = title.text,
                restId = folder?.restId ?: 0
            )
            f.parent = parent
            onSave(f)
            onShowDialog(false)
        },
        onCancel = {
            onShowDialog(false)
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        enabled = titleValid,
        canCancel = true,
        buttons = {}
    ) { colors ->

        Row {
            // TextField for Title
            OutlinedTextField(
                value = title,
                onValueChange = { newVal ->
                    title = newVal
                    titleValid = newVal.text.isNotEmpty()
                },
                label = {
                    Text(
                        text = stringResource(R.string.bookmarks_folder_title),
                        fontWeight = FontWeight.Bold,
                        color = colorForeground
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.bookmarks_folder_title_description),
                        color = colorForeground
                    )
                },
                supportingText = {
                    if(!titleValid) {
                        Text(
                            text = stringResource(R.string.bookmarks_folder_title_invalid),
                            color = Color.Red
                        )
                    }
                },
                isError = !titleValid,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview
@Composable
private fun FolderDialogPreview() {
    CloudAppTheme {
        val folder = Folder(title = "Test")

        FolderDialog(
            onShowDialog = {},
            folder = folder,
            parent = null,
            onSave = {},
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}

@Preview
@Composable
private fun NewFolderDialogPreview() {
    CloudAppTheme {

        FolderDialog(
            onShowDialog = {},
            folder = null,
            parent = null,
            onSave = {},
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}