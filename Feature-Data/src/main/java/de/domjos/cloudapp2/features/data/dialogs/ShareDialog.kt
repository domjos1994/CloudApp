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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
    val context = LocalContext.current
    val items by viewModel.items.collectAsStateWithLifecycle()
    val showDeleteShareDialog = remember { mutableStateOf(false) }
    var shareId by remember { mutableLongStateOf(share?.id ?: 0L) }

    ConnectivityViewModel.Init(viewModel)

    LaunchedEffect(true) {
        if(share != null) {
            val type = Types.fromInt(share.share_type)
            viewModel.selectType(type)
        }
    }

    // share-name
    var selectedShareNames = remember { mutableListOf<AutoItem>() }
    share?.share_with?.split(",")?.forEach { shareId ->
        val shares = items.filter { i -> i.id == shareId }
        if(shares.isNotEmpty()) {
            selectedShareNames.add(shares.first())
        }
    }

    // permissions
    val permissions = remember { Permissions.getLabels(context) }
    var selectedPermissions = remember {
        Permissions.getItemsByInt(share?.permissions ?: 1).map { Permissions.toString(it, context) }
            .toMutableList()
    }

    if(showDeleteShareDialog.value) {
        CADeleteDialog(onShowDialog = {showDeleteShareDialog.value = it}, {
            viewModel.deleteShare(shareId) {
                showDialog(false)
                onFinish(null)
            }
        })
    }

    var type by remember {
        mutableStateOf(
            Types.toString(
                Types.fromInt(
                    share?.share_type ?: Types.User.value
                ), context
            )
        )
    }

    var hasPassword by remember { mutableStateOf((share?.password ?: "").isNotEmpty()) }
    var password by remember { mutableStateOf(TextFieldValue(share?.password ?: "")) }

    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", LocalLocale.current.platformLocale)
    val date = if((share?.expiration ?: "").isEmpty()) null else sdf.parse(share?.expiration ?: "")
    var expireDate by remember { mutableStateOf(date) }

    var note by remember { mutableStateOf(TextFieldValue(share?.note ?: "")) }

    var isShareNameValid by remember { mutableStateOf(selectedShareNames.isNotEmpty()) }
    var isPermissionValid by remember { mutableStateOf(selectedPermissions.isNotEmpty()) }
    var isNoteValid by remember { mutableStateOf(note.text.isEmpty() || note.text.length <= 5000) }
    var isDateValid by remember {
        mutableStateOf(
            expireDate == null || (expireDate != null && expireDate!!.after(
                Date()
            ))
        )
    }
    var isPasswordValid by remember { mutableStateOf(password.text.isEmpty() || (password.text.isNotEmpty() && password.text.length > 4)) }

    CADialogWrapper(
        title = stringResource(R.string.data_share),
        onShowDialog = showDialog,
        onSave = {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val perms = Permissions.getItemsToInt(selectedPermissions.map {
                Permissions.fromString(
                    it,
                    context
                )
            })
            val pwd = if(hasPassword) password.text else null
            val exp = if (expireDate != null) sdf.format(expireDate!!) else ""
            if (share != null) {
                val updateShare = UpdateShare(perms, pwd, exp, note.text)
                viewModel.updateShare(share.id.toInt(), updateShare, onFinish)
            } else {
                val intType = Types.fromString(type, context).value
                val strName = when (intType) {
                    3 -> ""
                    else -> selectedShareNames.joinToString(",") { it.id }
                }

                val insertShare = InsertShare(
                    path = item.path,
                    shareType = intType,
                    shareWith = strName,
                    password = pwd,
                    permissions = perms,
                    expireDate = exp,
                    note = note.text
                )
                viewModel.insertShare(insertShare, onFinish)
            }
            showDialog(false)
        },
        colorForeground = colorForeground,
        colorBackground = colorBackground,
        enabled = ((Types.fromString(type, context) != Types.Public && isShareNameValid) || Types.fromString(type, context) == Types.Public) && isPermissionValid && isNoteValid && isDateValid && isPasswordValid,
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
        Row {
            CADropDown(
                items = Types.getLabels(context),
                initial = type,
                onSelected = {
                    type = it
                    selectedShareNames.clear()
                    viewModel.selectType(Types.fromString(type, context))
                    isShareNameValid = selectedShareNames.isNotEmpty()
                },
                label = stringResource(R.string.data_shared_type),
                colorBackground = colorBackground,
                colorForeground = colorForeground
            )
        }
        Row {
            if(Types.fromString(type, context) != Types.Public) {
                Column(Modifier.weight(1f)) {
                    CACheckedListBox(
                        items = items,
                        checkedItems = selectedShareNames,
                        onCheckedChange = {
                            selectedShareNames = it.toMutableList()
                            isShareNameValid = selectedShareNames.isNotEmpty()
                        },
                        onPrint = { it.label },
                        showSearch = false,
                        isError = !isShareNameValid,
                        colorForeground = colorForeground,
                        colorBackground = colorBackground
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                CACheckedListBox(
                    items = permissions,
                    checkedItems = selectedPermissions,
                    onCheckedChange = {
                        selectedPermissions = it.toMutableList()
                        isPermissionValid = selectedPermissions.isNotEmpty()
                    },
                    onPrint = { it },
                    showSearch = false,
                    isError = !isPermissionValid,
                    colorForeground = colorForeground,
                    colorBackground = colorBackground
                )
            }
        }
        Row {
            Column(
                modifier = Modifier.weight(1f).height(50.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {

                Checkbox(
                    checked = hasPassword,
                    onCheckedChange = {
                        hasPassword = it
                    },
                    colors = CheckboxDefaults.colors(
                        checkmarkColor = colorBackground,
                        checkedColor = colorForeground,
                        uncheckedColor = colorForeground
                    )
                )
            }
            Column(Modifier.weight(9f)) {
                CAPasswordBox(
                    value = password,
                    onValueChange = {
                        password = it
                    },
                    label = stringResource(R.string.data_shared_password),
                    singleLine = true,
                    colorBackground = colorBackground,
                    colorForeground = colorForeground,
                    validation = CAValidation(required = false, min = 4, max = 255),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = hasPassword
                )
            }
        }
        Row {
            CADatePickerDocked(
                date = expireDate,
                onValueChange = {
                    expireDate = it
                    isDateValid = expireDate == null || (expireDate!!.after(Date()))
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(id = R.string.data_shared_expiredDate)) },
                showTime = false,
                isError = !isDateValid,
                colors = scheme
            )
        }
        Row {
            OutlinedTextField(
                value = note,
                onValueChange = {
                    note = it
                    isNoteValid = note.text.isEmpty() || note.text.length <= 5000
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.data_shared_note)) },
                isError = !isNoteValid,
                colors = scheme
            )
        }
    }
}