/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.bookmarks

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.model.bookmarks.Bookmark
import de.domjos.cloudapp2.core.rest.model.bookmarks.Content
import de.domjos.cloudapp2.core.rest.model.bookmarks.Folder
import de.domjos.cloudapp2.core.rest.model.bookmarks.Order
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Test getting, creating, updating, deleting folder
 * @see FolderRequest
 */
@RunWith(AndroidJUnit4::class)
class FolderRequestTest : BasicTest() {

    private var folderRequest: FolderRequest? = null

    /**
     * initialize Request
     */
    @Before
    fun before() {
        folderRequest = FolderRequest(context!!, authentication)
    }

    @Test
    fun testCreatingFolder() {
        runBlocking {

            // get all items before insert
            var itemsBefore: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect { itemsBefore = it }
            assertNotNull(itemsBefore)

            var folder: Folder
            folderRequest?.insertOrUpdateFolder("SearchEngines")?.collect()

            // get all items after insert
            var itemsAfter: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertNotEquals(itemsBefore?.size, itemsAfter?.size)

            folder = itemsAfter?.find { it.title == "SearchEngines" }!!
            assertNotEquals(0, folder.id)

            folderRequest?.deleteFolder(folder)

            // get all items after delete
            folderRequest?.getHierarchy()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertEquals(itemsBefore?.size, itemsAfter.size)
        }
    }

    @Test
    fun testUpdatingFolder() {
        runBlocking {

            // get all items before insert
            var itemsBefore: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect { itemsBefore = it }
            assertNotNull(itemsBefore)

            var folder: Folder
            folderRequest?.insertOrUpdateFolder("SearchEngines")?.collect()

            // get all items after insert
            var itemsAfter: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect { itemsAfter = it }
            assertNotNull(itemsAfter)

            // compare
            assertNotEquals(itemsBefore?.size, itemsAfter?.size)

            folder = itemsAfter?.find { it.title == "SearchEngines" }!!
            folderRequest?.getFolder(folder.id)?.collect { folder = it }
            assertNotEquals(0, folder.id)

            folder.title = "SearchEngines 2"
            folderRequest?.insertOrUpdateFolder(folder.title, id = folder.id)?.collect()

            // get all items after update
            folderRequest?.getHierarchy()?.collect { itemsAfter = it }
            assertNotNull(itemsAfter)

            folder = itemsAfter?.find { it.title == "SearchEngines 2" }!!
            assertNotEquals(0, folder.id)

            folderRequest?.deleteFolder(folder)

            // get all items after delete
            folderRequest?.getHierarchy()?.collect { itemsAfter = it }
            assertNotNull(itemsAfter)

            // compare
            assertEquals(itemsBefore?.size, itemsAfter.size)
        }
    }

    @Test
    fun testHashingFolder() {
        runBlocking {

            // get all items before insert
            var itemsBefore: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect { itemsBefore = it }
            assertNotNull(itemsBefore)

            var folder: Folder
            folderRequest?.insertOrUpdateFolder("SearchEngines")?.collect()

            // get all items after insert
            var itemsAfter: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertNotEquals(itemsBefore?.size, itemsAfter?.size)

            folder = itemsAfter?.find { it.title == "SearchEngines" }!!
            folderRequest?.getFolder(folder.id)?.collect { folder = it }
            assertNotEquals(0, folder.id)
            val hashBefore = folderRequest?.hashFolder(folder)

            folder.title = "SearchEngines 2"
            folderRequest?.insertOrUpdateFolder(folder.title, id = folder.id)?.collect()

            // get all items after update
            folderRequest?.getHierarchy()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            folder = itemsAfter?.find { it.title == "SearchEngines 2" }!!
            val hashAfter = folderRequest?.hashFolder(folder)
            assertNotEquals(0, folder.id)

            assertNotEquals(hashBefore, hashAfter)

            folderRequest?.deleteFolder(folder)

            // get all items after delete
            folderRequest?.getHierarchy()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertEquals(itemsBefore?.size, itemsAfter.size)
        }
    }

    @Test
    fun testAddingBookmark() {
        runBlocking {

            // get all items before insert
            var itemsBefore: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect { itemsBefore = it }
            assertNotNull(itemsBefore)

            var folder: Folder
            folderRequest?.insertOrUpdateFolder("SearchEngines")?.collect()

            // get all items after insert
            var itemsAfter: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertNotEquals(itemsBefore?.size, itemsAfter?.size)

            folder = itemsAfter?.find { it.title == "SearchEngines" }!!
            assertNotEquals(0, folder.id)

            val bmRequest = BookmarkRequest(context!!, authentication)
            var bm = Bookmark("https://test.de", "Test")
            bmRequest.insertOrUpdateBookmark(bm).collect { bm = it }

            folderRequest?.addBookmark(folder, bm)
            var content: List<Content>? = null
            folderRequest?.getContent(folder)?.collect {content = it}
            assertNotNull(content?.find { it.type == "bookmark" && it.id == bm.id })
            val countBefore = folderRequest?.countContent(folder)

            folderRequest?.deleteBookmark(folder, bm)
            val countAfter = folderRequest?.countContent(folder)

            assertNotEquals(countBefore, countAfter)

            bmRequest.deleteBookmark(bm)

            folderRequest?.deleteFolder(folder)

            // get all items after delete
            folderRequest?.getHierarchy()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertEquals(itemsBefore?.size, itemsAfter.size)
        }
    }

    @Test
    fun testOrderFolder() {
        runBlocking {

            // get all items before insert
            var itemsBefore: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect { itemsBefore = it }
            assertNotNull(itemsBefore)

            var folder: Folder
            folderRequest?.insertOrUpdateFolder("SearchEngines")?.collect()

            // get all items after insert
            var itemsAfter: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertNotEquals(itemsBefore?.size, itemsAfter?.size)

            folder = itemsAfter?.find { it.title == "SearchEngines" }!!
            assertNotEquals(0, folder.id)

            var order: List<Order>? = null
            folderRequest?.getOrder(folder)?.collect { order = it }
            assertNotNull(order)

            val newOrder = mutableListOf<Order>()
            newOrder.addAll(order?.toMutableList() ?: listOf())
            newOrder.add(Order("folder", folder.id))
            folderRequest?.setOrder(folder, newOrder)

            assertNotEquals(order, newOrder)

            folderRequest?.deleteFolder(folder)

            // get all items after delete
            folderRequest?.getHierarchy()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertEquals(itemsBefore?.size, itemsAfter.size)
        }
    }

    @Test
    fun testTokenFolder() {
        runBlocking {

            // get all items before insert
            var itemsBefore: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect { itemsBefore = it }
            assertNotNull(itemsBefore)

            var folder: Folder
            folderRequest?.insertOrUpdateFolder("SearchEngines")?.collect()

            // get all items after insert
            var itemsAfter: List<Folder>? = null
            folderRequest?.getHierarchy()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertNotEquals(itemsBefore?.size, itemsAfter?.size)

            folder = itemsAfter?.find { it.title == "SearchEngines" }!!
            assertNotEquals(0, folder.id)

            var token: String? = null
            folderRequest?.getToken(folder)?.collect { token = it }
            assertNull(token)

            folderRequest?.createToken(folder)?.collect()
            folderRequest?.getToken(folder)?.collect { token = it }
            assertNotNull(token)

            folderRequest?.deleteToken(folder)
            folderRequest?.getToken(folder)?.collect()
            assertNotNull(folderRequest?.error?.value)

            folderRequest?.deleteFolder(folder)

            // get all items after delete
            folderRequest?.getHierarchy()?.collect {itemsAfter = it}
            assertNotNull(itemsAfter)

            // compare
            assertEquals(itemsBefore?.size, itemsAfter.size)
        }
    }
}