package de.domjos.cloudapp2.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

/**
 * Custom Autocomplete-TextField with multiple
 * Autocompletion-Support
 * @param value the current Value of the TextField
 * @param onValueChange function which will be executed when the value has changed
 * @param label the Label of the TextField
 * @param onAutoCompleteChange filters a List when Autocompletion changes
 * @param modifier the Modifiers (min height is 60.dp)
 * @param isError Field contains errors
 * @param multi MultiAutocompletion-Support
 * @param separator separator
 */
@Composable
fun CAAutocompleteTextField(
    value: TextFieldValue,
    initValues: List<String>,
    onValueChange: (TextFieldValue) -> Unit,
    label: @Composable (() -> Unit),
    onAutoCompleteChange: (TextFieldValue) -> List<String>,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    multi: Boolean = false,
    enabled: Boolean = true,
    separator: String = ",",
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors()) {

    // state of autocomplete list expanded
    var expanded by remember { mutableStateOf(false) }
    // the selected item
    val selectedItem = remember { mutableStateOf(value) }
    // list of items
    var autoCompleteItems by remember { mutableStateOf(initValues) }

    Column {
        Row(modifier) {
            OutlinedTextField(
                value = selectedItem.value,
                onValueChange = {
                    onValueChange(it)
                    if(!expanded) {
                        var text = it.text
                        if(multi) {
                            if(text.contains(separator)) {
                                val items = it.text.split(separator)
                                text = items[items.size - 1]
                            }
                        }
                        selectedItem.value = TextFieldValue(it.text, TextRange(it.text.length + 1))

                        autoCompleteItems = onAutoCompleteChange(TextFieldValue(text))
                        autoCompleteItems = autoCompleteItems.filter { item ->
                            if(multi) {
                                !selectedItem.value.text.split(separator).toList().contains(item)
                            } else {
                                !selectedItem.value.text.contains(item)
                            }
                        }
                    }
                },
                label = label,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("textField"),
                trailingIcon = {
                    if(autoCompleteItems.isNotEmpty()) {
                        IconButton(onClick = { expanded = !expanded }, modifier = Modifier.testTag("icon")) {
                            Icon(painter = painterResource(R.drawable.baseline_arrow_drop_down_24), "Autocomplete")
                        }
                    } else {
                        expanded = false
                    }
                },
                isError = isError,
                enabled = enabled,
                colors = colors
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded=false },
            modifier = Modifier.testTag("dropDownMenu")
        ) {
            autoCompleteItems.forEach { element ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = element,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .height(30.dp)
                                .padding(start = 10.dp)
                        )
                    },
                    onClick = {
                        selectedItem.value = if(multi) {
                            val content = value.text
                            val items = content.split(separator)
                            val current = items[items.size - 1].trim()
                            val text = if(current.isEmpty()) {
                                "$content $element"
                            } else {
                                content.replace(current, element)
                            }
                            TextFieldValue(text, TextRange(text.length))
                        } else {
                            TextFieldValue(element, TextRange(element.length))
                        }
                        onValueChange(selectedItem.value)
                        expanded = false
                    },
                    modifier = Modifier.testTag(element)
                )
            }
        }
    }
}

@PreviewScreenSizes
@Composable
private fun CAAutoCompletePreview() {
    val test = "Test"
    val test1 = "Test 1"
    val test2 = "Test 2"
    val selected = "Selected"

    CloudAppTheme {
        var selectedItem by remember { mutableStateOf("") }

        val items = mutableListOf<String>()
        items.add(test1)
        items.add(test2)

        Column {
            Row {
                CAAutocompleteTextField(
                    value = TextFieldValue(selectedItem),
                    initValues = items,
                    onValueChange = { selectedItem = it.text },
                    label = { Text(test) },
                    onAutoCompleteChange = { items },
                    multi = true
                )
            }

            Row {
                Text("$selected: $selectedItem")
            }
        }
    }
}