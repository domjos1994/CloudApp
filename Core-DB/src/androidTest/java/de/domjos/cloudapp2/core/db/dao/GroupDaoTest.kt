/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.BaseTest
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import junit.framework.TestCase.assertEquals
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GroupDaoTest : BaseTest() {
    private lateinit var groupDAO: GroupDAO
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

        this.groupDAO = super.db.groupDao()
        val authenticationDAO = super.db.authenticationDao()
        auth.id = authenticationDAO.insertAuthentication(auth)
    }

    @After
    override fun after() {
        super.db.authenticationDao().deleteAuthentication(auth.id)
        super.after()
    }

    @Test
    fun testInsertDeletingGroup() {
        val group = Group(name = "Test", type = "test", authId = auth.id)
        group.id = this.groupDAO.insert(group)

        var groups = this.groupDAO.getGroups(auth.id, "test")
        assertNotEquals(0, groups.size)

        group.type = "test2"
        this.groupDAO.update(group)
        groups = this.groupDAO.getGroups(auth.id, "test")
        assertEquals(0, groups.size)
        groups = this.groupDAO.getGroups(auth.id, "test2")
        assertNotEquals(0, groups.size)

        this.groupDAO.delete(group)
        groups = this.groupDAO.getGroups(auth.id, "test2")
        assertEquals(0, groups.size)

        this.groupDAO.deleteAll()
    }
}