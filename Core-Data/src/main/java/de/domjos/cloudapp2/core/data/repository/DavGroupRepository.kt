/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.dav.CalDav
import de.domjos.cloudapp2.core.dav.CalDav.Companion.V_ALL
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import javax.inject.Inject

interface DavGroupRepository {

    fun init()
    fun getGroups(): List<Group>

    fun insertOrUpdateGroup(group: Group)

    fun deleteGroup(group: Group)
}

class DefaultDavGroupRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val groupDAO: GroupDAO,
    private val calendarEventDAO: CalendarEventDAO,
    private val contactDAO: ContactDAO,
    private val toDoDAO: ToDoItemDAO
) : DavGroupRepository  {
    private var calDav: CalDav? = null
    private var auth: Authentication? = null

    override fun init() {
        auth = authenticationDAO.getSelectedItem()

        if(auth != null) {
            this.calDav = CalDav(
                url = auth?.url ?: "",
                userName = auth?.userName ?: "",
                password = auth?.password ?: "",
                type = V_ALL
            )
        }
    }

    override fun getGroups(): List<Group> {
        return this.calDav?.getAllGroups() ?: listOf()
    }

    override fun insertOrUpdateGroup(group: Group) {
        val dbGroup = de.domjos.cloudapp2.core.db.model.Group(
            name = group.name,
            label = group.label,
            color = group.color,
            path = group.path + "|" + group.pathContacts,
            writeContent = if(group.writeContent) 1 else 0,
            authId = auth?.id ?: 0
        )

        if(group.path.isEmpty() && group.pathContacts.isEmpty()) {
            this.calDav?.insertGroup(group)
        } else {
            this.calDav?.updateDavGroup(group)
        }

        // add or update group
        var cGroups = this.groupDAO.getGroups(auth?.id ?: 0, Type.Calendar.toString())
        var found = cGroups.find { it.name == group.name }
        dbGroup.type = Type.Calendar.toString()
        if(group.isEvent) {
            if(found == null) {
                dbGroup.id = 0
                this.groupDAO.insert(dbGroup)
            } else {
                dbGroup.id = found.id
                this.groupDAO.update(dbGroup)
            }
        } else {
            if(found != null) {
                this.groupDAO.delete(found)
            }
        }

        cGroups = this.groupDAO.getGroups(auth?.id ?: 0, Type.ToDo.toString())
        found = cGroups.find  { it.name == group.name }
        dbGroup.type = Type.ToDo.toString()
        if(group.isToDo) {
            if(found == null) {
                dbGroup.id = 0
                this.groupDAO.insert(dbGroup)
            } else {
                dbGroup.id = found.id
                this.groupDAO.update(dbGroup)
            }
        } else {
            if(found != null) {
                this.groupDAO.delete(found)
            }
        }

        cGroups = this.groupDAO.getGroups(auth?.id ?: 0, Type.Contact.toString())
        found = cGroups.find { it.name == group.name }
        dbGroup.type = Type.Contact.toString()
        if(group.isContact) {
            if(found == null) {
                dbGroup.id = 0
                this.groupDAO.insert(dbGroup)
            } else {
                dbGroup.id = found.id
                this.groupDAO.update(dbGroup)
            }
        } else {
            if(found != null) {
                this.groupDAO.delete(found)
            }
        }
    }

    override fun deleteGroup(group: Group) {
        this.calDav?.deleteGroup(group)

        // add or update group
        var cGroups = this.groupDAO.getGroups(auth?.id ?: 0, Type.Calendar.toString())
        var found = cGroups.find {  it.name == group.name }
        if(found != null) {
            this.calendarEventDAO.clearCalendar(found.id.toInt())
            this.groupDAO.delete(found)
        }
        cGroups = this.groupDAO.getGroups(auth?.id ?: 0, Type.ToDo.toString())
        found = cGroups.find {  it.name == group.name }
        if(found != null) {
            this.toDoDAO.getAll(authId = auth?.id ?: 0).forEach { tasks ->
                if(tasks.groupId == found.id) {
                    this.toDoDAO.deleteToDoItem(tasks)
                }
            }
            this.groupDAO.delete(found)
        }
        cGroups = this.groupDAO.getGroups(auth?.id ?: 0, Type.Contact.toString())
        found = cGroups.find {  it.name == group.name }
        if(found != null) {
            this.contactDAO.getAll(auth?.id ?: 0).forEach { contact ->
                if(contact.groupId == found.id) {
                    this.contactDAO.deleteAddresses(contact.id.toInt())
                    this.contactDAO.deleteEmails(contact.id.toInt())
                    this.contactDAO.deletePhones(contact.id.toInt())
                    this.contactDAO.deleteContact(contact)
                }
            }
            this.groupDAO.delete(found)
        }
    }

}

enum class Type {
    Contact,
    Calendar,
    ToDo
}