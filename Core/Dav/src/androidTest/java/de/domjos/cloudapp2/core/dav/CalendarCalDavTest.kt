/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav

import android.Manifest
import android.content.Context
import android.os.Environment
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import de.domjos.cloudapp2.core.dav.model.cal.CalendarEventModel
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.dav.BuildConfig
import de.domjos.cloudapp2.dav.test.R
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.file.Files
import java.util.Calendar
import java.util.Date
import java.util.UUID

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](https://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class CalendarCalDavTest {
    private lateinit var calendarCalDav: CalendarCalDav

    @Rule
    @JvmField
    var runtimePermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.INTERNET, Manifest.permission.ACCESS_NETWORK_STATE)

    companion object {
        private var context: Context? = null
        @JvmStatic
        private var url: String = ""
        @JvmStatic
        private var userName: String = ""
        @JvmStatic
        private var password: String = ""

        /**
         * Read connection
         * and initialize authentication
         */
        @JvmStatic
        @BeforeClass
        fun before() {
            this.context = InstrumentationRegistry.getInstrumentation().targetContext

            this.url = BuildConfig.url
            this.userName = BuildConfig.username
            this.password = BuildConfig.password
        }
    }

    @Before
    fun init() {
        this.calendarCalDav = CalendarCalDav(url, userName, password)
    }

    @Test
    fun testGettingGroups() {
        runBlocking {

            // list calendars
            val lst = calendarCalDav.getGroups()
            assertNotEquals(0, lst.size)
        }
    }

    @Test
    fun testInsertingDeletingGroups() {
        runBlocking {

            // list calendars
            val lst = calendarCalDav.getGroups()

            // creating new calendar
            val uuid = UUID.randomUUID().toString().lowercase()
            val model = Group(uuid, uuid)
            calendarCalDav.insertGroup(model)

            // list calendars
            val tmp = calendarCalDav.getGroups()
            assertNotEquals(lst.size, tmp.size)
            val item = tmp.find { it.name == uuid }
            assertNotNull(item)

            // delete calendar
            calendarCalDav.deleteGroup(item!!)
        }
    }

    @Test
    fun testUpdatingCalendars() {
        runBlocking {
            val itemsBefore = calendarCalDav.getGroups()

            // new uuid and new calendar
            val uuid = UUID.randomUUID().toString().lowercase()
            val cal = Group(uuid, uuid)
            cal.path = calendarCalDav.insertGroup(cal).path

            // list calendars
            val lst = calendarCalDav.getGroups()
            assertNotEquals(0, lst.size)
            val newItem = lst.find { it.name == uuid }
            assertNotNull(newItem)

            // update calendar
            val calendar = newItem!!
            val old = calendar.label
            val new = "$old 1"
            calendar.label = new
            calendarCalDav.updateGroup(calendar)

            // find calendar
            var lst2 = calendarCalDav.getGroups()
            var item = lst2.find { it.name == calendar.name }
            assertEquals(new, item?.label)

            // update back
            item?.label = old
            calendarCalDav.updateGroup(item!!)

            // find calendar
            lst2 = calendarCalDav.getGroups()
            item = lst2.find { it.label == old }
            assertNotNull(item)

            // delete calendar
            calendarCalDav.deleteGroup(newItem)
            val newList = calendarCalDav.getGroups()
            assertEquals(newList.size, itemsBefore.size)
        }
    }

    @Test
    fun testInsertingDeletingEvents() {
        runBlocking {

            // new uuid and new calendar
            val uuid = UUID.randomUUID().toString().lowercase()
            val cal = Group(uuid, uuid)
            cal.path = calendarCalDav.insertGroup(cal).path

            // list calendars
            val calendars = calendarCalDav.getGroups()


            calendars.forEach { group ->
                calendarCalDav.loadCalendarEvents(group)
                    .filter { it.name == uuid }.forEach { (name, events) ->

                    // create new event with uuid
                    val calName = UUID.randomUUID().toString().lowercase()

                    // find calendar
                    val calendar = calendars.find { it.name == name }
                    assertNotNull(calendar)

                    // create new event
                    val start = Calendar.getInstance().time
                    val endCal = Calendar.getInstance()
                    endCal.add(Calendar.HOUR, 1)
                    val end = endCal.time

                    val newEvent = CalendarEventModel(
                        from = start,
                        to = end,
                        name = calName,
                        calendar = name,
                        uid = "",
                        description = "",
                        location = "",
                        confirmation = "",
                        color = "",
                        categories = "",
                        recurrence = "",
                        lastUpdated = 0L,
                        path = "",
                        sequence = 1,
                        recurrenceId = Date()
                    )
                    calendarCalDav.newCalendarEvent(calendar!!, newEvent)

                    // load events and compare
                    var newEvents = calendarCalDav.loadCalendarEvents(calendar)
                    assertNotEquals(events, newEvents.size)

                    // find event
                    val item = newEvents.find { newEvent.name == it.name }
                    assertNotNull(item)

                    // delete event
                    calendarCalDav.deleteCalendarEvent(calendar, item!!)

                    // load events and compare
                    newEvents = calendarCalDav.loadCalendarEvents(calendar)
                    assertEquals(events, newEvents.size)
                }
            }

            // delete calendar
            calendarCalDav.deleteGroup(cal)
        }
    }

    @Test
    fun testUpdatingEvents() {
        runBlocking {
            // new uuid and new calendar
            val uuid = UUID.randomUUID().toString().lowercase()
            val cal = Group(uuid, uuid)
            cal.path = calendarCalDav.insertGroup(cal).path

            // list calendars
            val calendars = calendarCalDav.getGroups()

            calendars.forEach { calendar ->
                calendarCalDav.loadCalendarEvents(calendar)
                    .filter { it.name == uuid }.forEach { (name, events) ->

                    // create new events with uuid
                    val oldCalName = UUID.randomUUID().toString().lowercase()
                    val newCalName = UUID.randomUUID().toString().lowercase()

                    // find calendar
                    val calendar = calendars.find { it.name == name }
                    assertNotNull(calendar)

                    // create new event
                    val start = Calendar.getInstance().time
                    val endCal = Calendar.getInstance()
                    endCal.add(Calendar.HOUR, 1)
                    val end = endCal.time

                    val newEvent = CalendarEventModel(
                        from = start,
                        to = end,
                        name = oldCalName,
                        calendar = name,
                        uid = "",
                        description = "",
                        location = "",
                        confirmation = "",
                        color = "",
                        categories = "",
                        recurrence = "",
                        lastUpdated = 0L,
                        path = "",
                        sequence = 1,
                        recurrenceId = Date()
                    )
                    calendarCalDav.newCalendarEvent(calendar!!, newEvent)

                    // load events and compare
                    var newEvents = calendarCalDav.loadCalendarEvents(calendar)
                    assertNotEquals(events, newEvents.size)

                    // find event
                    val item = newEvents.find { newEvent.name == it.name }
                    assertNotNull(item)

                    // update event
                    item!!.name = newCalName
                    calendarCalDav.updateCalendarEvent(calendar, item)

                    // find event
                    val foundItem = calendarCalDav.loadCalendarEvents(calendar).find { it.name == newCalName }
                    assertNotNull(foundItem)

                    // delete event
                    calendarCalDav.deleteCalendarEvent(calendar, item)

                    // load events and compare
                    newEvents = calendarCalDav.loadCalendarEvents(calendar)
                    assertEquals(events, newEvents.size)
                }
            }


            // delete calendar
            calendarCalDav.deleteGroup(cal)
        }
    }

    @Test
    fun testingAttachmentByNewFile() {
        runBlocking {

            // Create Folder
            val docDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            // get file
            val stream = context?.resources?.openRawResource(R.raw.unknown)
            // copy to folder
            val file = File(docDir, "${UUID.randomUUID()}.png")
            Files.copy(stream, file.toPath())
            stream?.close()
            assertTrue(file.exists())

            // select calendar
            val caldav = CalendarCalDav(url, userName, password)
            val calendar = caldav.getGroups().find { it.name.lowercase() == "personal" }
            assertNotNull(calendar)

            // insert event with attachment
            val title = UUID.randomUUID().toString()
            val data = Date()
            val event = CalendarEventModel(
                from = data,
                to = data,
                name = title,
                calendar = calendar?.name!!,
                uid = "",
                description = "",
                location = "",
                confirmation = "",
                color = "",
                categories = "",
                recurrence = "",
                lastUpdated = 0L,
                path = "",
                sequence = 1,
                recurrenceId = Date()
            )
            val code = event.hashCode()
            assertNotEquals(-1, code)
            val copy = event.copy(color = "green")
            assertFalse(event == copy)

            event.attachmentPathLocal = file.absolutePath
            caldav.newCalendarEvent(calendar, event)

            // find event
            var events = caldav.loadCalendarEvents(calendar)
            var result = events.find { it.name == title }
            assertNotNull(result)
            assertNotEquals(null, result?.attachmentPath)
            assertNotNull(result?.attachmentData)

            // delete attachment
            result?.attachmentPath = ""
            result?.attachmentPathLocal = ""
            result?.attachmentData = null
            caldav.updateCalendarEvent(calendar, result!!)

            // find event
            events = caldav.loadCalendarEvents(calendar)
            result = events.find { it.name == title }
            assertNotNull(result)
            assertEquals("", result?.attachmentPath ?: "")
            assertNull(result?.attachmentData)

            // delete event
            caldav.deleteCalendarEvent(calendar, result!!)

            // delete file
            file.delete()
            assertFalse(file.exists())
        }
    }

    @Test
    fun testFileToModels() {
        val uuid = UUID.randomUUID().toString()
        val group = Group(uuid, uuid).apply { isEvent = true }
        group.path = calendarCalDav.insertGroup(group).path

        val stream = context?.resources?.openRawResource(R.raw.test_ics)
        assertNotNull(stream)

        val ba = stream?.readAllBytes()!!
        val events = calendarCalDav.fileToModels(ba, group)
        assertNotEquals(0, events.size)

        events.forEach { event ->
            event.path = "https://test.de"
            val state = calendarCalDav.checkCalendarEvent(event, group)
            assertFalse(state)
        }

        calendarCalDav.deleteGroup(group)
    }

    @Test
    fun testAttachment() {
        val uuid = UUID.randomUUID().toString()

        val group = Group(uuid, uuid).apply { isEvent = true }
        group.path = calendarCalDav.insertGroup(group).path
        group.writeContent = true

        val data = Date()
        val event = CalendarEventModel(
            from = data,
            to = data,
            name = "Test-Event",
            calendar = group.name,
            uid = "",
            description = "",
            location = "",
            confirmation = "",
            color = "",
            categories = "",
            recurrence = "",
            lastUpdated = 0L,
            path = "",
            sequence = 1,
            recurrenceId = Date()
        )
        val stream = context?.resources?.openRawResource(R.raw.unknown)
        val file = File(context?.cacheDir, "${UUID.randomUUID()}.png")
        Files.copy(stream, file.toPath())
        stream?.close()
        event.attachmentPath = file.name
        event.attachmentPathLocal = file.absolutePath
        event.attachmentData = file.readBytes()
        val state = calendarCalDav.newCalendarEvent(group, event)
        assertNotNull(state)

        calendarCalDav.deleteGroup(group)
    }
}