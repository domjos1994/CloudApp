/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.chats

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.room.RoomInput
import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.model.shares.InsertShare
import de.domjos.cloudapp2.core.rest.requests.ShareRequest
import de.domjos.cloudapp2.rest.BuildConfig
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Test chatting with users
 */
@RunWith(AndroidJUnit4::class)
class ChatRequestTest : BasicTest() {

    @Test
    fun testChatting() {
        // initialize requests
        val roomRequest = RoomRequest(context = context!!, authentication = authentication)
        val adminRequest = ChatRequest(authentication)
        val domjosRequest = ChatRequest(
            Authentication(
                0L, "N28D", BuildConfig.url,
                BuildConfig.username2, BuildConfig.password2,
                true, "", null
            )
        )

        runBlocking {

            // get token of room
            var token = ""
            var msgId = 0

            // create room
            roomRequest.addRoom(RoomInput(1, BuildConfig.username2, "", UUID.randomUUID().toString()))
            val asyncRooms = roomRequest.getRooms()
            asyncRooms.collect { rooms ->
                rooms.forEach { room ->
                    if(room.name == BuildConfig.username2) {
                        token = room.token
                        msgId = room.lastMessage.id
                    }
                }
            }
            assertNotEquals("", token)

            // create message and send to domjos
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val chat = "Hello, this is a test! ${sdf.format(Date())}"
            adminRequest.insertChats(token, chat)

            // compare with chats from domjos
            var chats = domjosRequest.getChats(token = token, lastKnownMessageId = msgId)
            var lastMessage = chats.last().message
            assertEquals(chat, lastMessage)

            // create message and send to admin
            val chatR = "Hello! ${sdf.format(Date())}"
            domjosRequest.insertChats(token, chatR)

            // compare with chats from admin
            chats = adminRequest.getChats(token = token, lastKnownMessageId = msgId)
            lastMessage = chats.last().message
            assertEquals(chatR, lastMessage)

            roomRequest.removeFromConversation(token)
        }
    }

    @Test
    fun testUpdateChat() {
        // initialize requests
        val roomRequest = RoomRequest(context = context!!, authentication = authentication)
        val adminRequest = ChatRequest(authentication)

        runBlocking {
            // get token of room
            var token = ""
            var msgId = 0

            // create room
            roomRequest.addRoom(RoomInput(1, BuildConfig.username2, "", UUID.randomUUID().toString()))
            val asyncRooms = roomRequest.getRooms()
            asyncRooms.collect { rooms ->
                rooms.forEach { room ->
                    if(room.name == BuildConfig.username2) {
                        token = room.token
                        msgId = room.lastMessage.id
                    }
                }
            }
            assertNotEquals("", token)

            val chat = "Hello, this is a test!"
            adminRequest.insertChats(token, chat, lastKnownMessageId = msgId)

            // compare with chats from admin
            val chats = adminRequest.getChats(token = token, lastKnownMessageId = msgId)
            val lastMessage = chats.last()
            assertEquals(chat, lastMessage.message)


            val chat2 = "This is a new message2!"
            adminRequest.updateChats(token, lastMessage.id.toString(), chat2, lastKnownMessageId = msgId)
        }
    }

    @Test
    fun testSharingFile() {
        // initialize requests
        val imgPath = "/media/joel-durkee-7bQIFzFlt18-unsplash.jpg"
        val share = ShareRequest(authentication = authentication)
        val roomRequest = RoomRequest(context = context!!, authentication = authentication)
        val adminRequest = ChatRequest(authentication)

        runBlocking {
            val token = roomRequest.addRoom(RoomInput(1, BuildConfig.username2, "", UUID.randomUUID().toString()))
            assertNotNull(token)

            val result = share.addShare(
                InsertShare(
                    path = imgPath, shareType = 10, shareWith = token, note = "",
                    permissions = 1, password = null, expireDate = ""
                )
            ).firstOrNull()
            assertNotNull(result)

            val messages = adminRequest.getChats(token)
            assertNotEquals(0, messages.size)
            assertTrue(messages.any { it.message.contains("|") })

            roomRequest.removeFromConversation(token)
            share.deleteShare(result?.id ?: 0L).firstOrNull()
        }
    }
}