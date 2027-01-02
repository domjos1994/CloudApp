/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.provisioning

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.model.provisioning.PostUser
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningException
import de.domjos.cloudapp2.core.rest.model.provisioning.PutUser
import de.domjos.cloudapp2.rest.test.BuildConfig
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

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


    /**
     * Test getting subadmin groups,
     * insert subadmin from group and remove subadmin from group
     */
    @Test
    fun testSubadminEndpoints() {
        runBlocking {
            val subAdminGroups = userProvisioningRequest.getUsersSubadminGroups(BuildConfig.username).firstOrNull()
            assertNotNull(subAdminGroups)
            assertEquals(0, subAdminGroups?.size)

            var subAdminGroups2 = userProvisioningRequest.getUsersSubadminGroups(BuildConfig.username2).firstOrNull()
            assertNotNull(subAdminGroups2)
            assertEquals(0, subAdminGroups2?.size)

            var ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest.getUsersSubadminGroups("horst").firstOrNull()
                    assertNotNull(res)
                }
            }
            assertEquals(404, ex.provisioningMeta.statusCode)

            userProvisioningRequest.promoteUserToSubadmin(BuildConfig.username2, "users")
            ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest.promoteUserToSubadmin(BuildConfig.username2, "admin")
                    assertNotNull(res)
                }
            }
            assertEquals(103, ex.provisioningMeta.statusCode)


            subAdminGroups2 = userProvisioningRequest.getUsersSubadminGroups(BuildConfig.username2).firstOrNull()
            assertNotNull(subAdminGroups2)
            assertNotEquals(0, subAdminGroups2?.size)

            userProvisioningRequest.demoteUserToSubadmin(BuildConfig.username2, "users")
            ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest.demoteUserToSubadmin(BuildConfig.username2, "admin")
                    assertNotNull(res)
                }
            }
            assertEquals(102, ex.provisioningMeta.statusCode)


            subAdminGroups2 = userProvisioningRequest.getUsersSubadminGroups(BuildConfig.username2).firstOrNull()
            assertNotNull(subAdminGroups2)
            assertEquals(0, subAdminGroups2?.size)
        }
    }

    /**
     * Test getting groups,
     * insert group and remove group
     */
    @Test
    fun testGroupEndpoints() {
        runBlocking {
            val subAdminGroups = userProvisioningRequest.getUsersGroups(BuildConfig.username).firstOrNull()
            assertNotNull(subAdminGroups)
            assertEquals(1, subAdminGroups?.size)

            var subAdminGroups2 = userProvisioningRequest.getUsersGroups(BuildConfig.username2).firstOrNull()
            assertNotNull(subAdminGroups2)
            assertEquals(1, subAdminGroups2?.size)

            var ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest.getUsersGroups("horst").firstOrNull()
                    assertNotNull(res)
                }
            }
            assertEquals(998, ex.provisioningMeta.statusCode)

            userProvisioningRequest.addUserToGroup(BuildConfig.username2, "admin")
            ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest.addUserToGroup(BuildConfig.username2, "test")
                    assertNotNull(res)
                }
            }
            assertEquals(102, ex.provisioningMeta.statusCode)


            subAdminGroups2 = userProvisioningRequest.getUsersGroups(BuildConfig.username2).firstOrNull()
            assertNotNull(subAdminGroups2)
            assertNotEquals(1, subAdminGroups2?.size)

            userProvisioningRequest.removeUserFromGroup(BuildConfig.username2, "admin")
            ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest.removeUserFromGroup(BuildConfig.username2, "test")
                    assertNotNull(res)
                }
            }
            assertEquals(102, ex.provisioningMeta.statusCode)


            subAdminGroups2 = userProvisioningRequest.getUsersGroups(BuildConfig.username2).firstOrNull()
            assertNotNull(subAdminGroups2)
            assertEquals(1, subAdminGroups2?.size)
        }
    }

    /**
     * Test creating, updating and deleting user,
     * with and without permissions
     */
    @Test
    fun testCreateDeleteUpdate() {
        runBlocking {
            val user = UUID.randomUUID().toString()

            val users = userProvisioningRequest.getUsers().firstOrNull()
            assertNotNull(users)

            val newUser = PostUser(userid = user, email = "test@example.com")
            var ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest2.addUser(newUser)
                    assertNotNull(res)
                }
            }
            assertEquals(403, ex.provisioningMeta.statusCode)
            userProvisioningRequest.addUser(newUser)



            var newUsers = userProvisioningRequest.getUsers().firstOrNull()
            assertNotNull(users)
            val number = newUsers?.size
            assertNotEquals(users?.size, number)
            var find = userProvisioningRequest.getUser(user).firstOrNull()
            assertNotNull(find)

            val updatedUser = PutUser(email = "", website = "https://example.com")
            ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest2.updateUser(user, updatedUser)
                    assertNotNull(res)
                }
            }
            assertEquals(998, ex.provisioningMeta.statusCode)
            userProvisioningRequest.updateUser(user, updatedUser)

            find = userProvisioningRequest.getUser(user).firstOrNull()
            assertNotNull(find)
            assertEquals("https://example.com", find?.website)

            newUsers = userProvisioningRequest.getUsers().firstOrNull()
            assertNotNull(users)
            assertNotEquals(users?.size, newUsers?.size)
            assertEquals(number, newUsers?.size)

            assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest2.deleteUser(user)
                    assertNotNull(res)
                }
            }
            assertEquals(998, ex.provisioningMeta.statusCode)
            userProvisioningRequest.deleteUser(user)

            newUsers = userProvisioningRequest.getUsers().firstOrNull()
            assertNotNull(users)
            assertEquals(users?.size, newUsers?.size)
            assertNotEquals(number, newUsers?.size)
        }
    }

    /**
     * Test enabling and disabling a User
     */
    @Test
    fun testEnableDisable() {
        runBlocking {
            val user = UUID.randomUUID().toString()
            val newUser = PostUser(userid = user, email = "test@example.com")
            userProvisioningRequest.addUser(newUser)

            var ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest2.enableUser(user)
                    assertNotNull(res)
                }
            }
            assertEquals(403, ex.provisioningMeta.statusCode)
            userProvisioningRequest.enableUser(user)

            var details = userProvisioningRequest.getUser(user).firstOrNull()
            assertNotNull(details)
            assertTrue(details?.enabled == true)

            ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = userProvisioningRequest2.disableUser(user)
                    assertNotNull(res)
                }
            }
            assertEquals(403, ex.provisioningMeta.statusCode)
            userProvisioningRequest.disableUser(user)

            details = userProvisioningRequest.getUser(user).firstOrNull()
            assertNotNull(details)
            assertFalse(details?.enabled == true)

            userProvisioningRequest.deleteUser(user)
        }
    }

    /**
     * Testing sending welcome mail
     */
    @Test
    fun testWelcomeMessage() {
        runBlocking {
            val ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    userProvisioningRequest.sendWelcome(BuildConfig.username2)
                }
            }
            assertEquals(101, ex.provisioningMeta.statusCode)

            val user = UUID.randomUUID().toString()
            val newUser = PostUser(userid = user, email = "test@example.com")
            userProvisioningRequest.addUser(newUser)

            userProvisioningRequest.sendWelcome(user)

            userProvisioningRequest.deleteUser(user)
        }
    }
}