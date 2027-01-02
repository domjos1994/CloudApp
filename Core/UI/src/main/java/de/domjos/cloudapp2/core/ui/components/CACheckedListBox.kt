/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Red
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.domjos.cloudapp2.core.ui.Faker
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun <T> CACheckedListBox(
    items: List<T>,
    checkedItems: List<T>,
    onCheckedChange: (List<T>) -> Unit,
    onPrint: ((T) -> String)? = null,
    isError: Boolean = false,
    showSearch: Boolean = false,
    colorForeground: Color,
    colorBackground: Color,
    isReadOnly: Boolean = false
) {

    var checkedItemState by remember { mutableStateOf(checkedItems) }
    val onPrintItem: ((T) -> String) = { item ->
        if(onPrint != null) {
            onPrint(item)
        } else {
            item.toString()
        }
    }

    Column(Modifier.background(colorBackground)) {
        Column(Modifier.height(200.dp).fillMaxWidth().padding(5.dp)) {
            if(showSearch) {
                Row(Modifier.padding(bottom = 2.dp)) {
                    var search by remember { mutableStateOf(TextFieldValue("")) }
                    OutlinedTextField(
                        value = search,
                        onValueChange = {
                            search = it
                            checkedItemState = checkedItems
                                .filter { filter -> filter.toString().lowercase().contains(search.text) }
                        },
                        trailingIcon = {
                            Icon(Icons.Default.Search, contentDescription = "Search List-Box")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedLabelColor = colorForeground,
                            unfocusedLabelColor = colorForeground,
                            focusedTextColor = colorForeground,
                            unfocusedTextColor = colorForeground,
                            focusedBorderColor = colorForeground,
                            unfocusedBorderColor = colorForeground,
                            focusedTrailingIconColor = colorForeground,
                            unfocusedTrailingIconColor = colorForeground
                        )
                    )
                }
            }

            Row {
                Column(Modifier
                    .border(width = 1.dp, color = if(isError) Red else colorForeground, shape = RoundedCornerShape(5.dp))
                    .verticalScroll(rememberScrollState())) {
                    if(items.isNotEmpty()) {
                        items.forEach { item ->
                            var checked by remember {
                                mutableStateOf(
                                    checkedItemState.find {
                                        onPrintItem(it) == onPrintItem(item) } != null
                                )
                            }

                            LaunchedEffect(checkedItemState) {
                                checked = checkedItemState.find {
                                    onPrintItem(it) == onPrintItem(item) } != null
                            }

                            Row(Modifier.fillMaxWidth().height(35.dp)) {
                                Column(
                                    Modifier.padding(1.dp).height(35.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            if(!isReadOnly) {
                                                val items = checkedItemState.toMutableList()
                                                if(it) {
                                                    if(checkedItemState.find { checkedItem ->
                                                            onPrintItem(checkedItem) == onPrintItem(item) } == null) {
                                                        items.add(item)
                                                    }
                                                } else {
                                                    if(checkedItemState.find { checkedItem ->
                                                            onPrintItem(checkedItem) == onPrintItem(item) } != null) {
                                                        items.remove(item)
                                                    }
                                                }
                                                checkedItemState = items
                                                onCheckedChange(checkedItemState)
                                                checked = it
                                            }
                                        },
                                        enabled = !isReadOnly,
                                        modifier = Modifier.testTag("Check ${onPrintItem(item)}"),
                                        colors = CheckboxDefaults.colors(
                                            checkmarkColor = colorBackground,
                                            checkedColor = colorForeground,
                                            uncheckedColor = colorForeground
                                        )
                                    )
                                }
                                Column(
                                    Modifier.padding(1.dp).height(35.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        onPrintItem(item),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("Label ${onPrintItem(item)}").basicMarquee(),
                                        maxLines = 1,
                                        color = colorForeground
                                    )
                                }
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth().height(35.dp)) {
                            Column(
                                Modifier.padding(1.dp).height(35.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    stringResource(R.string.sys_no_entry),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.basicMarquee(),
                                    maxLines = 1,
                                    color = colorForeground
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun <T> CACheckedListBox(
    items: List<T>,
    checkedItem: T?,
    onCheckedChange: (T?) -> Unit,
    onPrint: ((T) -> String)? = null,
    isError: Boolean = false,
    showSearch: Boolean = false,
    colorForeground: Color,
    colorBackground: Color,
    isReadOnly: Boolean = false
) {

    var checkedItemState by remember { mutableStateOf(checkedItem) }
    val onPrintItem: ((T) -> String) = { item ->
        if(onPrint != null) {
            onPrint(item)
        } else {
            item.toString()
        }
    }

    Column(Modifier.background(colorBackground)) {
        Column(Modifier.height(200.dp).fillMaxWidth().padding(5.dp)) {
            if(showSearch) {
                Row(Modifier.padding(bottom = 2.dp)) {
                    var search by remember { mutableStateOf(TextFieldValue("")) }
                    OutlinedTextField(
                        value = search,
                        onValueChange = {
                            search = it
                        },
                        trailingIcon = {
                            Icon(Icons.Default.Search, contentDescription = "Search List-Box")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedLabelColor = colorForeground,
                            unfocusedLabelColor = colorForeground,
                            focusedTextColor = colorForeground,
                            unfocusedTextColor = colorForeground,
                            focusedBorderColor = colorForeground,
                            unfocusedBorderColor = colorForeground,
                            focusedTrailingIconColor = colorForeground,
                            unfocusedTrailingIconColor = colorForeground
                        )
                    )
                }
            }

            Row {
                Column(Modifier
                    .border(width = 1.dp, color = if(isError) Red else colorForeground, shape = RoundedCornerShape(5.dp))
                    .verticalScroll(rememberScrollState())) {
                    if(items.isNotEmpty()) {
                        items.forEach { item ->
                            var checked by remember {
                                mutableStateOf(
                                    if(checkedItemState != null)
                                        onPrintItem(checkedItemState!!) == onPrintItem(item)
                                    else false
                                )
                            }

                            LaunchedEffect(checkedItemState) {
                                checked =
                                    if(checkedItemState != null)
                                        onPrintItem(checkedItemState!!) == onPrintItem(item)
                                    else false
                            }

                            Row(Modifier.fillMaxWidth().height(35.dp)) {
                                Column(
                                    Modifier.padding(1.dp).height(35.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            if(!isReadOnly) {
                                                checkedItemState = if(it) item else null
                                                onCheckedChange(checkedItemState)
                                                checked = it
                                            }
                                        },
                                        enabled = !isReadOnly,
                                        modifier = Modifier.testTag("Check ${onPrintItem(item)}"),
                                        colors = CheckboxDefaults.colors(
                                            checkmarkColor = colorBackground,
                                            checkedColor = colorForeground,
                                            uncheckedColor = colorForeground
                                        )
                                    )
                                }
                                Column(
                                    Modifier.padding(1.dp).height(35.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        onPrintItem(item),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("Label ${onPrintItem(item)}").basicMarquee(),
                                        maxLines = 1,
                                        color = colorForeground
                                    )
                                }
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth().height(35.dp)) {
                            Column(
                                Modifier.padding(1.dp).height(35.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    stringResource(R.string.sys_no_entry),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.basicMarquee(),
                                    maxLines = 1,
                                    color = colorForeground
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@PreviewScreenSizes
@Composable
private fun CACheckedListBoxPreview() {
    val selected = Faker.fake(3)
    val itemList = mutableListOf(Faker.fake(3), selected, Faker.fake(3))
    val selectedList = mutableListOf(selected)

    CloudAppTheme {
        CACheckedListBox(
            items = itemList,
            checkedItems = selectedList,
            onCheckedChange = {},
            onPrint = { it },
            isError = false,
            showSearch = true,
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}

@PreviewScreenSizes
@Composable
private fun CACheckedListBoxWithSearchPreview() {
    val selected = Faker.fake(3)
    val itemList = mutableListOf(Faker.fake(3), selected, Faker.fake(3))
    val selectedList = mutableListOf(selected)

    CloudAppTheme {
        CACheckedListBox(
            items = itemList,
            checkedItems = selectedList,
            onCheckedChange = {},
            onPrint = { it },
            isError = true,
            showSearch = true,
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}