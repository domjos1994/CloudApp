/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.BaseTest
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.data.Item
import junit.framework.TestCase.assertEquals
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DataDaoTest : BaseTest() {
    private lateinit var dataDao: DataDao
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

        this.dataDao = super.db.dataDao()
        val authenticationDAO = super.db.authenticationDao()
        auth.id = authenticationDAO.insertAuthentication(auth)
    }

    @After
    override fun after() {
        super.db.authenticationDao().deleteAuthentication(auth.id)
        super.after()
    }

    @Test
    fun testInsertDeleteData() {
        val item = Item(
            name = "test",
            directory = true,
            type = "",
            path = "test",
            authId = auth.id
        )

        this.dataDao.insertFile(item)

        var items = this.dataDao.getFiles(auth.id)
        assertNotEquals(0, items.size)

        val loadedItem = this.dataDao.getFileByPath(auth.id, item.path)
        assertNotNull(loadedItem)

        this.dataDao.deleteFiles(auth.id, -1)

        items = this.dataDao.getFiles(auth.id)
        assertEquals(0, items.size)
    }
}