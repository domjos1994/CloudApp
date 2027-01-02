/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.bookmarks

import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.model.bookmarks.Folder
import de.domjos.cloudapp2.core.rest.model.bookmarks.Share
import de.domjos.cloudapp2.rest.BuildConfig
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test

/**
 * Test getting, creating, updating, deleting shares
 * @see de.domjos.cloudapp2.core.rest.requests.bookmarks.BookmarkRequest
 */
class ShareRequestTest : BasicTest() {

    private var shareRequest: ShareRequest? = null
    private var folderRequest: FolderRequest? = null
    private var folder = Folder("Test")

    @Before
    fun before() {
        shareRequest = ShareRequest(context!!, authentication)
        folderRequest = FolderRequest(context!!, authentication)

        runBlocking {
            folderRequest?.insertOrUpdateFolder(folder.title)?.collect { folder = it }
        }
    }

    @After
    fun after() {
        folderRequest?.deleteFolder(folder)
    }

    @Test
    fun testCreatingShare() {
        runBlocking {
            var sharesBefore: List<Share>? = null
            shareRequest?.getSharesOfFolder(folder.id)?.collect { sharesBefore = it }
            assertNotNull(sharesBefore)

            var share = Share(
                participant = BuildConfig.username2,
                type = 0,
                canWrite = false,
                canShare = false
            )
            share.folderId = folder.id
            shareRequest?.insertOrUpdateShare(share)?.collect { share = it }

            var sharesAfter: List<Share>? = null
            shareRequest?.getSharesOfFolder(folder.id)?.collect { sharesAfter = it }
            assertNotNull(sharesAfter)

            assertNotEquals(sharesBefore?.size, sharesAfter?.size)

            shareRequest?.deleteShare(share)


            shareRequest?.getSharesOfFolder(folder.id)?.collect { sharesAfter = it }
            assertNotNull(sharesAfter)

            assertEquals(sharesBefore?.size, sharesAfter?.size)
        }
    }

    @Test
    fun testUpdatingShare() {
        runBlocking {
            var sharesBefore: List<Share>? = null
            shareRequest?.getSharesOfFolder(folder.id)?.collect { sharesBefore = it }
            assertNotNull(sharesBefore)

            var share = Share(
                participant = BuildConfig.username2,
                type = 0,
                canWrite = false,
                canShare = false
            )
            share.folderId = folder.id
            shareRequest?.insertOrUpdateShare(share)?.collect { share = it }
            shareRequest?.getShare(share.id)?.collect { share = it }
            assertFalse(share.canWrite)

            var sharesAfter: List<Share>? = null
            shareRequest?.getSharesOfFolder(folder.id)?.collect { sharesAfter = it }
            assertNotNull(sharesAfter)

            assertNotEquals(sharesBefore?.size, sharesAfter?.size)

            share.canWrite = true
            shareRequest?.insertOrUpdateShare(share)?.collect { share = it }
            assertTrue(share.canWrite)

            shareRequest?.deleteShare(share)


            shareRequest?.getSharesOfFolder(folder.id)?.collect { sharesAfter = it }
            assertNotNull(sharesAfter)

            assertEquals(sharesBefore?.size, sharesAfter?.size)
        }
    }
}