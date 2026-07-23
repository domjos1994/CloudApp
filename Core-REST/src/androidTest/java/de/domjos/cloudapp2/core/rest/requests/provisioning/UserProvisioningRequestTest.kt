/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.provisioning

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningException
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserProvisioningRequestTest : BasicTest() {


    @Test
    fun getUsersTest() {

        runBlocking {
            var userProvisioningRequest = UserProvisioningRequest(authentication = authentication)
            val users = userProvisioningRequest.getUsers().firstOrNull()
            assertNotNull(users)

            userProvisioningRequest = UserProvisioningRequest(authentication = authentication2)

            val ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest.getUsers().firstOrNull()
                    assertNotNull(res)
                }
            }
            assertEquals(403, ex.provisioningMeta.statusCode)
        }
    }

    @Test
    fun getUserTest() {

        runBlocking {
            val userProvisioningRequest = UserProvisioningRequest(authentication = authentication)
            val userProvisioningRequest2 = UserProvisioningRequest(authentication = authentication2)
            val users = userProvisioningRequest.getUsers().firstOrNull()
            assertNotNull(users)

            users?.forEach { user ->
                val userDetails = userProvisioningRequest.getUser(user).firstOrNull()
                assertNotNull(userDetails)

                if(user != authentication2?.userName) {
                    val ex = assertThrows(ProvisioningException::class.java) {
                        runBlocking {
                            val res = userProvisioningRequest2.getUser(user).firstOrNull()
                            assertNotNull(res)
                        }
                    }
                    assertEquals(998, ex.provisioningMeta.statusCode)
                }
            }
        }
    }
}