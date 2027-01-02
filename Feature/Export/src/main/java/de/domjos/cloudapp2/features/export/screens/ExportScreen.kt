/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.export.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.ui.R

@Composable
fun ExportScreen(
    viewModel: ExportViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    id: Long? = null,
    extension: String? = null,
    type: String? = null
) {

    val context = LocalContext.current
    val extensions by viewModel.extensions.collectAsStateWithLifecycle()
    val types by viewModel.types.collectAsStateWithLifecycle()

    LaunchedEffect(true) {
        viewModel.initBuilder(context)
    }

    LogViewModel.Init(viewModel)
    var valLabel by remember { mutableStateOf("") }

    viewModel.progress.observe(LocalLifecycleOwner.current) { msg ->
        if(msg != null) {
            valLabel = msg
            viewModel.progress.value = null
        }
    }

    ExportScreen(
        extensions = extensions,
        types = types,
        getTypes = {type -> viewModel.getTypes(type)},
        doExport = {type, name, open, overwrite -> viewModel.doExport(type, name, open, overwrite, id)},
        label = valLabel,
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        extension = extension,
        type = type
    )
}

@Composable
fun ExportScreen(
    extensions: List<String>,
    types: List<String>,
    getTypes: (String) -> Unit,
    doExport: (String, String, Boolean, Boolean) -> Unit,
    label: String,
    colorBackground: Color,
    colorForeground: Color,
    extension: String?,
    type: String?
) {

    ConstraintLayout(
        Modifier.fillMaxSize().background(colorBackground)) {
        val (nameAndExt, rType, overwrite, open, labelRef, export) = createRefs()

        val notSet = stringResource(R.string.export_extensions_not_set)
        val extDescription = stringResource(R.string.export_extensions_description)
        val typeDescription = stringResource(R.string.export_types_description)

        var isNameValid by remember { mutableStateOf(false) }
        var valName by remember { mutableStateOf(TextFieldValue("")) }
        var valExtension by remember { mutableStateOf(notSet) }
        var valType by remember { mutableStateOf(TextFieldValue("")) }
        var valOpen by remember { mutableStateOf(false) }
        var valOverwrite by remember { mutableStateOf(false) }
        var isTypeValid by remember { mutableStateOf(false) }

        val calendarType = stringResource(R.string.calendars)
        val contactType = stringResource(R.string.contacts)

        LaunchedEffect(extension, type) {
            if(extension != null && type != null) {
                valExtension = extension
                getTypes(extension)

                val realType = when(type) {
                    "calendar" -> calendarType
                    "contact" -> contactType
                    else -> ""
                }

                valType = TextFieldValue(realType)
                valName = TextFieldValue(type)
                isNameValid = true
                isTypeValid = true
            }
        }

        Row(Modifier.constrainAs(nameAndExt) {
            top.linkTo(parent.top)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
        }.padding(5.dp)) {
            var showExtensionDropDown by remember { mutableStateOf(false) }
            OutlinedTextField(
                value = valName,
                onValueChange = {va ->
                    valName = va
                    isNameValid = va.text.isNotEmpty() && valExtension.isNotEmpty()
                },
                label = {Text(text = stringResource(R.string.export_name), color = colorForeground)},
                modifier = Modifier.weight(5f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colorForeground,
                    unfocusedTextColor = colorForeground,
                    focusedSupportingTextColor = colorForeground,
                    unfocusedSupportingTextColor = colorForeground,
                    focusedBorderColor = colorForeground,
                    unfocusedBorderColor = colorForeground
                ),
                supportingText = {
                    Text(extDescription, color = colorForeground)
                },
                trailingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = valExtension,
                                color = colorForeground
                            )
                        }
                        Column {
                            IconButton({showExtensionDropDown=!showExtensionDropDown}) {
                                Icon(
                                    Icons.Default.ArrowDropDown,
                                    stringResource(R.string.export_extensions),
                                    tint = colorForeground
                                )
                            }
                        }
                    }
                },
                isError = !isNameValid
            )
            DropdownMenu(showExtensionDropDown, {showExtensionDropDown=false}) {
                extensions.forEach { extension ->
                    DropdownMenuItem({Text(extension)}, onClick = {
                        valExtension = extension
                        isNameValid = valName.text.isNotEmpty() && valExtension.isNotEmpty()
                        showExtensionDropDown = false
                        getTypes(extension)
                    })
                }
            }
        }
        Row(Modifier.constrainAs(rType) {
            top.linkTo(nameAndExt.bottom)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
        }.padding(5.dp)) {
            var showTypeDropDown by remember { mutableStateOf(false) }
            OutlinedTextField(
                value = valType,
                onValueChange = {va ->
                    valType = va
                    isTypeValid = va.text.isNotEmpty()
                },
                label = {
                    Text(
                        text = stringResource(R.string.export_types),
                        color = colorForeground
                    )
                },
                modifier = Modifier.weight(10f),
                trailingIcon = {
                    IconButton({showTypeDropDown=!showTypeDropDown}) {
                        Icon(
                            Icons.Default.ArrowDropDown,
                            stringResource(R.string.export_types),
                            tint = colorForeground
                        )
                    }
                },
                supportingText = {
                    Text(typeDescription, color = colorForeground)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colorForeground,
                    unfocusedTextColor = colorForeground,
                    focusedSupportingTextColor = colorForeground,
                    unfocusedSupportingTextColor = colorForeground,
                    focusedBorderColor = colorForeground,
                    unfocusedBorderColor = colorForeground
                ),
                isError = !isTypeValid,
                readOnly = true
            )
            DropdownMenu(showTypeDropDown, {showTypeDropDown=false}) {
                types.forEach { type ->
                    DropdownMenuItem({Text(type)}, onClick = {
                        valType = TextFieldValue(type)
                        isTypeValid = valType.text.isNotEmpty()
                        showTypeDropDown = false
                    })
                }
            }
        }
        Row(Modifier.constrainAs(overwrite) {
            top.linkTo(rType.bottom)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
        }.padding(1.dp).height(40.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                valOverwrite,
                {valOverwrite = it},
                colors = CheckboxDefaults.colors(
                    checkedColor = colorForeground,
                    uncheckedColor = colorForeground,
                    checkmarkColor = colorBackground
                )
            )
            Text(stringResource(R.string.export_overwrite), color = colorForeground)
        }
        Row(Modifier.constrainAs(open) {
            top.linkTo(overwrite.bottom)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
        }.padding(1.dp).height(40.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                valOpen,
                {valOpen = it},
                colors = CheckboxDefaults.colors(
                    checkedColor = colorForeground,
                    uncheckedColor = colorForeground,
                    checkmarkColor = colorBackground
                )
            )
            Text(stringResource(R.string.export_open), color = colorForeground)
        }
        Row(Modifier.constrainAs(labelRef){
            bottom.linkTo(export.top)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
        }.padding(1.dp),
            horizontalArrangement = Arrangement.Center) {
            Text(text = label, color = colorForeground, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.constrainAs(export) {
            bottom.linkTo(parent.bottom)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
        }.padding(1.dp)) {
            Button(
                onClick = {doExport(valType.text, valName.text, valOpen, valOverwrite)},
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorForeground,
                    contentColor = colorBackground
                ),
                enabled = isNameValid && isTypeValid
            ) {
                Text(stringResource(R.string.export_do))
            }
        }
    }
}

@Preview
@Composable
fun ExportScreenPreview() {
    CloudAppTheme {
        val extensions = listOf("txt", "pdf", "vcf", "ics")
        val types = listOf("Notifications", "Notes", "Chats")

        ExportScreen(
            extensions = extensions,
            types = types,
            getTypes = {},
            doExport = {_,_,_,_->},
            label = "",
            colorBackground = Color.Blue,
            colorForeground = Color.White,
            extension = null,
            type = null
        )
    }
}