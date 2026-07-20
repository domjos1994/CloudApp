/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.export.export

import android.content.Context
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.extensions.frontend
import de.domjos.cloudapp2.features.export.base.BaseExportBuilder
import de.domjos.cloudapp2.features.export.model.SerializedAddress
import de.domjos.cloudapp2.features.export.model.SerializedChat
import de.domjos.cloudapp2.features.export.model.SerializedChats
import de.domjos.cloudapp2.features.export.model.SerializedContact
import de.domjos.cloudapp2.features.export.model.SerializedContacts
import de.domjos.cloudapp2.features.export.model.SerializedData
import de.domjos.cloudapp2.features.export.model.SerializedDataItems
import de.domjos.cloudapp2.features.export.model.SerializedEmailAddress
import de.domjos.cloudapp2.features.export.model.SerializedEvent
import de.domjos.cloudapp2.features.export.model.SerializedEvents
import de.domjos.cloudapp2.features.export.model.SerializedNote
import de.domjos.cloudapp2.features.export.model.SerializedNotes
import de.domjos.cloudapp2.features.export.model.SerializedNotification
import de.domjos.cloudapp2.features.export.model.SerializedNotifications
import de.domjos.cloudapp2.features.export.model.SerializedPhoneNumber
import de.domjos.cloudapp2.features.export.model.SerializedTodo
import de.domjos.cloudapp2.features.export.model.SerializedTodos
import de.domjos.cloudapp2.features.export.model.Share
import de.domjos.cloudapp2.core.rest.model.msg.Message
import de.domjos.cloudapp2.core.rest.model.notes.Note
import de.domjos.cloudapp2.core.rest.model.room.Room
import de.domjos.cloudapp2.core.dav.model.web.Item
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.collections.forEach

class JSONExportBuilder(private val context: Context): BaseExportBuilder(context) {

    override suspend fun exportNotifications(): String {
        update(context.getString(R.string.export_fetch))

        val notifications = ArrayList<SerializedNotification>()
        super.notificationRequest.getNotifications().collect {items ->
            notifications.addAll(
                items.filter { super.id==null || it.notification_id==super.id }
                    .map {
                        SerializedNotification(
                            it.notification_id, it.app, it.icon, it.user,
                            it.datetime, it.subject, it.message, it.link
                        )
                    }
            )
        }

        update(context.getString(R.string.export_write))

        val serializedNotifications = SerializedNotifications(
            items = notifications.toTypedArray()
        )

        val content = Json.encodeToString(serializedNotifications)
        this.writeFile(content)

        update(context.getString(R.string.export_success))
        return this.path
    }

    override suspend fun exportData(): String {
        update(context.getString(R.string.export_fetch))

        val items = ConcurrentLinkedQueue<Item>()
        val serializedItems = ConcurrentLinkedQueue<SerializedData>()
        items.addAll(super.webDav.getList())
        serializedItems.addAll(items.map {
            SerializedData(
                it.name, it.directory, it.exists, it.type,
                Share(
                    it.sharedWithMe?.displayname_owner ?: "",
                    it.sharedFromMe?.share_with ?: ""
                ), it.path
            )
        })
        items.forEach { item -> addItems(item, serializedItems)}

        update(context.getString(R.string.export_write))

        val serializedDataItems = SerializedDataItems(
            serializedItems.toTypedArray()
        )

        val content = Json.encodeToString(serializedDataItems)
        this.writeFile(content)

        update(context.getString(R.string.export_success))
        return this.path
    }

    private fun addItems(item: Item, items: ConcurrentLinkedQueue<SerializedData>) {
        if(item.directory && item.name != "..") {
            super.webDav.openFolder(item)
            val subs = super.webDav.getList()
            items.addAll(subs.filter { it.name != ".." }.map {
                SerializedData(
                    it.name, it.directory, it.exists, it.type,
                    Share(
                        it.sharedWithMe?.displayname_owner ?: "",
                        it.sharedFromMe?.share_with ?: ""
                    ), it.path
                )
            })
            subs.forEach { sub ->
                this.addItems(sub, items)
            }
        }
    }

    override suspend fun exportNotes(): String {
        update(context.getString(R.string.export_fetch))

        var notes = mutableListOf<Note>()
        super.noteRequest.getNotes().collect { noteList ->
            notes.addAll(noteList)
        }
        notes = notes
            .filter { super.id==null || super.id==it.id.toLong() }
            .toMutableList()
        val serializedNotesMap = notes.map {
            SerializedNote(
                it.id.toLong(),
                it.title,
                it.category,
                it.readonly,
                it.favorite,
                it.modified.toInt(),
                it.content
            )
        }

        update(context.getString(R.string.export_write))

        val serializedNotes = SerializedNotes(
            serializedNotesMap.toTypedArray()
        )

        val content = Json.encodeToString(serializedNotes)
        this.writeFile(content)

        update(context.getString(R.string.export_success))
        return this.path
    }

    override suspend fun exportCalendars(): String {
        update(context.getString(R.string.export_fetch))

        val calendarEvents = super.calendarEventDAO.getAll(authenticationDAO.getSelectedItem()?.id ?: 0)
            .filter { super.id == null || super.id==it.id }
        val serializedEventsMap = calendarEvents.map {
            SerializedEvent(
                it.id, it.title, it.from.frontend(context, false), it.to.frontend(context, false),
                it.categories, it.confirmation, it.groupId.toString(),
                it.path, it.description
            )
        }

        update(context.getString(R.string.export_write))

        val serializedEvents = SerializedEvents(
            serializedEventsMap.toTypedArray()
        )

        val content = Json.encodeToString(serializedEvents)
        this.writeFile(content)

        update(context.getString(R.string.export_success))
        return this.path
    }

    override suspend fun exportContacts(): String {
        update(context.getString(R.string.export_fetch))

        val contacts = super.contactDAO.getAll(authenticationDAO.getSelectedItem()?.id ?: 0)
            .filter { super.id == null || super.id==it.id }

        val serializedContactsMap = contacts.map {
            SerializedContact(
                it.id, it.prefix ?: "", it.suffix ?: "", it.givenName, it.familyName ?: "",
                it.organization ?: "", it.additional ?: "", it.birthDay?.toString() ?: "",
                it.categories.joinToString(","), it.groupId.toString(),
                it.addresses.map { add ->
                    SerializedAddress(
                        add.street, add.postalCode ?: "", add.locality ?: "",
                        add.country ?: "", add.extendedAddress ?: "",
                        add.types.map { t -> t.name }
                    )
                },
                it.emailAddresses.map { email ->
                    SerializedEmailAddress(email.value)
                },
                it.phoneNumbers.map { phone ->
                    SerializedPhoneNumber(
                        phone.value,
                        phone.types.map { t -> t.name }
                    )
                }
            )
        }

        update(context.getString(R.string.export_write))

        val serializedContacts = SerializedContacts(
            serializedContactsMap.toTypedArray()
        )

        val content = Json.encodeToString(serializedContacts)
        this.writeFile(content)

        update(context.getString(R.string.export_success))
        return this.path
    }

    override suspend fun exportToDos(): String {
        update(context.getString(R.string.export_fetch))

        val todos = super.toDoItemDAO.getAll(authenticationDAO.getSelectedItem()?.id ?: 0)
            .filter { super.id == null || super.id==it.id }
        val serializedTodosMap = todos.map {
            SerializedTodo(
                it.id, it.summary, it.categories ?: "", it.start.toString(),
                it.end.toString(), it.status.name, it.completed, it.priority,
                it.groupId.toString()
            )
        }

        update(context.getString(R.string.export_write))

        val serializedTodos = SerializedTodos(
            serializedTodosMap.toTypedArray()
        )

        val content = Json.encodeToString(serializedTodos)
        this.writeFile(content)

        update(context.getString(R.string.export_success))
        return this.path
    }

    override suspend fun exportChats(): String {
        update(context.getString(R.string.export_fetch))

        val items = mutableMapOf<Room, List<Message>>()
        super.roomRequest.getRooms().collect { rooms ->
            rooms.forEach { room ->
                items[room] = super.chatRequest.getChats(token = room.token)
            }
        }
        val serializedChatsMap = mutableListOf<SerializedChat>()
        items.forEach { (key, values) ->
            values.forEach { value ->
                serializedChatsMap.add(
                    SerializedChat(
                        value.id.toLong(), value.token, value.timestamp,
                        value.actorDisplayName, key.name ?: "", key.type, key.description ?: "",
                        value.message
                    )
                )
            }
        }

        update(context.getString(R.string.export_write))

        val serializedChats = SerializedChats(
            serializedChatsMap.toTypedArray()
        )

        val content = Json.encodeToString(serializedChats)
        this.writeFile(content)

        update(context.getString(R.string.export_success))
        return this.path
    }

    override suspend fun exportBookmarks(): String {
        update(context.getString(R.string.export_fetch))
        val item = super.buildBookmarks()
        update(context.getString(R.string.export_write))

        val content = Json.encodeToString(item)
        this.writeFile(content)

        update(context.getString(R.string.export_success))
        return this.path
    }

    override fun getSupportedTypes(): List<String> {
        return listOf(super.notifications, super.data, super.notes, super.contacts, super.calendars, super.todos, super.bookmarks, super.chats)
    }

    override fun getExtension(): List<String> {
        return listOf("json")
    }
}