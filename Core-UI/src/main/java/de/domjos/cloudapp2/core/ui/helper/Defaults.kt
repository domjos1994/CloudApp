/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.helper

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun txtDefaults(colorForeground: Color): TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colorForeground,
        unfocusedTextColor = colorForeground,
        focusedSupportingTextColor = colorForeground,
        unfocusedSupportingTextColor = colorForeground,
        focusedBorderColor = colorForeground,
        unfocusedBorderColor = colorForeground,
        focusedLabelColor = colorForeground,
        unfocusedLabelColor = colorForeground,
        focusedTrailingIconColor = colorForeground,
        unfocusedTrailingIconColor = colorForeground,
        focusedLeadingIconColor = colorForeground,
        unfocusedLeadingIconColor = colorForeground,
        errorLeadingIconColor = colorForeground,
    )
}