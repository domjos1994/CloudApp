/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController

@Composable
fun TabView(
    screens: List<Screen>,
    visibility: Map<String, Boolean>,
    navController: NavController,
    visible: Boolean,
    textVisible: Boolean,
    updateNavBar: () -> Unit,
    colorForeground: Color? = null,
    colorBackground: Color? = null) {

    val visibleScreens = remember(screens) {
        screens.filter {
            Screen.visible(it, visibility) &&
                    it.visibleInFooter
        }
    }

    var selectedTabIndex by rememberSaveable {
        mutableStateOf(visibleScreens.firstOrNull()?.id ?: "")
    }
    var height by remember { mutableStateOf(if(textVisible) 100.dp else 70.dp) }
    var showText by remember { mutableStateOf(textVisible) }
    if(LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        height = 45.dp
        showText = false
    }

    val colors = if(colorForeground != null && colorBackground != null) {
        NavigationBarItemDefaults.colors(
            selectedIconColor = colorBackground,
            unselectedIconColor = colorForeground,
            selectedTextColor = colorForeground,
            unselectedTextColor = colorForeground
        )
    } else {
        NavigationBarItemDefaults.colors()
    }

    val containerColor = colorBackground ?: NavigationBarDefaults.containerColor

    if(visible) {
        NavigationBar(
            modifier = Modifier.height(height),
            containerColor = containerColor) {
            // looping over each tab to generate the views and navigation for each item
            visibleScreens.forEach { tabBarItem ->
                val isSelected = tabBarItem.id == selectedTabIndex

                NavigationBarItem(
                    selected = isSelected,
                    onClick = {
                        updateNavBar()
                        selectedTabIndex = tabBarItem.id
                        navController.navigate(tabBarItem.title)
                    },
                    icon = {
                        TabBarIconView(
                            isSelected = isSelected,
                            selectedIcon = tabBarItem.selectedIcon,
                            unselectedIcon = tabBarItem.unselectedIcon,
                            selectedPainter = tabBarItem.selectedPainter?.let { painterResource(it) },
                            unselectedPainter = tabBarItem.unselectedPainter?.let { painterResource(it) },
                            title = stringResource(tabBarItem.header ?: tabBarItem.title),
                            badgeAmount = tabBarItem.badgeAmount,
                            colorForeground = colorForeground
                        )
                    },
                    label = {
                        if(showText && visibleScreens.size < 7) {
                            Text(
                                stringResource(tabBarItem.header ?: tabBarItem.title),
                                fontSize = 10.sp
                            )
                        }
                    },
                    colors = colors
                )
            }
        }
    }
}

@Composable
fun TabBarIconView(
    isSelected: Boolean,
    selectedIcon: ImageVector? = null,
    unselectedIcon: ImageVector? = null,
    selectedPainter: Painter? = null,
    unselectedPainter: Painter? = null,
    title: String,
    badgeAmount: Int? = null,
    colorForeground: Color?
) {
    BadgedBox(
        badge = { TabBarBadgeView(badgeAmount) }) {
        if(selectedIcon != null && unselectedIcon != null) {
            Icon(
                imageVector = if (isSelected) {selectedIcon} else {unselectedIcon},
                contentDescription = title,
                tint = colorForeground ?: Color.Black
            )
        } else if(selectedPainter != null && unselectedPainter != null) {
            Icon(
                painter = if (isSelected) {selectedPainter} else {unselectedPainter},
                contentDescription = title,
                tint = colorForeground ?: Color.Black
            )
        }
    }
}

@Composable
fun TabBarBadgeView(count: Int? = null) {
    if (count != null) {
        Badge {
            Text(count.toString())
        }
    }
}