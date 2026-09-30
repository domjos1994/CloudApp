/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Date
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Duration

@HiltAndroidTest
class SearchRepositoryTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var authenticationRepository: AuthenticationRepository

    @Inject
    lateinit var calendarRepository: CalendarRepository

    @Inject
    lateinit var searchRepository: SearchRepository

    @Inject
    lateinit var groupRepository: DavGroupRepository

    private lateinit var authentication: Authentication
    private lateinit var group: Group

    @Before
    fun before() {
        hiltRule.inject()

        runTest {
            authentication = AuthenticationRepositoryTest.createAndSelect(authenticationRepository)
            searchRepository.changeAccount(authentication)
            calendarRepository.changeAccount(authentication)

            groupRepository.init()
            val uuid = UUID.randomUUID().toString()
            groupRepository.insertOrUpdateGroup(
                Group(uuid, uuid).apply {
                    isEvent = true
                    isContact = true
                    isToDo = true
                }
            )
            group = groupRepository.getGroups().first()
        }
    }

    @After
    fun after() {
        runTest {
            groupRepository.deleteGroup(group)
            AuthenticationRepositoryTest.deleteAuthentication(authenticationRepository)
        }
    }

    @Test
    fun testCalendarSearch() = runTest(timeout = Duration.INFINITE) {
        val groupId = calendarRepository.getGroups().first().id
        val event = CalendarEvent(from = Date(), to = Date(), title = "Test", groupId = groupId)
        val id = calendarRepository.insert(event)

        var result = searchRepository.search("tes", CalendarEvent::class)
        assertEquals(1, result.size)

        result = searchRepository.search("title:tes;from:2026", CalendarEvent::class)
        assertEquals(1, result.size)

        result = searchRepository.search("title:tes,g;from:2026", CalendarEvent::class)
        assertEquals(0, result.size)

        result = searchRepository.search("title:tes g;from:2026", CalendarEvent::class)
        assertEquals(1, result.size)

        calendarRepository.delete(event.copy(id = id), true)
    }
}