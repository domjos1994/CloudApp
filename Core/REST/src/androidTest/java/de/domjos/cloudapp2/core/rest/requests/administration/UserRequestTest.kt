/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.administration

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.BasicTest
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserRequestTest : BasicTest() {
    private var userRequest: UserRequest? = null

    @Before
    fun before() {
        userRequest = UserRequest(authentication)
    }

    @Test
    fun testCheckConnection() {
        runBlocking {
            // check user
            val user = userRequest?.checkConnection()
            assertNotNull(user)

            // check inexistent user
            assertThrows(Exception::class.java) { userRequest?.checkConnection("georg") }
        }
    }

    @Test
    fun getCapabilities() {
        runBlocking {
            // get capabilities
            val capabilities = userRequest?.getCapabilities()
            assertNotNull(capabilities)

            assertNotEquals("", capabilities?.capabilities?.theming?.name)
        }
    }
}