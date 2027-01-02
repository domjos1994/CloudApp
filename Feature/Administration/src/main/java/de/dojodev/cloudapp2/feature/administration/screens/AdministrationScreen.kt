/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.dojodev.cloudapp2.feature.administration.lists.GroupList
import de.dojodev.cloudapp2.feature.administration.lists.UserList
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CAListView
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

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

    AdministrationScreen(
        items = items,
        selectedItem = selectedItem,
        colorForeground = colorForeground,
        colorBackground = colorBackground
    )
}

@Composable
private fun AdministrationScreen(
    items: Map<String, @Composable () -> Unit>,
    selectedItem: String?,
    colorBackground: Color,
    colorForeground: Color
) {
    var selectedTabTitle by remember { mutableStateOf(selectedItem ?: items.keys.firstOrNull() ?: "") }
    var selectedIndex by remember {
        mutableIntStateOf(items.keys.indexOf(selectedTabTitle.ifEmpty { items.keys.firstOrNull() ?: "" }))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorBackground)
    ) {
        // 1. Die Tab-Leiste nimmt automatisch ihre optimale Höhe ein
        PrimaryTabRow(
            selectedTabIndex = selectedIndex,
            modifier = Modifier.fillMaxWidth(),
            containerColor = colorBackground,
            contentColor = colorForeground
        ) {
            items.forEach { (title, _) ->
                Tab(
                    selected = title == selectedTabTitle,
                    text = { Text(text = title, color = colorForeground) },
                    onClick = {
                        selectedTabTitle = title
                        selectedIndex = items.keys.indexOf(selectedTabTitle.ifEmpty { items.keys.firstOrNull() ?: "" })
                    }
                )
            }
        }

        // 2. Der Inhalt nimmt den verbleibenden Platz des Bildschirms ein
        items[selectedTabTitle]?.let { contentComposable ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                contentComposable()
            }
        }
    }
}
@Composable
@Preview(showBackground = true)
fun AdministrationScreenPreview() {
    val colorForeground = Color.White
    val colorBackground = Color.Blue

    CloudAppTheme {
        AdministrationScreen(
            items = mapOf(
                "Users" to {
                    CAListView(
                        items = listOf(),
                        onLoadDetails = {},
                        onLoadList = {},
                        colorForeground = colorForeground,
                        colorBackground = colorBackground
                    )
                },
                "Groups" to {
                    CAListView(
                        items = listOf(),
                        onLoadDetails = {},
                        onLoadList = {},
                        colorForeground = colorForeground,
                        colorBackground = colorBackground
                    )
                }
            ),
            selectedItem = "Users",
            colorBackground = colorBackground,
            colorForeground = colorForeground
        )
    }
}