/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.polls

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.model.polls.InputPoll
import de.domjos.cloudapp2.core.rest.model.polls.Poll
import de.domjos.cloudapp2.core.rest.model.polls.PollData
import de.domjos.cloudapp2.core.rest.model.polls.UpdatePoll
import de.domjos.cloudapp2.core.rest.BasicTest
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PollRequestTest : BasicTest() {

    private lateinit var pollRequest: PollRequest

    @Before
    fun before() {
        this.pollRequest = PollRequest(authentication)
    }

    @Test
    fun testInsertAndDeletePoll() {
        runBlocking {

            val polls = mutableListOf<Poll>()

            // get all polls
            pollRequest.getPolls().collect { polls.addAll(it?.toList() ?: listOf()) }
            assertNotNull(polls)

            val result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll"))
            var pollData: PollData? = null
            result.collect { data ->
                assertNotNull(data)
                pollData = data!!
            }

            assertNotEquals(polls.size, pollRequest.getPolls().first()?.size)

            pollRequest.deletePoll(pollData?.poll?.id ?: 0L).collect {  }

            assertEquals(polls.size, pollRequest.getPolls().first()?.size)
        }
    }

    @Test
    fun testUpdatePoll() {
        runBlocking {

            val polls = mutableListOf<Poll>()

            // get all polls
            pollRequest.getPolls().collect { polls.addAll(it?.toList() ?: listOf()) }
            assertNotNull(polls)

            val result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll"))
            var pollData: PollData? = null
            result.collect { data ->
                assertNotNull(data)
                pollData = data!!
            }

            var poll = pollRequest.getPoll(pollData?.poll?.id?.toInt() ?: 0)
            assertNotNull(poll.first()?.poll)
            val p = poll.first()?.poll
            val config = poll.first()?.poll?.configuration
            config?.description = "Test"
            pollRequest.updatePoll(poll.first()?.poll?.id ?: 0, UpdatePoll(p!!, config!!)).collect{}
            poll = pollRequest.getPoll(pollData?.poll?.id?.toInt() ?: 0)
            assertEquals("Test", poll.first()?.poll?.configuration?.description)

            assertNotEquals(polls.size, pollRequest.getPolls().first()?.size)



            pollRequest.deletePoll(pollData?.poll?.id ?: 0L).collect {  }

            assertEquals(polls.size, pollRequest.getPolls().first()?.size)
        }
    }

    @Test
    fun testClonePoll() {
        runBlocking {
            var pollData: PollData? = null
            var result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll"))
            result.collect { pollData = it }
            assertNotNull(pollData)
            val id = pollData?.poll?.id ?: 0

            result = pollRequest.clonePoll(id)
            result.collect { pollData = it }
            val newId = pollData?.poll?.id ?: 0
            assertNotEquals(0, id)
            assertNotEquals(0, newId)
            assertNotEquals(id, newId)

            pollRequest.deletePoll(id).collect {  }
            pollRequest.deletePoll(newId).collect {  }
        }
    }

    @Test
    fun testTrashPoll() {
        runBlocking {
            var pollData: PollData? = null
            val result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll"))
            result.collect { pollData = it }
            assertNotNull(pollData)
            val id = pollData?.poll?.id ?: 0
            assertEquals(0, pollData?.poll?.status?.deletionDate ?: 0)

            pollRequest.trashOrUnTrashPoll(id).collect { pollData = it }
            assertEquals(null, pollData)

            pollRequest.deletePoll(id).collect {  }
        }
    }

    @Test
    fun testEnums() {
        runBlocking {
            var data: List<String>? = listOf()
            pollRequest.getEnums().collect { data = it }
            assertEquals(emptyList<String>(), data)
        }
    }
}