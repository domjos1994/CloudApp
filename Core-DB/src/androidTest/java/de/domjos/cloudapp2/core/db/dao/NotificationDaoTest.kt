/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.BaseTest
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.notifications.Action
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import junit.framework.TestCase.assertEquals
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationDaoTest : BaseTest() {
    private lateinit var notificationDao: NotificationDao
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

        this.notificationDao = super.db.notificationDao()
        val authenticationDAO = super.db.authenticationDao()
        auth.id = authenticationDAO.insertAuthentication(auth)
    }

    @After
    override fun after() {
        super.db.authenticationDao().deleteAuthentication(auth.id)
        super.after()
    }

    @Test
    fun testNotifications() {
        var size = this.notificationDao.getAll(auth.id).size

        val notification = Notification(id = 0L, notificationId = 0L, authId = auth.id)
        notification.id = this.notificationDao.insertNotification(notification)
        assertNotEquals(0, notification.id)

        assertNotEquals(size, this.notificationDao.getAll(auth.id).size)

        var actions = this.notificationDao.getActions(notification.id)
        assertEquals(0, actions.size)

        val action = Action(notificationId = notification.id)
        action.id = this.notificationDao.insertAction(action)
        assertNotEquals(0, action.id)

        actions = this.notificationDao.getActions(notification.id)
        assertNotEquals(0, actions.size)

        this.notificationDao.deleteNotifications(auth.id)
        size = this.notificationDao.getAll(auth.id).size
        assertEquals(0, size)
    }
}