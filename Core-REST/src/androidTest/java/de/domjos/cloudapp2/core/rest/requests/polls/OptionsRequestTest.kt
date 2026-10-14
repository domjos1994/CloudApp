/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.polls

import de.domjos.cloudapp2.core.rest.model.polls.InputPoll
import de.domjos.cloudapp2.core.rest.model.polls.Option
import de.domjos.cloudapp2.core.rest.model.polls.PollData
import de.domjos.cloudapp2.core.rest.BasicTest
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test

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
            pollRequest.deletePoll(pollData?.poll?.id ?: 0L).first()
        }
    }

    @Test
    fun testGettingList() {
        runBlocking {
            val data = optionRequest.getOptions(pollData?.poll?.id ?: 0L).firstOrNull()
            assertNotNull(data)
        }
    }
}