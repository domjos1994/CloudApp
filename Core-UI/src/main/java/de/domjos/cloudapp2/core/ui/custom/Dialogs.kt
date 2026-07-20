/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.custom

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun InputDialog(
    onShowDialog: (Boolean) -> Unit,
    initial: String,
    title: String,
    onFinish: (String) -> Unit,
    colorForeground: Color,
    colorBackground: Color) {
    var data by remember { mutableStateOf(TextFieldValue(initial)) }

    DialogWrapper(
        title = title,
        onShowDialog = onShowDialog,
        onSave = {
            onFinish(data.text)
            onShowDialog(false)
        },
        onCancel = {
            onShowDialog(false)
        },
        colorForeground = colorForeground,
        colorBackground = colorBackground
    ) { scheme ->
        Row {
            OutlinedTextField(
                value = data,
                onValueChange = {
                    data = it
                },
                modifier = Modifier.fillMaxWidth(),
                colors = scheme
            )
        }
    }
}

@Composable
fun ConfirmationDialog(
    onShowDialog: (Boolean) -> Unit,
    action: () -> Unit,
    title: String,
    foregroundColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer) {
    DialogWrapper(
        onShowDialog = onShowDialog,
        title = title,
        onSave = {
            action()
            onShowDialog(false)
        },
        onCancel = {
            onShowDialog(false)
        },
        colorBackground = backgroundColor,
        colorForeground = foregroundColor
    ) {
        Column(Modifier.fillMaxWidth()) {}
    }
}

@Composable
fun DeleteDialog(
    onShowDialog: (Boolean) -> Unit,
    deleteAction: () -> Unit,
    foregroundColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    ConfirmationDialog(
        onShowDialog = onShowDialog,
        action = deleteAction,
        title = stringResource(R.string.sys_delete_item),
        foregroundColor = foregroundColor,
        backgroundColor = backgroundColor
    )
}

@Composable
fun AuthenticationDeleteDialog(
    onShowDialog: (Boolean) -> Unit,
    deleteAction: (Boolean) -> Unit,
    foregroundColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    var deleteLocalFiles by remember { mutableStateOf(false) }


    DialogWrapper(
        title = stringResource(R.string.sys_delete_item),
        onShowDialog = onShowDialog,
        onSave = {
            deleteAction(deleteLocalFiles)
            onShowDialog(false)
        },
        onCancel = {
            onShowDialog(false)
        },
        colorBackground = backgroundColor,
        colorForeground = foregroundColor
    ) {
        Row(Modifier.fillMaxWidth().height(30.dp)) {
            Column(
                Modifier.weight(9f).height(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Text(
                    text = stringResource(R.string.auth_delete_local_data),
                    color = foregroundColor,
                    modifier = Modifier.basicMarquee()
                )
            }
            Column(
                Modifier.weight(1f).height(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Checkbox(
                    checked = deleteLocalFiles,
                    onCheckedChange = { deleteLocalFiles = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = foregroundColor,
                        uncheckedColor = foregroundColor,
                        checkmarkColor = backgroundColor,
                        disabledCheckedColor = foregroundColor,
                        disabledUncheckedColor = foregroundColor,
                        disabledIndeterminateColor = foregroundColor
                    )
                )
            }
        }
    }
}

@Composable
fun LoadingDialog(
    onShowDialog: (Boolean) -> Unit,
    onCancel: () -> Unit,
    foregroundColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer) {

    DialogWrapper(
        onShowDialog = onShowDialog,
        title = "",
        onSave = {},
        onCancel = {
            onCancel()
            onShowDialog(false)
        },
        colorBackground = backgroundColor,
        colorForeground = foregroundColor,
        canSave = false
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center) {
            CircularProgressIndicator(
                modifier = Modifier
                    .width(100.dp)
                    .height(100.dp),
                color = foregroundColor
            )
        }
    }
}

@Composable
@Preview(showBackground = true, apiLevel = 35)
private fun LoadingDialogPreview() {
    CloudAppTheme {
        LoadingDialog(
            onShowDialog = {},
            onCancel = {},
            foregroundColor = Color.White,
            backgroundColor = Color.Blue
        )
    }
}

@Composable
@Preview(showBackground = true)
private fun DeleteDialogPreview() {
    CloudAppTheme {
        DeleteDialog(
            onShowDialog = {},
            deleteAction = {},
            foregroundColor = Color.White,
            backgroundColor = Color.Blue
        )
    }
}

@Composable
@Preview(showBackground = true)
private fun AuthenticationDeleteDialogPreview() {
    CloudAppTheme {
        AuthenticationDeleteDialog(
            onShowDialog = {},
            deleteAction = {},
            foregroundColor = Color.White,
            backgroundColor = Color.Blue
        )
    }
}

@Composable
@Preview(showBackground = true)
private fun ConfirmationDialogPreview() {
    CloudAppTheme {
        ConfirmationDialog(
            onShowDialog = {},
            action = {},
            title = "Test",
            foregroundColor = Color.White,
            backgroundColor = Color.Blue
        )
    }
}

