/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import coil.size.Scale
import de.domjos.cloudapp2.core.db.model.Authentication

@Composable
fun CloudAppMenu(
    navHostController: NavHostController,
    canShowAdministration: Boolean,
    updateTheme: (Authentication?) -> Unit,
    updateNavBar: () -> Unit,
    colorForeground: Color,
    colorBackground: Color,
    icon: ByteArray?,
    auth: String?,
    expanded: Boolean,
    onDismissRequest: () -> Unit
) {
    val screenIcon: @Composable (Screen) -> Unit = { screen ->
        if(screen.unselectedPainter != null) {
            Image(
                painter = painterResource(screen.unselectedPainter),
                contentDescription = stringResource(screen.title),
                colorFilter = ColorFilter.tint(color = colorForeground)
            )
        } else if(screen.unselectedIcon != null) {
            Icon(
                imageVector = screen.unselectedIcon,
                contentDescription = stringResource(screen.title),
                tint = colorForeground
            )
        }
    }
    val screenText: @Composable (Screen) -> Unit = { screen ->
        Text(stringResource(screen.header ?: screen.title), color = colorForeground)
    }
    val toScreen: (Screen) -> Unit = { screen ->
        navHostController.navigate(screen.id)
    }

    val accountIcon = @Composable {
        if(icon == null) {
            screenIcon(Screen.AuthenticationScreen)
        } else {
            AsyncImage(
                model =
                    ImageRequest.Builder(LocalContext.current)
                        .decoderFactory(SvgDecoder.Factory())
                        .data(icon)
                        .scale(Scale.FIT)
                        .build(),
                contentDescription = stringResource(Screen.AuthenticationScreen.title),
                colorFilter = ColorFilter.tint(colorForeground),
                modifier = Modifier.height(25.dp).width(25.dp)
            )
        }
    }
    val accountText = @Composable {
        if(auth == null) {
            screenText(Screen.AuthenticationScreen)
        } else {
            if(auth.isNotBlank()) {
                Text(auth, color = colorForeground)
            } else {
                screenText(Screen.AuthenticationScreen)
            }
        }
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = Modifier
            .background(colorBackground)
            .border(1.dp, color = colorForeground)
    ) {
        DropdownMenuItem(
            text = {accountText()},
            leadingIcon = {accountIcon()},
            onClick = {
                toScreen(Screen.AuthenticationScreen)
                onDismissRequest()
            },
            modifier = Modifier.padding(3.dp)
        )
        if(canShowAdministration) {
            DropdownMenuItem(
                text = { screenText(Screen.AdministrationScreen) },
                leadingIcon = { screenIcon(Screen.AuthenticationScreen) },
                onClick = {
                    toScreen(Screen.AdministrationScreen)
                    onDismissRequest()
                },
                modifier = Modifier.padding(3.dp)
            )
        }
        HorizontalDivider(thickness = 1.dp, color = colorForeground)
        DropdownMenuItem(
            text = {screenText(Screen.GroupScreen)},
            leadingIcon = {screenIcon(Screen.GroupScreen)},
            onClick = {
                toScreen(Screen.GroupScreen)
                onDismissRequest()
            },
            modifier = Modifier.padding(3.dp)
        )
        DropdownMenuItem(
            text = {screenText(Screen.ExportScreen)},
            leadingIcon = {screenIcon(Screen.ExportScreen)},
            onClick = {
                updateTheme(null)
                updateNavBar()
                toScreen(Screen.ExportScreen)
                onDismissRequest()
            },
            modifier = Modifier.padding(3.dp)
        )
        DropdownMenuItem(
            text = {screenText(Screen.SettingsScreen)},
            leadingIcon = {screenIcon(Screen.SettingsScreen)},
            onClick = {
                updateTheme(null)
                updateNavBar()
                toScreen(Screen.SettingsScreen)
                onDismissRequest()
            },
            modifier = Modifier.padding(3.dp)
        )
        HorizontalDivider(thickness = 1.dp, color = colorForeground)
        DropdownMenuItem(
            text = {screenText(Screen.PermissionScreen)},
            leadingIcon = {screenIcon(Screen.PermissionScreen)},
            onClick = {
                updateTheme(null)
                updateNavBar()
                toScreen(Screen.PermissionScreen)
                onDismissRequest()
            },
            modifier = Modifier.padding(3.dp)
        )
        DropdownMenuItem(
            text = {screenText(Screen.TasksScreen)},
            leadingIcon = {screenIcon(Screen.TasksScreen)},
            onClick = {
                toScreen(Screen.TasksScreen)
                onDismissRequest()
            },
            modifier = Modifier.padding(3.dp)
        )
        DropdownMenuItem(
            text = {screenText(Screen.LogScreen)},
            leadingIcon = {screenIcon(Screen.LogScreen)},
            onClick = {
                toScreen(Screen.LogScreen)
                onDismissRequest()
            },
            modifier = Modifier.padding(3.dp)
        )
    }
}