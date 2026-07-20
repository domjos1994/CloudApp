/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.data.BuildConfig
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.room.Room
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject
import kotlin.time.Duration

@HiltAndroidTest
class ChatRepositoryTest {
    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var authenticationRepository: AuthenticationRepository

    @Inject
    lateinit var roomRepository: RoomRepository

    @Inject
    lateinit var chatRepository: ChatRepository

    private lateinit var authentication: Authentication
    private var room: Room? = null


    @Before
    fun before() {
        hiltRule.inject()

        runTest {
            authentication = AuthenticationRepositoryTest.createAndSelect(authenticationRepository)
            roomRepository.changeAccount(authentication)

            room = RoomRepositoryTest.addRoom(roomRepository, 1, BuildConfig.username2)
            chatRepository.token = room?.token ?: ""
        }
    }

    @After
    fun after() {
        runTest {
            RoomRepositoryTest.deleteAll(roomRepository)

            AuthenticationRepositoryTest.deleteAuthentication(authenticationRepository)
        }
    }

    @Test
    fun testChatting() = runTest(timeout = Duration.INFINITE) {
        val messages = chatRepository.initChats()
        assertNotNull(messages)

        chatRepository.postChat("This is a Test!")
        val newMessages = chatRepository.initChats()
        assertNotNull(newMessages)
        assertNotEquals(messages.last().id, newMessages.last().id)
    }

    @Test
    fun testEditChatting() = runTest(timeout = Duration.INFINITE) {
        val messages = chatRepository.initChats()
        assertNotNull(messages)

        chatRepository.postChat("This is a Test!")
        val newMessages = chatRepository.initChats()
        val msg = newMessages.last()
        assertNotNull(newMessages)
        assertNotEquals(messages.last().id, msg.id)

        val m = "This is a Test2!"
        chatRepository.updateChat("${msg.id}", m)
        val newMessages2 = chatRepository.initChats()
        val msg2 = newMessages2.last { msg -> msg.messageType.lowercase() != "system" }
        assertEquals(msg2.message, m)
    }

    @Test
    fun testUser() = runTest(timeout = Duration.INFINITE) {
        chatRepository.lookIntoFuture = 0
        val messages = chatRepository.initChats()
        assertNotNull(messages)

        val request = chatRepository.request
        assertNotNull(request)

        val user = chatRepository.getUserName()
        assertNotNull(user)

        chatRepository.shareFile("/media/joel-durkee-7bQIFzFlt18-unsplash.jpg", "joel")
        val newMessages = chatRepository.initChats()
        assertNotNull(newMessages)
    }
}