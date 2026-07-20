/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.BaseTest
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import junit.framework.TestCase.assertEquals
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class CalendarEventDaoTest : BaseTest() {
    private lateinit var calendarEventDAO: CalendarEventDAO
    private lateinit var groupDAO: GroupDAO
    private lateinit var event1: CalendarEvent
    private lateinit var event2: CalendarEvent
    private val cal1 = Group(name = "Calendar 1")
    private val cal2 = Group(name = "Calendar 2")
    private var auth = Authentication(
        id = 0L,
        title = "Test",
        url = "",
        userName = "",
        password = "",
        selected = true,
        description = null,
        thumbNail = null
    )
    private val cal = Calendar.getInstance()
    private val title = "Test"

    @Before
    fun before() {
        super.init()
        calendarEventDAO = super.db.calendarEventDao()
        val authenticationDAO = super.db.authenticationDao()
        auth.id = authenticationDAO.insertAuthentication(auth)
        groupDAO = super.db.groupDao()
        cal1.authId = auth.id
        cal2.authId = auth.id
        cal1.id = groupDAO.insert(cal1)
        cal2.id = groupDAO.insert(cal2)

        event1 = CalendarEvent(
            id = 0L,
            from = addMonth(1, cal).time,
            to = addMonth(2, cal).time,
            title = "$title 1",
            location = "",
            description = "",
            confirmation = "",
            categories = "",
            groupId = cal1.id,
            eventId = "",
            lastUpdatedEventPhone = 0L,
            lastUpdatedEventServer = 0L,
            authId = auth.id
        )
        event2 = CalendarEvent(
            id = 0L,
            from = addMonth(2, cal).time,
            to = addMonth(3, cal).time,
            title = "$title 1",
            location = "",
            description = "",
            confirmation = "",
            categories = "",
            groupId = cal2.id,
            eventId = "",
            lastUpdatedEventPhone = 0L,
            lastUpdatedEventServer = 0L,
            authId = auth.id
        )
    }

    @After
    override fun after() {
        calendarEventDAO.deleteAll()
        groupDAO.delete(cal1)
        groupDAO.delete(cal1)
        super.db.authenticationDao().deleteAuthentication(auth.id)
        super.after()
    }

    @Test
    fun testCreatingDeletingCalendarEvents() {
        // check if events are empty
        var items = calendarEventDAO.getAllWithoutFlow(auth.id)
        assertEquals(0, items.count())

        // insert event1
        calendarEventDAO.insertCalendarEvent(event1)
        event1 = calendarEventDAO.getAll(auth.id, event1.uid)!!

        // check if event exists
        items = calendarEventDAO.getAllWithoutFlow(auth.id)
        assertNotEquals(0, items.count())

        val allWithGroups = calendarEventDAO.getAllWitGroup(auth.id)
        assertNotEquals(0, allWithGroups.count())

        // delete calendar
        calendarEventDAO.deleteCalendarEvent(event1.id)
        var deletedItems = calendarEventDAO.getDeletedItems(auth.id)
        assertNotEquals(0, deletedItems.count())

        calendarEventDAO.deleteCalendarEvent(event1.uid)
        deletedItems = calendarEventDAO.getDeletedItems(auth.id)
        assertNotEquals(0, deletedItems.count())

        // check if events are empty
        calendarEventDAO.deleteCalendarEvent(event1)
        items = calendarEventDAO.getAllWithoutFlow(auth.id)
        assertEquals(0, items.count())

        deletedItems = calendarEventDAO.getDeletedItems(auth.id)
        assertEquals(0, deletedItems.count())
    }

    @Test
    fun testUpdatingDeletingCalendarEvents() {
        // check if events are empty
        var items = calendarEventDAO.getAllWithoutFlow(auth.id)
        assertEquals(0, items.count())

        // insert event1
        calendarEventDAO.insertCalendarEvent(event2)
        event2 = calendarEventDAO.getAll(auth.id, event2.uid)!!

        // check if event exists
        items = calendarEventDAO.getAllWithoutFlow(auth.id)
        assertNotEquals(0, items.count())

        val allWithGroups = calendarEventDAO.getAllWitGroup(auth.id)
        assertNotEquals(0, allWithGroups.count())

        event2.groupId = cal1.id
        calendarEventDAO.updateCalendarEvent(event2)

        // delete calendar
        calendarEventDAO.deleteCalendarEvent(event2.id)
        var deletedItems = calendarEventDAO.getDeletedItems(auth.id)
        assertNotEquals(0, deletedItems.count())

        calendarEventDAO.deleteCalendarEvent(event2.uid)
        deletedItems = calendarEventDAO.getDeletedItems(auth.id)
        assertNotEquals(0, deletedItems.count())

        // check if events are empty
        calendarEventDAO.deleteCalendarEvent(event2)
        items = calendarEventDAO.getAllWithoutFlow(auth.id)
        assertEquals(0, items.count())

        deletedItems = calendarEventDAO.getDeletedItems(auth.id)
        assertEquals(0, deletedItems.count())
    }

    @Test
    fun testGettingAndClearing() {
        var items = calendarEventDAO.getAll(auth.id)
        assertNotNull(items)

        calendarEventDAO.insertCalendarEvent(event2)

        items = calendarEventDAO.getAll(auth.id)
        assertNotNull(items)

        val allWithGroups = calendarEventDAO.getAllWitGroup(auth.id)
        assertNotEquals(0, allWithGroups.count())

        calendarEventDAO.clearCalendar(event2.groupId.toInt())

        items = calendarEventDAO.getDeletedItems(auth.id)
        assertNotNull(items)

        calendarEventDAO.insertCalendarEvent(event2)
        calendarEventDAO.updateEventSync(event2.eventId, event2.lastUpdatedEventPhone, event2.id)

        items = calendarEventDAO.getAll(auth.id)
        assertNotNull(items)

        calendarEventDAO.clear(auth.id, event2.uid)

        val elements = calendarEventDAO.getAllWitGroup(auth.id)
        assertNotNull(elements)
    }

    private fun addMonth(number: Int, cal: Calendar): Calendar {
        val tmp: Calendar = cal.clone() as Calendar
        tmp.add(Calendar.MONTH, number)
        return tmp
    }
}