/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.custom

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.LoremIpsum
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.ui.R

@Composable
fun TextBox(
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
    validation: Validation = Validation(),
    enabled: Boolean = true
) {
    var error by remember { mutableStateOf(validate(value, validation)) }
    var infoText by remember { mutableStateOf(info) }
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
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = colorForeground,
                        unfocusedTextColor = colorForeground,
                        disabledTextColor = colorForeground,
                        focusedContainerColor = colorBackground,
                        unfocusedContainerColor = colorBackground,
                        disabledContainerColor = colorBackground,
                        errorTextColor = Color.Red,
                        errorContainerColor = colorBackground,
                    ),
                    leadingIcon = leadingIcon,
                    trailingIcon = {
                        if(infoText != null) {
                            IconButton(
                                onClick = {
                                    showInfo = !showInfo
                                }
                            ) {
                                Icon(Icons.Outlined.Info, infoText, tint = if(showInfo) colorForeground else Color.Gray)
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

@Composable
fun PasswordBox(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    info: String? = null,
    singleLine: Boolean = false,
    colorForeground: Color = MaterialTheme.colorScheme.onBackground,
    colorBackground: Color = MaterialTheme.colorScheme.background,
    validation: Validation = Validation(),
    enabled: Boolean = true,
) {
    var passwordVisible by remember { mutableStateOf(false) }

    TextBox(
        value = value,
        onValueChange = onValueChange,
        label = label,
        info = info,
        singleLine = singleLine,
        enabled = enabled,
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        leadingIcon = {
            val image = if (passwordVisible)
                R.drawable.baseline_visibility_24 else R.drawable.baseline_visibility_off_24

            // Please provide localized description for accessibility services
            val pwdDescr = if (passwordVisible)
                stringResource(R.string.login_pwd_hide)
            else
                stringResource(R.string.login_pwd_show)

            IconButton(onClick = {passwordVisible = !passwordVisible}){
                Icon(
                    painter = painterResource(image),
                    contentDescription = pwdDescr
                )
            }
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        validation = validation,
        modifier = modifier
    )
}

@Composable
@Preview(showBackground = true)
fun TextBoxPreview(
    @PreviewParameter(LoremIpsum::class, limit = 50)
    preview: String) {

    var value by remember { mutableStateOf(TextFieldValue(preview.take(100))) }

    CloudAppTheme {
        TextBox(
            value = value,
            onValueChange = {},
            singleLine = true,
            label = "Test",
            info = "Hello, this is a Text!",
            colorForeground = Color.Blue,
            colorBackground = Color.White,
            validation = Validation(required = true, min = 10, max = 20, onError = {
                println("Error: $it")
            })
        )
    }
}

data class Validation(var required: Boolean = false, var min: Int = -1, var max: Int = Int.MAX_VALUE, var onError: (Boolean) -> Unit = {}, var custom: ((String) -> Boolean)? = null)

private fun validate(value: TextFieldValue, validation: Validation?): Boolean {
    var error = false
    if(validation?.required ?: false) {
        error = value.text.isEmpty()
    }
    if((validation?.min ?: -1) > value.text.length) {
        error = true
    }
    if((validation?.max ?: Int.MAX_VALUE) < value.text.length) {
        error = true
    }
    if(validation?.custom != null) {
        error = validation.custom?.invoke(value.text) == false
    }
    return error
}