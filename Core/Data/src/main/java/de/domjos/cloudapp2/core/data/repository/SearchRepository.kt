/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import android.content.Context
import de.domjos.cloudapp2.core.dav.model.web.Item
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.BookmarkDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.NoteDAO
import de.domjos.cloudapp2.core.db.dao.NotificationDao
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.bookmark.Bookmark
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.notes.Note
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import de.domjos.cloudapp2.core.rest.model.room.Room
import de.domjos.cloudapp2.core.ui.extensions.frontend
import kotlinx.coroutines.flow.firstOrNull
import java.util.Date
import javax.inject.Inject
import kotlin.reflect.KClass
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.jvm.isAccessible

interface SearchRepository {

    suspend fun changeAccount(authentication: Authentication)

    suspend fun <R: Any> search(search: String, connected: Boolean, showDeleted: Boolean = false, cls: KClass<R>): List<SearchableItem>
}

class DefaultSearchRepository @Inject constructor(
    private val context: Context,
    private val authenticationDAO: AuthenticationDAO,
    private val bookmarkDAO: BookmarkDAO,
    private val calendarEventDAO: CalendarEventDAO,
    private val contactDAO: ContactDAO,
    private val noteDAO: NoteDAO,
    private val notificationDao: NotificationDao,
    private val todoItemDao: ToDoItemDAO,
    private val dataRepository: DataRepository,
    private val roomRepository: RoomRepository
) : SearchRepository {
    private var authentication: Authentication? = null

    init {
        this.authentication = this.authenticationDAO.getSelectedItem()
    }

    override suspend fun changeAccount(authentication: Authentication) {
        this.authentication = authentication
        this.dataRepository.changeAccount(this.authentication!!)
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun <R: Any> search(search: String, connected: Boolean, showDeleted: Boolean, cls: KClass<R>): List<SearchableItem> {
        if(authentication == null) return emptyList()

        return when(cls.simpleName) {
            CalendarEvent::class.simpleName ->
                this.searchEvents(search, showDeleted)
            Contact::class.simpleName ->
                this.searchContacts(search, showDeleted)
            Note::class.simpleName ->
                this.searchNotes(search, showDeleted)
            Bookmark::class.simpleName ->
                this.searchBookmarks(search)
            Notification::class.simpleName ->
                this.searchNotifications(search)
            ToDoItem::class.simpleName ->
                this.searchTasks(search, showDeleted)
            Item::class.simpleName ->
                this.searchData(search, connected)
            Room::class.simpleName ->
                this.searchRooms(search, connected)
            else ->
                emptyList()
        }
    }

    private fun searchEvents(search: String, showDeleted: Boolean): List<SearchableItem> {
        val items = this.calendarEventDAO.getAll(this.authentication?.id ?: -1L)
            .toMutableList()
        if(showDeleted) {
            items.addAll(this.calendarEventDAO.getDeletedItems(this.authentication?.id ?: -1L))
        }

        return this.search(search, "title", listOf("from", "to", "title", "categories", "location", "description"), items)
            .map {
                SearchableItem(
                    id = it.id,
                    type = CalendarEvent::class.simpleName ?: "",
                    isDeleted = it.deleted == 1,
                    title = it.title,
                    description = it.description
                )
            }
    }

    private fun searchContacts(search: String, showDeleted: Boolean): List<SearchableItem> {
        val items = this.contactDAO.getAll(this.authentication?.id ?: -1L)
            .toMutableList()
        if(showDeleted) {
            items.addAll(this.contactDAO.getDeletedItems(this.authentication?.id ?: -1L))
        }
        val tmp = items.map {
            SearchableContact(
                id = it.id,
                name = it.givenName + " " + it.familyName,
                birthDate = it.birthDay,
                address = this.contactDAO.getAllWithAddresses(this.authentication?.id ?: -1L)
                    .find { a -> a.contact.id == it.id }?.addresses
                    ?.map { a -> "${a.street} ${a.postalCode} ${a.locality} ${a.country}" } ?: listOf(),
                number = this.contactDAO.getAllWithPhones(this.authentication?.id ?: -1L)
                    .find { a -> a.contact.id == it.id }?.phones?.map { p -> p.value } ?: listOf(),
                email = this.contactDAO.getAllWithEmails(this.authentication?.id ?: -1L)
                    .find { a -> a.contact.id == it.id }?.emails?.map { e -> e.value } ?: listOf()
            )
        }

        return this.search(search, "name", listOf("name", "birthDate", "address", "numbers", "email"), tmp)
            .mapNotNull { items.find { i -> i.id == it.id } }
            .map {
                SearchableItem(
                    id = it.id,
                    type = Contact::class.simpleName ?: "",
                    isDeleted = it.deleted == 1,
                    title = "${it.prefix} ${it.givenName} ${it.familyName} ${it.suffix}".trim(),
                    description = it.birthDay?.frontend(context, true) ?: it.additional ?: ""
                )
            }
    }

    private fun searchNotes(search: String, showDeleted: Boolean): List<SearchableItem> {
        val items = this.noteDAO.getAll(this.authentication?.id ?: -1L)
            .toMutableList()
        if(showDeleted) {
            items.addAll(this.noteDAO.getDeletedNotes(this.authentication?.id ?: -1L))
        }


        return this.search(search, "content", listOf("title", "content", "category"), items)
            .map {
                SearchableItem(
                    id = it.id,
                    type = Note::class.simpleName ?: "",
                    isDeleted = it.deleted == 1,
                    title = it.title,
                    description = it.content
                )
            }
    }

    private fun searchNotifications(search: String): List<SearchableItem> {
        val items = this.notificationDao.getAll(this.authentication?.id ?: -1L)

        return this.search(search, "subject", listOf("subject", "message", "app", "datetime", "user"), items)
            .map {
                SearchableItem(
                    id = it.notificationId,
                    type = Notification::class.simpleName ?: "",
                    isDeleted = false,
                    title = it.message,
                    description = it.subject
                )
            }
    }

    private fun searchBookmarks(search: String): List<SearchableItem> {
        var folders = this.bookmarkDAO.getFolders(this.authentication?.id ?: -1L)
        val bookmarks = mutableListOf<Bookmark>()
        var rootBookmarks = this.bookmarkDAO.getBookmarks(this.authentication?.id ?: -1L)
        rootBookmarks = rootBookmarks
            .filter {
                this.bookmarkDAO.getBookmarkAndFoldersById(it.id)?.folders?.isEmpty() == true ||
                this.bookmarkDAO.getBookmarkAndFoldersById(it.id)?.folders?.any { i -> i == 0L} == true
            }

        folders = if (search.contains("folder:")) {
            this.search(
                search
                    .replace("title:", "tmp:")
                    .replace("folder:", "title:"),
                "folder",
                listOf("folder"),
                folders
            )
        } else {
            bookmarks.addAll(rootBookmarks)
            folders
        }

        folders.forEach { f ->
            bookmarks.addAll(
                this.bookmarkDAO.getFolderAndBookmarksById(f.id)
                    ?.bookmarks
                    ?.mapNotNull { id ->
                        this.bookmarkDAO.getBookmarkById(id)
                    } ?: listOf()
            )
        }

        val newSearch = search.split(";").mapNotNull { s ->
            if(!s.contains("folder:")) {
                s
            } else { null }
        }.joinToString(";")
        return this.search(newSearch, "title", listOf("title", "url", "description"), bookmarks)
            .map {
                SearchableItem(
                    id = it.id,
                    type = Bookmark::class.simpleName ?: "",
                    title = it.title,
                    description = it.url,
                    isDeleted = false
                )
            }.toSet().toList()
    }

    private fun searchTasks(search: String, isDeleted: Boolean): List<SearchableItem> {
        val items = this.todoItemDao.getAll(this.authentication?.id ?: -1L)
            .toMutableList()
        if(isDeleted) {
            items.addAll(this.todoItemDao.getDeleted(this.authentication?.id ?: -1L))
        }

        return this.search(
            search, "summary",
            listOf("summary", "start", "end", "location", "categories", "completed", "priority"),
            items
        ).map {
            SearchableItem(
                id = it.id,
                type = ToDoItem::class.simpleName ?: "",
                title = it.summary,
                description = it.categories ?: "",
                isDeleted = it.deleted == 1,
            )
        }
    }

    private suspend fun searchData(search: String, connected: Boolean): List<SearchableItem> {
        val items = this.searchRecursive(connected)



        return this.search(
            search, "name", listOf("name", "type", "path"), items
        ).map {

            val path = if(!it.directory) {
                it.path.replace(it.name, "")
            } else { it.path }

            SearchableItem(
                id = 0L,
                type = Item::class.simpleName ?: "",
                isDeleted = false,
                title = it.name,
                description = path
            )
        }
    }

    private suspend fun searchRecursive(connected: Boolean, item: Item? = null, lst: MutableList<Item> = mutableListOf()): MutableList<Item> {
        if(item == null) {
            this.dataRepository.init(connected)
        } else {
            this.dataRepository.openFolder(item, connected)
        }

        val items = this.dataRepository.getList(connected).toTypedArray()
        lst.addAll(items)

        items.filter { it.directory && it.name != ".." }.forEach {
            lst.addAll(this.searchRecursive(connected, it, lst))
        }
        return lst
    }

    private suspend fun searchRooms(search: String, connected: Boolean): List<SearchableItem> {
        if(!connected) return emptyList()
        val rooms = this.roomRepository.reload().firstOrNull() ?: return emptyList()

        return this.search(
            search = search,
            defaultField = "displayName",
            searchableFields = listOf("displayName", "name", "description"),
            items = rooms
        ).map {
            SearchableItem(
                id = it.id,
                type = Room::class.simpleName ?: "",
                isDeleted = false,
                title = it.name ?: it.displayName ?: "",
                description = it.description ?: ""
            ).apply { data = it.token }
        }
    }

    @Suppress("SameParameterValue")
    private fun <T> search(search: String, defaultField: String, searchableFields: List<String>, items: List<T>): List<T> {
        if(!search.contains(":")) {
            return this.containsKeywords(search, defaultField, items)
        } else {
            val data = search.split(";")
            var result = items
            data.forEach { fields ->
                val field = fields.split(":")[0].trim()
                val value = fields.split(":")[1].trim()
                if(searchableFields.contains(field)) {
                    result = this.containsKeywords(value, field, result)
                }
            }
            return result
        }
    }

    private fun <T> containsKeywords(search: String, field: String, items: List<T>): List<T> {
        if(search.contains(",")) {
            return items.filter { item ->
                val keywords = search.split(",")

                var contains = true
                keywords.forEach { keyword ->
                    val result = this.hasString(item as Any, field, keyword)
                    if(!result) {
                        contains = false
                    }
                }
                contains
            }
        } else if(search.contains(" ")) {
            return items.filter { item ->
                val keywords = search.split(" ")

                var contains = false
                keywords.forEach { keyword ->
                    val result = this.hasString(item as Any, field, keyword)
                    if(result) {
                        contains = true
                    }
                }
                contains
            }
        } else {
            return items.filter { item -> this.hasString(item as Any, field, search) }
        }
    }

    private fun <T : Any> hasString(
        item: T,
        propertyName: String,
        value: String,
        ignoreCase: Boolean = true
    ): Boolean {
        val property = item::class.declaredMemberProperties.find { it.name == propertyName }
            ?: return false

        try {
            property.isAccessible = true
            val propertyValue = property.getter.call(item) ?: return false

            return when(propertyValue) {
                is Date -> {
                    val string = propertyValue.frontend(context, false)
                    string.contains(value, ignoreCase = ignoreCase)
                }
                is List<*> -> {
                    var state = false
                    propertyValue.forEach { v ->
                        if(v.toString().contains(value, ignoreCase = ignoreCase)) {
                            state = true
                        }
                    }
                    state
                }
                else -> propertyValue.toString().contains(value, ignoreCase = ignoreCase)
            }
        } catch (_: Exception) {
            return false
        }
    }
}

data class SearchableContact(val id: Long, val name: String, val birthDate: Date?, val address: List<String>, val number: List<String>, val email: List<String>)

data class SearchableItem(
    val id: Long,
    val type: String,
    val isDeleted: Boolean,
    val title: String,
    val description: String
) {
    var data: Any? = null
}