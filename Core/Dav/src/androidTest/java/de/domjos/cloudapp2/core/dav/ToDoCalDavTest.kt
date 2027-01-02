/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav

import android.Manifest
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.core.dav.model.todo.Todo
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
import java.util.Date
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ToDoCalDavTest {
    private lateinit var toDoCalDav: ToDoCalDav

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
        this.toDoCalDav = ToDoCalDav(url, userName, password)
    }

    @Test
    fun testGettingGroups() {
        runBlocking {
            val lst = toDoCalDav.getGroups()
            assertNotNull(lst)
        }
    }

    @Test
    fun testInsertingDeletingGroups() {
        runBlocking {
            // get items
            val lst = toDoCalDav.getGroups()
            val count = lst.size

            // insert items
            val uuid = UUID.randomUUID().toString()
            val color = "#ff43ff"
            val lists = Group(name = uuid, color = color, label = uuid)
            lists.writeContent = true
            toDoCalDav.insertGroup(lists)

            // compare items
            val find = toDoCalDav.getGroups().find { it.name == uuid }
            assertNotNull(find)
            assertEquals(color, find?.color)


            // delete items
            toDoCalDav.deleteGroup(lists)
            assertEquals(count, toDoCalDav.getGroups().size)
        }
    }

    @Test
    fun testUpdateToDoList() {
        runBlocking {
            // get items
            val lst = toDoCalDav.getGroups()
            val count = lst.size

            // create uuids
            val old = UUID.randomUUID().toString()
            val new = UUID.randomUUID().toString()

            // insert items
            var list = Group(old, "#ff00ff", "")
            list.writeContent = true
            list = toDoCalDav.insertGroup(list)

            // compare items
            assertNotEquals(count, toDoCalDav.getGroups().size)

            // update item
            list.label = new
            toDoCalDav.updateGroup(list)

            // find item
            val groups = toDoCalDav.getGroups()
            val find = groups.find { it.label == new }
            assertNotNull(find)

            // delete items
            toDoCalDav.deleteGroup(list)
            assertEquals(count, toDoCalDav.getGroups().size)
        }
    }

    @Test
    fun testGettingToDos() {
        runBlocking {
            // todos
            val toDos = toDoCalDav.getToDos({_,_->}, "")
            assertNotNull(toDos)
        }
    }

    @Test
    fun testInsertingDeletingToDos() {
        runBlocking {

            // new uuid and new todolist
            var uuid = UUID.randomUUID().toString().lowercase()
            var todoList = Group(uuid, "", "")
            todoList.writeContent = true
            todoList = toDoCalDav.insertGroup(todoList)

            // create to Do
            val dt = Date()
            uuid = UUID.randomUUID().toString()
            val todo = Todo(
                uuid, dt, dt, uuid, dt, dt, "IN-PROCESS", 30, 2,
                "", "", "test, test-1", "", todoList
            )
            toDoCalDav.insertToDo(todoList, todo)

            // find item
            var items = toDoCalDav.getToDos(todoList, {_,_->}, "")
            var find = items.find { it.summary == uuid }
            assertNotNull(find)

            toDoCalDav.deleteToDo(todoList, find!!)

            // find item
            items = toDoCalDav.getToDos(todoList, {_,_->}, "")
            find = items.find { it.summary == uuid }
            assertNull(find)

            // delete item
            toDoCalDav.deleteGroup(todoList)
        }
    }

    @Test
    fun testToDoValues() {
        runBlocking {

            // new uuid and new todolist
            val uuid = UUID.randomUUID().toString().lowercase()
            var todoList = Group(uuid, "", "")
            todoList.writeContent = true
            todoList = toDoCalDav.insertGroup(todoList)

            // create to Do
            val start = Date()
            val end = Date()
            val created = Date()
            val summary = UUID.randomUUID().toString()
            val status = "IN-PROCESS"
            val completed = 42
            val priority = 5
            val location = "Online"
            val url = "https://google.com"
            val categories = "test-1, test-2"


            val todo = Todo(
                uuid, created, created, summary, start, end, status, completed,
                priority, location, url, categories, "", todoList
            )
            toDoCalDav.insertToDo(todoList, todo)

            // find item
            var items = toDoCalDav.getToDos(todoList, {_,_->}, "")
            var find = items.find { it.summary == summary }
            assertNotNull(find)
            assertEquals(summary, find?.summary)
            assertEquals(status, find?.status)
            assertEquals(completed, find?.completed)
            assertEquals(priority, find?.priority)
            assertEquals(location, find?.location)
            assertEquals(url, find?.url)
            assertEquals(categories, find?.categories)
            toDoCalDav.deleteToDo(todoList, find!!)

            // find item
            items = toDoCalDav.getToDos(todoList, {_,_->}, "")
            find = items.find { it.summary == summary }
            assertNull(find)

            // delete item
            toDoCalDav.deleteGroup(todoList)
        }
    }

    @Test
    fun testUpdatingToDos() {
        runBlocking {

            // new uuid and new todolist
            var uuid = UUID.randomUUID().toString().lowercase()
            var todoList = Group(uuid, "", "")
            todoList.writeContent = true
            todoList = toDoCalDav.insertGroup(todoList)

            // create to Do
            val dt = Date()
            uuid = UUID.randomUUID().toString()
            var todo = Todo(
                uuid, dt, dt, uuid, dt, dt, "IN-PROCESS", 30, 2,
                "", "", "test, test-1", "", todoList
            )
            todo = toDoCalDav.insertToDo(todoList, todo)

            val code = todo.hashCode()
            assertNotEquals(-1, code)
            val copy = todo.copy(created = Date())
            assertFalse(todo == copy)

            // find item
            var items = toDoCalDav.getToDos(todoList, {_,_->}, "")
            var find = items.find { it.summary == uuid }
            assertNotNull(find)

            // update item
            val new = UUID.randomUUID().toString()
            todo.summary = new
            toDoCalDav.updateToDo(todoList, todo)

            val state = toDoCalDav.checkTodo(todo)
            assertFalse(state)

            // search new name
            items = toDoCalDav.getToDos(todoList, {_,_->}, "")
            find = items.find { it.summary == new }
            assertNotNull(find)

            toDoCalDav.deleteToDo(todoList, find!!)

            // find item
            items = toDoCalDav.getToDos(todoList, {_,_->}, "")
            find = items.find { it.summary == uuid }
            assertNull(find)

            // delete item
            toDoCalDav.deleteGroup(todoList)
        }
    }
}