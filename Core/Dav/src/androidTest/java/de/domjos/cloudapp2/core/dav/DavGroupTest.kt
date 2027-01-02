/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav

import android.Manifest
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import de.domjos.cloudapp2.core.dav.CalDav.Companion.V_ALL
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.dav.BuildConfig
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DavGroupTest {

    private lateinit var calDav: CalDav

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
        this.calDav = CalDav(
            url = url,
            userName = userName,
            password = password,
            type = V_ALL
        )
    }

    @Test
    fun getAllGroups() {
        val groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
    }

    @Test
    fun testWorkFlow() {
        var groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count = groups.count()

        val uid = UUID.randomUUID().toString()
        val group = Group(uid, uid, "", "#ffffff").apply {
            isEvent = true
            isContact = true
            isToDo = true
        }
        calDav.insertGroup(group)

        groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count2 = groups.count()
        assertNotEquals(count, count2)
        val find = groups.find { it.name == uid }
        assertNotNull(find)

        assertTrue(find!!.isEvent)
        assertTrue(find.isContact)
        assertTrue(find.isToDo)

        calDav.deleteGroup(find)

        groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count3 = groups.count()
        assertNotEquals(count2, count3)
        assertEquals(count, count3)
    }



    @Test
    fun testToDo() {
        var groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count = groups.count()

        val uid = UUID.randomUUID().toString()
        val group = Group(uid, uid, "", "#ffffff").apply {
            isEvent = false
            isContact = false
            isToDo = true
        }
        calDav.insertGroup(group)

        groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count2 = groups.count()
        assertNotEquals(count, count2)
        val find = groups.find { it.name == uid }
        assertNotNull(find)

        assertTrue(find!!.isEvent)
        assertFalse(find.isContact)
        assertTrue(find.isToDo)

        calDav.deleteGroup(find)

        groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count3 = groups.count()
        assertNotEquals(count2, count3)
        assertEquals(count, count3)
    }



    @Test
    fun testAddressBook() {
        var groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count = groups.count()

        val uid = UUID.randomUUID().toString()
        val group = Group(uid, uid, "", "#ffffff").apply {
            isEvent = false
            isContact = true
            isToDo = false
        }
        calDav.insertGroup(group)

        groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count2 = groups.count()
        assertNotEquals(count, count2)
        val find = groups.find { it.name == uid }
        assertNotNull(find)

        assertFalse(find!!.isEvent)
        assertTrue(find.isContact)
        assertFalse(find.isToDo)

        calDav.deleteGroup(find)

        groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count3 = groups.count()
        assertNotEquals(count2, count3)
        assertEquals(count, count3)
    }



    @Test
    fun testAddressBookEvent() {
        var groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count = groups.count()

        val uid = UUID.randomUUID().toString()
        val group = Group(uid, uid, "", "#ffffff").apply {
            isEvent = true
            isContact = true
            isToDo = false
        }
        calDav.insertGroup(group)

        groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count2 = groups.count()
        assertNotEquals(count, count2)
        val find = groups.find { it.name == uid }
        assertNotNull(find)

        assertTrue(find!!.isEvent)
        assertTrue(find.isContact)

        assertTrue(find.isToDo)

        calDav.deleteGroup(find)

        groups = calDav.getAllGroups()
        assert(groups.isNotEmpty())
        val count3 = groups.count()
        assertNotEquals(count2, count3)
        assertEquals(count, count3) 
    }

    @Test
    fun testInsertUpdateAddressBook() {

        // create a group
        val uuid = UUID.randomUUID().toString()
        val group = Group(uuid, uuid, "", "", "#ffffff").apply { isContact = true }
        group.pathContacts = calDav.insertAddressBook(group)

        val uuid2 = UUID.randomUUID().toString()
        group.label = uuid2
        calDav.updateDavGroup(group)

        var find = calDav.getAllGroups().find { it.label == uuid2 }
        assertNotNull(find)

        calDav.deleteGroup(find!!)

        find = calDav.getAllGroups().find { it.label == uuid2 }
        assertNull(find)
    }
}