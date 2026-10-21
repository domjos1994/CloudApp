/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.dojodev.cloudapp2.feature.administration.lists.GroupList
import de.dojodev.cloudapp2.feature.administration.lists.UserList
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CAAccordion
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel

@Composable
fun AdministrationScreen(
    viewModel: AdministrationScreenViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    type: String = "",
    id: String = ""
) {
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    val lblUsers = stringResource(R.string.administration_users)
    val lblGroups = stringResource(R.string.administration_groups)

    ConnectivityViewModel.Init(viewModel)

    val selectedItem = when (type) {
        "user" -> lblUsers
        "group" -> lblGroups
        else -> null
    }

    val items = remember(isAdmin, type, id, lblUsers, lblGroups) {
        buildMap<String, @Composable () -> Unit> {
            put(lblUsers) {
                UserList(
                    colorForeground = colorForeground,
                    colorBackground = colorBackground,
                    id = if (type == "user") id else null
                )
            }
            if (isAdmin) {
                put(lblGroups) {
                    GroupList(
                        colorForeground = colorForeground,
                        colorBackground = colorBackground,
                        id = if (type == "group") id else null
                    )
                }
            }
        }
    }

    CAAccordion(
        items = items,
        selected = selectedItem,
        colorBackground = colorBackground,
        colorForeground = colorForeground
    )
}