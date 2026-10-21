/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.lists

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.dojodev.cloudapp2.feature.administration.dialogs.UserDialog
import de.domjos.cloudapp2.core.ui.R
import de.dojodev.cloudapp2.feature.administration.sheets.UserListDetails
import de.domjos.cloudapp2.core.data.model.provisioning.UserDetails
import de.domjos.cloudapp2.core.ui.components.CAListView
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.model.CAActionItem
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem

@Composable
fun UserList(
    viewModel: UserListViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    id: String? = null
) {
    val canAddUser by viewModel.canAddUser.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val details by viewModel.details.collectAsStateWithLifecycle()

    var selectedItem by remember { mutableStateOf<UserDetails?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    ConnectivityViewModel.Init(viewModel)

    if(showDialog) {
        UserDialog(
            userDetails = selectedItem,
            onDismiss = {
                showDialog = it
                viewModel.init()
            },
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }

    CAListView(
        items = users,
        detailsPane = {
            UserListDetails(
                details = details,
                sendWelcome = {
                    viewModel.sendWelcome(it)
                },
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        },
        onLoadList = {},
        onLoadDetails = { item ->
            viewModel.loadDetails(item.id)
        },
        colorForeground = colorForeground,
        colorBackground = colorBackground,
        toolbarMenu = if(canAddUser) {
            listOf(
                CAToolbarItem(
                    name = stringResource(R.string.login_add),
                    icon = Icons.Default.Add,
                    action = {
                        selectedItem = null
                        showDialog = true
                        true
                    },
                    default = true
                )
            )
        } else listOf(),
        contextMenu = listOf(
            CAActionItem(
                name = stringResource(R.string.sys_list_edit),
                icon = Icons.Default.Edit,
                action = {
                    viewModel.loadDetails(it.id) { result ->
                        selectedItem = result
                        showDialog = true
                    }
                    true
                }
            ),
            CAActionItem(
                name = stringResource(R.string.sys_list_delete),
                icon = Icons.Default.Delete,
                action = {
                    viewModel.loadDetails(it.id) { result ->
                        viewModel.delete(result)
                    }
                    true
                }
            )
        ),
        selectedId = id ?: "",
        modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp)
    )
}