/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun CAConfirmationDialog(
    onShowDialog: (Boolean) -> Unit,
    action: () -> Unit,
    title: String,
    foregroundColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer) {
    CADialogWrapper(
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
@Preview(showBackground = true)
private fun CAConfirmationDialogPreview() {
    CloudAppTheme {
        CAConfirmationDialog(
            onShowDialog = {},
            action = {},
            title = "Test",
            foregroundColor = Color.White,
            backgroundColor = Color.Blue
        )
    }
}