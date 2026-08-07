@file:Suppress("unused")

package de.domjos.cloudapp2.core.ui.components

import android.annotation.SuppressLint
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun CADropDown(
    items: List<String>,
    initial: String,
    onSelected: (String) -> Unit,
    label: String,
    colorBackground: Color = OutlinedTextFieldDefaults.colors().focusedContainerColor,
    colorForeground: Color = OutlinedTextFieldDefaults.colors().focusedTextColor,
    isReadOnly: Boolean = false) {

    var expanded by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf(initial) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorBackground)
    ) {
        OutlinedTextField(
            value = selectedItem,
            onValueChange = {selectedItem = it},
            label = {Text(label, color = colorForeground)},
            trailingIcon = {
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("DropDownIcon"),
                    enabled = !isReadOnly
                ) {
                    Icon(
                        Icons.Default.ArrowDropDown,
                        stringResource(R.string.sys_dropdown_open),
                        tint = colorForeground
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colorForeground,
                unfocusedTextColor = colorForeground,
                focusedSupportingTextColor = colorForeground,
                unfocusedSupportingTextColor = colorForeground,
                focusedBorderColor = colorForeground,
                unfocusedBorderColor = colorForeground
            ),
            modifier = Modifier.fillMaxWidth(),
            readOnly = true
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach {
                DropdownMenuItem(
                    text = { Text(it) },
                    onClick = {
                        onSelected(it)
                        selectedItem = if(it=="") initial else it
                        expanded = !expanded
                    })
            }
        }
    }
}

@Composable
fun <T> CADropDown(
    items: List<T>,
    initial: T,
    onSelected: (T) -> Unit,
    propertyLabel: (T) -> String,
    label: String,
    colorBackground: Color = Color.White,
    colorForeground: Color = OutlinedTextFieldDefaults.colors().unfocusedIndicatorColor
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf(initial) }
    var strSelectedItem by remember { mutableStateOf(propertyLabel(initial)) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorBackground)
    ) {
        OutlinedTextField(
            value = strSelectedItem,
            onValueChange = {
                strSelectedItem = it
            },
            label = {Text(label, color = colorForeground)},
            trailingIcon = {
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("DropDownIcon")
                ) {
                    Icon(
                        Icons.Default.ArrowDropDown,
                        stringResource(R.string.sys_dropdown_open),
                        tint = colorForeground
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colorForeground,
                unfocusedTextColor = colorForeground,
                focusedSupportingTextColor = colorForeground,
                unfocusedSupportingTextColor = colorForeground,
                focusedBorderColor = colorForeground,
                unfocusedBorderColor = colorForeground
            ),
            modifier = Modifier.fillMaxWidth(),
            readOnly = true
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach {
                DropdownMenuItem(
                    text = {
                        Text(propertyLabel(it))
                    },
                    onClick = {
                        onSelected(it)
                        strSelectedItem = propertyLabel(it)
                        selectedItem = if(it=="") initial else it
                        expanded = !expanded
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun CADropDownPreview() {
    CloudAppTheme {
        CADropDown(listOf("Item 1", "Item 2", "Item 3"), initial = "Item 1", {}, label = "Test")
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun CAGenericDropDownPreview() {
    val context = LocalContext.current
    @SuppressLint("LocalContextGetResourceValueCall")
    val getString: (Int) -> String = {
        context.getString(it)
    }
    var confirmation by remember { mutableStateOf("") }

    CloudAppTheme {
        CADropDown(
            initial = TempSTATUS.getValue(confirmation),
            items = TempSTATUS.entries.toList(),
            propertyLabel = {getString(it.resId) },
            onSelected = { confirmation = it.name },
            label = stringResource(R.string.calendar_confirmation),
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
        Text(confirmation)
    }
}

enum class TempSTATUS(val resId: Int) {
    TENTATIVE(R.string.calendar_status_tentative),
    CONFIRMED(R.string.calendar_status_confirmed),
    CANCELLED(R.string.calendar_status_cancelled);

    companion object {
        fun getValue(value: String): TempSTATUS {
            try {
                return TempSTATUS.valueOf(value)
            } catch (_: Exception) {}
            return TENTATIVE
        }
    }
}