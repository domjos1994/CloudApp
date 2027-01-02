/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.model.CAValidation

@Composable
fun CAPasswordBox(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    info: String? = null,
    singleLine: Boolean = false,
    colorForeground: Color = MaterialTheme.colorScheme.onBackground,
    colorBackground: Color = MaterialTheme.colorScheme.background,
    validation: CAValidation = CAValidation(),
    enabled: Boolean = true,
) {
    var passwordVisible by remember { mutableStateOf(false) }

    CATextBox(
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

            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                    painter = painterResource(image),
                    contentDescription = pwdDescr,
                    tint = colorForeground
                )
            }
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        validation = validation,
        modifier = modifier
    )
}