/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.bookmark.dialogs

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.components.CADropDown
import de.domjos.cloudapp2.core.data.model.bookmarks.Folder
import de.domjos.cloudapp2.core.data.model.bookmarks.Share
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun ShareDialog(
    onShowDialog: (Boolean) -> Unit,
    share: Share?,
    parent: Folder?,
    users: List<String>,
    groups: List<String>,
    onSave: (Share, Int) -> Unit,
    onDelete: (Share, Int) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    // create title of dialog
    val lblNew = stringResource(R.string.bookmarks_share_new)
    val lblEdit = stringResource(R.string.bookmarks_share_edit)
    val lblFolder = if(parent != null) " in ${parent.title}" else ""
    val header = if(share == null) "${lblNew}${lblFolder}" else "${lblEdit}${lblFolder}"

    val lblUser = stringResource(R.string.bookmarks_share_type_user)
    val lblGroup = stringResource(R.string.bookmarks_share_type_group)


    val types = listOf(lblUser, lblGroup)
    var type by remember {
        mutableStateOf(
            when(share?.type ?: 0) {
                0 -> lblUser
                else -> lblGroup
            }
        )
    }

    var item by remember { mutableStateOf(share?.shareId ?: "") }
    var canShare by remember { mutableStateOf(share?.canShare ?: false) }
    var canWrite by remember { mutableStateOf(share?.canWrite ?: false) }

    CADialogWrapper(
        title = header,
        onShowDialog = onShowDialog,
        onSave = {
            val share = Share(
                id = share?.id ?: 0,
                type = if(type == lblUser) 0 else 1,
                shareId = item,
                canShare = canShare,
                canWrite = canWrite
            )
            onSave(share, parent?.restId ?: -1)
            onShowDialog(false)
        },
        onCancel =  {
            onShowDialog(false)
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        enabled = true,
        canCancel = true,
        buttons = { colors ->
            if(share != null) {
                IconButton(
                    onClick = {
                        onDelete(share, parent?.restId ?: -1)
                        onShowDialog(false)
                    },
                    colors = colors
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Share"
                    )
                }
            }
        }
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            CADropDown(
                items = types,
                initial = type,
                onSelected = { t ->
                    type = t
                },
                label = stringResource(R.string.bookmarks_share_type),
                colorBackground = colorBackground,
                colorForeground = colorForeground
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            CADropDown(
                items = if (type == lblUser) users else groups,
                initial = item,
                onSelected = { t ->
                    item = t
                },
                label = type,
                colorBackground = colorBackground,
                colorForeground = colorForeground
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.bookmarks_share_canWrite),
                color = colorForeground
            )
            Checkbox(
                checked = canWrite,
                onCheckedChange = { canWrite = it },
                colors = CheckboxDefaults.colors(
                    checkedColor = colorForeground,
                    uncheckedColor = colorForeground,
                    checkmarkColor = colorBackground
                )
            )
            Text(
                text = stringResource(R.string.bookmarks_share_canShare),
                color = colorForeground
            )
            Checkbox(
                checked = canShare,
                onCheckedChange = { canShare = it },
                colors = CheckboxDefaults.colors(
                    checkedColor = colorForeground,
                    uncheckedColor = colorForeground,
                    checkmarkColor = colorBackground
                )
            )
        }
    }
}

@Composable
@Preview
fun ShareDialogPreview() {
    val share = Share(1, 1, "", canWrite = true, canShare = true)
    val parent = Folder(1, "Test-Folder", 1)

    CloudAppTheme {
        ShareDialog(
            onShowDialog = {},
            share = share,
            parent = parent,
            users = listOf("Test1", "Test2"),
            groups = listOf("Test1", "Test2"),
            onSave = {_,_->},
            onDelete = {_,_->},
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}