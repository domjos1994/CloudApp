/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.polls

import de.domjos.cloudapp2.core.rest.model.polls.InputPoll
import de.domjos.cloudapp2.core.rest.model.polls.PollData
import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.model.polls.InputOption
import de.domjos.cloudapp2.core.rest.model.polls.UpdatePoll
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import java.util.UUID

class OptionsRequestTest : BasicTest() {
    private lateinit var optionRequest: OptionRequest
    private lateinit var pollRequest: PollRequest
    private var pollData: PollData? = null

    @Before
    fun before() {
        pollRequest = PollRequest(authentication)
        optionRequest = OptionRequest(authentication)

        runBlocking {
            pollData = pollRequest.insertPoll(InputPoll("Title", "textPoll")).firstOrNull()
        }
    }

    @After
    fun after() {
        runBlocking {
            pollRequest.deletePoll(pollData?.poll?.id ?: 0L).firstOrNull()
        }
    }

    @Test
    fun testGettingList() {
        runBlocking {
            val data = optionRequest.getOptions(pollData?.poll?.id ?: 0L).firstOrNull()
            assertNotNull(data)
        }
    }

    @Test
    fun testLifecycle() {
        runBlocking {
            val data = optionRequest.getOptions(pollData?.poll?.id ?: 0L).firstOrNull()
            assertNotNull(data)

            val uuid = UUID.randomUUID().toString()
            var newData = optionRequest.addOptionByText(pollData?.poll?.id ?: 0L, uuid).firstOrNull()
            assertNotNull(newData)
            assertNotEquals(data?.size, newData?.size)

            newData = optionRequest.addOption(pollData?.poll?.id ?: 0L, InputOption(text = uuid + "2")).firstOrNull()
            assertNotNull(newData)
            assertNotEquals(data?.size, newData?.size)

            optionRequest.getOptions(pollData?.poll?.id ?: 0L).firstOrNull()?.forEachIndexed { index, option ->
                if(index == 0) {
                    val tmp = optionRequest.setOrderOfOption(option.id, 0).firstOrNull()
                    assertNotNull(tmp)
                }

                optionRequest.updateOption(option.id, InputOption(text = UUID.randomUUID().toString())).firstOrNull()
                optionRequest.deleteOption(option.id).collect {  }
                var items = optionRequest.restoreOption(option.id).firstOrNull()
                var item = items?.find { it.id == option.id && it.deleted == 0 }
                assertNotNull(item)
                items = optionRequest.switchConfirmOption(option.id).firstOrNull()
                item = items?.find { it.id == option.id && it.confirmed == 1 }
                assertNull(item)
                optionRequest.deleteOption(option.id).collect {  }
            }

            newData = optionRequest.getOptions(pollData?.poll?.id ?: 0L).firstOrNull()
            assertEquals(0, newData?.size)
        }
    }

    @Test
    fun testConfirm() {
        runBlocking {
            val tmp = pollRequest.insertPoll(InputPoll("Title", "datePoll")).firstOrNull()
            val updatedTmp = pollRequest.updatePoll(
                tmp?.poll?.id ?: 0L,
                UpdatePoll(
                    tmp?.poll!!.copy(permissions = tmp.poll.permissions.copy(confirmOptions = true)),
                    pollConfiguration = tmp.poll.configuration
                )
            ).firstOrNull()
            val id = updatedTmp?.poll?.id ?: 0L

            val data = optionRequest.getOptions(id).firstOrNull()
            assertNotNull(data)

            val uuid = UUID.randomUUID().toString()
            var newData = optionRequest.addOptionByText(id, uuid).firstOrNull()
            assertNotNull(newData)
            assertNotEquals(data?.size, newData?.size)

            optionRequest.getOptions(id).firstOrNull()?.forEach { option ->
                val items = optionRequest.switchConfirmOption(option.id).firstOrNull()
                val item = items?.find { it.id == option.id && it.confirmed == 1 }
                assertNull(item)
                optionRequest.deleteOption(option.id).collect {  }
            }

            newData = optionRequest.getOptions(id).firstOrNull()
            assertEquals(0, newData?.size)

            pollRequest.deletePoll(id)
        }
    }
}