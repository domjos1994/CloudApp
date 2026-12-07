/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar

import android.content.Context
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.features.calendar.model.Recurrence
import de.domjos.cloudapp2.features.calendar.model.RecurrenceType
import kotlinx.serialization.json.Json
import java.util.Calendar
import java.util.Locale
import kotlin.collections.first
import kotlin.collections.isNotEmpty
import kotlin.collections.joinToString
import kotlin.collections.orEmpty


fun getMonthName(index: Int): String {
    val locale = Locale.getDefault()
    val style = Calendar.SHORT
    val cal = Calendar.getInstance(locale).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.MONTH, index)
    }
    return cal.getDisplayName(Calendar.MONTH, style, locale).orEmpty()
}

fun getDayList(): Map<String, String> {
    return mapOf(
        "MO" to getFullName(Calendar.MONDAY),
        "TU" to getFullName(Calendar.TUESDAY),
        "WE" to getFullName(Calendar.WEDNESDAY),
        "TH" to getFullName(Calendar.THURSDAY),
        "FR" to getFullName(Calendar.FRIDAY),
        "SA" to getFullName(Calendar.SATURDAY),
        "SU" to getFullName(Calendar.SUNDAY)
    )
}

private fun getFullName(constants: Int): String {
    val locale = Locale.getDefault()
    val calendar = Calendar.getInstance(locale)
    calendar.set(Calendar.DAY_OF_WEEK, constants)
    return calendar.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, locale) ?: ""
}

fun toLabel(s: String, c: Context): String {
    val json = Json { ignoreUnknownKeys = true }
    val r = if(s.isNotEmpty()) json.decodeFromString<Recurrence>(s) else Recurrence(RecurrenceType.NEVER)
    val type = when(r.type) {
        RecurrenceType.NEVER -> c.getString(R.string.calendar_recurrence_never)
        RecurrenceType.DAILY -> "${c.getString(R.string.calendar_recurrence_type)}: ${c.getString(R.string.calendar_recurrence_type_daily)}, ${
            c.getString(
                R.string.calendar_recurrence_repeat
            )
        }: ${r.interval}"
        RecurrenceType.WEEKLY -> "${c.getString(R.string.calendar_recurrence_type)}: ${c.getString(R.string.calendar_recurrence_type_weekly)}, ${
            c.getString(
                R.string.calendar_recurrence_repeat
            )
        }: ${r.interval}"
        RecurrenceType.MONTHLY -> "${c.getString(R.string.calendar_recurrence_type)}: ${c.getString(R.string.calendar_recurrence_type_monthly)}, ${
            c.getString(
                R.string.calendar_recurrence_repeat
            )
        }: ${r.interval}"
        RecurrenceType.YEARLY -> "${c.getString(R.string.calendar_recurrence_type)}: ${c.getString(R.string.calendar_recurrence_type_yearly)}, ${
            c.getString(
                R.string.calendar_recurrence_repeat
            )
        }: ${r.interval}"
    }

    val mp = getDayList()

    val months = if(r.type == RecurrenceType.YEARLY && r.byMonth.orEmpty().isNotEmpty()) {
        ", ${c.getString(R.string.calendar_recurrence_at)}: ${
            r.byMonth.orEmpty().joinToString(", ") { getMonthName(it) }
        }"
    } else { "" }

    val days = if(r.type == RecurrenceType.WEEKLY && r.byDay.orEmpty().isNotEmpty()) {
        ", ${c.getString(R.string.calendar_recurrence_at)}: ${r.byDay.orEmpty().joinToString(", ") { mp[it] ?: "" }}"
    } else if(r.type == RecurrenceType.MONTHLY || r.type == RecurrenceType.YEARLY) {
        if(r.byDay.orEmpty().isNotEmpty() && r.bySetPos.orEmpty().isNotEmpty()) {
            ", ${c.getString(R.string.calendar_recurrence_at)}: ${r.bySetPos.orEmpty().first()}. ${mp[r.byDay.orEmpty().first()]}"
        } else if(r.byMonthDay.orEmpty().isNotEmpty()) {
            ", ${c.getString(R.string.calendar_recurrence_at)}: ${r.byMonthDay.orEmpty().joinToString(". ,")}"
        } else {
            ""
        }
    } else {
        ""
    }

    return type + months + days
}