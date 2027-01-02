/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.administration

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.BasicTest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppRequestTest : BasicTest() {

    @Test
    fun testAppRequest() {

        runBlocking {
            val appRequest = AppRequest(authentication)
            var requests = appRequest.getApps().firstOrNull()

            assertNotNull(requests)
            assertNotEquals(0, requests?.size)

            requests = appRequest.getApps().firstOrNull()

            assertNotNull(requests)
            assertNotEquals(0, requests?.size)
        }
    }
}