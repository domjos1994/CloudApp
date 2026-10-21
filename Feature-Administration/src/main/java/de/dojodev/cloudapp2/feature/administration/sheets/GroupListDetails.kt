/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.dojodev.cloudapp2.feature.administration.components.RowItem
import de.domjos.cloudapp2.core.ui.R

@Composable
fun GroupListDetails(
    group: String,
    members: List<String>,
    subAdmins: List<String>,
    colorForeground: Color,
    colorBackground: Color
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(5.dp)
                .background(colorBackground)
                .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(2.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = group,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colorForeground,
                maxLines = 1,
                modifier = Modifier
                    .basicMarquee()
            )
        }
        HorizontalDivider(color = colorForeground)
        RowItem(
            label = stringResource(R.string.administration_groups_members),
            value = members.joinToString(", "),
            colorForeground = colorForeground
        )
        RowItem(
            label = stringResource(R.string.administration_groups_subAdmins),
            value = subAdmins.joinToString(", "),
            colorForeground = colorForeground
        )
    }
}