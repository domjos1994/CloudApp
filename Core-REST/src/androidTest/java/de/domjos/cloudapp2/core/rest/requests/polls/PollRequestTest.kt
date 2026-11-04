/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.polls

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.model.polls.InputPoll
import de.domjos.cloudapp2.core.rest.model.polls.Poll
import de.domjos.cloudapp2.core.rest.model.polls.UpdatePoll
import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.rest.BuildConfig
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.flow.firstOrNull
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

            val result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll")).firstOrNull()
            assertNotNull(result)

            assertNotEquals(polls.size, pollRequest.getPolls().firstOrNull()?.size)

            pollRequest.deletePoll(result?.poll?.id ?: 0L).collect {  }

            assertEquals(polls.size, pollRequest.getPolls().firstOrNull()?.size)
        }
    }

    @Test
    fun testUpdatePoll() {
        runBlocking {

            val polls = mutableListOf<Poll>()

            // get all polls
            pollRequest.getPolls().collect { polls.addAll(it?.toList() ?: listOf()) }
            assertNotNull(polls)

            val result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll")).firstOrNull()
            assertNotNull(result)

            var poll = pollRequest.getPoll(result?.poll?.id?.toInt() ?: 0)
            assertNotNull(poll.firstOrNull()?.poll)
            val p = poll.firstOrNull()?.poll
            val config = poll.firstOrNull()?.poll?.configuration
            config?.description = "Test"
            pollRequest.updatePoll(poll.firstOrNull()?.poll?.id ?: 0, UpdatePoll(p!!, config!!)).firstOrNull()
            poll = pollRequest.getPoll(result?.poll?.id?.toInt() ?: 0)
            assertEquals("Test", poll.firstOrNull()?.poll?.configuration?.description)

            assertNotEquals(polls.size, pollRequest.getPolls().firstOrNull()?.size)



            pollRequest.deletePoll(result?.poll?.id ?: 0L).collect {  }

            assertEquals(polls.size, pollRequest.getPolls().firstOrNull()?.size)
        }
    }

    @Test
    fun testClonePoll() {
        runBlocking {
            var result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll")).firstOrNull()
            assertNotNull(result)
            val id = result?.poll?.id ?: 0

            result = pollRequest.clonePoll(id).firstOrNull()
            val newId = result?.poll?.id ?: 0
            assertNotEquals(0, id)
            assertNotEquals(0, newId)
            assertNotEquals(id, newId)

            pollRequest.deletePoll(id).firstOrNull()
            pollRequest.deletePoll(newId).firstOrNull()
        }
    }

    @Test
    fun testArchivePoll() {
        runBlocking {
            val result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll")).firstOrNull()
            assertNotNull(result)
            val id = result?.poll?.id ?: 0

            var poll = pollRequest.toggleArchived(id).firstOrNull()
            assertNotNull(poll)
            assertTrue(poll?.poll?.status?.isArchived == true)

            poll = pollRequest.toggleArchived(id).firstOrNull()
            assertNotNull(poll)
            assertFalse(poll?.poll?.status?.isArchived == true)


            pollRequest.deletePoll(id).firstOrNull()
        }
    }

    @Test
    fun testOpenClosePoll() {
        runBlocking {
            val result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll")).firstOrNull()
            assertNotNull(result)
            val id = result?.poll?.id ?: 0

            var poll = pollRequest.close(id).firstOrNull()
            assertNotNull(poll)
            assertTrue(poll?.poll?.status?.isExpired == true)

            poll = pollRequest.reopen(id).firstOrNull()
            assertNotNull(poll)
            assertFalse(poll?.poll?.status?.isExpired == true)


            pollRequest.deletePoll(id).firstOrNull()
        }
    }

    @Test
    fun testEmails() {
        runBlocking {
            val result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll")).firstOrNull()
            assertNotNull(result)
            val id = result?.poll?.id ?: 0

            val poll = pollRequest.listEmailAddresses(id).firstOrNull()
            assertNotNull(poll)

            pollRequest.deletePoll(id).firstOrNull()
        }
    }

    @Test
    fun testTransferOwnership() {
        runBlocking {
            val result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll")).firstOrNull()
            assertNotNull(result)
            val id = result?.poll?.id ?: 0
            assertEquals(BuildConfig.username, result?.poll?.owner?.id)

            var transfer = pollRequest.transferOwnershipOfPoll(id, BuildConfig.username2)
                .firstOrNull()
            assertTrue(transfer == true)

            transfer = pollRequest.transferOwnership(BuildConfig.username2, BuildConfig.username)
                .firstOrNull()
            assertTrue(transfer == true)

            pollRequest.deletePoll(id).firstOrNull()
        }
    }

    @Test
    fun testTrashPoll() {
        runBlocking {
            var result = pollRequest.insertPoll(InputPoll(title = "Test", type = "textPoll")).firstOrNull()
            assertNotNull(result)
            val id = result?.poll?.id ?: 0
            assertEquals(0, result?.poll?.status?.deletionDate ?: 0)

            result = pollRequest.trashOrUnTrashPoll(id).firstOrNull()
            assertEquals(null, result)

            pollRequest.deletePoll(id).firstOrNull()
        }
    }
}