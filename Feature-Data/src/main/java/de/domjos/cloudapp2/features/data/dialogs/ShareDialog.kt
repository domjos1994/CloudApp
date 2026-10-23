/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CACheckedListBox
import de.domjos.cloudapp2.core.ui.components.CADatePickerDocked
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.components.CADropDown
import de.domjos.cloudapp2.core.ui.dialogs.CADeleteDialog
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.rest.model.shares.InsertShare
import de.domjos.cloudapp2.core.rest.model.shares.Permissions
import de.domjos.cloudapp2.core.dav.model.web.Share
import de.domjos.cloudapp2.core.rest.model.shares.Types
import de.domjos.cloudapp2.core.rest.model.shares.UpdateShare
import de.domjos.cloudapp2.core.dav.model.web.Item
import de.domjos.cloudapp2.core.rest.model.autocomplete.Item as AutoItem
import de.domjos.cloudapp2.core.ui.components.CAPasswordBox
import de.domjos.cloudapp2.core.ui.model.CAValidation
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.platform.LocalLocale
import kotlin.collections.filter

@Composable
fun ShareDialog(
    viewModel: ShareDialogViewModel = hiltViewModel(),
    onFinish: (Share?) -> Unit,
    showDialog: (Boolean) -> Unit,
    share: Share?,
    item: Item,
    colorForeground: Color,
    colorBackground: Color
) {

    // context
    val items by viewModel.items.collectAsStateWithLifecycle()
    val showDeleteShareDialog = remember { mutableStateOf(false) }
    var shareId by remember { mutableLongStateOf(share?.id ?: 0L) }
    var isFormValid by remember { mutableStateOf(false) }

    var onSave by remember { mutableStateOf<(()-> InsertShare)?>(null) }
    var onUpdate by remember { mutableStateOf<(()-> UpdateShare)?>(null) }

    ConnectivityViewModel.Init(viewModel)

    if(showDeleteShareDialog.value) {
        CADeleteDialog(
            onShowDialog = {showDeleteShareDialog.value = it},
            deleteAction = {
                viewModel.deleteShare(shareId) {
                    showDialog(false)
                    onFinish(null)
                }
            },
            foregroundColor = colorForeground,
            backgroundColor = colorBackground
        )
    }

    CADialogWrapper(
        title = stringResource(R.string.data_share),
        onShowDialog = showDialog,
        onSave = {
            if (share != null) {
                onUpdate?.let {
                    viewModel.updateShare(share.id.toInt(), it.invoke()) { element ->
                        showDialog(false)
                        onFinish(element)
                    }
                }
            } else {
                onSave?.let {
                    viewModel.insertShare(it.invoke()) { element ->
                        showDialog(false)
                        onFinish(element)
                    }
                }
            }
        },
        colorForeground = colorForeground,
        colorBackground = colorBackground,
        enabled = isFormValid,
        buttons = { scheme ->
            IconButton(
                onClick = {
                    showDeleteShareDialog.value = true
                },
                enabled = share != null,
                colors = scheme
            ) {
                Icon(Icons.Default.Delete, "Delete ${share?.id ?: 0}")
            }
        }
    ) { scheme ->
        key(items) {
            ShareDialogContent(
                share = share,
                items = items,
                item = item,
                scheme = scheme,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onFormValid = { isFormValid = it },
                onSave = {
                    onSave = it
                },
                onUpdate = {
                    onUpdate = it
                }
            )
        }
    }
}

@Composable
private fun ShareDialogContent(
    share: Share?,
    items: List<AutoItem>,
    item: Item,
    scheme: TextFieldColors,
    colorForeground: Color,
    colorBackground: Color,
    onFormValid: (Boolean)-> Unit,
    onSave: (() -> InsertShare) -> Unit,
    onUpdate: (() -> UpdateShare) -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val context = LocalContext.current

    // fields
    var visibleItems by remember { mutableStateOf(items) }

    val types = remember(context) { Types.getLabels(context) }
    val permissions = remember(context) { Permissions.getLabels(context) }

    var selectedType by remember { mutableStateOf(Types.fromInt(share?.share_type?: Types.User.value)) }
    var selectedShareName by remember { mutableStateOf<AutoItem?>(null) }
    var selectedPermissions by remember { mutableStateOf(listOf<String>()) }
    var hasPassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf(TextFieldValue("")) }
    var expireDate by remember { mutableStateOf<Date?>(null) }
    var note by remember(share) { mutableStateOf("") }

    // Derived Validations (Re-calculated automatically without side effects)
    val isShareNameValid by remember {
        derivedStateOf { selectedType == Types.Public || selectedShareName != null }
    }
    val isPermissionValid by remember {
        derivedStateOf { selectedPermissions.isNotEmpty() }
    }
    val isNoteValid by remember {
        derivedStateOf { note.length <= 5000 }
    }
    val isDateValid by remember {
        derivedStateOf { expireDate == null || expireDate!!.after(Date()) }
    }
    val isPasswordValid by remember {
        derivedStateOf { !hasPassword || password.text.length >= 4 }
    }

    LaunchedEffect(true) {
        onSave {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val perms = Permissions.getItemsToInt(selectedPermissions.map {
                Permissions.fromString(it, context)
            })
            val pwd = if (hasPassword) password.text else null
            val exp = if (expireDate != null) sdf.format(expireDate!!) else ""

            val strName = selectedShareName?.id ?: ""

            InsertShare(
                path = item.path,
                shareType = selectedType.value,
                shareWith = strName,
                password = pwd,
                permissions = perms,
                expireDate = exp,
                note = note
            )
        }

        onUpdate {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val perms = Permissions.getItemsToInt(selectedPermissions.map {
                Permissions.fromString(it, context)
            })
            val pwd = if (hasPassword) password.text else null
            val exp = if (expireDate != null) sdf.format(expireDate!!) else ""

            UpdateShare(perms, pwd, exp, note)
        }
    }

    LaunchedEffect(share) {
        // init share
        if(share != null) {
            val type = Types.fromInt(share.share_type)
            selectedType = type

        } else {
            selectedType = Types.User
        }
        visibleItems = items.filter { it.types == selectedType }
    }

    LaunchedEffect(selectedType) {
        if(share != null) {
            if (share.share_with != null) {
                val shareIds = share.share_with?.split(",")?.toSet() ?: setOf()
                selectedShareName = visibleItems.firstOrNull { it.id == shareIds.firstOrNull() }
            }

            // Permissions
            selectedPermissions = Permissions.getItemsByInt(share.permissions)
                .map { Permissions.toString(it, context) }

            // Password
            hasPassword = !share.password.isNullOrEmpty()
            password = TextFieldValue("")

            // Expiration Date
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", locale)
            expireDate = if (share.expiration.isNullOrEmpty()) null else sdf.parse(share.expiration!!)

            // Note
            note = share.note
        } else {
            selectedPermissions = emptyList()
            hasPassword = false
            password = TextFieldValue("")
            expireDate = null
            note = ""
        }
        onFormValid(isShareNameValid && isPermissionValid && isNoteValid && isDateValid && isPasswordValid)
    }

    Row {
        CADropDown(
            items = types,
            initial = Types.toString(selectedType, context),
            onSelected = { selectedLabel ->
                val type = Types.fromString(selectedLabel, context)
                selectedType = type
                visibleItems = items.filter { it.types == selectedType }
                onFormValid(isShareNameValid && isPermissionValid && isNoteValid && isDateValid && isPasswordValid)
            },
            label = stringResource(R.string.data_shared_type),
            colorBackground = colorBackground,
            colorForeground = colorForeground,
            isReadOnly = share != null
        )
    }
    Row {
        if(selectedType != Types.Public) {
            Column(Modifier.weight(1f)) {
                key(selectedShareName) {
                    CACheckedListBox(
                        items = visibleItems,
                        checkedItem = selectedShareName,
                        onCheckedChange = {
                            selectedShareName = it
                            onFormValid(isShareNameValid && isPermissionValid && isNoteValid && isDateValid && isPasswordValid)
                        },
                        onPrint = { it.label },
                        showSearch = false,
                        isError = !isShareNameValid,
                        colorForeground = colorForeground,
                        colorBackground = colorBackground,
                        isReadOnly = share != null
                    )
                }
            }
        }
        Column(Modifier.weight(1f)) {
            key(selectedPermissions) {
                CACheckedListBox(
                    items = permissions,
                    checkedItems = selectedPermissions,
                    onCheckedChange = {
                        selectedPermissions = it
                        onFormValid(isShareNameValid && isPermissionValid && isNoteValid && isDateValid && isPasswordValid)
                    },
                    onPrint = { it },
                    showSearch = false,
                    isError = !isPermissionValid,
                    colorForeground = colorForeground,
                    colorBackground = colorBackground
                )
            }
        }
    }
    if(selectedType == Types.Public) {
        Row {
            Column(
                modifier = Modifier.weight(1f).height(100.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Checkbox(
                    checked = hasPassword,
                    onCheckedChange = {
                        hasPassword = it
                        onFormValid(isShareNameValid && isPermissionValid && isNoteValid && isDateValid && isPasswordValid)
                    },
                    colors = CheckboxDefaults.colors(
                        checkmarkColor = colorBackground,
                        checkedColor = colorForeground,
                        uncheckedColor = colorForeground
                    )
                )
            }
            Column(Modifier.weight(9f).height(100.dp)) {
                CAPasswordBox(
                    value = password,
                    onValueChange = {
                        password = it
                        onFormValid(isShareNameValid && isPermissionValid && isNoteValid && isDateValid && isPasswordValid)
                    },
                    label = stringResource(R.string.data_shared_password),
                    singleLine = true,
                    colorBackground = colorBackground,
                    colorForeground = colorForeground,
                    validation = CAValidation(required = false, min = 10, max = 255),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = hasPassword
                )
            }
        }
    }
    Row {
        key(expireDate) {
            CADatePickerDocked(
                date = expireDate,
                onValueChange = {
                    expireDate = it
                    onFormValid(isShareNameValid && isPermissionValid && isNoteValid && isDateValid && isPasswordValid)
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(id = R.string.data_shared_expiredDate)) },
                showTime = false,
                isError = !isDateValid,
                colors = scheme
            )
        }
    }
    Row {
        OutlinedTextField(
            value = note,
            onValueChange = {
                note = it
                onFormValid(isShareNameValid && isPermissionValid && isNoteValid && isDateValid && isPasswordValid)
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.data_shared_note)) },
            isError = !isNoteValid,
            colors = scheme
        )
    }
}