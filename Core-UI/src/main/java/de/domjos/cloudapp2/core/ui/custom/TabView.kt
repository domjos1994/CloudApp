/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.custom

import android.content.res.Configuration
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

data class TabBarItem(
    val id: String,
    val title: String,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null,
    val selectedPainter: Painter? = null,
    val unselectedPainter: Painter? = null,
    val badgeAmount: Int? = null,
    val header: String = "",
    var visible: Boolean = true
)

@Composable
fun TabView(
    tabBarItems: List<TabBarItem>,
    navController: NavController,
    visible: Boolean,
    textVisible: Boolean,
    updateNavBar: () -> Unit,
    colorForeground: Color? = null,
    colorBackground: Color? = null) {

    val visibleTabBarItems = remember(tabBarItems) {
        tabBarItems.filter { it.visible }
    }

    var selectedTabIndex by rememberSaveable {
        mutableStateOf(visibleTabBarItems.firstOrNull()?.id ?: "")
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
            visibleTabBarItems.forEach { tabBarItem ->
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
                            selectedPainter = tabBarItem.selectedPainter,
                            unselectedPainter = tabBarItem.unselectedPainter,
                            title = if(tabBarItem.header=="") tabBarItem.title else tabBarItem.header,
                            badgeAmount = tabBarItem.badgeAmount,
                            colorForeground = colorForeground
                        )
                    },
                    label = {
                        if(showText && tabBarItems.filter { it.visible }.size < 7) {
                            Text(
                                if (tabBarItem.header == "") tabBarItem.title else tabBarItem.header,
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

@Composable
@PreviewScreenSizes
fun TabBarPreview() {
    val items = listOf(
        TabBarItem("test1", "Test-1", Icons.Filled.Info, Icons.Outlined.Info),
        TabBarItem("test2", "Test-2", Icons.Filled.Info, Icons.Outlined.Info),
        TabBarItem("test3", "Test-3", Icons.Filled.Info, Icons.Outlined.Info),
        TabBarItem("test4", "Test-4", Icons.Filled.Info, Icons.Outlined.Info),
        TabBarItem("test5", "Test-5", Icons.Filled.Info, Icons.Outlined.Info),
        TabBarItem("test6", "Test-6", Icons.Filled.Info, Icons.Outlined.Info)
    )

    CloudAppTheme {
        val visible by remember { mutableStateOf(false) }
        TabView(
            items,
            navController = rememberNavController(),
            visible = true,
            textVisible = visible,
            { },
            Color.White,
            Color.Blue
        )
    }
}