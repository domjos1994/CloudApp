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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserProvisioningRequestTest : BasicTest() {

    private lateinit var userProvisioningRequest: UserProvisioningRequest
    private lateinit var userProvisioningRequest2: UserProvisioningRequest

    @Before
    fun before() {
        userProvisioningRequest = UserProvisioningRequest(authentication = authentication)
        userProvisioningRequest2 = UserProvisioningRequest(authentication = authentication2)
    }

    /**
     * Get data of an Admin
     * Check Endpoint by a normal user -> 403
     */
    @Test
    fun getUsersTest() {

        runBlocking {
            val users = userProvisioningRequest.getUsers().firstOrNull()
            assertNotNull(users)

            val ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest2.getUsers().firstOrNull()
                    assertNotNull(res)
                }
            }
            assertEquals(403, ex.provisioningMeta.statusCode)
        }
    }

    /**
     * Get the details of users
     * with admin permissions
     * and with user-permissions
     */
    @Test
    fun getUserTest() {

        runBlocking {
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
                } else {
                    val userDetails2 = userProvisioningRequest2.getUser(user).firstOrNull()
                    assertNotNull(userDetails2)
                }
            }
        }
    }

    /**
     * Get the list of editable fields
     * every user can view the list
     */
    @Test
    fun getEditableFieldsTest() {
        runBlocking {
            var fields = userProvisioningRequest.getEditableFields().firstOrNull()
            assertNotNull(fields)
            assertNotEquals(0, fields?.size)

            fields = userProvisioningRequest2.getEditableFields().firstOrNull()
            assertNotNull(fields)
            assertNotEquals(0, fields?.size)
        }
    }
}