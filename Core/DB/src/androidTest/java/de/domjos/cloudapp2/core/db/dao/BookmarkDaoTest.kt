/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.BaseTest
import de.domjos.cloudapp2.core.db.model.bookmark.Bookmark
import de.domjos.cloudapp2.core.db.model.bookmark.Folder
import de.domjos.cloudapp2.core.db.model.bookmark.FolderBookmark
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookmarkDaoTest : BaseTest() {

    private lateinit var bookmarkDAO: BookmarkDAO
    private var auth = Authentication(
        id = 0L,
        title = "Test",
        url = "",
        userName = "",
        password = "",
        selected = true,
        description = null,
        thumbNail = null
    )

    @Before
    fun before() {
        super.init()

        this.bookmarkDAO = super.db.bookmarkDao()
        val authenticationDAO = super.db.authenticationDao()
        auth.id = authenticationDAO.insertAuthentication(auth)
    }

    @After
    override fun after() {
        super.db.authenticationDao().deleteAuthentication(auth.id)
        super.after()
    }

    @Test
    fun testCreatingBookMark() {
        val bmBefore = this.bookmarkDAO.getBookmarks(auth.id)
        assertNotNull(bmBefore)

        val bm = Bookmark(
            id = 0L,
            url = "https://google.com",
            title = "Google",
            authId = auth.id
        )
        bm.id = this.bookmarkDAO.insertBookmark(bm)

        var bmAfter = this.bookmarkDAO.getBookmarks(auth.id)
        assertNotEquals(bmBefore.size, bmAfter.size)

        this.bookmarkDAO.deleteBookmark(bm)

        bmAfter = this.bookmarkDAO.getBookmarks(auth.id)
        assertEquals(bmBefore.size, bmAfter.size)
    }



    @Test
    fun testUpdatingBookMark() {
        val bmBefore = this.bookmarkDAO.getBookmarks(auth.id)
        assertNotNull(bmBefore)

        var bm = Bookmark(
            id = 0L,
            url = "https://google.com",
            title = "Google",
            authId = auth.id
        )
        bm.id = this.bookmarkDAO.insertBookmark(bm)

        var bmAfter = this.bookmarkDAO.getBookmarks(auth.id)
        assertNotEquals(bmBefore.size, bmAfter.size)

        bm.title = "Google 2"
        this.bookmarkDAO.updateBookmark(bm)

        bm = this.bookmarkDAO.getBookmarkById(bm.id)!!
        assertEquals("Google 2", bm.title)

        this.bookmarkDAO.deleteBookmark(bm)

        bmAfter = this.bookmarkDAO.getBookmarks(auth.id)
        assertEquals(bmBefore.size, bmAfter.size)
    }

    @Test
    fun testCreatingFolder() {
        val fBefore = this.bookmarkDAO.getFolders(auth.id)
        assertNotNull(fBefore)

        val f = Folder(
            id = 0L,
            title = "Google",
            authId = auth.id
        )
        f.id = this.bookmarkDAO.insertFolder(f)

        var fAfter = this.bookmarkDAO.getFolders(auth.id)
        assertNotEquals(fBefore.size, fAfter.size)

        this.bookmarkDAO.deleteFolder(f)

        fAfter = this.bookmarkDAO.getFolders(auth.id)
        assertEquals(fBefore.size, fAfter.size)
    }



    @Test
    fun testUpdatingFolder() {
        val fBefore = this.bookmarkDAO.getFolders(auth.id)
        assertNotNull(fBefore)

        var f = Folder(
            id = 0L,
            title = "Google",
            authId = auth.id
        )
        f.id = this.bookmarkDAO.insertFolder(f)

        var fAfter = this.bookmarkDAO.getFolders(auth.id)
        assertNotEquals(fBefore.size, fAfter.size)

        f.title = "Google 2"
        this.bookmarkDAO.updateFolder(f)

        f = this.bookmarkDAO.getFolderById(f.id)!!
        assertEquals("Google 2", f.title)

        this.bookmarkDAO.deleteFolder(f)

        fAfter = this.bookmarkDAO.getFolders(auth.id)
        assertEquals(fBefore.size, fAfter.size)
    }

    @Test
    fun testGettingConnected() {
        val f = Folder(
            id = 0L,
            title = "Google",
            authId = auth.id
        )
        f.id = this.bookmarkDAO.insertFolder(f)

        val bm = Bookmark(
            id = 0L,
            url = "https://google.com",
            title = "Google",
            authId = auth.id
        )
        bm.id = this.bookmarkDAO.insertBookmark(bm)

        assertNotEquals(0, f.id)
        assertNotEquals(0, bm.id)

        val fbm = FolderBookmark(
            id = 0L,
            folderId = f.id,
            bookmarkId = bm.id
        )
        fbm.id = this.bookmarkDAO.insertBookmarkAndFolder(fbm)

        var bAndFs = this.bookmarkDAO.getBookmarkAndFoldersById(bm.id)
        assertEquals(1, bAndFs?.folders?.size)

        var fAndBs = this.bookmarkDAO.getFolderAndBookmarksById(f.id)
        assertEquals(1, fAndBs?.bookmarks?.size)

        this.bookmarkDAO.deleteBookmarkAndFolder(fbm)

        bAndFs = this.bookmarkDAO.getBookmarkAndFoldersById(bm.id)
        assertEquals(0, bAndFs?.folders?.size)

        fAndBs = this.bookmarkDAO.getFolderAndBookmarksById(f.id)
        assertEquals(0, fAndBs?.bookmarks?.size)

        this.bookmarkDAO.deleteFolder(f)
        this.bookmarkDAO.deleteBookmark(bm)
    }

    @Test
    fun testGettingByRestId() {
        val bId = 1
        val fId = 2

        val bm = Bookmark(url = "https://google.com", restId = bId, authId = auth.id)
        bm.id = this.bookmarkDAO.insertBookmark(bm)

        val newBm = this.bookmarkDAO.getBookmarkByRestId(bId)
        assertNotNull(newBm)
        assertEquals(bm.id, newBm?.id)

        val f = Folder(title = "Google", restId = fId, authId = auth.id)
        f.id = this.bookmarkDAO.insertFolder(f)

        val newF = this.bookmarkDAO.getFolderByRestId(fId)
        assertNotNull(newF)
        assertEquals(f.id, newF?.id)

        val fB = FolderBookmark(folderId = f.id, bookmarkId = bm.id)
        fB.id = bookmarkDAO.insertBookmarkAndFolder(fB)

        val fAndB = bookmarkDAO.getFolderAndBookmarksByRestId(fId)
        assertNotNull(fAndB)
        assertEquals(f.id, fAndB?.folder?.id)

        val bAndF = bookmarkDAO.getBookmarkAndFoldersByRestId(bId)
        assertNotNull(bAndF)
        assertEquals(bm.id, bAndF?.bookmark?.id)

        bookmarkDAO.deleteBookmarkAndFolderByFolder(f.id)
        bookmarkDAO.deleteBookmarkAndFolderByBookmark(bm.id)

        bookmarkDAO.deleteFolder(f)
        bookmarkDAO.deleteBookmark(bm)
    }
}