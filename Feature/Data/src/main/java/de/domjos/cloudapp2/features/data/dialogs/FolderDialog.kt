/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.dialogs

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.helper.Validator
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.dav.model.web.Item

@Composable
fun FolderDialog(
    item: Item?,
    showDialog: (Boolean) -> Unit,
    onSave: (Item?, String) -> Unit,
    colorForeground: Color,
    colorBackground: Color) {
    var name by remember { mutableStateOf(TextFieldValue(item?.name ?: "")) }
    var isNameValid by remember { mutableStateOf(false) }

    CADialogWrapper(
        title = stringResource(R.string.data_folder_add),
        onShowDialog = showDialog,
        onSave = {
            onSave(item, name.text)
            showDialog(false)
        },
        colorForeground = colorForeground,
        colorBackground = colorBackground,
        enabled = isNameValid
    ) { scheme ->
        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    isNameValid = Validator.check(false, 2, 255, it.text)
                },
                label = { Text(stringResource(R.string.data_folder_name)) },
                isError = !isNameValid,
                colors = scheme
            )
        }
    }
}

@PreviewFontScale
@PreviewScreenSizes
@Composable
private fun ShareDialogPreview() {
    CloudAppTheme {
        FolderDialog(
            item = Item("Test", true, "", ""),
            showDialog = {},
            onSave = {_,_->},
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}
