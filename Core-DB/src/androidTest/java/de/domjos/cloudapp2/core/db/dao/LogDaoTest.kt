/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.BaseTest
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Log
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

@RunWith(AndroidJUnit4::class)
class LogDaoTest : BaseTest() {
    private lateinit var logDAO: LogDAO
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

        this.logDAO = super.db.logDao()
        val authenticationDAO = super.db.authenticationDao()
        auth.id = authenticationDAO.insertAuthentication(auth)
    }

    @After
    override fun after() {
        super.db.authenticationDao().deleteAuthentication(auth.id)
        super.after()
    }

    @Test
    fun testLogging() {
        runBlocking {
            // delete all
            logDAO.deleteAll()

            var logs = logDAO.getAll()
            val allLogs = logDAO.getReallyAll()
            assertEquals(logs.size, allLogs.size)

            val log = Log(date = Date(), itemType = "test1", messageType = "test2", message = "this is a test")
            logDAO.insertItem(log)

            logs = logDAO.getAll()
            assertNotEquals(logs.size, allLogs.size)

            logs = logDAO.getItemsByItemType("test1")
            assertNotEquals(logs.size, allLogs.size)

            logs = logDAO.getItemsByMessageType("test2")
            assertNotEquals(logs.size, allLogs.size)

            logDAO.deleteItemsByItemType("test1")

            logs = logDAO.getItemsByItemType("test1")
            assertEquals(logs.size, allLogs.size)

            logDAO.delete(log)
        }
    }
}