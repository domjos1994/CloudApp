/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.bookmarks

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.model.bookmarks.Bookmark
import de.domjos.cloudapp2.core.rest.model.bookmarks.Folder
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * Test getting, creating, updating, deleting bookmarks
 * @see BookmarkRequest
 */
@RunWith(AndroidJUnit4::class)
class BookmarkRequestTest : BasicTest() {

    private var bookmarkRequest: BookmarkRequest? = null
    private var folderRequest: FolderRequest? = null
    private var folder: Folder? = null
    private val url = "https://test.de/"
    private var newBookmark: (Folder) -> Bookmark = { folder ->
        Bookmark(url, UUID.randomUUID().toString(), UUID.randomUUID().toString(), arrayOf(), arrayOf(folder.id))
    }

    /**
     * initialize Request
     */
    @Before
    fun before() {
        bookmarkRequest = BookmarkRequest(context!!, authentication)
        folderRequest = FolderRequest(context!!, authentication)

        runBlocking {
            folderRequest?.insertOrUpdateFolder(UUID.randomUUID().toString())?.collect { f ->
                folder = f
            }
        }
    }

    @After
    fun after() {
        runBlocking {
            folderRequest?.deleteFolder(folder!!)
        }
    }

    @Test
    fun testCreatingBookmark() {
        runBlocking {

            // get all items before insert
            var itemsBefore: List<Bookmark>? = null
            bookmarkRequest?.getBookmarks()?.collect { itemsBefore = it }
            assertNotNull(itemsBefore)

            var bm = newBookmark(folder!!)
            bookmarkRequest?.insertOrUpdateBookmark(bm)?.collect()

            // get all items after insert
            var itemsAfter: List<Bookmark>? = null
            bookmarkRequest?.getBookmarks()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertNotEquals(itemsBefore?.size, itemsAfter?.size)

            bm = itemsAfter?.find { it.url == url }!!
            assertNotEquals(0, bm.id)

            bookmarkRequest?.deleteBookmark(bm)

            // get all items after delete
            bookmarkRequest?.getBookmarks()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertEquals(itemsBefore?.size, itemsAfter.size)
        }
    }

    @Test
    fun testUpdatingBookmark() {
        runBlocking {

            // get all items before insert
            var itemsBefore: List<Bookmark>? = null
            bookmarkRequest?.getBookmarks()?.collect { itemsBefore = it }
            assertNotNull(itemsBefore)

            var bm = newBookmark(folder!!)
            bookmarkRequest?.insertOrUpdateBookmark(bm)?.collect()

            // get all items after insert
            var itemsAfter: List<Bookmark>? = null
            bookmarkRequest?.getBookmarks()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertNotEquals(itemsBefore?.size, itemsAfter?.size)

            bm = itemsAfter?.find {  it.url == url }!!
            bookmarkRequest?.getBookmark(bm.id)?.collect { bm = it }
            assertNotEquals(0, bm.id)

            bm.title = "Google 2"
            bookmarkRequest?.insertOrUpdateBookmark(bm)?.collect()

            // get all items after update
            bookmarkRequest?.getBookmarks()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            bm = itemsAfter?.find { it.title == "Google 2" }!!
            assertNotEquals(0, bm.id)

            bookmarkRequest?.deleteBookmark(bm)

            // get all items after delete
            bookmarkRequest?.getBookmarks()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertEquals(itemsBefore?.size, itemsAfter.size)
        }
    }

    @Test
    fun testBookmarkImage() {
        runBlocking {

            // get all items before insert
            var itemsBefore: List<Bookmark>? = null
            bookmarkRequest?.getBookmarks()?.collect { itemsBefore = it }
            assertNotNull(itemsBefore)

            var bm = newBookmark(folder!!)
            bookmarkRequest?.insertOrUpdateBookmark(bm)?.collect()

            // get all items after insert
            var itemsAfter: List<Bookmark>? = null
            bookmarkRequest?.getBookmarks()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertNotEquals(itemsBefore?.size, itemsAfter?.size)

            bm = itemsAfter?.find {  it.url == url }!!
            assertNotEquals(0, bm.id)

            var ba: ByteArray? = null
            bookmarkRequest?.getBookmarkImage(bm)?.collect { ba = it }
            if(ba != null) {
                assertNotEquals(0, ba.size)
            } else {
                assertNotNull(bookmarkRequest?.error?.value)
                assertEquals("No API-Key provided", bookmarkRequest?.error?.value)
            }

            bookmarkRequest?.deleteBookmark(bm)

            // get all items after delete
            bookmarkRequest?.getBookmarks()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertEquals(itemsBefore?.size, itemsAfter.size)
        }
    }

    @Test
    fun testFaviconImage() {
        runBlocking {

            // get all items before insert
            var itemsBefore: List<Bookmark>? = null
            bookmarkRequest?.getBookmarks()?.collect { itemsBefore = it }
            assertNotNull(itemsBefore)

            var bm = newBookmark(folder!!)
            bookmarkRequest?.insertOrUpdateBookmark(bm)?.collect()

            // get all items after insert
            var itemsAfter: List<Bookmark>? = null
            bookmarkRequest?.getBookmarks()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertNotEquals(itemsBefore?.size, itemsAfter?.size)

            bm = itemsAfter?.find {  it.url == url }!!
            assertNotEquals(0, bm.id)

            var ba: ByteArray? = null
            bookmarkRequest?.getBookmarkFavicon(bm)?.collect { ba = it }
            if(ba != null) {
                assertNotEquals(0, ba.size)
            } else {
                assertNotNull(bookmarkRequest?.error?.value)
                assertEquals("No API-Key provided", bookmarkRequest?.error?.value)
            }

            bookmarkRequest?.deleteBookmark(bm)

            // get all items after delete
            bookmarkRequest?.getBookmarks()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertEquals(itemsBefore?.size, itemsAfter.size)
        }
    }

    @Test
    fun testClickBookmark() {
        runBlocking {
            var bm = newBookmark(folder!!)
            bookmarkRequest?.insertOrUpdateBookmark(bm)?.collect {
                bm.id = it.id
                bm.clickCount = it.clickCount
            }
            assertNotNull(bm.id)
            val click = bm.clickCount

            bookmarkRequest?.clickBookmark(bm.url)
            bookmarkRequest?.getBookmark(bm.id)?.collect { bm = it }

            assertNotEquals(click, bm.clickCount)
            bookmarkRequest?.deleteBookmark(bm)
        }
    }
}