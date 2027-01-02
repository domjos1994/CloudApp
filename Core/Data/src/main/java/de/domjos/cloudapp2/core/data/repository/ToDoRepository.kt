/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import javax.inject.Inject

interface ToDoRepository {
    fun getGroups(): List<Group>
    fun changeAccount(authentication: Authentication)
    fun getToDoItems(id: Long): List<ToDoItem>
    fun insertToDoItem(toDoItem: ToDoItem)
    fun updateToDoItem(toDoItem: ToDoItem)
    fun copyToDoItem(toDoItem: ToDoItem): ToDoItem
    fun deleteToDoItem(toDoItem: ToDoItem)
    fun getAuthId(): Long
}

class DefaultToDoRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val groupDAO: GroupDAO,
    private val toDoItemDAO: ToDoItemDAO
) : ToDoRepository {
    private var authId: Long = 0

    init {
        val auth = authenticationDAO.getSelectedItem()
        this.authId = auth?.id ?: 0
    }

    override fun changeAccount(authentication: Authentication) {
        this.authId = authentication.id
        groups = null
    }

    companion object {
        private var groups: List<Group>? = null

        fun getGroups(authenticationDAO: AuthenticationDAO, groupDAO: GroupDAO): List<Group> {
            val auth = authenticationDAO.getSelectedItem()
            if(auth != null) {
                groups = DefaultDavGroupRepository.syncGroupsByDav(auth, groupDAO, Type.ToDo)
                return groups!!
            }
            return listOf()
        }
    }

    override fun getAuthId(): Long {
        return this.authId
    }

    override fun getGroups(): List<Group> {
        return getGroups(authenticationDAO, groupDAO)
    }

    override fun getToDoItems(id: Long): List<ToDoItem> {
        return if(id == 0L) {
            this.toDoItemDAO.getAll(this.authId)
        } else {
            this.toDoItemDAO.getItemsOfList(this.authId, id.toInt())
        }
    }

    override fun insertToDoItem(toDoItem: ToDoItem) {
        val find = getGroups(authenticationDAO, groupDAO).find { it.id == toDoItem.groupId }
        if(find != null) {
            this.toDoItemDAO.insertToDoItem(toDoItem)
        }
    }

    override fun updateToDoItem(toDoItem: ToDoItem) {
        insertOrUpdate(toDoItem)
    }

    override fun copyToDoItem(toDoItem: ToDoItem): ToDoItem {
        val item = toDoItem.copy()
        item.id = 0L
        item.uid = ""
        item.path = null
        item.lastUpdatedEventApp = -1L
        item.lastUpdatedEventPhone = System.currentTimeMillis()
        item.lastUpdatedEventServer = -1L
        return item
    }

    override fun deleteToDoItem(toDoItem: ToDoItem) {
        toDoItemDAO.deleteToDoItemTemporary(toDoItem.id)
    }

    private fun insertOrUpdate(toDoItem: ToDoItem): Long {
        if(toDoItem.id > 0L) {
            val group = groups?.find { it.id == toDoItem.groupId }
            if(group != null) {
                if(toDoItem.path != null) {
                    if(!toDoItem.path!!.startsWith(group.path) && toDoItem.path!!.isNotEmpty()) {
                        val tmpToDoItem = toDoItem.copy(
                            id = 0L,
                            uid = "",
                            path = "",
                            lastUpdatedEventServer = -1L
                        )
                        this.toDoItemDAO.deleteToDoItemTemporary(toDoItem.id)
                        return this.toDoItemDAO.insertToDoItem(tmpToDoItem)
                    }
                }
            }
            this.toDoItemDAO.updateToDoItem(toDoItem)
            return toDoItem.id
        } else {
            return this.toDoItemDAO.insertToDoItem(toDoItem)
        }
    }

}