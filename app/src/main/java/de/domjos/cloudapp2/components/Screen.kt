/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBox
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.R as AppR

sealed class Screen(
    val id: String,
    val title: Int,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null,
    val selectedPainter: Int? = null,
    val unselectedPainter: Int? = null,
    val badgeAmount: Int? = null,
    val header: Int? = null,
    var visibleInFooter: Boolean
) {

    object NotificationScreen : Screen(
        id = NOTIFICATIONS,
        title = R.string.notifications,
        selectedIcon = Icons.Filled.Notifications,
        unselectedIcon = Icons.Outlined.Notifications,
        visibleInFooter = true
    )

    object DataScreen : Screen(
        id = DATA,
        title = R.string.data,
        selectedIcon = Icons.AutoMirrored.Filled.List,
        unselectedIcon = Icons.AutoMirrored.Outlined.List,
        visibleInFooter = true
    )

    object NoteScreen : Screen(
        id = NOTES,
        title = R.string.notes,
        selectedIcon = Icons.Filled.Create,
        unselectedIcon = Icons.Outlined.Create,
        visibleInFooter = true
    )

    object CalendarScreen : Screen(
        id = CALENDARS,
        title = R.string.calendars,
        selectedIcon = Icons.Filled.DateRange,
        unselectedIcon = Icons.Outlined.DateRange,
        visibleInFooter = true
    )

    object ContactScreen : Screen(
        id = CONTACTS,
        title = R.string.contacts,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        visibleInFooter = true
    )

    object ToDoScreen : Screen(
        id = TODOS,
        title = R.string.todos,
        selectedIcon = Icons.Filled.Check,
        unselectedIcon = Icons.Outlined.Check,
        header = R.string.todos,
        visibleInFooter = true
    )

    object BookmarkScreen : Screen(
        id = BOOKMARKS,
        title = R.string.bookmarks,
        selectedPainter = AppR.drawable.baseline_bookmark_24,
        unselectedPainter = AppR.drawable.outline_bookmark_24,
        header = R.string.bookmarks,
        visibleInFooter = true
    )

    object RoomScreen : Screen(
        id = ROOMS,
        title = R.string.chats_room,
        selectedPainter = AppR.drawable.baseline_message_24,
        unselectedPainter = AppR.drawable.outline_chat_24,
        header = R.string.chats,
        visibleInFooter = true
    )

    object ChatScreen : Screen(
        id = CHATS,
        title = R.string.chats,
        selectedPainter = AppR.drawable.baseline_message_24,
        unselectedPainter = AppR.drawable.outline_chat_24,
        header = R.string.chats,
        visibleInFooter = false
    )

    object AuthenticationScreen : Screen(
        id = AUTHENTICATIONS,
        title = R.string.login_authentications,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        visibleInFooter = false
    )

    object SettingsScreen : Screen(
        id = SETTINGS,
        title = R.string.settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        visibleInFooter = false
    )

    object LogScreen : Screen(
        id = LOGS,
        title = AppR.string.log,
        selectedPainter = AppR.drawable.baseline_sync_24,
        unselectedPainter = AppR.drawable.baseline_sync_24,
        visibleInFooter = false
    )

    object ExportScreen : Screen(
        id = EXPORT,
        title = R.string.export,
        selectedPainter = AppR.drawable.baseline_import_export_24,
        unselectedPainter = AppR.drawable.baseline_import_export_24,
        visibleInFooter = false
    )

    object TasksScreen : Screen(
        id = TASKS,
        title = R.string.services,
        selectedPainter = AppR.drawable.baseline_electrical_services_24,
        unselectedPainter = AppR.drawable.baseline_electrical_services_24,
        visibleInFooter = false
    )

    object PermissionScreen : Screen(
        id = PERMISSIONS,
        title = R.string.permissions,
        selectedPainter = AppR.drawable.baseline_perm_device_information_24,
        unselectedPainter = AppR.drawable.baseline_perm_device_information_24,
        visibleInFooter = false
    )

    object GroupScreen : Screen(
        id = GROUPS,
        title = R.string.chats_rooms_groups,
        selectedIcon = Icons.AutoMirrored.Filled.List,
        unselectedIcon = Icons.AutoMirrored.Outlined.List,
        visibleInFooter = false
    )

    object AdministrationScreen : Screen(
        id = ADMINISTRATION,
        title = R.string.administration,
        selectedIcon = Icons.Filled.AccountBox,
        unselectedIcon = Icons.Outlined.AccountBox,
        visibleInFooter = false
    )

    companion object {
        const val NOTIFICATIONS = "notifications"
        const val DATA = "data"
        const val NOTES = "notes"
        const val CALENDARS = "calendar"
        const val CONTACTS = "contacts"
        const val TODOS = "tasks"
        const val BOOKMARKS = "bookmarks"
        const val ROOMS = "spreed"
        const val CHATS = "chats"
        const val AUTHENTICATIONS = "authentications"
        const val SETTINGS = "settings"
        const val EXPORT = "export"
        const val LOGS = "logs"
        const val TASKS = "services"
        const val PERMISSIONS = "permissions"
        const val GROUPS = "groups"
        const val ADMINISTRATION = "administration"

        val screens = listOf(
            NotificationScreen,
            DataScreen,
            NoteScreen,
            CalendarScreen,
            ContactScreen,
            ToDoScreen,
            BookmarkScreen,
            RoomScreen,
            ChatScreen,
            AuthenticationScreen,
            SettingsScreen,
            PermissionScreen,
            ExportScreen,
            LogScreen,
            TasksScreen,
            GroupScreen
        )

        fun visible(screen: Screen, visibility: Map<String, Boolean>): Boolean {
            return if(visibility.containsKey(screen.id)) {
                visibility[screen.id] == true
            } else {
                false
            }
        }
    }
}