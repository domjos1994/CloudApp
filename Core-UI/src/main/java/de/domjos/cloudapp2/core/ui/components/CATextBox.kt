/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.LoremIpsum
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.model.CAValidation

@Composable
fun CATextBox(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    info: String? = null,
    singleLine: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    colorForeground: Color = MaterialTheme.colorScheme.onBackground,
    colorBackground: Color = MaterialTheme.colorScheme.background,
    validation: CAValidation = CAValidation(),
    enabled: Boolean = true
) {
    var error by remember { mutableStateOf(validate(value, validation)) }
    var infoText by remember(info) { mutableStateOf(info) }
    var showInfo by remember { mutableStateOf(false) }

    Row(modifier.padding(2.dp)) {
        Column {
            Row {
                OutlinedTextField(
                    value = value,
                    onValueChange = { text ->
                        error = validate(text, validation)
                        validation.onError(error)

                        onValueChange(text)
                    },
                    label = {
                        Text(
                            text = label,
                            color = colorForeground
                        )
                    },
                    singleLine = singleLine,
                    visualTransformation = visualTransformation,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colorForeground,
                        unfocusedTextColor = colorForeground,
                        disabledTextColor = colorForeground,
                        focusedContainerColor = colorBackground,
                        unfocusedContainerColor = colorBackground,
                        disabledContainerColor = colorBackground,
                        focusedLeadingIconColor = colorForeground,
                        unfocusedLeadingIconColor = colorForeground,
                        errorTextColor = Color.Red,
                        errorContainerColor = colorBackground,
                        focusedBorderColor = colorForeground,
                        errorBorderColor = Color.Red,
                        unfocusedBorderColor = colorForeground,
                        errorLeadingIconColor = colorForeground
                    ),
                    leadingIcon = leadingIcon,
                    trailingIcon = {
                        if(infoText != null) {
                            IconButton(
                                onClick = {
                                    showInfo = !showInfo
                                }
                            ) {
                                Icon(if(showInfo) Icons.Filled.Info else Icons.Outlined.Info, infoText, tint = colorForeground)
                            }
                        }
                    },
                    modifier = modifier.fillMaxWidth(),
                    enabled = enabled,
                    isError = error,
                )
            }

            val isValidation = validation.max != Int.MAX_VALUE || validation.min != -1
            if(isValidation || showInfo) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if(showInfo) Arrangement.Start else Arrangement.End) {

                    var content = ""
                    val current = value.text.length
                    val min = validation.min
                    val max = validation.max

                    if(max != -1 && min != -1) {
                        content = String.format(stringResource(R.string.field_min_max), current, min, max)
                    } else if(max != -1) {
                        content = String.format(stringResource(R.string.field_max), current, max)
                    } else if(min != -1) {
                        content = String.format(stringResource(R.string.field_min), current, min)
                    }

                    if(infoText != null && showInfo) {
                        Text(
                            text = infoText ?: "",
                            color = colorForeground
                        )
                    }

                    if(!showInfo) {
                        Text(
                            text = content,
                            color = if (error) Color.Red else colorForeground
                        )
                    }
                }
            }
        }
    }
}

private fun validate(value: TextFieldValue, caValidation: CAValidation?): Boolean {
    var error = false
    if(caValidation?.required ?: false) {
        error = value.text.isEmpty()
    }
    if((caValidation?.min ?: -1) > value.text.length) {
        error = true
    }
    if((caValidation?.max ?: Int.MAX_VALUE) < value.text.length) {
        error = true
    }
    if(caValidation?.custom != null) {
        error = caValidation.custom?.invoke(value.text) == false
    }
    return error
}

@Composable
@Preview(showBackground = true)
private fun CATextBoxPreview(
    @PreviewParameter(LoremIpsum::class, limit = 50)
    preview: String) {

    var value by remember { mutableStateOf(TextFieldValue(preview.take(100))) }

    CloudAppTheme {
        CATextBox(
            value = value,
            onValueChange = {},
            singleLine = true,
            label = "Test",
            info = "Hello, this is a Text!",
            colorForeground = Color.Blue,
            colorBackground = Color.White,
            validation = CAValidation(required = true, min = 10, max = 20, onError = {
                println("Error: $it")
            })
        )
    }
}