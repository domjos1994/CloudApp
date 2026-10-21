/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.components

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun RowItem(
    label: String,
    value: String?,
    colorForeground: Color,
    onClick: ((String) -> Unit)? = null
) {
    if(!value.isNullOrBlank()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(2.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(4f)
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorForeground,
                    maxLines = 1,
                    modifier = Modifier
                        .basicMarquee()
                )
            }
            Column(
                modifier = Modifier
                    .weight(6f)
            ) {
                var modifier = Modifier.basicMarquee()
                if(onClick != null) {
                    modifier = modifier.clickable {
                        onClick(value)
                    }
                }

                Text(
                    text = value,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = colorForeground,
                    maxLines = 1,
                    modifier = modifier
                )
            }
        }
    }
}