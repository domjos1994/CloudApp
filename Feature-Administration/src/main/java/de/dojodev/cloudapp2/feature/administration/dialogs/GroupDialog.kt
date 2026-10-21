/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.dialogs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CATextBox
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.model.CAValidation

@Composable
fun GroupDialog(
    viewModel: GroupDialogViewModel = hiltViewModel(),
    group: String?,
    onDismiss: (Boolean) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {

    var name by remember { mutableStateOf(TextFieldValue(group ?: "")) }
    val isNameReadOnly by remember { mutableStateOf(group != null) }


    var displayName by remember { mutableStateOf(TextFieldValue("")) }

    var isNameValid by remember { mutableStateOf(isNameReadOnly || name.text.isNotEmpty()) }

    ConnectivityViewModel.Init(viewModel)

    CADialogWrapper(
        title = stringResource(R.string.administration_groups),
        onShowDialog = onDismiss,
        onSave = {
            viewModel.insertOrUpdate(
                name = name.text,
                displayName = displayName.text
            ) {
                onDismiss(false)
            }
        },
        enabled = isNameValid,
        colorForeground = colorForeground,
        colorBackground = colorBackground
    ) {
        CATextBox(
            value = name,
            onValueChange = {
                name = it
                isNameValid = isNameReadOnly || name.text.isNotEmpty()
            },
            label = stringResource(R.string.administration_username),
            enabled = !isNameReadOnly,
            modifier = Modifier.fillMaxWidth().padding(2.dp),
            validation = CAValidation(required = !isNameReadOnly),
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
        if(isNameReadOnly) {
            CATextBox(
                value = displayName,
                onValueChange = {
                    displayName = it
                },
                label = stringResource(R.string.administration_displayname),
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
    }
}