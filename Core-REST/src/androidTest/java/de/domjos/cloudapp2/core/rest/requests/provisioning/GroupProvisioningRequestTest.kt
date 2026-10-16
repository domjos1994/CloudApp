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
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class GroupProvisioningRequestTest : BasicTest()  {

    private lateinit var groupProvisioningRequest: GroupProvisioningRequest
    private lateinit var groupProvisioningRequest2: GroupProvisioningRequest

    @Before
    fun before() {
        groupProvisioningRequest = GroupProvisioningRequest(authentication = authentication)
        groupProvisioningRequest2 = GroupProvisioningRequest(authentication = authentication2)
    }

    /**
     * Get data of groups
     * Check Endpoint by a normal user -> 403
     */
    @Test
    fun getGroupsTest() {

        runBlocking {
            val groups = groupProvisioningRequest.getGroups().firstOrNull()
            assertNotNull(groups)

            val ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = groupProvisioningRequest2.getGroups().firstOrNull()
                    assertNotNull(res)
                }
            }
            assertEquals(403, ex.provisioningMeta.statusCode)
        }
    }

    /**
     * Get members of a group
     * Check Endpoint by a normal user -> 403
     */
    @Test
    fun getGroupMembersTest() {

        runBlocking {
            val members = groupProvisioningRequest.getMembers("admin").firstOrNull()
            assertNotNull(members)
            assertNotEquals(0, members?.size)

            val ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = groupProvisioningRequest2.getMembers("admin").firstOrNull()
                    assertNotNull(res)
                }
            }
            assertEquals(403, ex.provisioningMeta.statusCode)
        }
    }

    /**
     * Get subadmins of a group
     * Check Endpoint by a normal user -> 403
     */
    @Test
    fun getGroupSubadminsTest() {

        runBlocking {
            val members = groupProvisioningRequest.getSubadmins("users").firstOrNull()
            assertNotNull(members)
            assertEquals(0, members?.size)

            val ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = groupProvisioningRequest2.getSubadmins("users").firstOrNull()
                    assertNotNull(res)
                }
            }
            assertEquals(403, ex.provisioningMeta.statusCode)
        }
    }

    /**
     * Test creating, updating and deleting group,
     * with and without permissions
     */
    @Test
    fun testCreateDeleteUpdate() {
        runBlocking {
            val group = UUID.randomUUID().toString()
            val name = UUID.randomUUID().toString()

            val groups = groupProvisioningRequest.getGroups().firstOrNull()
            assertNotNull(groups)

            var ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = groupProvisioningRequest2.createGroup(group)
                    assertNotNull(res)
                }
            }
            assertEquals(403, ex.provisioningMeta.statusCode)
            groupProvisioningRequest.createGroup(group)



            var newGroups = groupProvisioningRequest.getGroups().firstOrNull()
            assertNotNull(groups)
            val number = newGroups?.size
            assertNotEquals(groups?.size, number)

            ex = assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = groupProvisioningRequest2.updateGroup(group, name)
                    assertNotNull(res)
                }
            }
            assertEquals(403, ex.provisioningMeta.statusCode)
            groupProvisioningRequest.updateGroup(group, name)

            newGroups = groupProvisioningRequest.getGroups().firstOrNull()
            assertNotNull(groups)
            assertNotEquals(groups?.size, newGroups?.size)
            assertEquals(number, newGroups?.size)

            assertThrows(ProvisioningException::class.java) {
                runBlocking {
                    val res = groupProvisioningRequest2.deleteGroup(group)
                    assertNotNull(res)
                }
            }
            assertEquals(403, ex.provisioningMeta.statusCode)
            groupProvisioningRequest.deleteGroup(group)

            newGroups = groupProvisioningRequest.getGroups().firstOrNull()
            assertNotNull(groups)
            assertEquals(groups?.size, newGroups?.size)
            assertNotEquals(number, newGroups?.size)
        }
    }
}