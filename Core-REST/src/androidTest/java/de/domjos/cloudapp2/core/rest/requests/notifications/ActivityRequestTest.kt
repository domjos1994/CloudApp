/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.notifications

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.BasicTest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActivityRequestTest : BasicTest() {
    private lateinit var activityRequest: ActivityRequest

    @Before
    fun before() {
        this.activityRequest = ActivityRequest(authentication = authentication!!)
    }

    /**
     * Test Getting all Activities
     */
    @Test
    fun testGetActivities() {
        runBlocking {
            val items = activityRequest.getActivities().firstOrNull()
            assertNotNull(items)
            assertNotEquals(0, items?.size)
        }
    }

    /**
     * Test Getting own Activities
     */
    @Test
    fun testOwnActivities() {
        runBlocking {
            val items = activityRequest.getOwnActivities().firstOrNull()
            assertNotNull(items)
            assertNotEquals(0, items?.size)
        }
    }

    /**
     * Test Getting filter Activities
     */
    @Test
    fun testFilterActivities() {
        runBlocking {

            val items = activityRequest.getFilterActivities("files_sharing").firstOrNull()
            assertNotNull(items)
            assertNotEquals(0, items?.size)
        }
    }
}