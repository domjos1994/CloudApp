/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.dialogs

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.dialogs.CAConfirmationDialog
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun PublicShareDialog(
    onShowDialog: (Boolean) -> Unit,
    onOkay: () -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    CAConfirmationDialog(
        onShowDialog = onShowDialog,
        action = onOkay,
        title = stringResource(R.string.data_shared_dialog),
        backgroundColor = colorBackground,
        foregroundColor = colorForeground
    )
}

@Preview
@Composable
private fun PublicShareDialogPreview() {
    CloudAppTheme {
        PublicShareDialog(
            onShowDialog = {},
            onOkay = { },
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}

@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun PublicShareDialogNightPreview() {
    CloudAppTheme {
        PublicShareDialog(
            onShowDialog = {},
            onOkay = { },
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}