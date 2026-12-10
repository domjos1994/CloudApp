/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.sync

import android.util.Log
import de.domjos.cloudapp2.core.data.repository.FileSystemRepository
import de.domjos.cloudapp2.core.data.repository.Type
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.dav.model.Group as DavGroup
import de.domjos.cloudapp2.core.data.sync.ASyncRepository.SyncState
import de.domjos.cloudapp2.core.data.sync.ASyncRepository.SyncItem
import de.domjos.cloudapp2.core.data.sync.ASyncRepository.StateSyncItem
import de.domjos.cloudapp2.core.dav.CalendarCalDav
import de.domjos.cloudapp2.core.dav.model.cal.CalendarEventModel
import de.domjos.cloudapp2.core.dav.utils.toObjectOrDefault
import de.domjos.cloudapp2.core.dav.utils.toStringOrDefault
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.extensions.readPath
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

class CalendarSyncRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val groupDAO: GroupDAO,
    private val calendarEventDAO: CalendarEventDAO
) : ASyncRepository {
    private var groups: MutableList<Group> = mutableListOf()
    private var deletedGroups: List<Group> = listOf()
    private val events: MutableList<CalendarEvent> = mutableListOf()
    private val deletedEvents: MutableList<CalendarEvent> = mutableListOf()
    private val davGroups: MutableList<DavGroup> = mutableListOf()
    private val eventModels: MutableList<CalendarEventModel> = mutableListOf()

    private lateinit var calendarCalDav: CalendarCalDav

    @Inject
    lateinit var fileSystemRepository: FileSystemRepository

    override suspend fun loadDatabase(
        onStart: suspend () -> Unit,
        onEnd: suspend () -> Unit,
        onError: suspend (Exception) -> Unit
    ) {

        try {
            onStart()

            val auth = authenticationDAO.getSelectedItem()

            if(auth != null) {
                val id = auth.id

                this.groups.clear()

                var groups = this.groupDAO.getGroups(id, Type.Calendar.toString())
                val events = this.calendarEventDAO.getReallyAll(id)
                val groupsToDelete = mutableListOf<Group>()
                groups.forEach { group ->
                    val count = events.count { it.groupId == group.id }
                    if(count == 0) {
                        groupsToDelete.add(group)
                    }
                }
                groupsToDelete.forEach {
                    try {
                        groupDAO.delete(it)
                    } catch (_: Exception) {
                        it.deleted = 1
                        groupDAO.update(it)
                    }
                }
                deletedGroups = this.groupDAO.getDeletedGroups(id, Type.Calendar.toString())
                groups = this.groupDAO.getGroups(id, Type.Calendar.toString())

                this.groups.addAll(groups)
                this.events.clear()
                this.events.addAll(events.filter { it.deleted == 0 })
                this.deletedEvents.clear()
                this.deletedEvents.addAll(this.calendarEventDAO.getDeletedItems(id))
            }

            onEnd()
        } catch (ex: Exception) {
            onError(ex)
        }

    }

    override suspend fun loadServer(
        onStart: suspend () -> Unit,
        onEnd: suspend () -> Unit,
        onUpdate: suspend (Int, Int, String) -> Unit,
        onError: suspend (Exception) -> Unit) {

        try {
            onStart()

            val auth = authenticationDAO.getSelectedItem()

            if(auth != null) {
                val url = auth.url
                val user = auth.userName
                val password = auth.password

                this.calendarCalDav = CalendarCalDav(url, user, password)

                val calendars = this.calendarCalDav.getGroups(true)
                if(calendars.any { it.isDeleted }) {
                    calendars.filter { it.isDeleted }.forEach { calendar ->
                        val g = this.groups.find { c -> c.path.isNotBlank() && calendar.path == c.path }
                        if(g != null) {
                            this.calendarEventDAO.getAllWitGroup(auth.id)
                                .filter { it.group.path == g.path }
                                .forEach { event -> this.calendarEventDAO.deleteCalendarEvent(event.calendarEvent) }

                            //this.groupDAO.delete(g)
                        }
                    }
                    this.loadDatabase({}, {}, {})
                } else {
                    this.groups.forEach { group ->
                        if(!calendars.any { group.path == it.path }) {
                            this.calendarEventDAO.getAllWitGroup(auth.id)
                                .filter { it.group.path == group.path }
                                .forEach { event -> this.calendarEventDAO.deleteCalendarEvent(event.calendarEvent) }
                            //this.groupDAO.delete(group)
                        }
                    }
                }

                this.davGroups.clear()
                this.davGroups.addAll(calendars.filter { !it.isDeleted })

                this.eventModels.clear()
                var count = 0
                this.davGroups.forEach { calendarModel ->
                    val groups = addOrUpdateGroup(
                        calendarModel,
                        this.groups,
                        this.groupDAO,
                        replace = {oldId, newId ->
                            this.calendarEventDAO.getAll(auth.id).filter { it.groupId == oldId }.forEach {
                                it.groupId = newId
                                this.calendarEventDAO.updateCalendarEvent(it)
                            }
                        },
                        Type.Calendar.toString(),
                        auth.id
                    )

                    this.groups.clear()
                    this.groups.addAll(groups)

                    this.eventModels.addAll(this.calendarCalDav.loadCalendarEvents(calendarModel, true))

                    count++
                    onUpdate(this.davGroups.size, count, calendarModel.label)
                }
            }

            onEnd()
        } catch (ex: Exception) {
            onError(ex)
        }

    }

    private fun findName(items: List<Group>, c: CalendarEvent?): String? {
        return items.find { it.id == c?.groupId }?.name
    }

    override suspend fun sync(
        onStart: suspend () -> Unit,
        onEnd: suspend () -> Unit,
        onState: suspend (SyncState, StateSyncItem, Long) -> Unit,
        onError: suspend (Exception) -> Unit
    ) {

        try {
            onStart()

            val auth = authenticationDAO.getSelectedItem()

            if(auth == null) {
                onEnd()
                return
            }

            val url = auth.url
            val id = auth.id

            // analyze data
            val items: MutableMap<SyncState, MutableList<SyncItem<CalendarEvent, CalendarEventModel>>> = mutableMapOf()
            this.events.forEach { event ->
                val group = this.groups.find { it.id == event.groupId }
                val list = this.davGroups.find { it.name == (group?.name ?: "") }
                if(list == null) {
                    return@forEach
                }

                // case 1: simple no recurrenceId
                val models = this.eventModels.filter { model -> model.uid == event.uid }
                if(models.isEmpty()) {
                    if(event.uid.isEmpty()) {
                        if(list.writeContent) {
                            this.addOrAppend(items, SyncState.InsertOnServer, SyncItem(event))
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event))
                        }
                    } else {
                        this.addOrAppend(items, SyncState.DeleteOnPhone, SyncItem(event))
                    }
                } else {
                    val filteredModels = models.filter { it.recurrenceId == null && event.recurrenceId == null }
                    val model = filteredModels.firstOrNull()

                    // both exists then check timestamp and data
                    val group = this.groups.find { it.id == event.groupId }
                    val davGroup = this.davGroups.find { it.path == group?.path }

                    if(model != null) {
                        if((event.lastUpdatedEventApp ?: 0L) > model.lastUpdated) {
                            if(list.writeContent) {
                                this.addOrAppend(items, SyncState.UpdateOnServer, SyncItem(event, model))
                            } else {
                                this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event, model))
                            }
                        } else if((event.lastUpdatedEventApp ?: 0L) < model.lastUpdated) {
                            this.addOrAppend(items, SyncState.UpdateOnPhone, SyncItem(event, model))
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event, model))
                        }
                    } else {
                        val subItems = models.filter { it.recurrenceId == event.recurrenceId }
                        if(subItems.isEmpty()) {
                            if(event.uid.isEmpty()) {
                                if(list.writeContent) {
                                    this.addOrAppend(items, SyncState.InsertOnServer, SyncItem(event))
                                } else {
                                    this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event))
                                }
                            } else {
                                this.addOrAppend(items, SyncState.DeleteOnPhone, SyncItem(event))
                            }
                        } else {
                            val upd = subItems.filter { it.sequence == event.sequence }
                            upd.forEach { m ->
                                if((event.lastUpdatedEventApp ?: 0L) > m.lastUpdated) {
                                    if(!this.calendarCalDav.checkCalendarEvent(databaseToCalendarEventModel(event, group?.name ?: "", url), davGroup!!)) {
                                        if (list.writeContent) {
                                            this.addOrAppend(items, SyncState.UpdateOnServer, SyncItem(event, m))
                                        } else {
                                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event, m))
                                        }
                                    }
                                } else if((event.lastUpdatedEventApp ?: 0L) < m.lastUpdated) {
                                    if(!this.calendarCalDav.checkCalendarEvent(databaseToCalendarEventModel(event, group?.name ?: "", url), davGroup!!)) {
                                        this.addOrAppend(items, SyncState.UpdateOnPhone, SyncItem(event, m))
                                    } else {
                                        this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event, m))
                                    }
                                } else {
                                    this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event, m))
                                }
                            }
                            if(upd.isEmpty()) {
                                subItems.filter { it.sequence == event.sequence - 1 }.forEach { _ ->
                                    if(list.writeContent) {
                                        this.addOrAppend(items, SyncState.InsertOnServer, SyncItem(event))
                                    } else {
                                        this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // insert item if not exists
            this.eventModels.forEach { model ->
                val event = this.events.find { event ->
                    model.uid == event.uid &&
                    (model.recurrenceId == null || (model.recurrenceId == event.recurrenceId && model.sequence == event.sequence))
                }
                if(event == null && this.deletedEvents.find { it.uid == model.uid }==null) {
                    this.addOrAppend(items, SyncState.InsertOnPhone, SyncItem(server = model))
                }
            }

            // delete on server
            this.deletedEvents.forEach { deletedEvent ->
                val name = this.findName(groups, deletedEvent) ?: this.findName(deletedGroups, deletedEvent)?: ""
                val list = this.davGroups.find { it.name == name }
                if(list != null) {
                    if(!list.writeContent) {
                        this.addOrAppend(items, SyncState.NothingToChange, SyncItem(deletedEvent))
                    } else {
                        this.addOrAppend(items, SyncState.DeleteOnServer, SyncItem(deletedEvent))
                    }
                }
            }

            var text = ""
            items.forEach { (state, items) ->
                text += "=====\n$state:\n=====\n"
                items.forEach { item ->
                    if(item.server != null) {
                        text += "Server: ${item.server?.uid} (${item.server?.name} - ${item.server?.calendar}), "
                    }
                    text += if(item.database != null) {
                        "Database: ${item.database?.uid} (${item.database?.title} - ${item.database?.groupId})\n"
                    } else {
                        "\n"
                    }
                }
            }
            printLog(text)

            // now analyzing is finish
            var max = 0L
            items.forEach { (_, entries) -> max += entries.size}
            items.forEach { (key, entries) ->
                entries.forEach { entry ->
                    try {
                        if(key != SyncState.InsertOnPhone && key != SyncState.UpdateOnPhone) {
                            onState(
                                key,
                                StateSyncItem(
                                    if(entry.database != null) "${entry.database?.title}" else "",
                                    if(entry.server != null) "${entry.server?.name}" else "",
                                ),
                                max
                            )
                        }
                        val name = this.findName(groups, entry.database) ?:
                            this.findName(deletedGroups, entry.database) ?: ""
                        val list = this.davGroups.find { it.name == name || it.name == entry.server?.calendar }
                        if(list == null) {
                            throw Exception("No List found!")
                        }

                        when(key) {
                            SyncState.InsertOnServer -> {
                                if(entry.database != null) {
                                    val gr = this.groups.find { it.id == entry.database?.groupId }
                                    val eventModel = this.calendarCalDav.newCalendarEvent(list, databaseToCalendarEventModel(entry.database!!, (gr?.name ?: ""), url))
                                    if(eventModel != null) {
                                        entry.database?.uid = eventModel.uid
                                        entry.database?.path = eventModel.path
                                        entry.database?.lastUpdatedEventServer = eventModel.lastUpdated
                                        entry.database?.lastUpdatedEventApp = eventModel.lastUpdated
                                        calendarEventDAO.updateCalendarEvent(entry.database!!)
                                    }
                                }
                            }
                            SyncState.UpdateOnServer -> {
                                if(entry.database != null) {
                                    val eventModel = this.calendarCalDav.updateCalendarEvent(list, databaseToCalendarEventModel(entry.database!!, (entry.server?.calendar ?: ""), url))
                                    if(eventModel != null) {
                                        entry.database?.lastUpdatedEventServer = eventModel.lastUpdated
                                        entry.database?.lastUpdatedEventApp = eventModel.lastUpdated
                                        entry.database?.path = eventModel.path
                                        entry.database?.uid = eventModel.uid
                                        calendarEventDAO.updateCalendarEvent(entry.database!!)
                                    }
                                }
                            }
                            SyncState.DeleteOnServer -> {
                                if(entry.database != null) {
                                    val event = entry.database!!
                                    val found = this.eventModels.filter { it.uid==event.uid }

                                    if(found.count()==1) {
                                        val p = databaseToCalendarEventModel(event, found[0].calendar, url)
                                        p.path = found[0].path
                                        this.calendarCalDav.deleteCalendarEvent(list, p)
                                    }
                                    this.calendarEventDAO.deleteCalendarEvent(event)
                                }
                            }
                            SyncState.InsertOnPhone -> {
                                if(entry.server != null) {
                                    val group = this.davGroups.find { calendarModel -> calendarModel.name == entry.server?.calendar }
                                    if(group == null || entry.server?.uid?.isBlank() == true) {
                                        return@forEach
                                    }
                                    val tmp = calendarCalDav.findCalendarEvent(group, entry.server?.uid ?: "", entry.server?.path ?: "")
                                    if(tmp == null) {
                                        return@forEach
                                    }
                                    onState(
                                        key,
                                        StateSyncItem(
                                            if(entry.database != null) "${entry.database?.title}" else "",
                                            tmp.name,
                                        ),
                                        max
                                    )

                                    val calendarEvent = calendarEventModelToDatabase(tmp, groups)
                                    calendarEvent.authId = id
                                    try {
                                        if(calendarEvent.attachmentPathServer != null && calendarEvent.data != null) {
                                            if(calendarEvent.attachmentPathServer?.isNotEmpty() == true) {
                                                fileSystemRepository.create(calendarEvent.attachmentPathServer!!, true, calendarEvent.data)
                                                val absPath = fileSystemRepository.getAbsolutePath(calendarEvent.attachmentPathServer!!, true)
                                                calendarEvent.attachmentPathLocal = absPath
                                            }
                                        }
                                    } catch (_: Exception) {}

                                    val found = events.find { it.uid == calendarEvent.uid }
                                    if(found != null) {
                                        calendarEvent.id = found.id
                                        this.calendarEventDAO.updateCalendarEvent(calendarEvent)
                                    } else {
                                        this.calendarEventDAO.insertCalendarEvent(calendarEvent)
                                    }
                                }
                            }
                            SyncState.UpdateOnPhone -> {
                                if(entry.server != null) {
                                    val group = this.davGroups.find { calendarModel -> calendarModel.name == entry.server?.calendar }
                                    if(group == null || entry.server?.uid?.isBlank() == true) {
                                        return@forEach
                                    }
                                    val tmp = calendarCalDav.findCalendarEvent(group, entry.server?.uid ?: "", entry.server?.path ?: "")
                                    if(tmp == null) {
                                        return@forEach
                                    }
                                    onState(
                                        key,
                                        StateSyncItem(
                                            if(entry.database != null) "${entry.database?.title}" else "",
                                            tmp.name
                                        ),
                                        max
                                    )

                                    val calendarEvent = calendarEventModelToDatabase(tmp, groups)
                                    calendarEvent.id = entry.database?.id ?: 0L
                                    calendarEvent.authId = id
                                    try {
                                        if(calendarEvent.attachmentPathServer != null && calendarEvent.data != null) {
                                            if(calendarEvent.attachmentPathServer?.isNotEmpty() == true) {
                                                fileSystemRepository.create(calendarEvent.attachmentPathServer!!, true, calendarEvent.data)
                                                val absPath = fileSystemRepository.getAbsolutePath(calendarEvent.attachmentPathServer!!, true)
                                                calendarEvent.attachmentPathLocal = absPath
                                            }
                                        }
                                    } catch (_: Exception) {}
                                    this.calendarEventDAO.updateCalendarEvent(calendarEvent)
                                }
                            }
                            SyncState.DeleteOnPhone -> {
                                this.calendarEventDAO.deleteCalendarEvent(entry.database!!)
                            }
                            else -> {}
                        }
                    } catch (ex: Exception) {
                        onError(ex)
                    }
                }
            }
        } catch (ex: Exception) {
            onError(ex)
        } finally {
            onEnd()
        }

    }

    private fun addOrAppend(map: MutableMap<SyncState, MutableList<SyncItem<CalendarEvent, CalendarEventModel>>>, syncState: SyncState, syncItem: SyncItem<CalendarEvent, CalendarEventModel>) {
        if(map.containsKey(syncState)) {
            map[syncState]?.add(syncItem)
        } else {
            map[syncState] = mutableListOf(syncItem)
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun uploadCalendarByFile(data: ByteArray, addressBook: String, authentication: Authentication, groups: List<Group>): List<CalendarEvent> {
            // initialize car-dav-class
            val auth = authentication
            val calDav = CalendarCalDav(
                url = auth.url,
                userName = auth.userName,
                password = auth.password
            )
            val item = calDav
                .getGroups()
                .find { it.label == addressBook }
            if(item != null) {
                val eventModels = calDav.fileToModels(data, item)
                return eventModels.map { calendarEventModelToDatabase(it, groups) }
            }
            return listOf()
        }
        fun databaseToCalendarEventModel(calendarEvent: CalendarEvent, calendar: String, url: String): CalendarEventModel {
            if(calendarEvent.attachmentPathLocal?.isNotBlank() == true) {
                calendarEvent.data = calendarEvent.attachmentPathLocal?.readPath()
            }

            val model = CalendarEventModel(
                uid = calendarEvent.uid,
                sequence = calendarEvent.sequence,
                name = calendarEvent.title,
                description = calendarEvent.description,
                location = calendarEvent.location,
                categories = calendarEvent.categories,
                confirmation = calendarEvent.confirmation,
                from = calendarEvent.from,
                to = calendarEvent.to,
                recurrence = calendarEvent.recurrence,
                recurrenceId = calendarEvent.recurrenceId,
                lastUpdated = calendarEvent.lastUpdatedEventApp ?: -1L,
                path = calendarEvent.path,
                calendar = calendar,
                color = ""
            )
            model.alarms.clear()
            model.alarms.addAll(json.toObjectOrDefault(calendarEvent.alarms, listOf()))
            if(!model.path.startsWith("http")) {
                model.path = "$url${model.path}"
            }
            model.attachmentData = calendarEvent.data
            model.attachmentPath = calendarEvent.attachmentPathServer
            model.attachmentPathLocal = calendarEvent.attachmentPathLocal

            val sdf = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.getDefault())
            model.exclusions = calendarEvent.exclusions
                .split(",")
                .filter { try {
                    it.isNotBlank() && sdf.parse(it) != null
                } catch (_: Exception) {false} }
                .map { sdf.parse(it) ?: Date() }.toList()
            return model
        }

        fun calendarEventModelToDatabase(calendarEventModel: CalendarEventModel, groups: List<Group>): CalendarEvent {
            val sdf = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.getDefault())

            val event = CalendarEvent(
                uid = calendarEventModel.uid,
                sequence = calendarEventModel.sequence,
                from = calendarEventModel.from,
                to = calendarEventModel.to,
                wholeDay = calendarEventModel.wholeDay,
                title = calendarEventModel.name,
                description = calendarEventModel.description,
                location = calendarEventModel.location,
                confirmation = calendarEventModel.confirmation,
                categories = calendarEventModel.categories,
                recurrence = calendarEventModel.recurrence,
                recurrenceId = calendarEventModel.recurrenceId,
                lastUpdatedEventServer = calendarEventModel.lastUpdated,
                lastUpdatedEventApp = calendarEventModel.lastUpdated,
                alarms = json.toStringOrDefault(calendarEventModel.alarms, ""),
                path = calendarEventModel.path,
                groupId = groups.find { it.name == calendarEventModel.calendar }?.id ?: 0L
            )
            event.data = calendarEventModel.attachmentData
            event.exclusions = calendarEventModel.exclusions.joinToString(",") { sdf.format(it) }
            event.attachmentPathServer = calendarEventModel.attachmentPath
            event.attachmentPathLocal = calendarEventModel.attachmentPathLocal
            return event
        }
    }

    private fun printLog(text: String) {
        Log.d("de.domjos.cloudapp2.sync.4202", text)
    }
}