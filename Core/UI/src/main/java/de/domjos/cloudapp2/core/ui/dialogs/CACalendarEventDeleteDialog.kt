/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.dialogs

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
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
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun CACalendarEventDeleteDialog(
    onShowDialog: (Boolean) -> Unit,
    deleteAction: (Boolean) -> Unit,
    foregroundColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    var deleteAllOfSeries by remember { mutableStateOf(false) }


    CADialogWrapper(
        title = stringResource(R.string.sys_delete_item),
        onShowDialog = onShowDialog,
        onSave = {
            deleteAction(deleteAllOfSeries)
            onShowDialog(false)
        },
        onCancel = {
            onShowDialog(false)
        },
        colorBackground = backgroundColor,
        colorForeground = foregroundColor
    ) {
        Row(Modifier.fillMaxWidth().height(30.dp)) {
            Column {
                Text(
                    text = stringResource(R.string.calendar_event_is_series),
                    color = foregroundColor,
                    modifier = Modifier.basicMarquee()
                )
            }
        }
        Row(Modifier.fillMaxWidth().height(30.dp)) {
            Column(
                Modifier.weight(9f).height(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.calendar_event_is_series_delete),
                    color = foregroundColor,
                    modifier = Modifier.basicMarquee()
                )
            }
            Column(
                Modifier.weight(1f).height(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Checkbox(
                    checked = deleteAllOfSeries,
                    onCheckedChange = { deleteAllOfSeries = it },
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
@Preview(showBackground = true)
private fun CAAuthenticationDeleteDialogPreview() {
    CloudAppTheme {
        CAAuthenticationDeleteDialog(
            onShowDialog = {},
            deleteAction = {},
            foregroundColor = Color.White,
            backgroundColor = Color.Blue
        )
    }
}