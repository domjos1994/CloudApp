/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.notification.screens

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import coil.size.Scale
import de.domjos.cloudapp2.core.ui.views.CANoAuthenticationItem
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CAFilterElement
import de.domjos.cloudapp2.core.ui.model.CAListItem
import de.domjos.cloudapp2.core.ui.components.CAListView
import de.domjos.cloudapp2.core.ui.extensions.frontend
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.model.CAActionItem
import de.domjos.cloudapp2.core.ui.model.CAListViewConfig
import de.domjos.cloudapp2.features.notification.model.NotificationFilter
import de.domjos.cloudapp2.features.notification.model.NotificationItem
import java.util.UUID

@Composable
fun NotificationScreen(
    viewModel: NotificationViewModel = hiltViewModel(),
    onSyncFinished: (() -> Unit) -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    searchId: Long,
    toAuths: () -> Unit,
    onChatScreen: (String) -> Unit,
    toRoute: (String) -> Unit
) {

    val appNotifications by viewModel.appNotifications.collectAsStateWithLifecycle()
    val serverNotifications by viewModel.serverNotifications.collectAsStateWithLifecycle()
    val serverActivities by viewModel.serverActivities.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()

    ConnectivityViewModel.Init(viewModel)

    LaunchedEffect(Unit) {
        onSyncFinished {
            viewModel.reload()
        }
    }

    NotificationScreen(
        searchId = searchId,
        appNotifications = appNotifications,
        serverNotifications = serverNotifications,
        serverActivities = serverActivities,
        notificationFilter = filter,
        loading = loading,
        onUpdate = { filter ->
            viewModel.updateSettings(filter)
            viewModel.reload()
        },
        onIconLoad = { element: Notification -> viewModel.getFullIconLink(element) },
        hasAuthentications = viewModel.hasAuthentications(),
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        toAuths = toAuths,
        onChatScreen = onChatScreen,
        toRoute = toRoute
    )
}

@Composable
fun NotificationScreen(
    searchId: Long,
    appNotifications: List<NotificationItem>,
    serverNotifications: List<NotificationItem>,
    serverActivities: List<NotificationItem>,
    notificationFilter: NotificationFilter,
    loading: Boolean,
    onUpdate: (NotificationFilter) -> Unit,
    onIconLoad: (Notification) -> String,
    hasAuthentications: Boolean,
    colorBackground: Color,
    colorForeground: Color,
    toAuths: () -> Unit,
    onChatScreen: (String) -> Unit,
    toRoute: (String) -> Unit
) {
    Column(modifier = Modifier
        .fillMaxSize()) {

        var items by remember { mutableStateOf(listOf<CAListItem>()) }
        val context = LocalContext.current
        val eye = painterResource(R.drawable.ic_eye)
        val chatIcon = painterResource(R.drawable.baseline_chat_24)
        val uriHandler = LocalUriHandler.current

        val resApp = stringResource(R.string.notification_app)
        val resNotifications = stringResource(R.string.notification_notifications)
        val resActivities = stringResource(R.string.notification_activities)

        val appItems = appNotifications.map {
            convertNotificationToListItem(
                notification = it,
                onIconLoad = onIconLoad,
                context = context,
                colorForeground = colorForeground,
                uriHandler = uriHandler,
                onChatScreen = onChatScreen,
                eye = eye,
                chatIcon = chatIcon,
                toRoute = toRoute
            )
        }.toMutableList().filter {
            searchId == -1L || "$searchId" == it.id
        }
        val serverItems = serverNotifications.map {
            convertNotificationToListItem(
                notification = it,
                onIconLoad = onIconLoad,
                context = context,
                colorForeground = colorForeground,
                uriHandler = uriHandler,
                onChatScreen = onChatScreen,
                eye = eye,
                chatIcon = chatIcon,
                toRoute = toRoute
            )
        }.filter {
            searchId == -1L || "$searchId" == it.id
        }
        val serverActivityItems = serverActivities.map {
            convertNotificationToListItem(
                notification = it,
                onIconLoad = onIconLoad,
                context = context,
                colorForeground = colorForeground,
                uriHandler = uriHandler,
                onChatScreen = onChatScreen,
                eye = eye,
                chatIcon = chatIcon,
                toRoute = toRoute
            )
        }.filter {
            searchId == -1L || "$searchId" == it.id
        }

        LaunchedEffect(notificationFilter, appNotifications, serverNotifications) {
            items = when(notificationFilter) {
                NotificationFilter.ALL -> (appItems + serverItems + serverActivityItems).toMutableList()
                NotificationFilter.APP -> appItems
                NotificationFilter.NOTIFICATIONS -> serverItems
                NotificationFilter.ACTIVITIES -> serverActivityItems
            }
        }

        Row {
            Column {
                if(hasAuthentications) {
                    key(items) {
                        CAListView(
                            items = items,
                            loading = loading,
                            onLoadList = {},
                            detailsPane = null,
                            onLoadDetails = {
                                if (appNotifications.find { i -> i.notification?.notificationId.toString() == it.id } != null) {
                                    appNotifications.find { i -> i.notification?.notificationId.toString() == it.id }!!
                                } else {
                                    serverNotifications.find { i -> i.notification?.notificationId.toString() == it.id }!!
                                }
                            },
                            colorBackground = colorBackground,
                            colorForeground = colorForeground,
                            filters = mapOf(
                                "app" to { isFilterActive, onUpdateFilter ->
                                    CAFilterElement(
                                        selectedFilter = when (notificationFilter) {
                                            NotificationFilter.APP -> {
                                                resApp
                                            }

                                            else -> ""
                                        },
                                        count = appNotifications.count(),
                                        title = resApp,
                                        colorForeground = colorForeground,
                                        updateFilter = {
                                            onUpdateFilter(it)
                                            onUpdate(
                                                NotificationFilter.fromLocale(
                                                    context = context,
                                                    key = it.ifEmpty {
                                                        NotificationFilter.ALL.name
                                                    }
                                                )
                                            )

                                        },
                                        isFiltered = isFilterActive
                                    )
                                },
                                "notifications" to { isFilterActive, onUpdateFilter ->
                                    CAFilterElement(
                                        selectedFilter = when (notificationFilter) {
                                            NotificationFilter.NOTIFICATIONS -> {
                                                resNotifications
                                            }

                                            else -> ""
                                        },
                                        count = serverNotifications.count(),
                                        title = resNotifications,
                                        colorForeground = colorForeground,
                                        updateFilter = {
                                            onUpdateFilter(it)
                                            onUpdate(
                                                NotificationFilter.fromLocale(
                                                    context = context,
                                                    key = it.ifEmpty {
                                                        NotificationFilter.ALL.name
                                                    }
                                                )
                                            )
                                        },
                                        isFiltered = isFilterActive
                                    )
                                },
                                "activities" to { isFilterActive, onUpdateFilter ->
                                    CAFilterElement(
                                        selectedFilter = when (notificationFilter) {
                                           NotificationFilter.ACTIVITIES -> {
                                                resActivities
                                            }

                                            else -> ""
                                        },
                                        count = serverActivities.count(),
                                        title = resActivities,
                                        colorForeground = colorForeground,
                                        updateFilter = {
                                            onUpdateFilter(it)
                                            onUpdate(
                                                NotificationFilter.fromLocale(
                                                    context = context,
                                                    key = it.ifEmpty {
                                                        NotificationFilter.ALL.name
                                                    }
                                                )
                                            )
                                        },
                                        isFiltered = isFilterActive
                                    )
                                }
                            ),
                            initialFilter = if (notificationFilter == NotificationFilter.ALL) "" else notificationFilter.name,
                            config = CAListViewConfig(customFilter = true)
                        )
                    }
                } else {
                    CANoAuthenticationItem(colorForeground, colorBackground, toAuths)
                }
            }
        }

    }
}

@Composable
fun convertNotificationToListItem(
    notification: NotificationItem,
    onIconLoad: (Notification) -> String,
    context: Context,
    colorForeground: Color,
    uriHandler: UriHandler,
    onChatScreen: (String) -> Unit,
    eye: Painter,
    chatIcon: Painter,
    toRoute: (String) -> Unit
): CAListItem {
    val show = context.getString(R.string.sys_list_show)
    val chat = context.getString(R.string.notification_chat)

    val element = CAListItem(
        id = "${notification.notification?.id ?: UUID.randomUUID().toString()}",
        title = notification.title.ifEmpty { notification.notification?.subject ?: "" },
        description = notification.description.ifEmpty {
            val dt = notification.date
            dt.frontend(context, false)
        },
        icon = notification.icon,
        image = notification.imageBitmap,
        composeIcon = {
            if(notification.notification != null) {
                val icon = onIconLoad(notification.notification)
                if(icon=="") {
                    Image(
                        Icons.Outlined.Notifications,
                        notification.notification.subject,
                        modifier = Modifier
                            .padding(5.dp),
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.tint(colorForeground)
                    )
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .decoderFactory(SvgDecoder.Factory())
                            .data(icon)
                            .scale(Scale.FIT)
                            .build(),
                        notification.notification.subject,
                        modifier = Modifier
                            .padding(5.dp),
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.tint(colorForeground)
                    )
                }
            } else {
                notification.img(colorForeground)
            }
        }
    )
    element.searchableItems.add(notification.notification?.message ?: "")
    if(notification.notification != null) {
        element.id = "${notification.notification.notificationId}"
        notification.notification.actions.forEach { action ->
            val item = CAActionItem(
                name = action.label,
                action = {
                    uriHandler.openUri(action.link)
                    true
                }
            )
            item.isBold = action.primary
            element.actions.add(item)
        }
        if(notification.notification.app == "spreed" && notification.notification.objectType == "chat") {
            element.actions.add(
                CAActionItem(
                    name = chat,
                    default = element.actions.isEmpty(),
                    painter = chatIcon,
                    action = {
                        val id = notification.notification.objectId
                        onChatScreen(if(id.contains("/")) id.split("/")[0] else id)
                        true
                    }
                )
            )
        }
        element.actions.add(
            CAActionItem(
                name = show,
                default = true,
                painter = eye,
                action = {
                    uriHandler.openUri(notification.notification.link)
                    true
                }
            )
        )
    }
    if(notification.route.isNotBlank()) {
        element.actions.add(
            CAActionItem(
                name = context.getString(R.string.services_chat_notification_open),
                painter = painterResource(R.drawable.ic_eye),
                action = {
                    toRoute(notification.route)
                    true
                },
                default = element.actions.isEmpty()
            )
        )
    }

    return element
}

@Preview(showBackground = true)
@Composable
fun NotificationScreenPreview() {
    NotificationScreen(
        appNotifications = listOf(fake(1), fake(2), fake(3)),
        serverNotifications = listOf(fake(1), fake(2), fake(3)),
        serverActivities = listOf(fake(1), fake(2), fake(3)),
        notificationFilter = NotificationFilter.ALL,
        loading = false,
        onUpdate = {},
        onIconLoad = { "" },
        hasAuthentications = true,
        colorBackground = Color.Blue,
        colorForeground = Color.White,
        toAuths = {},
        onChatScreen = {},
        searchId = -1,
        toRoute = {}
    )
}

private fun fake(id: Long): NotificationItem {
    return NotificationItem(
        type = NotificationItem.Type.ACTIVITY,
        notification = Notification(
            id, id,
        "contacts",
        "domjos",
        "2024-03-18T08:52+33:00",
        "test $id",
        "$id",
        "Test $id",
        "This is test $id!",
        "https://microsoft.com",
        "/apps/survey_client/img/app-dark.svg",
        true,
            0L
        ),
        icon = null,
        imageBitmap = null
    )
}