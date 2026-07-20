/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun CAFilterBar(
    expanded: Boolean,
    search: String,
    filter: String,
    filters: Map<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>,
    updateFilter: (String, String) -> Unit,
    colorForeground: Color,
    isCustom: Boolean = false) {

    val currentFilter = remember { mutableStateOf(filter) }
    val currentSearch = remember { mutableStateOf(search) }

    if(expanded) {
        if(filters.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .height(80.dp)
                    .verticalScroll(rememberScrollState())) {
                Column {
                    filters.forEach { f ->
                        Row(
                            modifier = Modifier
                                .clickable {
                                    if(currentFilter.value == f.key) {
                                        currentFilter.value = ""
                                    } else {
                                        currentFilter.value = f.key
                                    }
                                    updateFilter(currentSearch.value, currentFilter.value)
                                }
                                .fillMaxWidth()) {
                            Column(
                                modifier = Modifier.weight(if(isCustom) 10f else 1f)) {
                                f.value({ state ->
                                    if(!state) {
                                        updateFilter(currentSearch.value, "filtered")
                                    } else {
                                        updateFilter(currentSearch.value, currentFilter.value)
                                    }
                                }) { text ->
                                    updateFilter(currentSearch.value, text)
                                }
                            }
                            if(!isCustom) {
                                Column(modifier = Modifier.weight(9f)) {
                                    Text(f.key, color = colorForeground, fontWeight = if(f.key == currentFilter.value) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.height(60.dp)) {
            OutlinedTextField(
                value = currentSearch.value,
                onValueChange = {
                    currentSearch.value = it
                    updateFilter(currentSearch.value, currentFilter.value)
                },
                label = {
                    Text(stringResource(R.string.sys_search), color = colorForeground)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview
@Composable
private fun CACAFilterBarPreview() {
    val app = remember { mutableStateOf(false) }
    val server = remember { mutableStateOf(false) }
    CloudAppTheme {
        Column(modifier = Modifier.height(160.dp)) {
            CAFilterBar(
                true,
                "",
                "",
                filters = mapOf(
                    "app" to {_,_->
                        BadgedBox(
                            badge = {Badge { Text("8") }},
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row {
                                Column(modifier = Modifier.weight(9f)) {
                                    Text(stringResource(R.string.notification_app))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Checkbox(
                                        app.value,
                                        onCheckedChange = {
                                            app.value = it
                                        }
                                    )
                                }
                            }
                        }
                    },
                    "server" to {_,_->
                        BadgedBox(
                            badge = {Badge { Text("12") }},
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row {
                                Column(modifier = Modifier.weight(9f)) {
                                    Text(stringResource(R.string.notification_server))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Checkbox(
                                        server.value,
                                        onCheckedChange = {
                                            server.value = it
                                        }
                                    )
                                }
                            }
                        }
                    }
                ),
                { _, _ -> },
                Color.Black,
                true
            )
        }
    }
}

