/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.notification.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import java.util.Date

data class NotificationItem(
    val type: Type,
    val notification: Notification? = null,
    val date: Date = Date(),
    val title: String = "",
    val description: String = "",
    val icon: ImageVector?,
    val imageBitmap: ImageBitmap?,
    val img: @Composable (Color) -> Unit = {},
    val route: String = ""
) {

    enum class Type {
        App,
        NOTIFICATION,
        ACTIVITY
    }
}