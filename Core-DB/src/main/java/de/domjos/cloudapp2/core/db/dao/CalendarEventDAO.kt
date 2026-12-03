/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEventWithGroup

/**
 * DAO to work with calendarEvents
 * getting:
 * @property getAll
 * @property getAllWithoutFlow
 * counting:
 * @property count
 * adding:
 * @property insertCalendarEvent
 * updating:
 * @property updateCalendarEvent
 * deleting:
 * @property deleteCalendarEvent
 * @property clear
 * @property clearCalendar
 * @see de.domjos.cloudapp2.core.db.model.Authentication
 * @author Dominic Joas
 */
@Dao
interface CalendarEventDAO {

    /**
     * Get all events with deleted=1
     * @param authId id of authentication
     * @return list of deleted events
     */
    @Query("SELECT * FROM calendarEvents WHERE authId=:authId AND deleted=1")
    fun getDeletedItems(authId: Long): List<CalendarEvent>


    /**
     * Get all events with Group
     * @param authId id of authentication
     * @return list of events with Group
     */
    @Query("SELECT * FROM calendarEvents WHERE authId=:authId AND deleted=0")
    @Transaction
    fun getAllWitGroup(authId: Long): List<CalendarEventWithGroup>

    /**
     * Get a Flow with CalendarEvents auf authentication
     * @param authId id of authentication
     * @return flow with a list of Events
     */
    @Query("SELECT * FROM calendarEvents WHERE authId=:authId AND deleted=0")
    fun getAll(authId: Long): List<CalendarEvent>

    @Query("SELECT * FROM calendarEvents WHERE authId=:authId")
    fun getReallyAll(authId: Long): List<CalendarEvent>

    /**
     * Get CalendarEvents auf authentication
     * @param authId id of authentication
     * @return a list of Events
     */
    @Query("SELECT * FROM calendarEvents WHERE authId=:authId AND deleted=0")
    fun getAllWithoutFlow(authId: Long): List<CalendarEvent>

    /**
     * Get Calendar-Event by authid and uid
     * @param authId id of authentication
     * @param uid id of event
     * @return the calendar-event or null
     */
    @Query("SELECT * FROM calendarEvents WHERE authId=:authId and uid=:uid AND deleted=0")
    fun getAll(authId: Long, uid: String): CalendarEvent?

    /**
     * Update the synced event id
     * @param eventId id of synced event
     * @param lastUpdated timestamp
     * @param id id of event
     */
    @Query("UPDATE calendarEvents SET eventId=:eventId, lastUpdatedEventPhone=:lastUpdated WHERE id=:id AND deleted=0")
    fun updateEventSync(eventId: String, lastUpdated: Long, id: Long)

    /**
     * Insert new Event
     * @param calendarEvent event
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertCalendarEvent(calendarEvent: CalendarEvent): Long

    /**
     * Update existing event
     * @param calendarEvent updated event
     */
    @Update
    fun updateCalendarEvent(calendarEvent: CalendarEvent)

    /**
     * Delete existing event
     * @param calendarEvent existing event
     */
    @Delete
    fun deleteCalendarEvent(calendarEvent: CalendarEvent)

    /**
     * Delete existing event by id
     * @param id id of event
     */
    @Query("UPDATE calendarEvents SET deleted=1 WHERE id=:id")
    fun deleteCalendarEvent(id: Long)

    /**
     * Delete existing event by uid
     * @param uid uid of event
     */
    @Query("UPDATE calendarEvents SET deleted=1 WHERE uid=:uid")
    fun deleteCalendarEvent(uid: String)

    /**
     * Clear data by authentication and uid
     * @param authId id of authentication
     * @param uid uid of event
     */
    @Query("DELETE FROM calendarEvents WHERE authId=:authId and uid=:uid")
    fun clear(authId: Long, uid: String)

    /**
     * clear data by calendar
     * @param id Id of group
     */
    @Query("DELETE FROM calendarEvents WHERE groupId=:id")
    fun clearCalendar(id: Int)

    /**
     * Delete all Calendar-Events
     */
    @Query("DELETE FROM calendarEvents")
    fun deleteAll()
}