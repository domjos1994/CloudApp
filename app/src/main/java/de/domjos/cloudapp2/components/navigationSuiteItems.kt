/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.components

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import kotlin.collections.forEach

@Composable
fun navigationSuiteItems(
    currentDestination: NavDestination?,
    visibility: Map<String, Boolean>,
    screens: List<Screen>,
    navHost: NavHostController,
    updateNavBar: () -> Unit,
    close: () -> Unit
): NavigationSuiteScope.() -> Unit = {
    screens.filter { it.visibleInFooter }.forEach { screen ->
        val isSelected = currentDestination?.hierarchy?.any {
            it.route == screen.id
        } == true

        if(Screen.visible(screen, visibility)) {

            item(
                selected = isSelected,
                onClick = {
                    navHost.navigate(screen.id) {
                        popUpTo(navHost.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        //restoreState = true
                    }
                    updateNavBar()
                    close()
                },
                // The magic happens here: label and icon are @Composable properties of the item
                label = { Text(stringResource(screen.title)) },
                icon = {
                    val icon =
                        if (isSelected) screen.selectedIcon else screen.unselectedIcon
                    icon?.let { Icon(it, contentDescription = null) }

                    if (icon == null) {
                        val painter =
                            if (isSelected) screen.selectedPainter else screen.unselectedPainter
                        painter?.let { Icon(painterResource(it), contentDescription = null) }
                    }
                }
            )
        }
    }
}