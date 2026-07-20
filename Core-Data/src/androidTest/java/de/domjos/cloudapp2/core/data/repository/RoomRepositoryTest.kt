/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.room.Room
import de.domjos.cloudapp2.core.rest.model.room.RoomInput
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Duration

@HiltAndroidTest
class RoomRepositoryTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var authenticationRepository: AuthenticationRepository

    @Inject
    lateinit var roomRepository: RoomRepository

    private lateinit var authentication: Authentication

    @Before
    fun before() {
        hiltRule.inject()

        runTest {
            authentication = AuthenticationRepositoryTest.createAndSelect(authenticationRepository)
            roomRepository.changeAccount(authentication)

            deleteAll(roomRepository)
        }
    }

    @After
    fun after() {
        runTest {
            AuthenticationRepositoryTest.deleteAuthentication(authenticationRepository)
        }
    }

    companion object {

        private suspend fun getRooms(roomRepository: RoomRepository): List<Room> {
            var rooms = listOf<Room>()
            roomRepository.reload().collect {
                rooms = it
            }
            return rooms
        }

        suspend fun deleteAll(roomRepository: RoomRepository) {
            val items = getRooms(roomRepository)
            items.forEach {
                try {
                    roomRepository.deleteRoom(it)
                } catch (_: Exception) {}
            }
        }

        suspend fun addRoom(roomRepository: RoomRepository, type: Int, invite: String): Room? {
            val name = UUID.randomUUID().toString()
            val room = RoomInput(roomType = type, roomName = name, invite = invite)
            roomRepository.insertRoom(room)

            val newRooms = getRooms(roomRepository)
            assertNotNull(newRooms)
            return newRooms.find { it.name == invite.ifEmpty { name } }
        }
    }

    @Test
    fun testInsertDeleteUserRoom() = runTest(timeout = Duration.INFINITE) {
        val rooms = getRooms(roomRepository)
        assertNotNull(rooms)

        val users = roomRepository.getUsers()
        assertNotNull(users)

        val room = addRoom(roomRepository, 1, users.firstOrNull().toString())
        assertNotNull(room)

        roomRepository.deleteRoom(room!!)

        val newRooms = getRooms(roomRepository)
        assertNotNull(newRooms)
        assertEquals(newRooms.size, rooms.size)
    }

    @Test
    fun testInsertDeleteGroupRoom() = runTest(timeout = Duration.INFINITE) {
        val rooms = getRooms(roomRepository)
        assertNotNull(rooms)

        val groups = roomRepository.getGroups()
        assertNotNull(groups)

        val room = addRoom(roomRepository, 2, groups.firstOrNull().toString())
        assertNotNull(room)

        roomRepository.deleteRoom(room!!)

        val newRooms = getRooms(roomRepository)
        assertNotNull(newRooms)
        assertEquals(newRooms.size, rooms.size)
    }

    @Test
    fun testUpdatingPublicRoom() = runTest(timeout = Duration.INFINITE) {
        val rooms = getRooms(roomRepository)
        assertNotNull(rooms)

        val users = roomRepository.getUsers()
        assertNotNull(users)

        var found = addRoom(roomRepository, 3, "")
        assertNotNull(found)

        roomRepository.updateRoom(found?.token ?: "", name = "Test", description = "Test", password = UUID.randomUUID().toString())
        var newRooms = getRooms(roomRepository)
        assertNotNull(newRooms)
        assertNotEquals(newRooms.size, rooms.size)
        found = newRooms.find { it.name == "Test" }

        roomRepository.deleteRoom(found!!)

        newRooms = getRooms(roomRepository)
        assertNotNull(newRooms)
        assertEquals(newRooms.size, rooms.size)
    }

    @Test
    fun testGetRoomVersion() = runTest(timeout = Duration.INFINITE) {
        val version = roomRepository.getRoomVersion()
        assertNotNull(version)
        assertNotEquals(version, "")

        val user = roomRepository.getUser()
        assertNotNull(user)

        assertTrue(roomRepository.hasAuthentications())
    }
}