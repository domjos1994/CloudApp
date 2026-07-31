/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.components

import android.content.Intent
import android.os.ResultReceiver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import de.domjos.cloudapp2.background.AbstractService
import de.domjos.cloudapp2.background.CalDavCalendarService
import de.domjos.cloudapp2.background.CalDavToDoService
import de.domjos.cloudapp2.background.CarDavService
import de.domjos.cloudapp2.background.RESTNoteService
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.features.bookmark.screens.BookmarkScreen
import de.domjos.cloudapp2.features.calendar.screens.CalendarScreen
import de.domjos.cloudapp2.features.chat.screens.ChatScreen
import de.domjos.cloudapp2.features.chat.screens.RoomScreen
import de.domjos.cloudapp2.features.contact.screens.ContactScreen
import de.domjos.cloudapp2.features.data.screens.DataScreen
import de.domjos.cloudapp2.features.export.screens.ExportScreen
import de.domjos.cloudapp2.features.note.screens.NotesScreen
import de.domjos.cloudapp2.features.notification.screens.NotificationScreen
import de.domjos.cloudapp2.features.todo.screens.ToDoScreen
import de.domjos.cloudapp2.screens.AuthenticationScreen
import de.domjos.cloudapp2.screens.GroupScreen
import de.domjos.cloudapp2.screens.LogScreen
import de.domjos.cloudapp2.screens.PermissionScreen
import de.domjos.cloudapp2.screens.ServiceScreen
import de.domjos.cloudapp2.screens.SettingsScreen

private const val dlBase = "cloudapp://dojodev.de/"

@Composable
fun CloudAppNavHost(
    navHostController: NavHostController,
    breadCrumbChange: (String) -> Unit,
    headerChange: @Composable (Int) -> Unit,
    refreshVisibleChange: (Boolean) -> Unit,
    progressChange: (Intent?) -> Unit,
    onSyncFinish: (() -> Unit) -> Unit,
    updateTheme: (Authentication?) -> Unit,
    colorForeground: Color,
    colorBackground: Color,
    search: String,
    receiver: ResultReceiver
) {


    NavHost(
        navController = navHostController,
        startDestination = Screen.NotificationScreen.id
    ) {
        breadCrumbChange("")

        composable(Screen.NotificationScreen.id) {
            NotificationScreen(
                toAuths = navHostController::toAccounts,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onChatScreen = { x, y -> navHostController.toChat(x, y) }
            )
            headerChange(Screen.NotificationScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
        }

        composable(Screen.DataScreen.id) {
            DataScreen(
                toAuths = navHostController::toAccounts,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onBreadCrumbChange = { breadCrumbChange(it) }
            )
            headerChange(Screen.DataScreen.title)
            refreshVisibleChange(false)
        }

        composable(
            route = "${Screen.NoteScreen.id}?id={id}",
            arguments = listOf(
                navArgument("id") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            ),
            deepLinks = listOf(
                navDeepLink {
                    uriPattern =
                        "${dlBase}${Screen.NoteScreen.id}/{id}"
                }
            )
        ) { stack ->
            val id = stack.arguments?.getInt("id", -1) ?: -1

            NotesScreen(
                onSyncFinished = { action -> onSyncFinish(action) },
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                id = id
            )
            headerChange(Screen.NoteScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(true)

            val context = LocalContext.current
            LaunchedEffect(id, receiver) {
                val intent = Intent(context, RESTNoteService::class.java).apply {
                    putExtra("receiver", receiver)
                    putExtra(AbstractService.START_TASK, true)
                }
                progressChange(intent)
            }
        }

        composable(
            route = "${Screen.CalendarScreen.id}?id={id}",
            arguments = listOf(
                navArgument("id") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            ),
            deepLinks = listOf(
                navDeepLink {
                    uriPattern =
                        "${dlBase}${Screen.CalendarScreen.id}/{id}"
                }
            )
        ) {stack ->
            val id = stack.arguments?.getInt("id", -1) ?: -1

            CalendarScreen(
                toAuths = navHostController::toAccounts,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onSyncFinished = { action -> onSyncFinish(action) },
                toGroups = navHostController::toGroups,
                id = id
            )
            headerChange(Screen.CalendarScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(true)

            val context = LocalContext.current
            LaunchedEffect(id, receiver) {
                val intent = Intent(context, CalDavCalendarService::class.java).apply {
                    putExtra("receiver", receiver)
                    putExtra(AbstractService.START_TASK, true)
                }
                progressChange(intent)
            }
        }

        composable(Screen.ContactScreen.id) {
            ContactScreen(
                toAuths = navHostController::toAccounts,
                toPermissions = navHostController::toPermissions,
                toChat = { m -> navHostController.toChat(0, m) },
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onSyncFinished = { action -> onSyncFinish(action) },
                toGroups = navHostController::toGroups
            )
            headerChange(Screen.ContactScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(true)

            val context = LocalContext.current
            LaunchedEffect(id, receiver) {
                val intent = Intent(context, CarDavService::class.java).apply {
                    putExtra("receiver", receiver)
                    putExtra(AbstractService.START_TASK, true)
                }
                progressChange(intent)
            }
        }

        composable(Screen.ToDoScreen.id) {
            ToDoScreen(
                toAuths = navHostController::toAccounts,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onSyncFinished = { action -> onSyncFinish(action) },
                toGroups = navHostController::toGroups
            )
            headerChange(Screen.ToDoScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(true)

            val context = LocalContext.current
            LaunchedEffect(id, receiver) {
                val intent = Intent(context, CalDavToDoService::class.java).apply {
                    putExtra("receiver", receiver)
                    putExtra(AbstractService.START_TASK, true)
                }
                progressChange(intent)
            }
        }

        composable(Screen.BookmarkScreen.id) {
            BookmarkScreen(
                toAuths = navHostController::toAccounts,
                onBreadCrumbChange = breadCrumbChange,
                colorBackground = colorBackground,
                colorForeground = colorForeground
            )
            headerChange(Screen.BookmarkScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
        }

        composable(Screen.RoomScreen.id) {
            RoomScreen(
                onChatScreen = { x, y -> navHostController.toChat(x, y) },
                toAuths = navHostController::toAccounts,
                colorBackground = colorBackground,
                colorForeground = colorForeground
            )
            headerChange(Screen.RoomScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
        }
        composable(
            route = "${Screen.ChatScreen.id}/{lookIntoFuture}/{token}",
            arguments = listOf(
                navArgument("lookIntoFuture") {
                    type = NavType.IntType
                },
                navArgument("token") { type = NavType.StringType }
            ),
            deepLinks = listOf(
                navDeepLink {
                    uriPattern =
                        "${dlBase}chat/{lookIntoFuture}/{token}"
                }
            )
        ) { stack ->
            val x = stack.arguments?.getInt("lookIntoFuture")!!
            val y = stack.arguments?.getString("token")!!
            ChatScreen(
                lookIntoFuture = x,
                token = y,
                search = search,
                colorBackground = colorBackground,
                colorForeground = colorForeground
            )
            headerChange(Screen.ChatScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
        }

        composable(Screen.AuthenticationScreen.id) {
            AuthenticationScreen(
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onSelectedChange = { auth ->
                    updateTheme(auth)
                }
            )
            headerChange(Screen.AuthenticationScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
        }

        composable(Screen.SettingsScreen.id) {
            SettingsScreen(
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
            headerChange(Screen.SettingsScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
        }

        composable(Screen.ExportScreen.id) {
            ExportScreen(
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
            headerChange(Screen.ExportScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
        }

        composable(Screen.PermissionScreen.id) {
            PermissionScreen(
                onBack = navHostController::toNotifications
            )
            headerChange(Screen.PermissionScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
        }

        composable(Screen.LogScreen.id) {
            LogScreen(
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
            headerChange(Screen.LogScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
        }

        composable(Screen.TasksScreen.id) {
            ServiceScreen(
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
            headerChange(Screen.TasksScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
        }

        composable(Screen.GroupScreen.id) {
            GroupScreen(
                colorBackground = colorBackground,
                colorForeground = colorForeground,
            )
            breadCrumbChange("")
            headerChange(Screen.GroupScreen.title)
            refreshVisibleChange(false)
        }
    }
}

fun NavHostController.toPermissions() {
    this.navigate(Screen.PermissionScreen.id)
}

fun NavHostController.toAccounts() {
    this.navigate(Screen.AuthenticationScreen.id)
}

fun NavHostController.toGroups() {
    this.navigate(Screen.GroupScreen.id)
}

fun NavHostController.toNotifications() {
    this.navigate(Screen.NotificationScreen.id)
}

fun NavHostController.toChat(mode: Int, id: String) {
    this.navigate("${Screen.ChatScreen.id}/$mode/$id")
}