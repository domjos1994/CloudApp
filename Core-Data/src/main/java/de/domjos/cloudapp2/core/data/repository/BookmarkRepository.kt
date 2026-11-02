/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import de.domjos.cloudapp2.core.data.model.bookmarks.Bookmark
import de.domjos.cloudapp2.core.data.model.bookmarks.Folder
import de.domjos.cloudapp2.core.data.model.bookmarks.Share
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.BookmarkDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.bookmark.FolderBookmark
import de.domjos.cloudapp2.core.rest.requests.administration.AutocompleteRequest
import de.domjos.cloudapp2.core.rest.requests.bookmarks.BookmarkRequest
import de.domjos.cloudapp2.core.rest.requests.bookmarks.FolderRequest
import de.domjos.cloudapp2.core.rest.requests.bookmarks.ShareRequest
import de.domjos.cloudapp2.core.rest.requests.bookmarks.TagRequest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import de.domjos.cloudapp2.core.db.model.bookmark.Bookmark as DBBookmark
import de.domjos.cloudapp2.core.db.model.bookmark.Folder as DBFolder
import de.domjos.cloudapp2.core.rest.model.bookmarks.Bookmark as ServerBookmark
import de.domjos.cloudapp2.core.rest.model.bookmarks.Folder as ServerFolder

interface BookmarkRepository {

    suspend fun changeAccount(authentication: Authentication)
    suspend fun getTags(): List<String>
    suspend fun getShares(folderId: Int = -1, hasInternet: Boolean): List<Share>
    suspend fun getFolders(folderId: Int = -1, hasInternet: Boolean): List<Folder>
    suspend fun getBookmarks(folderId: Int = -1, hasInternet: Boolean): List<Bookmark>
    suspend fun getBookmark(id: Int, hasInternet: Boolean): Bookmark?
    suspend fun getFolderContent(folderId: Int = -1, hasInternet: Boolean): Folder
    suspend fun clickBookmark(url: String)
    suspend fun getUsers(): List<String>
    suspend fun getGroups(): List<String>

    suspend fun insertOrUpdateShare(share: Share, folderId: Int, hasInternet: Boolean): Int
    suspend fun insertOrUpdateBookmark(bookmark: Bookmark, hasInternet: Boolean): Bookmark
    suspend fun insertOrUpdateFolder(folder: Folder, hasInternet: Boolean): Folder

    suspend fun deleteShare(share: Share, hasInternet: Boolean)
    suspend fun deleteBookmark(bookmark: Bookmark, hasInternet: Boolean)
    suspend fun deleteFolder(folder: Folder, hasInternet: Boolean)

    suspend fun getPublicLink(folder: Folder, hasInternet: Boolean, ifNotExistsCreate: Boolean = false): String?
    suspend fun deletePublicLink(folder: Folder, hasInternet: Boolean)

    suspend fun getFolderByBookmarkId(id: Long): Folder?

    fun hasAuths(): Boolean
}

class DefaultBookmarkRepository @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val authenticationDAO: AuthenticationDAO,
    private val bookmarkDAO: BookmarkDAO
) : BookmarkRepository {
    private var authId: Long = 0L
    private var bookmarkRequest: BookmarkRequest
    private var folderRequest: FolderRequest
    private var shareRequest: ShareRequest
    private var tagRequest: TagRequest
    private var autocompleteRequest: AutocompleteRequest
    private val url: String


    init {
        val authentication = authenticationDAO.getSelectedItem()
        authId = authentication?.id ?: 0L
        url = authentication?.url ?: ""

        this.bookmarkRequest = BookmarkRequest(context, authentication)
        this.folderRequest = FolderRequest(context, authentication)
        this.tagRequest = TagRequest(context, authentication)
        this.shareRequest = ShareRequest(context, authentication)
        this.autocompleteRequest = AutocompleteRequest(authentication)
    }



    private val dbBookmarkToBookmark: (DBBookmark) -> Bookmark = {
        Bookmark(
            id = it.id,
            title = it.title,
            url = it.url,
            description = it.description,
            tags = it.tags,
            target = it.target,
            clickCount = it.clickCount,
            available = it.available,
            content = it.content,
            restId = it.restId
        )
    }

    private val serverBookmarkToBookmark: (ServerBookmark) -> Bookmark = {
        Bookmark(
            id = 0,
            title = it.title,
            url = it.url,
            description = it.description,
            tags = it.tags.joinToString(", "),
            target = it.target,
            clickCount = it.clickCount,
            available = it.available,
            content = it.htmlContent,
            restId = it.id
        )
    }

    private val bookmarkToDBBookmark: (Bookmark) -> DBBookmark = {
        DBBookmark(
            id = it.id,
            title = it.title,
            url = it.url,
            description = it.description,
            tags = it.tags,
            target = it.target,
            clickCount = it.clickCount,
            available = it.available,
            content = it.content,
            restId = it.restId,
            authId = authId
        )
    }

    private val bookmarkToServerBookmark: (Bookmark) -> ServerBookmark = {
        val s = ServerBookmark(
            title = it.title,
            url = it.url,
            description = it.description,
            tags = it.tags.split(",").map { i -> i.trim() }.toTypedArray()
        )
        if(it.parent != null) {
            s.folders = arrayOf(it.parent?.restId!!)
        } else {
            s.folders = arrayOf(-1)
        }
        s.id = it.restId
        s
    }

    private val dbFolderToFolder: (DBFolder) -> Folder = { folder ->
        Folder(
            id = folder.id,
            title = folder.title,
            restId = folder.restId
        )
    }

    private val serverFolderToFolder: (ServerFolder, ServerFolder?) -> Folder = { folder, parent ->
        val f = Folder(
            id = 0,
            title = folder.title,
            restId = folder.id
        )
        if(parent != null) {
            f.parent = Folder(id = 0, title = parent.title, restId = parent.id)
        }
        f.children.addAll(folder.children.map { Folder(id = 0, it.title, it.id) })
        f
    }

    private val folderToDBFolder: (Folder) -> DBFolder = { folder ->
        DBFolder(
            id = folder.id,
            title = folder.title,
            parentFolderId = folder.parent?.id ?: 0,
            restId = folder.restId,
            authId = authId
        ).apply {
            restParentFolderId = folder.parent?.restId ?: -1
        }
    }

    private val folderToServerFolder: (Folder) -> ServerFolder = { folder ->
        ServerFolder(
            title = folder.title
        ).apply {
            id = folder.restId
        }
    }

    override suspend fun changeAccount(authentication: Authentication) {
        authId = authentication.id

        this.bookmarkRequest = BookmarkRequest(context, authentication)
        this.folderRequest = FolderRequest(context, authentication)
        this.tagRequest = TagRequest(context, authentication)
        this.shareRequest = ShareRequest(context, authentication)
        this.autocompleteRequest = AutocompleteRequest(authentication, true)
    }

    override suspend fun getTags(): List<String> {
        try {
            var tags = listOf<String>()
            tagRequest.getTags().collect {
                tags = it
            }
            return tags
        } catch (_: Exception) { return listOf() }
    }

    override suspend fun getShares(
        folderId: Int,
        hasInternet: Boolean
    ): List<Share> {
        var lst = listOf<Share>()
        if(hasInternet) {
            shareRequest.getSharesOfFolder(folderId).collect {
                lst = it.map { i ->
                    Share(
                        id = i.id,
                        type = i.type,
                        shareId = i.participant,
                        canWrite = i.canWrite,
                        canShare = i.canShare
                    )
                }
            }
        }
        return lst
    }

    override suspend fun getFolders(folderId: Int, hasInternet: Boolean): List<Folder> {
        val items = mutableListOf<Folder>()
        if(hasInternet) {
            folderRequest.getHierarchy(folderId).collect { serverFolder ->
                items.addAll(serverFolder.map {
                    if(it.parentFolder == -1) {
                        serverFolderToFolder(it, null)
                    } else {
                        var parent: ServerFolder? = null
                        runBlocking {
                            folderRequest.getFolder(it.parentFolder).collect { p ->
                                parent = p
                            }
                        }
                        serverFolderToFolder(it, parent)
                    }
                })
                items.forEach { item ->
                    val dbFolder = folderToDBFolder(item)
                    val folders = bookmarkDAO.getFolders(authId)
                    val found = folders.find { it.restParentFolderId ==  dbFolder.restParentFolderId && it.restId == dbFolder.restId }
                    if(found == null) {
                        bookmarkDAO.insertFolder(dbFolder)
                    } else {
                        dbFolder.id = found.id
                        bookmarkDAO.updateFolder(dbFolder)
                    }
                }
            }
        } else {
            val folder = bookmarkDAO.getFolders(authId)

            val root = folder.filter { it.restParentFolderId == folderId }
            if(root.isNotEmpty()) {
                root.forEach { f ->
                    items.add(getFromDb(f))
                }
            }
        }
        return items
    }

    override suspend fun getBookmarks(
        folderId: Int,
        hasInternet: Boolean
    ): List<Bookmark> {
        var bookmarks = listOf<Bookmark>()
        if(hasInternet) {
            bookmarkRequest.getBookmarks(folderId).collect {
                bookmarks = it
                    .map { m -> serverBookmarkToBookmark(m) }
            }
            bookmarks.forEach { item ->
                val dbFolder = bookmarkDAO.getFolderByRestId(folderId)
                val dbBookmarks = bookmarkToDBBookmark(item)
                val bookmarks = bookmarkDAO.getBookmarks(authId)
                val found = bookmarks.find { it.restId ==  dbBookmarks.restId  }

                val id = if(found == null) {
                    bookmarkDAO.insertBookmark(dbBookmarks)
                } else {
                    dbBookmarks.id = found.id
                    bookmarkDAO.updateBookmark(dbBookmarks)
                    dbBookmarks.id
                }

                val connection = FolderBookmark(folderId = dbFolder?.id ?: 0L, bookmarkId = id)
                bookmarkDAO.insertBookmarkAndFolder(connection)
            }
            return bookmarks
        } else {
            val folder = bookmarkDAO.getFolderAndBookmarksByRestId(folderId)
            if(folder != null) {
                bookmarks = bookmarkDAO.getBookmarks(authId)
                    .filter { folder.bookmarks.contains(it.id) }
                    .map { dbBookmarkToBookmark(it) }
            } else {
                val bookmarkAndFolders = bookmarkDAO.getBookmarks(authId)
                bookmarks = bookmarkAndFolders.map { dbBookmarkToBookmark(it) }.filter {
                    it.parent == null || it.parent?.restId == folderId
                }
            }
        }
        return bookmarks
    }

    override suspend fun getBookmark(
        id: Int,
        hasInternet: Boolean
    ): Bookmark? {
        if(hasInternet) {
            val bm = this.bookmarkRequest.getBookmark(id).firstOrNull()
            return bm?.let { serverBookmarkToBookmark(it) }
        } else {
            val bm = bookmarkDAO.getBookmarkByRestId(id)
            return bm?.let { dbBookmarkToBookmark(it) }
        }
    }

    override suspend fun getFolderContent(
        folderId: Int,
        hasInternet: Boolean
    ): Folder {
        val currentFolder = Folder(
            id = 0L,
            title = "",
            restId = folderId
        )
        if(hasInternet) {
            val content =
                this.folderRequest.getContent(folderToServerFolder(currentFolder)).firstOrNull()
                    ?: return currentFolder

            content.forEach { content ->
                if(content.type == "folder") {
                    currentFolder.children.add(Folder(id = 0L, title = content.title, restId = content.id))
                } else if(content.type == "bookmark") {
                    currentFolder.bookmarks.add(Bookmark(id = 0L, title = content.title, restId = content.id, url = content.url ?: ""))
                }
            }
        } else {
            currentFolder.bookmarks.addAll(this.getBookmarks(folderId, false))
            currentFolder.children.addAll(this.getFolders(folderId, false))
        }
        return currentFolder
    }

    override suspend fun clickBookmark(url: String) {
        bookmarkRequest.clickBookmark(url)
    }

    override suspend fun getUsers(): List<String> {
        return this.autocompleteRequest.getUsers()
            .firstOrNull()
            ?.map { it.id } ?: listOf()
    }

    override suspend fun getGroups(): List<String> {
        return this.autocompleteRequest.getGroups()
            .firstOrNull()
            ?.map { it.id } ?: listOf()
    }

    override suspend fun insertOrUpdateShare(
        share: Share,
        folderId: Int,
        hasInternet: Boolean
    ): Int {
        var id = -1
        if(hasInternet) {
            val s = de.domjos.cloudapp2.core.rest.model.bookmarks.Share(
                participant = share.shareId,
                type = share.type,
                canWrite = share.canWrite,
                canShare = share.canShare
            )
            if(share.id != 0) {
                s.id = share.id
            }
            s.folderId = folderId
            shareRequest.insertOrUpdateShare(s).collect {
                id = it.id
            }
        }
        return id
    }

    override suspend fun insertOrUpdateBookmark(bookmark: Bookmark, hasInternet: Boolean): Bookmark {
        if(hasInternet) {
            bookmark.restId = insertOnServer(bookmark)
        }
        bookmark.id = insertInDb(bookmark)
        return bookmark
    }

    override suspend fun insertOrUpdateFolder(folder: Folder, hasInternet: Boolean): Folder {
        if(hasInternet) {
            folder.restId = insertOnServer(folder)
        }
        folder.id = insertInDb(folder)
        return folder
    }

    override suspend fun deleteShare(
        share: Share,
        hasInternet: Boolean
    ) {
        if(hasInternet) {
            val s = de.domjos.cloudapp2.core.rest.model.bookmarks.Share(
                participant = share.shareId,
                type = share.type,
                canWrite = share.canWrite,
                canShare = share.canShare
            )
            s.id = share.id
            shareRequest.deleteShare(s)
        }
    }

    override suspend fun deleteBookmark(bookmark: Bookmark, hasInternet: Boolean) {
        if(hasInternet) {
            this.bookmarkRequest.deleteBookmark(bookmarkToServerBookmark(bookmark))
        }
        this.bookmarkDAO.deleteBookmark(bookmarkToDBBookmark(bookmark))
    }

    override suspend fun deleteFolder(folder: Folder, hasInternet: Boolean) {
        if(hasInternet) {
            this.folderRequest.deleteFolder(folderToServerFolder(folder))
        }
        this.bookmarkDAO.deleteFolder(folderToDBFolder(folder))
    }

    override suspend fun getPublicLink(
        folder: Folder,
        hasInternet: Boolean,
        ifNotExistsCreate: Boolean
    ): String? {
        if(hasInternet) {
            val sFolder = folderToServerFolder(folder)
            var token = folderRequest.getToken(sFolder).firstOrNull()
            if(token == null && ifNotExistsCreate) {
                token = folderRequest.createToken(sFolder).firstOrNull()
            }
            return if(token != null) "${url}/index.php/apps/bookmarks/public/${token}" else null
        } else {
            return null
        }
    }

    override suspend fun deletePublicLink(folder: Folder, hasInternet: Boolean) {
        if(hasInternet) {
            folderRequest.deleteToken(folderToServerFolder(folder))
        }
    }

    override suspend fun getFolderByBookmarkId(id: Long): Folder? {
        val folders = this.bookmarkDAO.getBookmarkAndFoldersById(id)
        val folder = folders?.folders?.firstOrNull()
        return if(folder == null) null else {
            val f = this.bookmarkDAO.getFolderById(folder)
            if(f != null) {
                dbFolderToFolder(f)
            } else { null }
        }
    }

    override fun hasAuths(): Boolean {
        return authenticationDAO.getSelectedItem() != null
    }


    private suspend fun insertOnServer(folder: Folder): Int {
        val p = if(folder.parent != null) {
            if(folder.parent?.restId != 0) {
                folder.parent?.restId ?: 0
            } else {
                insertOnServer(folder.parent!!)
            }
        } else { -1 }
        this.folderRequest.insertOrUpdateFolder(folder.title, p, folder.restId).collect {
            folder.restId = it.id
        }
        folder.bookmarks.forEach { bookmark ->
            this.bookmarkRequest.insertOrUpdateBookmark(bookmarkToServerBookmark(bookmark)).collect {
                bookmark.restId = it.id
            }
            this.folderRequest.addBookmark(folderToServerFolder(folder), bookmarkToServerBookmark(bookmark))
        }
        return folder.restId
    }

    private fun insertInDb(folder: Folder): Long {
        val dbFolder = folderToDBFolder(folder)
        if(dbFolder.id != 0L) {
            bookmarkDAO.updateFolder(dbFolder)
        } else {
            var parentId = folder.parent?.id ?: 0
            if(parentId == 0L) {
                if(folder.parent != null) {
                    parentId = insertInDb(folder.parent!!)
                }
            }
            dbFolder.parentFolderId = parentId
            dbFolder.id = bookmarkDAO.insertFolder(dbFolder)
        }

        folder.children.forEach { child ->
            child.parent = folder
            val dbChild = folderToDBFolder(child)
            bookmarkDAO.insertFolder(dbChild)
        }
        return dbFolder.id
    }


    private suspend fun insertOnServer(bookmark: Bookmark): Int {
        val p = if(bookmark.parent != null) {
            if(bookmark.parent?.restId != 0) {
                bookmark.parent?.restId ?: 0
            } else {
                insertOnServer(bookmark.parent!!)
            }
        } else { -1 }
        if(p != -1) {
            this.folderRequest.getFolder(p).collect {
                if(it.parentFolder == -1) {
                    serverFolderToFolder(it, null)
                } else {
                    var parent: ServerFolder? = null
                    runBlocking {
                        folderRequest.getFolder(it.parentFolder).collect { p ->
                            parent = p
                        }
                    }
                    serverFolderToFolder(it, parent)
                }
            }
        }
        val serverBookmark = bookmarkToServerBookmark(bookmark)
        this.bookmarkRequest.insertOrUpdateBookmark(serverBookmark).collect {
            bookmark.restId = it.id
            serverBookmark.id = it.id
        }
        if(bookmark.parent != null) {
            this.folderRequest.addBookmark(folderToServerFolder(bookmark.parent!!), serverBookmark)
            this.folderRequest.deleteBookmark(ServerFolder("").apply { id = -1 }, serverBookmark)
        }
        return bookmark.restId
    }

    private fun insertInDb(bookmark: Bookmark): Long {
        val dbBookmark = bookmarkToDBBookmark(bookmark)
        if(dbBookmark.id != 0L) {
            bookmarkDAO.updateBookmark(dbBookmark)
        } else {
            var parentId = bookmark.parent?.id ?: 0
            if(parentId == 0L) {
                if(bookmark.parent != null) {
                    parentId = insertInDb(bookmark.parent!!)
                }
            }
            dbBookmark.id = bookmarkDAO.insertBookmark(dbBookmark)
            val connection = FolderBookmark(folderId = parentId, bookmarkId = dbBookmark.id)
            bookmarkDAO.insertBookmarkAndFolder(connection)
        }
        return dbBookmark.id
    }

    private fun getFromDb(folder: DBFolder): Folder {
        val fo = dbFolderToFolder(folder)
        val folders = bookmarkDAO.getFolders(authId).filter { it.parentFolderId == folder.id }
        folders.forEach { f ->
            fo.children.add(getFromDb(f))
        }
        val bookmarks = bookmarkDAO.getFolderAndBookmarksById(folder.id)?.bookmarks ?: listOf()
        fo.bookmarks.addAll(bookmarks.map { dbBookmarkToBookmark(bookmarkDAO.getBookmarkById(it)!!) })
        return fo
    }
}