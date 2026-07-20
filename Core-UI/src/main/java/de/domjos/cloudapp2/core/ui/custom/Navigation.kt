/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.custom

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.stringToColor
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

data class Group(val id: Long, val name: String, val label: String, val color: String = "", val count: Int = -1, val writeContent: Int = 0, val path: String = "")

@Composable
fun GroupNavigation(
    title: String,
    group: Group?,
    groups: List<Group>,
    colorForeground: Color,
    colorBackground: Color,
    onGroupChange: (Group?) -> Unit,
    onGroupEdit: (Group?) -> Unit = {},
    onClose: () -> Unit) {

    Column(
        Modifier
            .padding(5.dp)
            .verticalScroll(rememberScrollState())
            .background(colorBackground)) {
        Row(Modifier.height(30.dp).padding(2.dp)) {
            Column(Modifier.height(26.dp).weight(10f)) {
                Text(
                    title,
                    color = colorForeground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(start = 1.dp, end = 1.dp, bottom = 1.dp, top = 1.dp)
                        .clickable { onClose() }
                )

            }

            Column(
                Modifier.height(26.dp).weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        onGroupEdit(null)
                    },
                    colors = IconButtonDefaults.iconButtonColors(contentColor = colorForeground)
                ) {
                    Icon(Icons.Default.Add, "Add Group")
                }
            }
        }
        HorizontalDivider(thickness = 2.dp, color = colorForeground)

        Row(Modifier.padding(5.dp)) {
            ColoredItem(
                color = null,
                text = stringResource(R.string.nav_all),
                selected = group == null,
                colorForeground = colorForeground,
                colorBackground = colorBackground,
                onClick = {
                    onGroupChange(null)
                    onClose()
                }
            )
        }

        groups.forEach { current ->
            Row(Modifier.padding(2.dp)) {
                if(current.count != -1) {
                    BadgedItem(
                        number = current.count,
                        text = current.label.ifEmpty { current.name },
                        selected = (group?.id ?: 0L) == current.id,
                        colorForeground = colorForeground,
                        colorBackground = colorBackground,
                        onLongCLick = {
                            onGroupEdit(current)
                        },
                        onClick = {
                            onGroupChange(current)
                            onClose()
                        }
                    )
                } else {
                    ColoredItem(
                        color = current.color,
                        text = current.label.ifEmpty { current.name },
                        selected = (group?.id ?: 0L) == current.id,
                        colorForeground = colorForeground,
                        colorBackground = colorBackground,
                        onLongCLick = {
                            onGroupEdit(current)
                        },
                        onClick = {
                            onGroupChange(current)
                            onClose()
                        }
                    )
                }
            }
        }
    }
}

@Composable
@Preview(showBackground = true)
private fun NavPreview() {
    CloudAppTheme {
        val gr1 = Group(1L, "Test1", "Test 1", "#ffffff", 1)
        val gr2 = Group(2L, "Test2", "Test 2", "#cccccc", 1)
        val gr3 = Group(3L, "Test3", "Test 3", "#aaaaaa", 1)
        var item by remember { mutableStateOf<Group?>(gr2) }

        GroupNavigation(
            title = "Test",
            group = item,
            groups = listOf(gr1, gr2, gr3),
            onGroupChange = { element -> item = element },
            onClose = {},
            colorBackground = Color.Blue,
            colorForeground = Color.White
        )

    }
}

@Composable
fun ColoredItem(
    color: String? = null,
    text: String,
    selected: Boolean,
    colorForeground: Color,
    colorBackground: Color,
    onClick: () -> Unit,
    onLongCLick: (() -> Unit)? = null)  {
    NavigationDrawerItem(
        label = {
            Row(Modifier.height(26.dp)) {
                Column(
                    Modifier.height(26.dp).weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    if(color != null) {
                        if(color.isNotEmpty()) {
                            Row(
                                Modifier.height(12.dp).width(12.dp).padding(1.dp).background(
                                    stringToColor(
                                        color
                                    )
                                )
                            ) {}
                        }
                    }
                }
                Column(
                    Modifier.height(26.dp).basicMarquee().weight(9f),
                    verticalArrangement = Arrangement.Center) {
                    Text(
                        text = text,
                        fontSize = 12.sp,
                        color = if(selected) colorBackground else colorForeground,
                        fontWeight = if(selected) FontWeight.Bold else FontWeight.Normal
                    )
                }

                if(onLongCLick != null) {
                    Column(
                        Modifier.height(26.dp).weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { onLongCLick() },
                            colors = IconButtonDefaults.iconButtonColors(contentColor = if(selected) colorBackground else colorForeground)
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
private fun ColoredItemUnselectedPreview() {
    CloudAppTheme {
        ColoredItem("#ff00ff", "Test", false, Color.White, Color.Blue, {}) {}
    }
}

@Preview
@Composable
private fun ColoredItemSelectedPreview() {
    CloudAppTheme {
        ColoredItem("#ff00ff", "Test", true, Color.White, Color.Blue, {}) {}
    }
}

@Composable
fun BadgedItem(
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
                    containerColor = if(selected) colorBackground else colorForeground) {
                    Text(
                        number.toString(),
                        color = if(selected) colorForeground else colorBackground
                    )
                }
                Column(
                    Modifier.height(16.dp).padding(start = 1.dp).weight(9f),
                    verticalArrangement = Arrangement.Center) {
                    Text(
                        text = text,
                        fontSize = 12.sp,
                        color = if(selected) colorBackground else colorForeground,
                        fontWeight = if(selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.basicMarquee()
                    )
                }
                if(onLongCLick != null) {
                    Column(
                        Modifier.height(26.dp).weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { onLongCLick() },
                            colors = IconButtonDefaults.iconButtonColors(contentColor = if(selected) colorBackground else colorForeground)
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
private fun BadgeItemUnselectedPreview() {
    CloudAppTheme {
        BadgedItem(5, "Test", false, Color.White, Color.Blue, {}) {}
    }
}

@Preview
@Composable
private fun BadgeItemSelectedPreview() {
    CloudAppTheme {
        BadgedItem(3, "Test", true, Color.White, Color.Blue, {}) {}
    }
}