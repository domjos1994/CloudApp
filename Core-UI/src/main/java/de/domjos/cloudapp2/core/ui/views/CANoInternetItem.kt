/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.domjos.cloudapp2.core.ui.R

@Composable
fun CANoInternetItem(colorForeground: Color, colorBackground: Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(5.dp)
            .background(colorBackground)
    ) {
        Column(
            Modifier
                .weight(1f)
                .padding(5.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Icon(Icons.Rounded.Clear, "No Entry!", tint = colorForeground)
        }
        Column(
            Modifier
                .weight(9f)
                .padding(5.dp),
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                stringResource(id = R.string.sys_no_internet),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = colorForeground
            )
        }
    }
}

@PreviewScreenSizes
@PreviewFontScale
@Composable
fun CANoInternetItemPreview() {
    CANoInternetItem(Color.White, Color.Blue)
}