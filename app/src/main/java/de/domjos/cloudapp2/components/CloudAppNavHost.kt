/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import de.dojodev.cloudapp2.feature.administration.screens.AdministrationScreen
import de.domjos.cloudapp2.core.dav.model.web.Item
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.bookmark.Bookmark
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.notes.Note
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import de.domjos.cloudapp2.core.rest.model.room.Room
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
import de.domjos.cloudapp2.screens.SettingsScreen
import de.domjos.cloudapp2.sync.screens.WorkerScreen
import de.domjos.cloudapp2.sync.work.CalDavCalendarWorker
import de.domjos.cloudapp2.sync.work.CalDavToDoWorker
import de.domjos.cloudapp2.sync.work.CarDavWorker
import de.domjos.cloudapp2.sync.work.NoteWorker
import de.domjos.cloudapp2.sync.work.NotificationWorker
import kotlin.reflect.KClass

private const val dlBase = "cloudapp://dojodev.de/"

@Composable
fun CloudAppNavHost(
    navHostController: NavHostController,
    breadCrumbChange: (String) -> Unit,
    headerChange: @Composable (Int) -> Unit,
    refreshVisibleChange: (Boolean) -> Unit,
    searchAllow: (KClass<*>?, String?) -> Unit,
    progressChange: (String) -> Unit,
    onSyncFinish: (() -> Unit) -> Unit,
    updateTheme: (Authentication?) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {


    NavHost(
        navController = navHostController,
        startDestination = Screen.NotificationScreen.id
    ) {
        breadCrumbChange("")

        composable(
            route = "${Screen.NotificationScreen.id}?id={id}",
            arguments = listOf(
                navArgument("id") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { stack ->
            val id = stack.arguments?.getInt("id", -1) ?: -1

            NotificationScreen(
                toAuths = navHostController::toAccounts,
                onSyncFinished = { action -> onSyncFinish(action) },
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onChatScreen = { y -> navHostController.toChat(y) },
                searchId = id.toLong(),
                toRoute = {navHostController.navigate(it)}
            )
            headerChange(Screen.NotificationScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(true)
            searchAllow(Notification::class, null)

            LaunchedEffect(id) {
                progressChange(NotificationWorker.NAME)
            }
        }

        composable(
            route = "${Screen.DataScreen.id}?path={path}",
            arguments = listOf(
                navArgument("path") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            ),
        ) { stack ->
            val path = stack.arguments?.getString("path")

            DataScreen(
                toAuths = navHostController::toAccounts,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onBreadCrumbChange = { breadCrumbChange(it) },
                searchPath = path
            )
            headerChange(Screen.DataScreen.title)
            refreshVisibleChange(false)
            searchAllow(Item::class, null)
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
            searchAllow(Note::class, null)

            LaunchedEffect(id) {
                progressChange(NoteWorker.NAME)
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
        ) { stack ->
            val id = stack.arguments?.getInt("id", -1) ?: -1

            CalendarScreen(
                toAuths = navHostController::toAccounts,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onSyncFinished = { action -> onSyncFinish(action) },
                toGroups = navHostController::toGroups,
                exportToIcs = { navHostController.export("ics", "calendar") },
                id = id
            )
            headerChange(Screen.CalendarScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(true)
            searchAllow(CalendarEvent::class, null)

            LaunchedEffect(id) {
                progressChange(CalDavCalendarWorker.NAME)
            }
        }

        composable(
            route = "${Screen.ContactScreen.id}?id={id}",
            arguments = listOf(
                navArgument("id") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { stack ->
            val id = stack.arguments?.getInt("id", -1) ?: -1

            ContactScreen(
                searchId = id.toLong(),
                toAuths = navHostController::toAccounts,
                toPermissions = navHostController::toPermissions,
                toChat = { m -> navHostController.toChat(m) },
                toExport = {navHostController.export("vcf", "contact")},
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onSyncFinished = { action -> onSyncFinish(action) },
                toGroups = navHostController::toGroups
            )
            headerChange(Screen.ContactScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(true)
            searchAllow(Contact::class, null)

            LaunchedEffect(id) {
                progressChange(CarDavWorker.NAME)
            }
        }

        composable(
            route = "${Screen.ToDoScreen.id}?id={id}",
            arguments = listOf(
                navArgument("id") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            ),
            deepLinks = listOf(
                navDeepLink {
                    uriPattern =
                        "${dlBase}${Screen.ToDoScreen.id}/{id}"
                }
            )
        ) { stack ->
            val id = stack.arguments?.getInt("id", -1) ?: -1

            ToDoScreen(
                toAuths = navHostController::toAccounts,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onSyncFinished = { action -> onSyncFinish(action) },
                toGroups = navHostController::toGroups,
                id = id
            )
            headerChange(Screen.ToDoScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(true)
            searchAllow(ToDoItem::class, null)

            LaunchedEffect(id) {
                progressChange(CalDavToDoWorker.NAME)
            }
        }

        composable(
            route = "${Screen.BookmarkScreen.id}?id={id}",
            arguments = listOf(
                navArgument("id") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { stack ->
            val id = stack.arguments?.getInt("id", -1) ?: -1

            BookmarkScreen(
                toAuths = navHostController::toAccounts,
                onBreadCrumbChange = breadCrumbChange,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                id = id
            )
            headerChange(Screen.BookmarkScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
            searchAllow(Bookmark::class, null)
        }

        composable(Screen.RoomScreen.id) {
            RoomScreen(
                onChatScreen = { y -> navHostController.toChat(y) },
                toAuths = navHostController::toAccounts,
                colorBackground = colorBackground,
                colorForeground = colorForeground
            )
            headerChange(Screen.RoomScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
            searchAllow(Room::class, null)
        }
        composable(
            route = "${Screen.ChatScreen.id}/{token}?search={search}",
            arguments = listOf(
                navArgument("token") { type = NavType.StringType },
                navArgument("search") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            ),
            deepLinks = listOf(
                navDeepLink {
                    uriPattern =
                        "${dlBase}chat/{token}?search={search}"
                }
            )
        ) { stack ->
            val y = stack.arguments?.getString("token")!!
            val search = stack.arguments?.getString("search") ?: ""
            ChatScreen(
                token = y,
                search = search,
                colorBackground = colorBackground,
                colorForeground = colorForeground
            )
            headerChange(Screen.ChatScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
            searchAllow(String::class, y)
        }

        composable(Screen.AuthenticationScreen.id) {
            AuthenticationScreen(
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                onSelectedChange = { auth ->
                    updateTheme(auth)
                },
                toAdministration = { id ->
                    navHostController.navigate("${Screen.AdministrationScreen.id}?type=user&id=$id")
                }
            )
            headerChange(Screen.AuthenticationScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
            searchAllow(null, null)
        }

        composable(Screen.SettingsScreen.id) {
            SettingsScreen(
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
            headerChange(Screen.SettingsScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
            searchAllow(null, null)
        }

        composable(
            route = "${Screen.ExportScreen.id}?extension={extension}&type={type}",
            arguments = listOf(
                navArgument("extension") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("type") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { stack ->
            val extension = stack.arguments?.getString("extension")
            val type = stack.arguments?.getString("type")


            ExportScreen(
                colorForeground = colorForeground,
                colorBackground = colorBackground,
                extension = extension,
                type = type
            )
            headerChange(Screen.ExportScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
            searchAllow(null, null)
        }

        composable(
            route = "${Screen.AdministrationScreen.id}?type={type}&id={id}",
            arguments = listOf(
                navArgument("type") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("id") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { stack ->
            val type = stack.arguments?.getString("type") ?: ""
            val id = stack.arguments?.getString("id") ?: ""

            AdministrationScreen(
                colorForeground = colorForeground,
                colorBackground = colorBackground,
                type = type,
                id = id
            )
            headerChange(Screen.AdministrationScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
            searchAllow(null, null)
        }

        composable(Screen.PermissionScreen.id) {
            PermissionScreen(
                onBack = navHostController::toNotifications
            )
            headerChange(Screen.PermissionScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
            searchAllow(null, null)
        }

        composable(Screen.LogScreen.id) {
            LogScreen(
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
            headerChange(Screen.LogScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
            searchAllow(null, null)
        }

        composable(Screen.TasksScreen.id) {
            WorkerScreen(
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
            headerChange(Screen.TasksScreen.title)
            breadCrumbChange("")
            refreshVisibleChange(false)
            searchAllow(null, null)
        }

        composable(Screen.GroupScreen.id) {
            GroupScreen(
                colorBackground = colorBackground,
                colorForeground = colorForeground,
            )
            breadCrumbChange("")
            headerChange(Screen.GroupScreen.title)
            refreshVisibleChange(false)
            searchAllow(null, null)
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

fun NavHostController.export(extension: String, type: String) {
    this.navigate("${Screen.ExportScreen.id}?extension=$extension&type=$type")
}

fun NavHostController.toNotifications() {
    this.navigate(Screen.NotificationScreen.id)
}

fun NavHostController.toChat(id: String) {
    this.navigate("${Screen.ChatScreen.id}/$id")
}