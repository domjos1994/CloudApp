/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.RESTException
import de.domjos.cloudapp2.core.rest.model.room.RoomInput
import de.domjos.cloudapp2.core.rest.requests.chat.AvatarRequest
import de.domjos.cloudapp2.core.rest.requests.chat.RoomRequest
import de.domjos.cloudapp2.rest.BuildConfig
import kotlinx.coroutines.runBlocking

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*
import org.junit.Before
import java.util.UUID

/**
 * Tests for the Getting, Inserting and updating rooms
 * @see RoomRequest
 * @see AvatarRequest
 * @author Dominic Joas
 */
@RunWith(AndroidJUnit4::class)
class RoomRequestTest : BasicTest() {
    private var roomRequest: RoomRequest? = null
    private var roomRequest2: RoomRequest? = null
    private var avatarRequest: AvatarRequest? = null

    /**
     * Initialize Requests
     */
    @Before
    fun before() {
        roomRequest = RoomRequest(context!!, authentication)
        roomRequest2 = RoomRequest(context!!, authentication2)
        avatarRequest = AvatarRequest(context!!, authentication)
    }

    /**
     * Test Getting the Rooms
     * @see de.domjos.cloudapp2.core.rest.model.room.Room
     */
    @Test
    fun testGettingRooms() {
        runBlocking {

            // room-list shouldn't be null
            val asyncRooms = roomRequest?.getRooms()
            assertNotNull(asyncRooms)

            asyncRooms?.collect { rooms ->
                assertNotEquals(0, rooms.size)

                // search for domjos
                var hasDomjos = false
                rooms.forEach { room ->
                    if(room.name == BuildConfig.username) {
                        hasDomjos = true
                    }
                }
                assertTrue(hasDomjos)
            }
        }
    }

    /**
     * Test Getting Avatars
     */
    @Test
    fun testGettingAvatar() {
        runBlocking {

            // room-list shouldn't be null
            val asyncRooms = roomRequest?.getRooms()
            assertNotNull(asyncRooms)

            asyncRooms?.collect { rooms ->
                assertNotEquals(0, rooms.size)

                // compare bitmap
                rooms.forEach { room ->
                    val icon = avatarRequest?.getAvatar(room.token)
                    assertEquals(icon?.width, room.icon?.width)
                }
            }
        }
    }

    /**
     * Test insertion and deletion
     */
    @Test
    fun testInsertingDeletingGroupRoom() {
        runBlocking {

            // insert new room
            val inputRoom = RoomInput(
                roomType = 2,
                invite = BuildConfig.username,
                source = "",
                roomName = UUID.randomUUID().toString()
            )
            val newToken = roomRequest?.addRoom(inputRoom)

            assertThrows(RESTException::class.java) {
                roomRequest?.updatePassword(newToken!!, "test1234")
            }
            assertThrows(RESTException::class.java) {
                roomRequest?.updatePassword("", "test1234")
            }

            // room-list shouldn't be null
            var asyncRooms = roomRequest?.getRooms()
            assertNotNull(asyncRooms)

            // delete room
            roomRequest?.deleteRoom(newToken ?: "")

            // getting a new list
            asyncRooms = roomRequest?.getRooms()

            asyncRooms?.collect { rooms ->
                assertNotEquals(0, rooms.size)

                // list doesn't contain tokens
                val room = rooms.find { it.name == inputRoom.roomName }
                assertNull(room)
            }
        }
    }

    /**
     * Test insertion and deletion
     */
    @Test
    fun testInsertingDeletingPublicRoom() {
        runBlocking {

            // insert new room
            val inputRoom = RoomInput(
                roomType = 3,
                invite = BuildConfig.username,
                source = "",
                roomName = UUID.randomUUID().toString(),
                password = "1234Test_67h"
            )
            val newToken = roomRequest?.addRoom(inputRoom)
            roomRequest?.updatePassword(newToken!!, "test1234Test5678")

            // room-list shouldn't be null
            var asyncRooms = roomRequest?.getRooms()
            assertNotNull(asyncRooms)

            // delete room
            roomRequest?.deleteRoom(newToken ?: "")

            // getting a new list
            asyncRooms = roomRequest?.getRooms()

            asyncRooms?.collect { rooms ->
                assertNotEquals(0, rooms.size)

                // list doesn't contain tokens
                val room = rooms.find { it.name == inputRoom.roomName }
                assertNull(room)
            }
        }
    }

    /**
     * Test insertion and deletion
     */
    @Test
    fun testInsertingDeletingUserRoom() {
        runBlocking {

            // insert new room
            val inputRoom = RoomInput(
                roomType = 1,
                invite = BuildConfig.username2,
                source = "",
                roomName = UUID.randomUUID().toString()
            )
            val newToken = roomRequest?.addRoom(inputRoom)
            assertNotNull(newToken)

            // room-list shouldn't be null
            var asyncRooms = roomRequest?.getRooms()
            assertNotNull(asyncRooms)

            // delete room
            assertThrows(RESTException::class.java) {
                roomRequest?.deleteRoom(newToken ?: "")
            }
            roomRequest?.removeFromConversation(newToken ?: "")

            // getting a new list
            asyncRooms = roomRequest?.getRooms()

            asyncRooms?.collect { rooms ->
                assertNotEquals(0, rooms.size)

                // list doesn't contain tokens
                val room = rooms.find { it.name == inputRoom.roomName }
                assertNull(room)
            }
        }
    }

    /**
     * Test updating
     */
    @Test
    fun testUpdateRoom() {
        runBlocking {

            // insert new room
            val inputRoom = RoomInput(2, BuildConfig.username, "", UUID.randomUUID().toString())
            var token = roomRequest?.addRoom(inputRoom) ?: ""

            // room-list shouldn't be null
            var asyncRooms = roomRequest?.getRooms()
            assertNotNull(asyncRooms)

            // change description
            roomRequest?.updateDescription(token, "This is a Test!")

            // getting a new list
            asyncRooms = roomRequest?.getRooms()
            assertNotNull(asyncRooms)

            asyncRooms?.collect { rooms ->
                assertNotEquals(0, rooms.size)

                // item has new description
                var hasRoom = false
                rooms.forEach { room ->
                    if(room.description == "This is a Test!") {
                        hasRoom = true
                    }
                }
                assertTrue(hasRoom)
            }

            // change name
            val newName = UUID.randomUUID().toString()
            roomRequest?.renameRoom(token, newName)

            // getting a new list
            asyncRooms = roomRequest?.getRooms()
            assertNotNull(asyncRooms)

            asyncRooms?.collect { rooms ->
                assertNotEquals(0, rooms.size)

                val room = rooms.find { it.name == newName }
                assertNotNull(room)
                token = room?.token ?: ""
            }

            // delete room
            roomRequest?.deleteRoom(token)

            // getting a new list
            asyncRooms = roomRequest?.getRooms()

            asyncRooms?.collect { rooms ->
                assertNotEquals(0, rooms.size)

                val room = rooms.find { it.name == newName }
                assertNull(room)
            }
        }
    }

    @Test
    fun testAddRoomValidation() {
        runBlocking {
            val wrongPassword = RoomInput(roomType = 3, invite = BuildConfig.username2, source = "", roomName = "", password = "1234")
            assertThrows(RESTException::class.java) { roomRequest?.addRoom(wrongPassword) }
            val emptyName = RoomInput(roomType = 3, invite = BuildConfig.username2, source = "", roomName = "", password = null)
            assertThrows(RESTException::class.java) { roomRequest?.addRoom(emptyName) }
            val invalidType = RoomInput(roomType = 99, invite = BuildConfig.username2, source = "", roomName = "", password = null)
            assertThrows(RESTException::class.java) { roomRequest?.addRoom(invalidType) }
            val notExists = RoomInput(roomType = 99, invite = "dummyJoe", source = "", roomName = "", password = null)
            assertThrows(RESTException::class.java) { roomRequest?.addRoom(notExists) }
        }
    }

    @Test
    fun testUpdateRoomValidation() {
        runBlocking {
            val room = RoomInput(roomType = 1, invite = BuildConfig.username2, source = "", roomName = "AwesomeRoom")
            val token = roomRequest?.addRoom(room)
            assertNotNull(token)

            assertThrows(RESTException::class.java) { roomRequest2?.updateDescription(token!!, "Test") }
            assertThrows(RESTException::class.java) { roomRequest2?.renameRoom(token!!, "Test") }
            assertThrows(RESTException::class.java) { roomRequest2?.deleteRoom(token!!) }
            roomRequest?.removeFromConversation(token!!)
        }
    }
}