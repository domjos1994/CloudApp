/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar.model

import android.content.Context
import de.domjos.cloudapp2.core.ui.R

enum class RecurrenceType {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
    NEVER;

    fun toLocaleString(context: Context): String {
        return when(this) {
            NEVER -> context.getString(R.string.calendar_recurrence_type_never)
            YEARLY -> context.getString(R.string.calendar_recurrence_type_yearly)
            MONTHLY -> context.getString(R.string.calendar_recurrence_type_monthly)
            WEEKLY -> context.getString(R.string.calendar_recurrence_type_weekly)
            else -> context.getString(R.string.calendar_recurrence_type_daily)
        }
    }
}