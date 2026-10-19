/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.db.dao.BookmarkDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.dao.NoteDAO
import de.domjos.cloudapp2.core.db.dao.NotificationDao
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.bookmark.Bookmark
import de.domjos.cloudapp2.core.db.model.bookmark.Folder
import de.domjos.cloudapp2.core.db.model.bookmark.FolderBookmark
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.db.model.contacts.Address
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.contacts.Email
import de.domjos.cloudapp2.core.db.model.contacts.Phone
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType
import de.domjos.cloudapp2.core.db.model.notes.Note
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Date
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Duration

@HiltAndroidTest
class SearchRepositoryTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var authenticationRepository: AuthenticationRepository

    @Inject
    lateinit var calendarEventDao: CalendarEventDAO

    @Inject
    lateinit var contactDAO: ContactDAO

    @Inject
    lateinit var noteDAO: NoteDAO

    @Inject
    lateinit var bookmarkDAO: BookmarkDAO

    @Inject
    lateinit var notificationDao: NotificationDao

    @Inject
    lateinit var toDoItemDAO: ToDoItemDAO

    @Inject
    lateinit var searchRepository: SearchRepository

    @Inject
    lateinit var groupDAO: GroupDAO

    private var groupId: Long = 0L
    private var authId: Long = 0L

    @Before
    fun before() {
        hiltRule.inject()

        runTest {
            val authentication = AuthenticationRepositoryTest.createAndSelect(authenticationRepository)
            searchRepository.changeAccount(authentication)
            authId = authentication.id

            val uuid = UUID.randomUUID().toString()
            groupId = groupDAO.insert(Group(name = uuid, label = uuid, type = Type.Calendar.toString(), authId = authId))
        }
    }

    @After
    fun after() {
        runTest {
            val group = groupDAO.getGroups(authId = authId, type = Type.Calendar.toString())
                .find { it.id == groupId }
            if(group != null) {
                groupDAO.delete(group)
            }
            AuthenticationRepositoryTest.deleteAuthentication(authenticationRepository)
        }
    }

    @Test
    fun testCalendarSearch() = runTest(timeout = Duration.INFINITE) {
        val event = CalendarEvent(from = Date(), to = Date(), title = "Test", groupId = groupId, authId = authId)
        val id = calendarEventDao.insertCalendarEvent(event)

        var result = searchRepository.search("tes", cls = CalendarEvent::class, connected = true)
        assertEquals(1, result.size)

        result = searchRepository.search("title:tes;from:2026", cls = CalendarEvent::class, connected = true)
        assertEquals(1, result.size)

        result = searchRepository.search("title:tes,g;from:2026", cls = CalendarEvent::class, connected = true)
        assertEquals(0, result.size)

        result = searchRepository.search("title:tes g;from:2026", cls = CalendarEvent::class, connected = true)
        assertEquals(1, result.size)

        calendarEventDao.deleteCalendarEvent(event.copy(id = id))
    }

    @Test
    fun testContactSearch() = runTest(timeout = Duration.INFINITE) {
        val contact = Contact(familyName = "Doe", givenName = "John", birthDay = Date(), groupId = groupId, authId = authId)
        val id = contactDAO.insertContact(contact)
        contactDAO.insertPhone(Phone(types = mutableListOf(PhoneType.HOME), value = "1234 567890", contactId = id))
        contactDAO.insertEmail(Email(value = "test@test.de", contactId = id))
        contactDAO.insertAddress(Address(street = "Test-Street 12", locality = "Test-city", postalCode = "12345", contactId = id))
        contact.id = id

        var result = searchRepository.search("doe", cls = Contact::class, connected = true)
        assertEquals(1, result.size)

        result = searchRepository.search("name:doe;birthDate:2026", cls = Contact::class, connected = true)
        assertEquals(1, result.size)

        result = searchRepository.search("name:doe,hgg;birthDate:2026", cls = Contact::class, connected = true)
        assertEquals(0, result.size)

        result = searchRepository.search("name:doe hgg;birthDate:2026", cls = Contact::class, connected = true)
        assertEquals(1, result.size)

        result = searchRepository.search("name:doe hgg;number:1234;birthDate:2026", cls = Contact::class, connected = true)
        assertEquals(1, result.size)

        result = searchRepository.search("name:doe hgg;address:1234;birthDate:2026", cls = Contact::class, connected = true)
        assertEquals(1, result.size)

        contactDAO.deleteContact(contact.copy(id = id))
    }

    @Test
    fun testNoteSearch() = runTest(timeout = Duration.INFINITE) {
        val note = Note(title = "Test-Title", content = "#Test-Title", category = "Test-Category", authId = authId)
        val id = noteDAO.insertNote(note)

        var result = searchRepository.search("test", cls = Note::class, connected = true)
        assertEquals(1, result.size)

        result = searchRepository.search("title:test;content:title", cls = Note::class, connected = true)
        assertEquals(1, result.size)

        result = searchRepository.search("title:test,hgg;content:title", cls = Note::class, connected = true)
        assertEquals(0, result.size)

        result = searchRepository.search("title:test hgg;content:title", cls = Note::class, connected = true)
        assertEquals(1, result.size)

        result = searchRepository.search("title:test hgg;category:category;content:title", cls = Note::class, connected = true)
        assertEquals(1, result.size)

        noteDAO.deleteNote(note.copy(id = id))
    }

    @Test
    fun testNotificationSearch() = runTest(timeout = Duration.INFINITE) {
        val notification = Notification(id = 1L, app = "contact", user = "test", datetime = "2026", subject = "test", message = "Test", notificationId = 1L, authId = authId)
        notificationDao.insertNotification(notification)

        var result = searchRepository.search("test", cls = Notification::class, connected = true)
        assertEquals(1, result.size)

        result = searchRepository.search("app:test", cls = Notification::class, connected = true)
        assertEquals(0, result.size)


        notificationDao.deleteNotifications(authId)
    }

    @Test
    fun testBookmarkSearch() = runTest(timeout = Duration.INFINITE) {
        val google = Bookmark(url = "https://google.com", title = "Google-Search", description = "Search of Google", authId = authId)
        val wikipedia = Bookmark(url = "https://wikipedia.com", title = "Wikipedia", description = "Search of Wikipedia", authId = authId)
        val yahoo = Bookmark(url = "https://yahoo.com", title = "Yahoo-Search", description = "Search of Yahoo", authId = authId)
        val folder = Folder(title = "test", authId = authId)
        google.id = bookmarkDAO.insertBookmark(google)
        wikipedia.id = bookmarkDAO.insertBookmark(wikipedia)
        yahoo.id = bookmarkDAO.insertBookmark(yahoo)
        folder.id = bookmarkDAO.insertFolder(folder)

        val folderGoogle = FolderBookmark(folderId = folder.id, bookmarkId = google.id)
        val folderYahoo = FolderBookmark(folderId = folder.id, bookmarkId = yahoo.id)
        folderGoogle.id = bookmarkDAO.insertBookmarkAndFolder(folderGoogle)
        folderYahoo.id = bookmarkDAO.insertBookmarkAndFolder(folderYahoo)

        var result = searchRepository.search("search", cls = Bookmark::class, connected = true)
        assertEquals(2, result.size)

        result = searchRepository.search("folder:test;title:search", cls = Bookmark::class, connected = true)
        assertEquals(2, result.size)

        result = searchRepository.search("description:search", cls = Bookmark::class, connected = true)
        assertEquals(3, result.size)

        result = searchRepository.search("folder:test;description:search", cls = Bookmark::class, connected = true)
        assertEquals(2, result.size)

        bookmarkDAO.deleteBookmarkAndFolder(folderYahoo)
        bookmarkDAO.deleteBookmarkAndFolder(folderGoogle)
        bookmarkDAO.deleteBookmark(wikipedia)
        bookmarkDAO.deleteBookmark(yahoo)
        bookmarkDAO.deleteBookmark(google)
        bookmarkDAO.deleteFolder(folder)
    }

    @Test
    fun testTaskSearch() = runTest(timeout = Duration.INFINITE) {
        val item = ToDoItem(summary = "test", authId = authId, groupId = groupId)
        item.id = toDoItemDAO.insertToDoItem(item)

        var result = searchRepository.search("test", cls = ToDoItem::class, connected = true)
        assertEquals(1, result.size)

        result = searchRepository.search("summary:test", cls = ToDoItem::class, connected = true)
        assertEquals(1, result.size)

        toDoItemDAO.deleteAll()
    }
}