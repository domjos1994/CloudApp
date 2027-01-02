/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.views

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun CABadgedItem(
    number: Int,
    text: String,
    selected: Boolean,
    colorForeground: Color,
    colorBackground: Color,
    onClick: () -> Unit,
    onLongCLick: (() -> Unit)? = null)  {

    NavigationDrawerItem(
        label = {
            Row(Modifier.height(16.dp)) {
                Badge(
                    Modifier.height(16.dp).weight(1f),
                    containerColor = if (selected) colorBackground else colorForeground
                ) {
                    Text(
                        number.toString(),
                        color = if (selected) colorForeground else colorBackground
                    )
                }
                Column(
                    Modifier.height(16.dp).padding(start = 1.dp).weight(9f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = text,
                        fontSize = 12.sp,
                        color = if (selected) colorBackground else colorForeground,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.basicMarquee()
                    )
                }
                if (onLongCLick != null) {
                    Column(
                        Modifier.height(26.dp).weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        IconButton(
                            onClick = { onLongCLick() },
                            colors = IconButtonDefaults.iconButtonColors(contentColor = if (selected) colorBackground else colorForeground)
                        ) {
                            Icon(Icons.Default.Edit, "Edit Group")
                        }
                    }
                }
            }
        },
        selected = selected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedTextColor = colorBackground,
            selectedContainerColor = colorForeground,
            unselectedTextColor = colorForeground,
            unselectedContainerColor = colorBackground
        ),
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongCLick
        ).height(30.dp)
    )
}

@Preview
@Composable
private fun BadgeItemUnselectedPreviewCA() {
    CloudAppTheme {
        CABadgedItem(5, "Test", false, Color.White, Color.Blue, {}) {}
    }
}

@Preview
@Composable
private fun BadgeItemSelectedPreviewCA() {
    CloudAppTheme {
        CABadgedItem(3, "Test", true, Color.White, Color.Blue, {}) {}
    }
}