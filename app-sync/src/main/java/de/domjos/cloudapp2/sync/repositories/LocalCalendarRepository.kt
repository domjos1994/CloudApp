/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.repositories

import android.Manifest
import android.accounts.Account
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.database.getDoubleOrNull
import androidx.core.database.getFloatOrNull
import androidx.core.database.getIntOrNull
import androidx.core.database.getLongOrNull
import androidx.core.database.getStringOrNull
import androidx.work.Data
import androidx.work.ListenableWorker
import androidx.work.workDataOf
import de.domjos.cloudapp2.core.data.repository.DefaultCalendarRepository
import de.domjos.cloudapp2.core.data.repository.Type
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.sync.R
import de.domjos.cloudapp2.sync.work.LocalCalendarWorker
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import kotlin.math.abs


/**
 * Repository to Sync local Calendars with App-Calendars
 *
 * @param context the Android-Context
 * @param authenticationDAO the dao for Accounts
 * @param groupDAO the GroupDao
 * @param calendarEventDAO the CalendarEvent-Dao
 */
class LocalCalendarRepository @Inject constructor(
    private val context: Context,
    private val authenticationDAO: AuthenticationDAO,
    private val groupDAO: GroupDAO,
    private val calendarEventDAO: CalendarEventDAO
) {
    private lateinit var onProgress: suspend (Data) -> Unit
    private var progress: Int = 0


    /**
     * Sync App-Events with Local Calendar
     */
    suspend fun sync(onProgress: suspend (Data) -> Unit): ListenableWorker.Result {
        try {
            this.onProgress = onProgress

            this.progress = 0
            printMessage(context.getString(R.string.calendar_message_start))

            printMessage(context.getString(R.string.calendar_message_permission))
            if(ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_DENIED)
                return ListenableWorker.Result.failure()

            printMessage(context.getString(R.string.calendar_message_accounts))
            authenticationDAO.getAll().firstOrNull()?.forEach { auth ->

                var account = LocalAccountRepository.getAccount(auth.id, context)
                if(account == null) {
                    val item = LocalAccountRepository(context, authenticationDAO)
                    item.insertLocalAccount(auth)
                    account = LocalAccountRepository.getAccount(auth.id, context) ?: return@forEach
                }
                printMessage(context.getString(R.string.calendar_message_account_load, account.name))

                printMessage(context.getString(R.string.calendar_message_account_create))
                val dbGroups = groupDAO.getGroups(auth.id, Type.Calendar.name)
                var localCalendars = this.getCalendarsFromAccount(account)

                dbGroups.forEach { group ->

                    printMessage(context.getString(R.string.calendar_message_account_update, group.name))
                    this.insertOrUpdateCalendar(group, account)
                }

                localCalendars.forEach { localCalendar ->
                    val find = dbGroups.find { localCalendar.id == it.id }
                    if(find == null) {

                        printMessage(context.getString(R.string.calendar_message_account_delete, localCalendar.name))
                        this.deleteCalendar(localCalendar, account)
                    }
                }

                printMessage(context.getString(R.string.calendar_message_account_refresh))
                localCalendars = this.getCalendarsFromAccount(account)


                localCalendars.forEach { localCalendar ->
                    printMessage(context.getString(R.string.calendar_message_contact_sync, localCalendar.name))

                    val events = this.getAppCalendarEvents(localCalendar, auth)
                    events.forEach { event ->

                        val root = if(event.recurrenceId != null) {
                            events.find { it.recurrenceId == null && it.recurrence.isNotBlank() && it.uid == event.uid }
                        } else { null }

                        this.insertOrUpdateLocalCalendarEvents(event, root, localCalendar, auth)
                        printMessage(context.getString(R.string.calendar_message_contact_update, event.title))
                    }

                    val localEvents = this.getLocalCalendarEvents(localCalendar, auth)
                    localEvents
                        .filter { !events.map { i -> i.id }.contains(it.id) }
                        .forEach { e ->
                            printMessage(context.getString(R.string.calendar_message_contact_delete, e.title))
                            this.deleteLocalCalendarEvents(e, localCalendar, auth)
                        }
                }
            }
            printMessage(context.getString(R.string.calendar_message_finish))
            return ListenableWorker.Result.success()
        } catch (ex: Exception) {
            printMessage(ex)
            return ListenableWorker.Result.failure()
        }
    }

    /**
     * Get the ID of the Calendar by Account and Group
     *
     * @param account the Account
     * @param group the Group
     *
     * @return id of local Calendar
     */
    private suspend fun getId(group: Group, account: Account): Long {
        var cId = 0L

        try {

            val id = CalendarContract.Calendars._ID

            // prepare data
            val uri = this.createCalendarUri(account).build()
            val selection = arrayOf(id)
            val where = "${CalendarContract.Calendars.CAL_SYNC1}=?"
            val args = arrayOf(group.id.toString())

            // execute query
            context.contentResolver.query(uri, selection, where, args, null)?.use { cursor ->
                val cIndex = cursor.getColumnIndex(id)
                while (cursor.moveToNext()) {
                    cId = cursor.getLong(cIndex)
                }
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }

        return cId
    }

    /**
     * Get Local Calendars from Account
     *
     * @param account the Account
     *
     * @return List of Calendars (Groups)
     */
    private suspend fun getCalendarsFromAccount(account: Account): List<Group> {
        val groups = mutableListOf<Group>()

        try {

            // columns
            val name = CalendarContract.Calendars.NAME
            val label = CalendarContract.Calendars.CALENDAR_DISPLAY_NAME
            val sync1 = CalendarContract.Calendars.CAL_SYNC1

            // prepare query
            val uri = this.createCalendarUri(account).build()
            val selection = arrayOf(name, sync1, label)

            // execute Query
            context.contentResolver.query(uri, selection, null, null)?.use { cursor ->

                while(cursor.moveToNext()) {
                    val groupId = this.getData(sync1, 0L, cursor)
                    val groupName = this.getData(name, "", cursor)
                    val groupLabel = this.getData(label, "", cursor)

                    groups.add(Group(groupId, groupName, groupLabel))
                }
            }

        } catch (ex: Exception) {
            printMessage(ex)
        }

        return groups
    }

    /**
     * Insert or update a Calendar
     *
     * @param group the Group (calendar)
     * @param account the Account
     */
    private suspend fun insertOrUpdateCalendar(group: Group, account: Account) {

        try {

            val name = CalendarContract.Calendars.NAME
            val sync1 = CalendarContract.Calendars.CAL_SYNC1

            // prepare query
            val uri = this.createCalendarUri(account).build()
            val selection = arrayOf(name, sync1)
            val where = "$sync1=?"
            val args = arrayOf(group.id.toString())

            // checks if dataset exists
            var exists = false
            context.contentResolver.query(uri, selection, where, args, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    exists = true
                }
            }

            // set data
            val values = ContentValues().apply {
                put(CalendarContract.Calendars.ACCOUNT_NAME, account.name)
                put(CalendarContract.Calendars.ACCOUNT_TYPE, account.type)
                put(CalendarContract.Calendars.NAME, group.name)
                put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, group.label)
                put(CalendarContract.Calendars.CALENDAR_COLOR, group.color.replace("#", "0xFF"))
                put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_READ)
                put(CalendarContract.Calendars.OWNER_ACCOUNT, account.name)
                put(CalendarContract.Calendars.VISIBLE, 1)
                put(CalendarContract.Calendars.SYNC_EVENTS, 1)
                put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, TimeZone.getDefault().id)
                put(CalendarContract.Calendars.CAL_SYNC1, group.id)
            }

            // execute query
            if(exists) {
                context.contentResolver.update(uri, values, where, args)
            } else {
                context.contentResolver.insert(uri, values)
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Delete a local calendar
     *
     * @param group the group (calendar)
     * @param account the Account
     */
    private suspend fun deleteCalendar(group: Group, account: Account) {

        try {

            // prepare data
            val uri = this.createCalendarUri(account).build()
            val where = "${CalendarContract.Calendars.CAL_SYNC1}=?"
            val args = arrayOf(group.id.toString())

            // execute query
            context.contentResolver.delete(uri, where, args)
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Get the Local Calendar-Events
     *
     * @param group the Group (Calendar)
     * @param authentication the Authentication (account)
     *
     * @return  list of Local-Events
     */
    private suspend fun getLocalCalendarEvents(group: Group, authentication: Authentication): List<CalendarEvent> {
        val events = mutableListOf<CalendarEvent>()

        try {

            // find account by authentication
            val account = LocalAccountRepository.getAccount(authentication.id, context)
            if(account != null) {

                // prepare Queries
                val uriBuilder = this.createCalendarEventUri(account)
                val uri = uriBuilder.build()
                val where = "${CalendarContract.Events.CALENDAR_ID}=?"
                val args = arrayOf(getId(group, account).toString())

                // select all columns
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
                    CalendarContract.Events.ORIGINAL_SYNC_ID,
                    CalendarContract.Events.SYNC_DATA1,
                    CalendarContract.Events.SYNC_DATA2,
                    CalendarContract.Events.SYNC_DATA3,
                    CalendarContract.Events.SYNC_DATA4
                )

                // execute columns
                context.contentResolver.query(
                    uri, columns, where, args, null
                )?.use { cursor ->

                    while (cursor.moveToNext()) {

                        // fill data
                        events.add(
                            CalendarEvent(
                                id = getData(CalendarContract.Events.SYNC_DATA1, 0L, cursor),
                                uid = "",
                                sequence = getData(CalendarContract.Events.SYNC_DATA2, 0, cursor),
                                from = Date(getData(CalendarContract.Events.DTSTART, 0L, cursor)),
                                to = Date(getData(CalendarContract.Events.DTEND, 0L, cursor)),
                                title = this.getData(CalendarContract.Events.TITLE, "", cursor),
                                description = this.getData(CalendarContract.Events.DESCRIPTION, "", cursor),
                                confirmation = this.getData(CalendarContract.Events.STATUS, "", cursor),
                                location = this.getData(CalendarContract.Events.EVENT_LOCATION, "", cursor),
                                recurrence = this.getData(CalendarContract.Events.RRULE, "", cursor),
                                exclusions = this.getData(CalendarContract.Events.EXDATE, "", cursor),
                                recurrenceId = Date(getData(CalendarContract.Events.SYNC_DATA3, 0L, cursor)),
                                lastUpdatedEventPhone = getData(CalendarContract.Events.LAST_SYNCED, 0L, cursor),
                                lastUpdatedEventApp = getData(CalendarContract.Events.SYNC_DATA4, 0L, cursor),
                                groupId = group.id,
                                authId = authentication.id
                            )
                        )
                    }
                }
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }

        return events
    }

    /**
     * Insert or Update a Calendar event
     *
     * @param event the Calendar-Event to update
     * @param root the Root Element, if recurrence-id
     * @param group the Group (Calendar)
     * @param authentication the Authentication (account)
     */
    private suspend fun insertOrUpdateLocalCalendarEvents(event: CalendarEvent, root: CalendarEvent?, group: Group, authentication: Authentication) {
        try {

            // find account by authentication
            val account = LocalAccountRepository.getAccount(authentication.id, context)

            if(account != null) {

                // get the local calendar-id
                val calendarId = getId(group, account)

                // get the local event id from android-database
                val result = this.findLocalEventData(event.id, calendarId, account)
                val id = result[0]
                val ts = result[1]

                // nothing changed
                if(ts >= (event.lastUpdatedEventApp ?: -1) && id != 0L) {
                    return
                }

                // check if the event is a whole-day event
                var isAllDay = isWholeDay(event.from, event.to)
                val isRecurring = event.recurrence.isNotBlank()

                if (!isAllDay) {
                    val localCheck = Calendar.getInstance().apply { time = event.from }
                    if (localCheck.get(Calendar.HOUR_OF_DAY) == 0 && localCheck.get(Calendar.MINUTE) == 0) {
                        isAllDay = true
                    }
                }


                // calculate the event date in millis
                val cStartMillis: Long
                val cEndMillis: Long

                if (isAllDay) {
                    // get parts of the date
                    val localCal = Calendar.getInstance().apply { time = event.from }
                    val year = localCal.get(Calendar.YEAR)
                    val month = localCal.get(Calendar.MONTH)
                    val day = localCal.get(Calendar.DAY_OF_MONTH)

                    // convert it to utc
                    val utcStart = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                        clear()
                        set(year, month, day, 0, 0, 0)
                    }

                    val utcEnd = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                        clear()
                        set(year, month, day, 0, 0, 0)
                        add(Calendar.DAY_OF_MONTH, 1)
                    }

                    cStartMillis = utcStart.timeInMillis
                    cEndMillis = utcEnd.timeInMillis
                } else {

                    // only take the time from event
                    cStartMillis = event.from.time
                    cEndMillis = event.to.time
                }

                val values = ContentValues().apply {
                    put(CalendarContract.Events.TITLE, event.title)
                    put(CalendarContract.Events.DESCRIPTION, event.description)
                    put(CalendarContract.Events.DTSTART, cStartMillis)
                    put(CalendarContract.Events.EVENT_LOCATION, event.location)

                    // set timezone to utc if all-day
                    if (isAllDay) {
                        put(CalendarContract.Events.ALL_DAY, 1)
                        put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
                    } else {
                        put(CalendarContract.Events.ALL_DAY, 0)
                        put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                    }

                    // when event is recurring or whole-day, set duration instead of dt-end
                    if (isRecurring) {
                        val rrule = buildRecurrence(event.recurrence)
                        if (!rrule.isNullOrEmpty()) {
                            put(CalendarContract.Events.RRULE, rrule)
                        }

                        if (isAllDay) {
                            // Berechne Anzahl der Tage für DURATION (z. B. P1D für 1-Tages-Event)
                            val diffMillis = cEndMillis - cStartMillis
                            val days = (diffMillis / (1000 * 60 * 60 * 24)).coerceAtLeast(1)
                            put(CalendarContract.Events.DURATION, "P${days}D")
                        } else {
                            val seconds = ((cEndMillis - cStartMillis) / 1000L).coerceAtLeast(1)
                            put(CalendarContract.Events.DURATION, "PT${seconds}S")
                        }

                        // ZWINGEND: Bei RRULE muss DTEND null sein!
                        putNull(CalendarContract.Events.DTEND)
                    } else {
                        // Einmaliges Event nutzt DTEND
                        put(CalendarContract.Events.DTEND, cEndMillis)
                        putNull(CalendarContract.Events.DURATION)
                        putNull(CalendarContract.Events.RRULE)
                    }

                    // convert confirmation to status
                    when(event.confirmation.trim().lowercase()) {
                        "cancelled" ->  put(CalendarContract.Events.STATUS, 2)
                        "confirmed" -> put(CalendarContract.Events.STATUS, 1)
                        else -> put(CalendarContract.Events.STATUS, 0)
                    }

                    // calculate exclusion
                    if (event.exclusions.isNotBlank()) {
                        val exDates = mutableListOf<String>()

                        // convert input to utc
                        val inputSdf = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.getDefault()).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }

                        // output to utc with Z
                        val outputSdf = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.getDefault()).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }

                        // Die genaue UTC-Uhrzeit des Haupttermins (DTSTART) ermitteln
                        val dtStartUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = cStartMillis
                        }

                        // convert exclusion dates to list
                        event.exclusions.split(",").forEach { exclusion ->
                            try {
                                inputSdf.parse(exclusion.trim())?.let { parsedDate ->
                                    val exCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                        time = parsedDate
                                    }

                                    if (!isAllDay) {
                                        exCal.set(Calendar.HOUR_OF_DAY, dtStartUtc.get(Calendar.HOUR_OF_DAY))
                                        exCal.set(Calendar.MINUTE, dtStartUtc.get(Calendar.MINUTE))
                                        exCal.set(Calendar.SECOND, dtStartUtc.get(Calendar.SECOND))
                                        exCal.set(Calendar.MILLISECOND, 0)
                                    }

                                    exDates.add(outputSdf.format(exCal.time))
                                }
                            } catch (_: Exception) {}
                        }

                        if (exDates.isNotEmpty()) {
                            put(CalendarContract.Events.EXDATE, exDates.joinToString(","))
                        }
                    }

                    // set other params
                    put(CalendarContract.Events.LAST_SYNCED, System.currentTimeMillis())
                    put(CalendarContract.Events.SYNC_DATA1, event.id)
                    put(CalendarContract.Events.SYNC_DATA2, event.sequence)
                    if(event.recurrenceId != null && root != null) {
                        put(CalendarContract.Events.ORIGINAL_SYNC_ID, findLocalEventData(root.id, calendarId, account)[0])
                        put(CalendarContract.Events.ORIGINAL_INSTANCE_TIME, event.recurrenceId?.time)
                        put(CalendarContract.Events.SYNC_DATA3, event.recurrenceId?.time)
                    } else {
                        putNull(CalendarContract.Events.ORIGINAL_SYNC_ID)
                        putNull(CalendarContract.Events.ORIGINAL_INSTANCE_TIME)
                        put(CalendarContract.Events.SYNC_DATA3, event.recurrenceId?.time)
                    }
                    put(CalendarContract.Events.CALENDAR_ID, calendarId)
                    put(CalendarContract.Events.SYNC_DATA4, event.lastUpdatedEventApp ?: -1)
                }

                // update or save
                val uri = this.createCalendarEventUri(account).build()
                if(id != 0L) {
                    printMessage("Event ${event.title} exists, update the data!")
                    context.contentResolver.update(uri, values, "${CalendarContract.Events._ID}=?", arrayOf(id.toString()))
                } else {
                    printMessage("Event ${event.title} doesn't exists, insert the data!")
                    context.contentResolver.insert(uri, values)
                }
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Create the Uri to get data for calendar-events
     * @param account the current Android-App-Account
     * @return the Builder for the uri
     */
    private fun createCalendarEventUri(account: Account): Uri.Builder {
        return CalendarContract.Events.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Events.ACCOUNT_NAME, account.name)
            .appendQueryParameter(CalendarContract.Events.ACCOUNT_TYPE, account.type)
    }

    /**
     * Create the Uri to get data for calendars
     * @param account the current Android-App-Account
     * @return the Builder for the uri
     */
    private fun createCalendarUri(account: Account): Uri.Builder {
        return CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, account.name)
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, account.type)
    }


    /**
     * Find the ID and the Timestamp
     * of the local calendar-Event by the calendar-id, account and the app-event-id
     *
     * @param appEventId ID of the event from app-database
     * @param calendarId ID of the local calendar
     * @param account the current Android-App-Account
     * @return index 0: id, index 1: ts
     */
    private suspend fun findLocalEventData(appEventId: Long, calendarId: Long, account: Account): Array<Long> {
        val result = arrayOf(0L, -1L)

        try {

            // create uri by account
            val uriBuilder = this.createCalendarEventUri(account)

            // prepare query
            val uri = uriBuilder.build()
            val where = "${CalendarContract.Events.CALENDAR_ID}=? AND ${CalendarContract.Events.SYNC_DATA1}=?"
            val args = arrayOf(calendarId.toString(), appEventId.toString())
            val columns = arrayOf(CalendarContract.Events._ID, CalendarContract.Events.SYNC_DATA4)

            // execute it
            context.contentResolver.query(
                uri, columns, where, args, null
            )?.use { cursor ->

                while (cursor.moveToNext()) {
                    result[0] = this.getData(CalendarContract.Events._ID, 0L, cursor)
                    result[1] = this.getData(CalendarContract.Events.SYNC_DATA4, -1L, cursor)
                }
            }
        } catch (ex: Exception) {
            this.printMessage(ex)
        }

        return result
    }

    /**
     * Check if dates are a whole-day-event
     *
     * @param start the Start of the Event
     * @param end the End of the Event
     *
     * @return is whole day
     */
    private suspend fun isWholeDay(start: Date, end: Date): Boolean {

        try {

            // get utc dates
            val cStart = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = start }
            val cEnd = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = end }

            // get parts of it
            val startHour = cStart.get(Calendar.HOUR_OF_DAY)
            val startMinute = cStart.get(Calendar.MINUTE)
            val startSecond = cStart.get(Calendar.SECOND)

            val endHour = cEnd.get(Calendar.HOUR_OF_DAY)
            val endMinute = cEnd.get(Calendar.MINUTE)

            // get hours next to midnight
            val isStartMidnight =
                (startHour == 0 || startHour == 22 || startHour == 23 || startHour == 1 || startHour == 2)
                        && startMinute == 0 && startSecond == 0
            val isEndMidnight =
                (endHour == 0 || endHour == 22 || endHour == 23 || endHour == 1 || endHour == 2)
                        && endMinute == 0

            // calculate differences
            val diffMillis = abs(cEnd.timeInMillis - cStart.timeInMillis)
            val oneDayMillis = 24 * 60 * 60 * 1000L

            // check it
            if (isStartMidnight && isEndMidnight && cEnd.timeInMillis >= cStart.timeInMillis) {
                if (diffMillis == 0L || diffMillis % oneDayMillis == 0L) {
                    return true
                }
            }

            // check if 00:00 until 23:59
            val isEndAlmostMidnight = endHour == 23 && endMinute >= 59
            return isStartMidnight && isEndAlmostMidnight &&
                    cStart.get(Calendar.YEAR) == cEnd.get(Calendar.YEAR) &&
                    cStart.get(Calendar.DAY_OF_YEAR) == cEnd.get(Calendar.DAY_OF_YEAR)
        } catch (ex: Exception) {
            this.printMessage(ex)
        }
        return false
    }

    /**
     * Build a Recurrency by App-Data
     *
     * @param rule the App-Rule
     *
     * @return the local calendar rule
     */
    private suspend fun buildRecurrence(rule: String): String? {

        try {

            // if empty return
            if (rule.isBlank()) return null

            // get data from string
            val startParen = rule.indexOf("(")
            val endParen = rule.indexOf(")")
            if (startParen == -1 || endParen == -1 || endParen <= startParen) return null

            val type = rule.substring(0, startParen).lowercase().trim()
            val recurItems = rule.substring(startParen + 1, endParen)

            val remainder = rule.substring(endParen + 1).split(",")
                .filter { it.isNotBlank() }
            val interval = remainder.getOrNull(0)?.trim()?.toIntOrNull() ?: 1
            val repeats = remainder.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
            val untilTimestamp = remainder.getOrNull(2)?.trim()?.toLongOrNull() ?: 0L

            val lst = recurItems.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            // convert frequency
            val strFreq = when (type) {
                "yearly" -> "FREQ=YEARLY"
                "monthly" -> "FREQ=MONTHLY"
                "weekly" -> "FREQ=WEEKLY"
                "daily" -> "FREQ=DAILY"
                else -> "FREQ=DAILY"
            }

            // convert other data
            val strByDay = if(lst.isNotEmpty()) ";BYDAY=${convertToWeekDay(lst.joinToString(","))}" else ""
            val strInterval = if(interval > 0) ";INTERVAL=${interval}" else ""
            val strCount = if(repeats > 0) ";COUNT=$repeats" else ""

            // convert timestamp
            val sdf = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.getDefault())
            val strUntil = if(untilTimestamp > 0L) ";UNTIL=${sdf.format(Date(untilTimestamp))}" else ""

            return "${strFreq}${strByDay}${strInterval}${strCount}${strUntil}"
        } catch (ex: Exception) {
            this.printMessage(ex)
        }
        return null
    }

    private fun convertToWeekDay(dayStr: String): String? {
        return when (dayStr.toIntOrNull()) {
            1 -> "MO"
            2 -> "TU"
            3 -> "WE"
            4 -> "TH"
            5 -> "FR"
            6 -> "SA"
            7 -> "SU"
            else -> dayStr.uppercase().takeIf { it in listOf("MO","TU","WE","TH","FR","SA","SU") }
        }
    }

    /**
     * Delete a local Calendar-Event
     *
     * @param event the Event to Delete
     * @param group the Group of the Event (calendar)
     * @param authentication the Authentication (account)
     */
    private suspend fun deleteLocalCalendarEvents(event: CalendarEvent, group: Group, authentication: Authentication) {

        try {
            // find account by authentication
            val account = LocalAccountRepository.getAccount(authentication.id, context)

            if(account != null) {

                // build uri
                val uri = this.createCalendarEventUri(account).build()

                // find calendar-id
                val calendarId = getId(group, account).toString()

                // execute delete request
                val where = "${CalendarContract.Events.CALENDAR_ID}=? AND ${CalendarContract.Events.SYNC_DATA1}=?"
                val args = arrayOf(calendarId, event.id.toString())
                context.contentResolver.delete(uri, where, args)
            }
        } catch (ex: Exception) {
            this.printMessage(ex)
        }
    }

    /**
     * Get Events from App-Calendar
     *
     * @param group the current Group (Calendar)
     * @param authentication the current Authentication (Account)
     *
     * @return List of Events
     */
    private suspend fun getAppCalendarEvents(group: Group, authentication: Authentication): List<CalendarEvent> {

        try {
            // initialize repository
            val repository = DefaultCalendarRepository(authenticationDAO, groupDAO, calendarEventDAO)
            repository.changeAccount(authentication)

            // get all event data of group
            val items = repository.getAllData(group.id)
            val mp = mutableMapOf<Long, CalendarEvent>()

            // flat the list replace duplicates
            items.forEach { item ->
                if(!mp.contains(item.id)) {
                    mp[item.id] = item
                }
            }
            return mp.values.toList()
        } catch (ex: Exception) {
            this.printMessage(ex)
        }
        return listOf()
    }

    /**
     * Get Data from Cursor or return default
     *
     * @param name Name of Column
     * @param default Default-Value
     * @param cursor Cursor
     *
     * @return the Value
     */
    @Suppress("UNCHECKED_CAST")
    private suspend fun <T> getData(name: String, default: T, cursor: Cursor): T {
        try {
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
        } catch (ex: Exception) {
            this.printMessage(ex)
        }
        return default
    }

    /**
     * Print Message to Log
     *
     * @param message the Message or exception
     * @param mode 1 for error, 2 for info anything else for debug
     */
    private suspend fun printMessage(message: Any, mode: Int = 0) {
        if(message is String) {
            when(mode) {
                1 -> Log.e(LocalCalendarWorker.NAME, message)
                2 -> Log.i(LocalCalendarWorker.NAME, message)
                else -> Log.d(LocalCalendarWorker.NAME, message)
            }
            this.onProgress(workDataOf(message to progress))
        } else if(message is Exception) {
            Log.e(LocalCalendarWorker.NAME, message.message, message)
            this.onProgress(workDataOf((message.message ?: "") to progress))
        }
    }
}