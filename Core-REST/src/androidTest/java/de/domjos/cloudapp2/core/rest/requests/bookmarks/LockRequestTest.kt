/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.bookmarks

import de.domjos.cloudapp2.core.rest.BasicTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test


/**
 * Test getting and deleting lock
 * @see de.domjos.cloudapp2.core.rest.requests.bookmarks.FolderRequest
 */
class LockRequestTest : BasicTest() {

    private var lockRequest: LockRequest? = null

    /**
     * initialize Request
     */
    @Before
    fun before() {
        lockRequest = LockRequest(context!!, authentication)
    }

    @Test
    fun testLocking() {
        runBlocking {
            lockRequest?.unLock()
            lockRequest?.lock()

            lockRequest?.lock()
            assertNotNull(lockRequest?.error?.value)

            lockRequest?.unLock()
            lockRequest?.lock()
            lockRequest?.unLock()
        }
    }
}