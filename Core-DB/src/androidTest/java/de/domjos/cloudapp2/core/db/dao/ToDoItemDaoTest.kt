/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import de.domjos.cloudapp2.core.db.BaseTest
import de.domjos.cloudapp2.core.db.converters.ToDoStatusConverter
import junit.framework.TestCase.assertEquals
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ToDoItemDaoTest : BaseTest() {
    private lateinit var toDoItemDAO: ToDoItemDAO
    private lateinit var groupDAO: GroupDAO
    private var list1 = Group(name = "List1")
    private var list2 = Group(name = "List1")
    private var auth = Authentication(
        id = 0L,
        title = "Test",
        url = "",
        userName = "",
        password = "",
        selected = true,
        description = null,
        thumbNail = null
    )

    @Before
    fun before() {
        super.init()
        toDoItemDAO = super.db.todoItemDao()
        groupDAO = super.db.groupDao()
        val authenticationDAO = super.db.authenticationDao()
        auth.id = authenticationDAO.insertAuthentication(auth)

        list1.id = groupDAO.insert(list1)
        list2.id = groupDAO.insert(list2)
    }

    @After
    override fun after() {
        groupDAO.delete(list1)
        groupDAO.delete(list2)
        super.db.authenticationDao().deleteAuthentication(auth.id)
        super.after()
    }

    @Test
    fun testInsertingDeleting() {
        val item1 = ToDoItem(
            id = 0L,
            uid = "",
            summary = UUID.randomUUID().toString(),
            groupId = list1.id,
            authId = auth.id
        )

        val converter = ToDoStatusConverter()
        de.domjos.cloudapp2.core.db.model.todo.Status.entries.forEach { status ->
            val string = converter.fromStatus(status)
            val convertedStatus = converter.fromString(string)
            assertEquals(convertedStatus, status)
        }

        // load items
        var items = this.toDoItemDAO.getAll(auth.id)
        assertEquals(0, items.size)
        var allItems = this.toDoItemDAO.getReallyAll(auth.id)
        assertEquals(0, allItems.size)
        var tmp = this.toDoItemDAO.getAllWitGroup(auth.id)
        assertEquals(0, tmp.size)

        // insert Item
        item1.id = this.toDoItemDAO.insertToDoItem(item1)

        // load items
        items = this.toDoItemDAO.getAll(auth.id)
        assertNotEquals(0, items.size)
        allItems = this.toDoItemDAO.getReallyAll(auth.id)
        assertNotEquals(0, allItems.size)
        tmp = this.toDoItemDAO.getAllWitGroup(auth.id)
        assertNotEquals(0, tmp.size)

        // delete item
        this.toDoItemDAO.deleteToDoItem(item1)
        this.toDoItemDAO.deleteAll()

        // load items
        items = this.toDoItemDAO.getAll(auth.id)
        assertEquals(0, items.size)
        allItems = this.toDoItemDAO.getReallyAll(auth.id)
        assertEquals(0, allItems.size)
        tmp = this.toDoItemDAO.getAllWitGroup(auth.id)
        assertEquals(0, tmp.size)
    }

    @Test
    fun testUpdating() {
        val item1 = ToDoItem(
            id = 0L,
            uid = "",
            summary = UUID.randomUUID().toString(),
            groupId = list1.id,
            authId = auth.id
        )

        // load items
        var items = this.toDoItemDAO.getAll(auth.id)
        assertEquals(0, items.size)
        var allItems = this.toDoItemDAO.getReallyAll(auth.id)
        assertEquals(0, allItems.size)


        // insert Item
        item1.id = this.toDoItemDAO.insertToDoItem(item1)

        // load items
        items = this.toDoItemDAO.getItemsOfList(auth.id, list1.id.toInt())
        assertNotEquals(0, items.size)
        items = this.toDoItemDAO.getItemsOfList(auth.id, list2.id.toInt())
        assertEquals(0, items.size)

        // update item
        item1.groupId = list2.id
        this.toDoItemDAO.updateToDoItem(item1)

        // load items
        items = this.toDoItemDAO.getItemsOfList(auth.id, list1.id.toInt())
        assertEquals(0, items.size)
        items = this.toDoItemDAO.getAllItemsOfList(auth.id, list2.id.toInt())
        assertNotEquals(0, items.size)

        var deletedItems = this.toDoItemDAO.getDeleted(auth.id)
        assertEquals(0, deletedItems.size)

        this.toDoItemDAO.deleteToDoItemTemporary(item1.id)

        deletedItems = this.toDoItemDAO.getDeleted(auth.id)
        assertNotEquals(0, deletedItems.size)

        // delete item
        this.toDoItemDAO.deleteToDoItem(item1)
        this.toDoItemDAO.deleteAll()

        // load items
        deletedItems = this.toDoItemDAO.getDeleted(auth.id)
        assertEquals(0, deletedItems.size)
        items = this.toDoItemDAO.getAll(auth.id)
        assertEquals(0, items.size)
        allItems = this.toDoItemDAO.getReallyAll(auth.id)
        assertEquals(0, allItems.size)
    }
}