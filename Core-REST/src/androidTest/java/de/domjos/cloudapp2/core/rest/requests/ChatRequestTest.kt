/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.room.RoomInput
import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.RESTException
import de.domjos.cloudapp2.core.rest.requests.chat.ChatRequest
import de.domjos.cloudapp2.core.rest.requests.chat.RoomRequest
import de.domjos.cloudapp2.rest.BuildConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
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
        val roomRequest = RoomRequest(authentication)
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
            var chats = domjosRequest.getChats(lookIntoFuture = 1, token = token, lastKnownMessageId = msgId)
            var lastMessage = chats[0].message
            assertEquals(chat, lastMessage)

            // create message and send to admin
            val chatR = "Hello! ${sdf.format(Date())}"
            domjosRequest.insertChats(token, chatR)

            // compare with chats from admin
            chats = adminRequest.getChats(lookIntoFuture = 1, token = token, lastKnownMessageId = msgId)
            lastMessage = chats[0].message
            assertEquals(chatR, lastMessage)

            roomRequest.removeFromConversation(token)
        }
    }

    @Test
    fun testUpdateChat() {
        // initialize requests
        val roomRequest = RoomRequest(authentication)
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
            val chats = adminRequest.getChats(lookIntoFuture = 1, token = token, lastKnownMessageId = msgId)
            val lastMessage = chats[0]
            assertEquals(chat, lastMessage.message)


            val chat2 = "This is a new message2!"
            adminRequest.updateChats(token, lastMessage.id.toString(), chat2, lastKnownMessageId = msgId)
        }
    }
}