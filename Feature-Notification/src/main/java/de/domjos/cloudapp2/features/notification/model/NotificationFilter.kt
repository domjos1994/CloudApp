/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.notification.model

import android.content.Context
import de.domjos.cloudapp2.core.ui.R

enum class NotificationFilter {
    ALL,
    APP,
    NOTIFICATIONS,
    ACTIVITIES;

    companion object {
        fun fromLocale(context: Context, key: String): NotificationFilter {
            return when(key) {
                context.getString(R.string.notification_notifications) -> NOTIFICATIONS
                context.getString(R.string.notification_activities) -> ACTIVITIES
                context.getString(R.string.notification_app) -> APP
                else -> ALL
            }
        }
    }
}