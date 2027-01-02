/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.dialogs

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.TextFieldValue

@Composable
fun CAInputDialog(
    onShowDialog: (Boolean) -> Unit,
    initial: String,
    title: String,
    onFinish: (String) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    var data by remember { mutableStateOf(TextFieldValue(initial)) }

    CADialogWrapper(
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