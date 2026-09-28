/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Date
import java.util.GregorianCalendar
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Duration

@HiltAndroidTest
class CalendarRepositoryTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var authenticationRepository: AuthenticationRepository

    @Inject
    lateinit var calendarRepository: CalendarRepository

    @Inject
    lateinit var groupRepository: DavGroupRepository

    private lateinit var authentication: Authentication
    private lateinit var group: Group

    @Before
    fun before() {
        hiltRule.inject()

        runTest(timeout = Duration.INFINITE) {
            authentication = AuthenticationRepositoryTest.createAndSelect(authenticationRepository)
            calendarRepository.changeAccount(authentication)

            val uuid = UUID.randomUUID().toString()
            group = Group(name = uuid, label = uuid, color = uuid)
            group.write = true
            group.writeContent = true
            group.isEvent = true
            groupRepository.init()
            groupRepository.insertOrUpdateGroup(group)
        }
    }

    @After
    fun after() {
        runTest(timeout = Duration.INFINITE) {
            groupRepository.deleteGroup(group)
            AuthenticationRepositoryTest.deleteAuthentication(authenticationRepository)
        }
    }

    @Test
    fun testInsertDeleteEvent() = runTest(timeout = Duration.INFINITE) {
        val groups = calendarRepository.getGroups()
        val find = groups.find { it.name == group.name }
        assertNotNull(find)

        val events = calendarRepository.loadData(find?.id?.toInt() ?: 0, 0, Date().time)
        assertNotNull(events)

        val event = CalendarEvent(title = "Event", from = Date(), to = Date(), groupId = find?.id ?: 0)
        event.id = calendarRepository.insert(event)

        var events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, 0, Date().time)
        assertNotNull(events2)
        assertNotEquals(events.size, events2.size)

        calendarRepository.delete(event, true)

        events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, 0, Date().time)
        assertNotNull(events2)
        assertEquals(events.size, events2.size)
    }

    @Test
    fun testUpdateEvent() = runTest(timeout = Duration.INFINITE) {
        val groups = calendarRepository.getGroups()
        val find = groups.find { it.name == group.name }
        assertNotNull(find)

        val id = calendarRepository.getAuthenticationId()
        assertNotEquals(0L, id)

        val events = calendarRepository.loadData(find?.id?.toInt() ?: 0, 0, Date().time)
        assertNotNull(events)

        val event = CalendarEvent(title = "Event", from = Date(), to = Date(), groupId = find?.id ?: 0)
        event.id = calendarRepository.insert(event)

        event.title = "Event-2"
        calendarRepository.update(event, true)
        val counted = calendarRepository.countData()
        assertNotNull(counted)

        var events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, 0, Date().time)
        assertNotNull(events2)
        assertNotEquals(events.size, events2.size)

        calendarRepository.delete(event, true)

        events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, 0, Date().time)
        assertNotNull(events2)
        assertEquals(events.size, events2.size)
    }

    @Test
    fun testRecurrence() = runTest(timeout = Duration.INFINITE) {
        val groups = calendarRepository.getGroups()
        val find = groups.find { it.name == group.name }
        assertNotNull(find)

        val events = calendarRepository.loadData(find?.id?.toInt() ?: 0, 0, Date().time)
        assertNotNull(events)

        val maxCal = GregorianCalendar.getInstance()
        maxCal.time = Date()
        maxCal.add(java.util.Calendar.YEAR, 10)
        val time = maxCal.time.time


        val event = CalendarEvent(title = "Event", from = Date(), to = Date(), groupId = find?.id ?: 0)
        event.recurrence = "DAILY(2,8), 1,2000000,$time,"
        event.id = calendarRepository.insert(event)

        var events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, Date().time, time)
        assertNotNull(events2)
        assertNotEquals(events.size, events2.size)

        event.recurrence = "DAILY(), 1,2000000,$time,"
        calendarRepository.update(event, true)

        events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, Date().time, time)
        assertNotNull(events2)
        assertNotEquals(events.size, events2.size)

        event.recurrence = "WEEKLY(1,4), 1,20000,$time,"
        calendarRepository.update(event, true)

        events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, Date().time, time)
        assertNotNull(events2)
        assertNotEquals(events.size, events2.size)

        event.recurrence = "WEEKLY(), 1,20000,$time,"
        calendarRepository.update(event, true)

        events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, Date().time, time)
        assertNotNull(events2)
        assertNotEquals(events.size, events2.size)

        event.recurrence = "MONTHLY(3,10), 1,2000,$time,"
        calendarRepository.update(event, true)

        events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, Date().time, time)
        assertNotNull(events2)
        assertNotEquals(events.size, events2.size)

        event.recurrence = "MONTHLY(), 1,2000,$time,"
        calendarRepository.update(event, true)

        events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, Date().time, time)
        assertNotNull(events2)
        assertNotEquals(events.size, events2.size)

        event.recurrence = "YEARLY(), 1,200,$time,"
        calendarRepository.update(event, true)

        events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, Date().time, time)
        assertNotNull(events2)
        assertEquals(events.size, events2.size)

        event.recurrence = "YEARLY(2,8), 1,200,$time,"
        calendarRepository.update(event, true)

        events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, Date().time, time)
        assertNotNull(events2)
        assertEquals(events.size, events2.size)

        calendarRepository.delete(event, true)

        events2 = calendarRepository.loadData(find?.id?.toInt() ?: 0, 0, Date().time)
        assertNotNull(events2)
        assertEquals(events.size, events2.size)
    }
}