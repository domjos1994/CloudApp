/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.repositories

import android.accounts.Account
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.provider.CalendarContract
import androidx.core.database.getDoubleOrNull
import androidx.core.database.getFloatOrNull
import androidx.core.database.getIntOrNull
import androidx.core.database.getLongOrNull
import androidx.core.database.getStringOrNull
import de.domjos.cloudapp2.core.data.repository.Type
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import kotlinx.coroutines.flow.firstOrNull
import java.util.Date
import javax.inject.Inject

class LocalCalendarRepository@Inject constructor(
    private val context: Context,
    private val authenticationDAO: AuthenticationDAO,
    private val groupDAO: GroupDAO
) {
    val groups = mutableListOf<Group>()

    suspend fun sync() {
        authenticationDAO.getAll().firstOrNull()?.forEach { auth ->
            val account = LocalAccountRepository.getAccount(auth.id, context) ?: return@forEach

            val dbGroups = groupDAO.getGroups(auth.id, Type.Calendar.name)
            val localCalendars = this.getCalendarsFromAccount(account)

            dbGroups.forEach { group ->
                this.insertOrUpdateCalendar(group, account)
            }

            localCalendars.forEach { localCalendar ->
                val find = dbGroups.find { localCalendar.id == it.id }
                if(find == null) {
                    this.deleteCalendar(localCalendar, account)
                }
            }
        }
    }

    private fun getId(group: Group, account: Account): Long {
        var cId = 0L
        val uriBuilder = CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, account.name)
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, account.type)

        val id = CalendarContract.Calendars._ID

        context.contentResolver.query(
            uriBuilder.build(), arrayOf(id),
            "${CalendarContract.Calendars.CAL_SYNC1}=?",
            arrayOf(group.id.toString()),
            null
        )?.use { cursor ->
            val cIndex = cursor.getColumnIndex(id)
            while (cursor.moveToNext()) {
                cId = cursor.getLong(cIndex)
            }
        }
        return cId
    }

    private fun getCalendarsFromAccount(account: Account): List<Group> {
        val groups = mutableListOf<Group>()
        val uriBuilder = CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, account.name)
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, account.type)

        val name = CalendarContract.Calendars.NAME
        val label = CalendarContract.Calendars.CALENDAR_DISPLAY_NAME
        val sync1 = CalendarContract.Calendars.CAL_SYNC1

        context.contentResolver.query(
            uriBuilder.build(),
            arrayOf(name, sync1, label),
            null,
            null
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(name)
            val labelIndex = cursor.getColumnIndex(label)
            val sync1Index = cursor.getColumnIndex(sync1)

            while(cursor.moveToNext()) {
                val groupId = cursor.getLong(sync1Index)
                val groupName = cursor.getString(nameIndex)
                val groupLabel = cursor.getString(labelIndex)

                groups.add(Group(groupId, groupName, groupLabel))
            }
        }

        this.groups.clear()
        this.groups.addAll(groups)
        return groups
    }

    private fun insertOrUpdateCalendar(group: Group, account: Account) {
        val uriBuilder = CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, account.name)
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, account.type)

        val name = CalendarContract.Calendars.NAME
        val sync1 = CalendarContract.Calendars.CAL_SYNC1

        var exists = false
        context.contentResolver.query(uriBuilder.build(), arrayOf(name, sync1), "$sync1=?", arrayOf(group.id.toString()), null)?.use { cursor ->
            while (cursor.moveToNext()) {
                exists = true
            }
        }

        val values = ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, account.name)
            put(CalendarContract.Calendars.ACCOUNT_TYPE, account.type)
            put(CalendarContract.Calendars.NAME, group.name)
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, group.label)
            put(CalendarContract.Calendars.CALENDAR_COLOR, group.color)
            put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
            put(CalendarContract.Calendars.OWNER_ACCOUNT, account.name)
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, java.util.TimeZone.getDefault().id)
            put(CalendarContract.Calendars.CAL_SYNC1, group.id)
        }

        if(exists) {
            context.contentResolver.update(
                uriBuilder.build(),
                values,
                "$sync1=?",
                arrayOf(group.id.toString())
            )
        } else {
            context.contentResolver.insert(
                uriBuilder.build(),
                values
            )
        }
    }

    private fun deleteCalendar(group: Group, account: Account) {
        val uriBuilder = CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, account.name)
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, account.type)

        context.contentResolver.delete(
            uriBuilder.build(), "${CalendarContract.Calendars.CAL_SYNC1}=?", arrayOf(group.id.toString())
        )
    }

    private fun getCalendarEvents(account: Account, group: Group): List<CalendarEvent> {
        val events = mutableListOf<CalendarEvent>()

        val uriBuilder = CalendarContract.Events.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.Events.ACCOUNT_NAME, account.name)
            .appendQueryParameter(CalendarContract.Events.ACCOUNT_TYPE, account.type)

        val uri = uriBuilder.build()
        val where = "${CalendarContract.Events.CALENDAR_ID}=?"
        val args = arrayOf(group.id.toString())

        val columns = arrayOf(
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.STATUS,
            CalendarContract.Events.RRULE,
            CalendarContract.Events.EXDATE,
            CalendarContract.Events.ORIGINAL_ID,
            CalendarContract.Events.LAST_SYNCED,
            CalendarContract.Events.ORIGINAL_SYNC_ID
        )

        context.contentResolver.query(
            uri, columns, where, args, null
        )?.use { cursor ->

            while (cursor.moveToNext()) {
                val c = CalendarEvent(
                    id = 0L,
                    uid = "",
                    sequence = 0,
                    from = Date(getData(CalendarContract.Events.DTSTART, 0L, cursor)),
                    to = Date(getData(CalendarContract.Events.DTEND, 0L, cursor)),
                    title = this.getData(CalendarContract.Events.TITLE, "", cursor),
                    description = this.getData(CalendarContract.Events.DESCRIPTION, "", cursor),
                    confirmation = this.getData(CalendarContract.Events.STATUS, "", cursor),
                    location = this.getData(CalendarContract.Events.EVENT_LOCATION, "", cursor),
                    recurrence = this.getData(CalendarContract.Events.RRULE, "", cursor),
                    exclusions = this.getData(CalendarContract.Events.EXDATE, "", cursor),
                )
            }
        }

        return events
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> getData(name: String, default: T, cursor: Cursor): T {
        val index = cursor.getColumnIndex(name)
        if(index != -1) {
            return (when(default) {
                is Long -> cursor.getLongOrNull(index)
                is Int -> cursor.getIntOrNull(index)
                is Float -> cursor.getFloatOrNull(index)
                is Double -> cursor.getDoubleOrNull(index)
                else -> cursor.getStringOrNull(index)
            } ?: default) as T
        }
        return default
    }
}