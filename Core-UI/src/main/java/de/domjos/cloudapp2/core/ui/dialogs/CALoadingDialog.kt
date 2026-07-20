/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun CALoadingDialog(
    onShowDialog: (Boolean) -> Unit,
    onCancel: () -> Unit,
    foregroundColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer) {

    CADialogWrapper(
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
            horizontalArrangement = Arrangement.Center
        ) {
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
private fun CALoadingDialogPreview() {
    CloudAppTheme {
        CALoadingDialog(
            onShowDialog = {},
            onCancel = {},
            foregroundColor = Color.White,
            backgroundColor = Color.Blue
        )
    }
}