/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.sync

import android.util.Log
import de.domjos.cloudapp2.core.data.repository.Type
import de.domjos.cloudapp2.core.dav.ToDoCalDav
import de.domjos.cloudapp2.core.dav.model.todo.Todo
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import de.domjos.cloudapp2.core.dav.model.Group as DavGroup
import de.domjos.cloudapp2.core.data.sync.ASyncRepository.SyncState
import de.domjos.cloudapp2.core.data.sync.ASyncRepository.SyncItem
import de.domjos.cloudapp2.core.data.sync.ASyncRepository.StateSyncItem
import de.domjos.cloudapp2.core.dav.utils.toObjectOrDefault
import de.domjos.cloudapp2.core.dav.utils.toStringOrDefault
import de.domjos.cloudapp2.core.db.converters.ToDoStatusConverter
import kotlinx.serialization.json.Json
import javax.inject.Inject

class  ToDoSyncRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val groupDAO: GroupDAO,
    private val toDoItemDAO: ToDoItemDAO
): ASyncRepository {
    private var groups: MutableList<Group> = mutableListOf()
    private val toDoItems: MutableList<ToDoItem> = mutableListOf()
    private val deletedToDoItems: MutableList<ToDoItem> = mutableListOf()
    private val toDos: MutableList<Todo> = mutableListOf()
    private val davGroups: MutableList<DavGroup> = mutableListOf()

    private lateinit var toDoCalDav: ToDoCalDav
    private var auth: Authentication? = null

    override suspend fun loadDatabase(
        onStart: suspend () -> Unit,
        onEnd: suspend () -> Unit,
        onError: suspend (Exception) -> Unit
    ) {
        try {
            onStart()

            this.auth = authenticationDAO.getSelectedItem()

            if(this.auth != null) {
                val id = this.auth?.id ?: 0L

                // load data from database
                this.groups.clear()
                var groups = this.groupDAO.getGroups(id, Type.ToDo.toString())
                val all = this.toDoItemDAO.getReallyAll(id)
                val toDoItems = all.filter { it.deleted == 0 }
                val groupsToDelete = mutableListOf<Group>()
                groups.forEach { group ->
                    val count = all.count { it.groupId == group.id }
                    if(count == 0) {
                        groupsToDelete.add(group)
                    }
                }
                groupsToDelete.forEach {
                    this.toDoItemDAO.getAllItemsOfList(id, it.id.toInt()).forEach { item ->
                        this.toDoItemDAO.deleteToDoItem(item)
                    }
                    try {
                        this.groupDAO.delete(it)
                    } catch (ex: Exception) {
                        onError(ex)
                    }
                }
                groups = this.groupDAO.getGroups(id, Type.ToDo.toString())

                this.groups.addAll(groups)
                this.toDoItems.clear()
                this.toDoItems.addAll(toDoItems)
                this.deletedToDoItems.clear()
                this.deletedToDoItems.addAll(all.filter { it.deleted == 1 })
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
        onError: suspend (Exception) -> Unit
    ) {
        try {
            onStart()

            if(this.auth != null) {
                val url = this.auth?.url ?: ""
                val user = this.auth?.userName ?: ""
                val password = this.auth?.password ?: ""

                // load data from server
                this.toDoCalDav = ToDoCalDav(url, user, password)
                this.davGroups.clear()
                this.davGroups.addAll(this.toDoCalDav.getGroups())
                this.toDos.clear()
                var count = 0
                this.davGroups.forEach { toDoList ->
                    val groups = addOrUpdateGroup(
                        toDoList,
                        this.groups,
                        this.groupDAO,
                        replace = {oldId, newId ->
                            this.toDoItemDAO.getAll(this.auth?.id!!).filter { it.groupId == oldId }.forEach {
                                it.groupId = newId
                                this.toDoItemDAO.updateToDoItem(it)
                            }
                        },
                        Type.ToDo.toString(),
                        auth?.id ?: 0L
                    )

                    this.groups.clear()
                    this.groups.addAll(groups)

                    this.toDos.addAll(this.toDoCalDav.getToDos(toDoList, {_,_->}, ""))

                    count++
                    onUpdate(this.davGroups.size, count, toDoList.name)
                }
            }

            onEnd()
        } catch (ex: Exception) {
            onError(ex)
        }
    }

    override suspend fun sync(
        onStart: suspend () -> Unit,
        onEnd: suspend () -> Unit,
        onState: suspend (SyncState, StateSyncItem, Long) -> Unit,
        onError: suspend (Exception) -> Unit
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
            val items: MutableMap<SyncState, MutableList<SyncItem<ToDoItem, Todo>>> = mutableMapOf()
            this.toDoItems.forEach { toDoItem ->
                val name = this.groups.find { it.id == toDoItem.groupId }?.name ?: ""
                val list = this.davGroups.find { it.name == name }
                if(list == null) {
                    return@forEach
                }

                val todo = this.toDos.find { todo -> todo.uid == toDoItem.uid && toDoItem.uid != "" }
                if(todo == null) {

                    // contact is connected by uid
                    if(toDoItem.uid.isEmpty()) {
                        if(list.writeContent) {
                            this.addOrAppend(items, SyncState.InsertOnServer, SyncItem(toDoItem))
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(toDoItem))
                        }
                    } else {
                        this.addOrAppend(items, SyncState.DeleteOnPhone, SyncItem(toDoItem))
                    }
                } else {

                    // both exists then check timestamp and data
                    if(toDoItem.lastUpdatedEventApp > todo.lastUpdated) {
                        if(!this.toDoCalDav.checkTodo(databaseToToDo(list, toDoItem, url))) {
                            if(list.writeContent) {
                                this.addOrAppend(items, SyncState.UpdateOnServer, SyncItem(toDoItem, todo))
                            } else {
                                this.addOrAppend(items, SyncState.NothingToChange, SyncItem(toDoItem, todo))
                            }
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(toDoItem, todo))
                        }
                    } else if(toDoItem.lastUpdatedEventApp < todo.lastUpdated) {
                        if(!this.toDoCalDav.checkTodo(databaseToToDo(list, toDoItem, url))) {
                            this.addOrAppend(items, SyncState.UpdateOnPhone, SyncItem(toDoItem, todo))
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(toDoItem, todo))
                        }
                    } else {
                        this.addOrAppend(items, SyncState.NothingToChange, SyncItem(toDoItem, todo))
                    }
                }
            }

            // insert item if not exists
            this.toDos.forEach { todo ->
                val contact = this.toDoItems.find { toDoItem -> todo.uid == toDoItem.uid }
                if(contact == null && this.deletedToDoItems.find { it.uid == todo.uid }==null) {
                    this.addOrAppend(items, SyncState.InsertOnPhone, SyncItem(server = todo))
                }
            }

            // delete on server
            this.deletedToDoItems.forEach { deletedToDoItem ->
                val name = this.groups.find { it.id == deletedToDoItem.groupId }?.name ?: ""
                val list = this.davGroups.find { it.name == name }
                if(list != null) {
                    if(list.writeContent) {
                        this.addOrAppend(items, SyncState.DeleteOnServer, SyncItem(deletedToDoItem))
                    } else {
                        this.addOrAppend(items, SyncState.NothingToChange, SyncItem(deletedToDoItem))
                    }
                }
            }

            var text = ""
            items.forEach { (state, items) ->
                text += "=====\n$state:\n=====\n"
                items.forEach { item ->
                    if(item.server != null) {
                        text += "Server: ${item.server?.uid} (${item.server?.summary}), "
                    }
                    text += if(item.database != null) {
                        "Database: ${item.database?.uid} (${item.database?.summary})\n"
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
                        onState(
                            key,
                            StateSyncItem(
                                if(entry.database != null) "${entry.database?.summary}" else "",
                                if(entry.server != null) "${entry.server?.summary}" else "",
                            ),
                            max
                        )
                        val name = this.groups.find { it.id == entry.database?.groupId }?.name ?: ""
                        val list = this.davGroups.find { it.name == name || it.name == entry.server?.group?.name }
                        if(list == null) {
                            throw Exception("No List found!")
                        }

                        when(key) {
                            SyncState.InsertOnServer -> {
                                if(entry.database != null) {
                                    val todo = this.toDoCalDav.insertToDo(list, databaseToToDo(list, entry.database!!, url))
                                    entry.database?.uid = todo.uid
                                    entry.database?.path = todo.path
                                    entry.database?.lastUpdatedEventServer = todo.lastUpdated
                                    toDoItemDAO.updateToDoItem(entry.database!!)
                                }
                            }
                            SyncState.UpdateOnServer -> {
                                if(entry.database != null) {
                                    val todo = this.toDoCalDav.updateToDo(list, databaseToToDo(list, entry.database!!, url))
                                    if(todo != null) {
                                        entry.database?.lastUpdatedEventServer = todo.lastUpdated
                                        toDoItemDAO.updateToDoItem(entry.database!!)
                                    }
                                }
                            }
                            SyncState.DeleteOnServer -> {
                                if(entry.database != null) {
                                    val toDoItem = entry.database!!
                                    val found = this.toDos.filter { it.uid==toDoItem.uid }

                                    if(found.count()==1) {
                                        val p = databaseToToDo(list, toDoItem, url)
                                        p.path = found[0].path
                                        this.toDoCalDav.deleteToDo(list, p)
                                    }
                                    this.toDoItemDAO.deleteToDoItem(toDoItem)
                                }
                            }
                            SyncState.InsertOnPhone -> {
                                if(entry.server != null) {
                                    val toDoItem = toDoToDatabase(entry.server!!, groups)
                                    toDoItem.authId = id

                                    val found = toDoItems.find { it.uid == toDoItem.uid }
                                    if(found != null) {
                                        toDoItem.id = found.id
                                        this.toDoItemDAO.updateToDoItem(toDoItem)
                                    } else {
                                        this.toDoItemDAO.insertToDoItem(toDoItem)
                                    }
                                }
                            }
                            SyncState.UpdateOnPhone -> {
                                if(entry.server != null) {
                                    val contact = toDoToDatabase(entry.server!!, groups)
                                    contact.id = entry.database?.id ?: 0L
                                    contact.authId = id
                                    this.toDoItemDAO.updateToDoItem(contact)
                                }
                            }
                            SyncState.DeleteOnPhone -> {
                                this.toDoItemDAO.deleteToDoItem(entry.database!!)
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

    private fun addOrAppend(map: MutableMap<SyncState, MutableList<SyncItem<ToDoItem, Todo>>>, syncState: SyncState, syncItem: SyncItem<ToDoItem, Todo>) {
        if(map.containsKey(syncState)) {
            map[syncState]?.add(syncItem)
        } else {
            map[syncState] = mutableListOf(syncItem)
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }


        fun databaseToToDo(group: DavGroup, toDoItem: ToDoItem, url: String): Todo {
            val converter = ToDoStatusConverter()
            val todo =  Todo(
                uid = toDoItem.uid,
                created = null,
                timestamp = null,
                summary = toDoItem.summary,
                start = toDoItem.start,
                end = toDoItem.end,
                status = converter.fromStatus(toDoItem.status),
                completed = toDoItem.completed,
                priority = toDoItem.priority,
                location = toDoItem.location ?: "",
                url = toDoItem.url ?: "",
                categories = toDoItem.categories ?: "",
                path = toDoItem.path ?: "",
                group = group
            )
            todo.alarms.clear()
            todo.alarms.addAll(json.toObjectOrDefault(toDoItem.alarms, listOf()))
            if(!todo.path.startsWith("http")) {
                todo.path = "$url${todo.path}"
            }
            return todo
        }

        fun toDoToDatabase(todo: Todo, groups: List<Group>): ToDoItem {
            val id = groups.find { it.name == todo.group.name }?.id ?: 0L
            val converter = ToDoStatusConverter()
            return ToDoItem(
                uid = todo.uid,
                summary = todo.summary,
                start = todo.start,
                end = todo.end,
                status = converter.fromString(todo.status),
                completed = todo.completed,
                priority = todo.priority,
                location = todo.location,
                url = todo.url,
                categories = todo.categories,
                alarms = json.toStringOrDefault(todo.alarms, ""),
                path = todo.path,
                authId = 0L,
                groupId = id,
                lastUpdatedEventServer = todo.lastUpdated
            )
        }
    }

    private fun printLog(text: String) {
        Log.d("de.domjos.cloudapp2.sync.4204", text)
    }
}