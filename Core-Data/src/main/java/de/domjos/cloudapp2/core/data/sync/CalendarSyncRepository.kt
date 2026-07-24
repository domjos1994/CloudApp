/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.sync

import de.domjos.cloudapp2.core.data.repository.FileSystemRepository
import de.domjos.cloudapp2.core.data.repository.Type
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.dav.model.Group as DavGroup
import de.domjos.cloudapp2.core.data.sync.SyncRepository.SyncState
import de.domjos.cloudapp2.core.data.sync.SyncRepository.SyncItem
import de.domjos.cloudapp2.core.data.sync.SyncRepository.StateSyncItem
import de.domjos.cloudapp2.core.dav.CalendarCalDav
import de.domjos.cloudapp2.core.dav.model.cal.CalendarEventModel
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.extensions.readPath
import javax.inject.Inject

class CalendarSyncRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val groupDAO: GroupDAO,
    private val calendarEventDAO: CalendarEventDAO
) : SyncRepository {
    private var auth: Authentication? = null
    private var groups: MutableList<Group> = mutableListOf()
    private val events: MutableList<CalendarEvent> = mutableListOf()
    private val deletedEvents: MutableList<CalendarEvent> = mutableListOf()
    private val davGroups: MutableList<DavGroup> = mutableListOf()
    private val eventModels: MutableList<CalendarEventModel> = mutableListOf()

    private lateinit var calendarCalDav: CalendarCalDav

    @Inject
    lateinit var fileSystemRepository: FileSystemRepository

    override fun loadDatabase(
        onStart: () -> Unit,
        onEnd: () -> Unit,
        onError: (Exception) -> Unit
    ) {

        try {
            onStart()

            this.auth = authenticationDAO.getSelectedItem()

            if(this.auth != null) {
                val id = this.auth?.id ?: 0L

                this.groups.clear()

                var groups = this.groupDAO.getGroups(id, Type.Calendar.toString())
                val events = this.calendarEventDAO.getAll(id).map {
                    it.data = it.attachmentPathLocal?.readPath()
                    it
                }
                val groupsToDelete = mutableListOf<Group>()
                groups.forEach { group ->
                    val count = events.count { it.groupId == group.id }
                    if(count == 0) {
                        groupsToDelete.add(group)
                    }
                }
                groupsToDelete.forEach {
                    try {
                        this.groupDAO.delete(it)
                    } catch (_: Exception) {}
                }
                groups = this.groupDAO.getGroups(id, Type.Calendar.toString())

                this.groups.addAll(groups)
                this.events.clear()
                this.events.addAll(events)
                this.deletedEvents.clear()
                this.deletedEvents.addAll(this.calendarEventDAO.getDeletedItems(id))
            }

            onEnd()
        } catch (ex: Exception) {
            onError(ex)
        }

    }

    override fun loadServer(
        onStart: () -> Unit,
        onEnd: () -> Unit,
        onUpdate: (Int, Int, String) -> Unit,
        onError: (Exception) -> Unit) {

        try {
            onStart()

            if(this.auth != null) {
                val url = this.auth?.url ?: ""
                val user = this.auth?.userName ?: ""
                val password = this.auth?.password ?: ""

                this.calendarCalDav = CalendarCalDav(url, user, password)
                this.davGroups.clear()
                this.davGroups.addAll(this.calendarCalDav.getGroups())
                this.eventModels.clear()
                var count = 0
                this.davGroups.forEach { calendarModel ->
                    val groups = addOrUpdateGroup(
                        calendarModel,
                        this.groups,
                        this.groupDAO,
                        replace = {oldId, newId ->
                            this.calendarEventDAO.getAll(this.auth?.id!!).filter { it.groupId == oldId }.forEach {
                                it.groupId = newId
                                this.calendarEventDAO.updateCalendarEvent(it)
                            }
                        },
                        Type.Calendar.toString(),
                        auth?.id ?: 0L
                    )

                    this.groups.clear()
                    this.groups.addAll(groups)

                    this.eventModels.addAll(this.calendarCalDav.loadCalendarEvents(calendarModel))

                    count++
                    onUpdate(this.davGroups.size, count, calendarModel.label)
                }
            }

            onEnd()
        } catch (ex: Exception) {
            onError(ex)
        }

    }

    override fun sync(
        onStart: () -> Unit,
        onEnd: () -> Unit,
        onState: (SyncState, StateSyncItem, Long) -> Unit,
        onError: (Exception) -> Unit,
        onCancel: () -> Boolean
    ) {

        try {
            onStart()

            if(this.auth == null) {
                onEnd()
                return
            }

            val url = this.auth?.url ?: ""
            val id = this.auth?.id ?: 0L

            // analyse data
            val items: MutableMap<SyncState, MutableList<SyncItem<CalendarEvent, CalendarEventModel>>> = mutableMapOf()
            this.events.forEach { event ->
                if(onCancel()) {
                    return@forEach
                }
                val group = this.groups.find { it.id == event.groupId }
                val list = this.davGroups.find { it.name == (group?.name ?: "") }
                if(list == null) {
                    return@forEach
                }

                val model = this.eventModels.find { model -> model.uid == event.uid && event.uid != "" }
                if(model == null) {

                    // contact is connected by uid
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

                    // both exists then check timestamp and data
                    val name = this.groups.find { it.id == event.groupId }?.name ?: ""
                    if((event.lastUpdatedEventApp ?: 0L) > model.lastUpdated) {
                        if(!this.calendarCalDav.checkCalendarEvent(databaseToCalendarEventModel(event, name, url))) {
                            if(list.writeContent) {
                                this.addOrAppend(items, SyncState.UpdateOnServer, SyncItem(event, model))
                            } else {
                                this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event, model))
                            }
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event, model))
                        }
                    } else if((event.lastUpdatedEventApp ?: 0L) < model.lastUpdated) {
                        if(!this.calendarCalDav.checkCalendarEvent(databaseToCalendarEventModel(event, name, url))) {
                            this.addOrAppend(items, SyncState.UpdateOnPhone, SyncItem(event, model))
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event, model))
                        }
                    } else {
                        this.addOrAppend(items, SyncState.NothingToChange, SyncItem(event, model))
                    }
                }
            }

            // insert item if not exists
            this.eventModels.forEach { model ->
                if(onCancel()) {
                    return@forEach
                }
                val event = this.events.find { event -> model.uid == event.uid }
                if(event == null && this.deletedEvents.find { it.uid == model.uid }==null) {
                    this.addOrAppend(items, SyncState.InsertOnPhone, SyncItem(server = model))
                }
            }

            // delete on server
            this.deletedEvents.forEach { deletedEvent ->
                if(onCancel()) {
                    return@forEach
                }
                val group = this.groups.find { it.id == deletedEvent.groupId }
                val list = this.davGroups.find { it.name == (group?.name ?: "") }
                if(list != null) {
                    if(!list.writeContent) {
                        this.addOrAppend(items, SyncState.NothingToChange, SyncItem(deletedEvent))
                    } else {
                        this.addOrAppend(items, SyncState.DeleteOnServer, SyncItem(deletedEvent))
                    }
                }
            }

            // now analyzing is finish
            var max = 0L
            items.forEach { (_, entries) -> max += entries.size}
            items.forEach { (key, entries) ->
                entries.forEach { entry ->
                    try {
                        if(onCancel()) {
                            return@forEach
                        }
                        onState(
                            key,
                            StateSyncItem(
                                if(entry.database != null) "${entry.database?.title}" else "",
                                if(entry.server != null) "${entry.server?.name}" else "",
                            ),
                            max
                        )
                        val group = this.groups.find { it.id == (entry.database?.groupId ?: 0L) }
                        val list = this.davGroups.find { it.name == (group?.name ?: "") || it.name == entry.server?.calendar }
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
                                        calendarEventDAO.updateCalendarEvent(entry.database!!)
                                    }
                                }
                            }
                            SyncState.UpdateOnServer -> {
                                if(entry.database != null) {
                                    val eventModel = this.calendarCalDav.updateCalendarEvent(list, databaseToCalendarEventModel(entry.database!!, (entry.server?.calendar ?: ""), url))
                                    if(eventModel != null) {
                                        entry.database?.lastUpdatedEventServer = eventModel.lastUpdated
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
                                    val calendarEvent = calendarEventModelToDatabase(entry.server!!, groups)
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
                                    this.calendarEventDAO.insertCalendarEvent(calendarEvent)
                                }
                            }
                            SyncState.UpdateOnPhone -> {
                                if(entry.server != null) {
                                    val calendarEvent = calendarEventModelToDatabase(entry.server!!, groups)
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
            onEnd()
        } catch (ex: Exception) {
            onError(ex)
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

        fun uploadCalendarByFile(data: ByteArray, addressBook: String, authentication: Authentication, groups: List<Group>): List<CalendarEvent> {
            // initialize cardav-class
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
            val model = CalendarEventModel(
                uid = calendarEvent.uid,
                name = calendarEvent.title,
                description = calendarEvent.description,
                location = calendarEvent.location,
                categories = calendarEvent.categories,
                confirmation = calendarEvent.confirmation,
                from = calendarEvent.from,
                to = calendarEvent.to,
                recurrence = calendarEvent.recurrence,
                lastUpdated = calendarEvent.lastUpdatedEventApp ?: -1L,
                path = calendarEvent.path,
                calendar = calendar,
                color = ""
            )
            if(!model.path.startsWith("http")) {
                model.path = "$url${model.path}"
            }
            model.attachmentData = calendarEvent.data
            model.attachmentPath = calendarEvent.attachmentPathServer
            model.attachmentPathLocal = calendarEvent.attachmentPathLocal
            return model
        }

        fun calendarEventModelToDatabase(calendarEventModel: CalendarEventModel, groups: List<Group>): CalendarEvent {
            val event = CalendarEvent(
                uid = calendarEventModel.uid,
                from = calendarEventModel.from,
                to = calendarEventModel.to,
                title = calendarEventModel.name,
                description = calendarEventModel.description,
                location = calendarEventModel.location,
                confirmation = calendarEventModel.confirmation,
                categories = calendarEventModel.categories,
                recurrence = calendarEventModel.recurrence,
                lastUpdatedEventServer = calendarEventModel.lastUpdated,
                path = calendarEventModel.path,
                groupId = groups.find { it.name == calendarEventModel.calendar }?.id ?: 0L
            )
            event.data = calendarEventModel.attachmentData
            event.attachmentPathServer = calendarEventModel.attachmentPath
            event.attachmentPathLocal = calendarEventModel.attachmentPathLocal
            return event
        }
    }
}