/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults.ScreenOffset
import androidx.compose.material3.FloatingToolbarDefaults.floatingToolbarVerticalNestedScroll
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import de.domjos.cloudapp2.core.ui.model.CAListItem
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CAToolbar(expanded: Boolean, item: CAListItem?, actions: List<CAToolbarItem>, colorForeground: Color, colorBackground: Color, modifier: Modifier = Modifier) {
    val items = actions.filter { it.default }
    val isExpanded = remember { mutableStateOf(if(items.isEmpty()) false else expanded) }
    HorizontalFloatingToolbar(
        modifier = modifier,
        colors = FloatingToolbarColors(
            toolbarContainerColor = colorForeground,
            toolbarContentColor = colorBackground,
            fabContainerColor = colorBackground,
            fabContentColor = colorForeground
        ),
        expanded = isExpanded.value,
        leadingContent = {
            actions.filter { it.trailing && !it.default }.forEach { action ->
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text(action.name) } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {action.action(item)}, enabled = action.enabled) {
                        if(action.icon != null) {
                            Icon(imageVector = action.icon, contentDescription = action.name)
                        } else if(action.painter != null) {
                            Icon(painter = action.painter, contentDescription = action.name)
                        }
                    }
                }
            }
        },
        trailingContent = {
            actions.filter { !it.trailing && !it.default }.forEach { action ->
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text(action.name) } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {action.action(item)}, enabled = action.enabled) {
                        if(action.icon != null) {
                            Icon(imageVector = action.icon, contentDescription = action.name)
                        } else if(action.painter != null) {
                            Icon(painter = action.painter, contentDescription = action.name)
                        }
                    }
                }
            }
        }
    ) {
        if(items.isNotEmpty()) {
            items.forEach { action ->
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text(action.name) } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {action.action(item)}, enabled = action.enabled) {
                        if(action.icon != null) {
                            Icon(imageVector = action.icon, contentDescription = action.name)
                        } else if(action.painter != null) {
                            Icon(painter = action.painter, contentDescription = action.name)
                        }
                    }
                }
            }
        } else {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text("Expand") } },
                state = rememberTooltipState()
            ) {
                IconButton(onClick = {isExpanded.value = !isExpanded.value}) {
                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Add")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Preview
@Composable
private fun CAToolbarPreview() {
    val actions = listOf(
        CAToolbarItem("Test 1", action = {true}, icon = Icons.Default.Add, default = true),
        CAToolbarItem("Test 2", action = {true}, icon = Icons.Default.Edit),
        CAToolbarItem("Test 3", action = {true}, icon = Icons.Default.Delete, trailing = false)
    )

    CloudAppTheme {
        var expanded by remember { mutableStateOf(true) }

        Box(modifier = Modifier.fillMaxSize().background(Color.Blue)) {
            CAToolbar(
                expanded = expanded,
                item = null,
                actions = actions,
                colorForeground = Color.White,
                colorBackground = Color.Blue,
                modifier = Modifier.align(Alignment.BottomCenter).offset(y = -ScreenOffset).zIndex(1f)
            )

            LazyColumn(
                modifier =
                    Modifier.floatingToolbarVerticalNestedScroll(
                        expanded = expanded,
                        onExpand = { expanded = true },
                        onCollapse = { expanded = false },
                    ),
                state = rememberLazyListState(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(50) {
                    Text("Item $it", color = Color.White)
                }
            }
        }
    }
}

