/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


@Composable
fun CAChipList(
    items: List<String>,
    selectedItems: List<String>,
    onSelectionChange: (List<String>) -> Unit,
    getLabel: (String) -> String,
    colorForeground: Color,
    enabled: Boolean = true,
    isError: Boolean = false
) {
    var selectedList by remember { mutableStateOf(selectedItems) }

    items.forEach { type ->
        var typeState by remember { mutableStateOf(selectedList.contains(type)) }
        val resLabel = getLabel(type)
        Column {
            FilterChip(
                selected = typeState,
                enabled = enabled,
                colors = FilterChipDefaults.filterChipColors(
                    labelColor = if(!isError) colorForeground else Color.Red,
                    iconColor = if(!isError) colorForeground else Color.Red
                ),
                onClick = {
                    typeState = !typeState
                    val tmp = selectedList.toMutableList()
                    if (typeState) {
                        if (!tmp.contains(type)) {
                            tmp.add(type)
                        }
                    } else {
                        if (tmp.contains(type)) {
                            tmp.remove(type)
                        }
                    }
                    selectedList = tmp
                    onSelectionChange(selectedList)
                },
                leadingIcon = {
                    if(typeState) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = resLabel
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = resLabel
                        )
                    }
                },
                label = {
                    Text(
                        text = resLabel,
                        fontSize = 12.sp
                    )
                },
                modifier = Modifier
                    .padding(end = 5.dp)
            )
        }
    }
}