/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.data.model.bookmarks.Bookmark
import de.domjos.cloudapp2.core.data.model.bookmarks.Folder
import de.domjos.cloudapp2.core.data.model.bookmarks.Share
import de.domjos.cloudapp2.core.db.model.Authentication
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Duration

@HiltAndroidTest
class BookmarkRepositoryTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var authenticationRepository: AuthenticationRepository

    @Inject
    lateinit var bookmarkRepository: BookmarkRepository

    private lateinit var authentication: Authentication

    @Before
    fun before() {
        hiltRule.inject()

        runTest {
            authentication = AuthenticationRepositoryTest.createAndSelect(authenticationRepository)
            bookmarkRepository.changeAccount(authentication)

            val content = bookmarkRepository.getFolderContent(-1, true)
            content.children.forEach { bookmarkRepository.deleteFolder(it, true) }
            content.bookmarks.forEach { bookmarkRepository.deleteBookmark(it, true) }
        }
    }

    @After
    fun after() {
        runTest {
            AuthenticationRepositoryTest.deleteAuthentication(authenticationRepository)
        }
    }

    @Test
    fun testInsertDeleteBookmarkOnline() = runTest {
        val bookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(bookmarks)

        var bookmark = Bookmark(url = "https://google.com", title = UUID.randomUUID().toString())
        bookmark = bookmarkRepository.insertOrUpdateBookmark(bookmark, true)
        assertNotEquals(0, bookmark.id)

        var newBookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(newBookmarks)
        assertNotEquals(bookmarks.size, newBookmarks.size)

        bookmarkRepository.deleteBookmark(bookmark, true)

        newBookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(newBookmarks)
        assertEquals(bookmarks.size, newBookmarks.size)
    }



    @Test
    fun testInsertDeleteBookmarkOffline() = runTest {
        val bookmarks = bookmarkRepository.getFolderContent(-1, false).bookmarks
        assertNotNull(bookmarks)

        var bookmark = Bookmark(url = "https://google.com", title = UUID.randomUUID().toString())
        bookmark = bookmarkRepository.insertOrUpdateBookmark(bookmark, false)
        assertNotEquals(0, bookmark.id)

        var newBookmarks = bookmarkRepository.getFolderContent(-1, false).bookmarks
        assertNotNull(newBookmarks)
        assertNotEquals(bookmarks.size, newBookmarks.size)

        bookmarkRepository.deleteBookmark(bookmark, false)

        newBookmarks = bookmarkRepository.getFolderContent(-1, false).bookmarks
        assertNotNull(newBookmarks)
        assertEquals(bookmarks.size, newBookmarks.size)
    }

    @Test
    fun testUpdateBookmarkOnline() = runTest {
        val bookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(bookmarks)

        var bookmark = Bookmark(url = "https://google.com", title = UUID.randomUUID().toString())
        bookmark = bookmarkRepository.insertOrUpdateBookmark(bookmark, true)
        assertNotEquals(0, bookmark.id)

        var newBookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(newBookmarks)
        assertNotEquals(bookmarks.size, newBookmarks.size)

        bookmark.title = UUID.randomUUID().toString()
        bookmarkRepository.insertOrUpdateBookmark(bookmark, true)
        newBookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(newBookmarks)
        assertNotEquals(bookmarks.size, newBookmarks.size)

        bookmarkRepository.deleteBookmark(bookmark, true)

        newBookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(newBookmarks)
        assertEquals(bookmarks.size, newBookmarks.size)
    }



    @Test
    fun testUpdateBookmarkOffline() = runTest {
        val bookmarks = bookmarkRepository.getFolderContent(-1, false).bookmarks
        assertNotNull(bookmarks)

        var bookmark = Bookmark(url = "https://google.com", title = UUID.randomUUID().toString())
        bookmark = bookmarkRepository.insertOrUpdateBookmark(bookmark, false)
        assertNotEquals(0, bookmark.id)

        var newBookmarks = bookmarkRepository.getFolderContent(-1, false).bookmarks
        assertNotNull(newBookmarks)
        assertNotEquals(bookmarks.size, newBookmarks.size)

        bookmark.title = UUID.randomUUID().toString()
        bookmarkRepository.insertOrUpdateBookmark(bookmark, false)
        newBookmarks = bookmarkRepository.getFolderContent(-1, false).bookmarks
        assertNotNull(newBookmarks)
        assertNotEquals(bookmarks.size, newBookmarks.size)

        bookmarkRepository.deleteBookmark(bookmark, false)

        newBookmarks = bookmarkRepository.getFolderContent(-1, false).bookmarks
        assertNotNull(newBookmarks)
        assertEquals(bookmarks.size, newBookmarks.size)
    }

    @Test
    fun testInsertDeleteFolderOnline() = runTest(timeout = Duration.INFINITE) {
        val folders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(folders)

        var folder = Folder(title = UUID.randomUUID().toString())
        folder = bookmarkRepository.insertOrUpdateFolder(folder, true)
        assertNotEquals(0, folder.id)

        var newFolders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newFolders)
        assertNotEquals(folders.size, newFolders.size)

        bookmarkRepository.deleteFolder(folder, true)

        newFolders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newFolders)
        assertEquals(folders.size, newFolders.size)
    }

    @Test
    fun testInsertDeleteFolderBookmarkOnline() = runTest(timeout = Duration.INFINITE) {
        val folders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(folders)

        var folder = Folder(title = UUID.randomUUID().toString())
        folder = bookmarkRepository.insertOrUpdateFolder(folder, true)
        assertNotEquals(0, folder.id)

        var newFolders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newFolders)
        assertNotEquals(folders.size, newFolders.size)

        val bookmarks = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(bookmarks)

        var bookmark = Bookmark(url = "https://google.com", title = UUID.randomUUID().toString())
        bookmark.parent = folder
        bookmark = bookmarkRepository.insertOrUpdateBookmark(bookmark, true)
        assertNotEquals(0, bookmark.id)

        var newBookmarks = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newBookmarks)
        assertNotEquals(bookmarks.size, newBookmarks.size)

        bookmark.title = UUID.randomUUID().toString()
        bookmarkRepository.insertOrUpdateBookmark(bookmark, true)
        newBookmarks = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newBookmarks)
        assertNotEquals(bookmarks.size, newBookmarks.size)

        bookmarkRepository.deleteBookmark(bookmark, true)

        bookmarkRepository.deleteFolder(folder, true)

        newFolders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newFolders)
        assertEquals(folders.size, newFolders.size)
    }

    @Test
    fun testInsertDeleteFolderFolderOnline() = runTest(timeout = Duration.INFINITE) {
        val folders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(folders)

        var folder = Folder(title = UUID.randomUUID().toString())
        folder = bookmarkRepository.insertOrUpdateFolder(folder, true)
        assertNotEquals(0, folder.id)

        var newFolders = bookmarkRepository.getFolderContent(0, true).children
        assertNotNull(newFolders)
        assertNotEquals(folders.size, newFolders.size)

        val subFolders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(subFolders)

        var subFolder = Folder(title = UUID.randomUUID().toString())
        subFolder.parent = folder
        subFolder = bookmarkRepository.insertOrUpdateFolder(subFolder, true)
        assertNotEquals(0, subFolder.id)

        var newSubFolders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newSubFolders)
        assertNotEquals(subFolders.size, newSubFolders.size)

        subFolder.title = UUID.randomUUID().toString()
        bookmarkRepository.insertOrUpdateFolder(subFolder, true)
        newSubFolders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newSubFolders)
        assertNotEquals(subFolders.size, newSubFolders.size)

        bookmarkRepository.deleteFolder(subFolder, true)

        bookmarkRepository.deleteFolder(folder, true)

        newFolders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newFolders)
        assertEquals(folders.size, newFolders.size)
    }



    @Test
    fun testInsertDeleteFolderOffline() = runTest(timeout = Duration.INFINITE) {
        val folders = bookmarkRepository.getFolderContent(-1, false).children
        assertNotNull(folders)

        var folder = Folder(title = UUID.randomUUID().toString())
        folder = bookmarkRepository.insertOrUpdateFolder(folder, false)
        assertNotEquals(0, folder.id)

        var newFolders = bookmarkRepository.getFolderContent(-1, false).children
        assertNotNull(newFolders)
        assertNotEquals(folders.size, newFolders.size)

        bookmarkRepository.deleteFolder(folder, false)

        newFolders = bookmarkRepository.getFolderContent(-1, false).children
        assertNotNull(newFolders)
        assertEquals(folders.size, newFolders.size)
    }

    @Test
    fun testUpdateFolderOnline() = runTest(timeout = Duration.INFINITE) {
        val folders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(folders)

        var folder = Folder(title = UUID.randomUUID().toString())
        folder = bookmarkRepository.insertOrUpdateFolder(folder, true)
        assertNotEquals(0, folder.id)

        var newFolders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newFolders)
        assertNotEquals(folders.size, newFolders.size)

        folder.title = UUID.randomUUID().toString()
        bookmarkRepository.insertOrUpdateFolder(folder, true)
        newFolders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newFolders)
        assertNotEquals(folders.size, newFolders.size)

        bookmarkRepository.deleteFolder(folder, true)

        newFolders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(newFolders)
        assertEquals(folders.size, newFolders.size)
    }



    @Test
    fun testUpdateFolderOffline() = runTest(timeout = Duration.INFINITE) {
        val folders = bookmarkRepository.getFolderContent(-1, false).children
        assertNotNull(folders)

        var folder = Folder(title = UUID.randomUUID().toString())
        folder = bookmarkRepository.insertOrUpdateFolder(folder, false)
        assertNotEquals(0, folder.id)

        var newFolders = bookmarkRepository.getFolderContent(-1, false).children
        assertNotNull(newFolders)
        assertNotEquals(folders.size, newFolders.size)

        folder.title = UUID.randomUUID().toString()
        bookmarkRepository.insertOrUpdateFolder(folder, false)
        newFolders = bookmarkRepository.getFolderContent(-1, false).children
        assertNotNull(newFolders)
        assertNotEquals(folders.size, newFolders.size)

        bookmarkRepository.deleteFolder(folder, false)

        newFolders = bookmarkRepository.getFolderContent(-1, false).children
        assertNotNull(newFolders)
        assertEquals(folders.size, newFolders.size)
    }

    @Test
    fun testInsertDeleteShareOnline() = runTest(timeout = Duration.INFINITE) {
        val folders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(folders)

        var folder = Folder(title = UUID.randomUUID().toString())
        folder = bookmarkRepository.insertOrUpdateFolder(folder, true)
        assertNotEquals(0, folder.id)

        val shares = bookmarkRepository.getShares(folder.restId, true)
        assertNotNull(shares)

        val user = bookmarkRepository.getUsers().firstOrNull()
        assertNotNull(user)

        val share = Share(id = 0, type = 0, shareId = user ?: "", canWrite = true, canShare = false)
        share.id = bookmarkRepository.insertOrUpdateShare(share, folder.restId, true)

        var newShares = bookmarkRepository.getShares(folder.restId, true)
        assertNotNull(newShares)
        assertNotEquals(shares.size, newShares.size)

        bookmarkRepository.deleteShare(share, true)

        newShares = bookmarkRepository.getShares(folder.restId, true)
        assertNotNull(newShares)
        assertEquals(shares.size, newShares.size)

        bookmarkRepository.deleteFolder(folder, true)
    }

    @Test
    fun testUpdateShareOnline() = runTest(timeout = Duration.INFINITE) {
        val folders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(folders)

        var folder = Folder(title = UUID.randomUUID().toString())
        folder = bookmarkRepository.insertOrUpdateFolder(folder, true)
        assertNotEquals(0, folder.id)

        val shares = bookmarkRepository.getShares(folder.restId, true)
        assertNotNull(shares)

        val group = bookmarkRepository.getGroups().firstOrNull()
        assertNotNull(group)

        val share = Share(id = 0, type = 1, shareId = group ?: "", canWrite = true, canShare = false)
        share.id = bookmarkRepository.insertOrUpdateShare(share, folder.restId, true)

        share.canShare = true
        share.id = bookmarkRepository.insertOrUpdateShare(share, folder.restId, true)

        var newShares = bookmarkRepository.getShares(folder.restId, true)
        assertNotNull(newShares)
        assertNotEquals(shares.size, newShares.size)

        bookmarkRepository.deleteShare(share, true)

        newShares = bookmarkRepository.getShares(folder.restId, true)
        assertNotNull(newShares)
        assertEquals(shares.size, newShares.size)

        bookmarkRepository.deleteFolder(folder, true)
    }

    @Test
    fun testPublicLink() = runTest(timeout = Duration.INFINITE) {
        val folders = bookmarkRepository.getFolderContent(-1, true).children
        assertNotNull(folders)

        var folder = Folder(title = UUID.randomUUID().toString())
        folder = bookmarkRepository.insertOrUpdateFolder(folder, true)
        assertNotEquals(0, folder.id)

        var link = bookmarkRepository.getPublicLink(
            folder = folder,
            hasInternet = true,
            ifNotExistsCreate = true
        )
        assertNotNull(link)

        bookmarkRepository.deletePublicLink(
            folder = folder,
            hasInternet = true
        )

        link = bookmarkRepository.getPublicLink(
            folder = folder,
            hasInternet = true,
            ifNotExistsCreate = false
        )
        assertNull(link)

        bookmarkRepository.deleteFolder(folder, true)
    }

    @Test
    fun testClickBookmark() = runTest(timeout = Duration.INFINITE) {
        val bookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(bookmarks)

        var bookmark = Bookmark(url = "https://google.com", title = UUID.randomUUID().toString())
        bookmark = bookmarkRepository.insertOrUpdateBookmark(bookmark, true)
        assertNotEquals(0, bookmark.id)

        var newBookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(newBookmarks)
        assertNotEquals(bookmarks.size, newBookmarks.size)

        val click = newBookmarks.find { it.restId == bookmark.restId }?.clickCount ?: 0
        bookmarkRepository.clickBookmark(bookmark.url)

        newBookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        val newClick = newBookmarks.find { it.restId == bookmark.restId }?.clickCount ?: 0

        assertNotEquals(click, newClick)

        bookmarkRepository.deleteBookmark(bookmark, true)

        newBookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(newBookmarks)
        assertEquals(bookmarks.size, newBookmarks.size)
    }

    @Test
    fun testOtherEndpoints() = runTest(timeout = Duration.INFINITE) {
        val bookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(bookmarks)

        var bookmark = Bookmark(url = "https://google.com", title = UUID.randomUUID().toString())
        bookmark = bookmarkRepository.insertOrUpdateBookmark(bookmark, true)
        assertNotEquals(0, bookmark.id)

        var newBookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(newBookmarks)
        assertNotEquals(bookmarks.size, newBookmarks.size)

        val tags = bookmarkRepository.getTags()
        assertNotNull(tags)

        val authentications = bookmarkRepository.hasAuths()
        assertTrue(authentications)

        bookmarkRepository.changeAccount(authentication)

        bookmarkRepository.deleteBookmark(bookmark, true)

        newBookmarks = bookmarkRepository.getFolderContent(-1, true).bookmarks
        assertNotNull(newBookmarks)
        assertEquals(bookmarks.size, newBookmarks.size)
    }
}