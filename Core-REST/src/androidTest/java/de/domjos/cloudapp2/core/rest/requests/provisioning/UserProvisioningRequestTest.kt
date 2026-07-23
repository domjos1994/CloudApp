/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.provisioning

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.BasicTest
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserProvisioningRequestTest : BasicTest() {


    @Test
    fun getUsersTest() {

        runBlocking {
            val userProvisioningRequest = UserProvisioningRequest(authentication = authentication)

        }
    }
}