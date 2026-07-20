/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.dialogs

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun CADeleteDialog(
    onShowDialog: (Boolean) -> Unit,
    deleteAction: () -> Unit,
    foregroundColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    CAConfirmationDialog(
        onShowDialog = onShowDialog,
        action = deleteAction,
        title = stringResource(R.string.sys_delete_item),
        foregroundColor = foregroundColor,
        backgroundColor = backgroundColor
    )
}

@Composable
@Preview(showBackground = true)
private fun CADeleteDialogPreview() {
    CloudAppTheme {
        CADeleteDialog(
            onShowDialog = {},
            deleteAction = {},
            foregroundColor = Color.White,
            backgroundColor = Color.Blue
        )
    }
}