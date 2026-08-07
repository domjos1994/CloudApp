/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun CASwitch(
    text: String,
    value: Boolean,
    onValueChange: (Boolean) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    var state by remember { mutableStateOf(value) }

    Row(
        modifier = Modifier.height(40.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(8f).height(40.dp)
                .padding(5.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(text, color = colorForeground)
        }
        Column(
            Modifier
                .weight(2f).height(40.dp)
                .padding(5.dp)
        ) {
            Switch(
                checked = state,
                onCheckedChange = {
                    state = it
                    onValueChange(state)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colorForeground,
                    uncheckedThumbColor = colorForeground,
                    checkedBorderColor = colorForeground,
                    uncheckedBorderColor = colorForeground,
                    checkedTrackColor = colorBackground,
                    uncheckedTrackColor = colorBackground
                )
            )
        }
    }
}

@Preview
@Composable
fun CASwitchPreview() {
    CloudAppTheme {
        CASwitch(
            text = "This is a Test",
            value = false,
            onValueChange = {},
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}