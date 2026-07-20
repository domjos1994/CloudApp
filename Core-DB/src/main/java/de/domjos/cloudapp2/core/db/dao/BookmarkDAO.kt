/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import de.domjos.cloudapp2.core.db.model.bookmark.Bookmark
import de.domjos.cloudapp2.core.db.model.bookmark.BookmarkWithFolders
import de.domjos.cloudapp2.core.db.model.bookmark.Folder
import de.domjos.cloudapp2.core.db.model.bookmark.FolderBookmark
import de.domjos.cloudapp2.core.db.model.bookmark.FolderWithBookmarks

/**
 * Dao to work with Bookmarks
 * @property getBookmarks
 * @property getFolders
 * @property getBookmarkById
 * @property getBookmarkByRestId
 * @property getBookmarkAndFoldersById
 * @property getBookmarkAndFoldersByRestId
 * @property getFolderById
 * @property getFolderByRestId
 * @property getFolderAndBookmarksById
 * @property getFolderAndBookmarksByRestId
 * @property insertBookmark
 * @property insertFolder
 * @property insertBookmarkAndFolder
 * @property updateBookmark
 * @property updateFolder
 * @property deleteBookmark
 * @property deleteFolder
 * @property deleteBookmarkAndFolder
 * @property deleteBookmarkAndFolderByFolder
 */
@Dao
interface BookmarkDAO {

    /**
     * Get a list of bookmarks
     * @param authId the id of the account
     * @return list of bookmarks
     */
    @Query("SELECT * FROM bookmarks where authId=:authId")
    fun getBookmarks(authId: Long): List<Bookmark>

    /**
     * Get a list of folders
     * @param authId the id of the account
     * @return list of folders
     */
    @Query("SELECT * FROM bookmarkFolders where authId=:authId")
    fun getFolders(authId: Long): List<Folder>

    /**
     * Get a bookmark by id
     * @param id the id of the bookmark
     * @return the bookmark
     */
    @Query("SELECT * FROM bookmarks WHERE id=:id")
    fun getBookmarkById(id: Long): Bookmark?

    /**
     * Get a bookmark by the id of the REST-Object
     * @param restId the id of the REST-Object of the bookmark
     * @return the bookmark
     */
    @Query("SELECT * FROM bookmarks where restId=:restId")
    fun getBookmarkByRestId(restId: Int): Bookmark?

    /**
     * Get a bookmark and it's folders by id
     * @param id the id of the bookmark
     * @return the bookmark and it's folders
     */
    @Transaction
    @Query("SELECT * FROM bookmarks WHERE id=:id")
    fun getBookmarkAndFoldersById(id: Long): BookmarkWithFolders?

    /**
     * Get a bookmark and it's folders by the id of the REST-Object
     * @param restId the id of the REST-Object of the bookmark
     * @return the bookmark and it's folders
     */
    @Transaction
    @Query("SELECT * FROM bookmarks where restId=:restId")
    fun getBookmarkAndFoldersByRestId(restId: Int): BookmarkWithFolders?

    /**
     * Get a folder by id
     * @param id the id of the folder
     * @return the folder
     */
    @Query("SELECT * FROM bookmarkFolders WHERE id=:id")
    fun getFolderById(id: Long): Folder?

    /**
     * Get a folder by the id of the REST-Object
     * @param restId the id of the REST-Object of the folder
     * @return the folder
     */
    @Transaction
    @Query("SELECT * FROM bookmarkFolders where restId=:restId")
    fun getFolderByRestId(restId: Int): Folder?

    /**
     * Get a folder and it's bookmarks by id
     * @param id the id of the folder
     * @return the folder and it's bookmarks
     */
    @Transaction
    @Query("SELECT * FROM bookmarkFolders WHERE id=:id")
    fun getFolderAndBookmarksById(id: Long): FolderWithBookmarks?

    /**
     * Get a folder and it's bookmarks by the id of the REST-Object
     * @param restId the id of the REST-Object of the folder
     * @return the folder and it's bookmarks
     */
    @Transaction
    @Query("SELECT * FROM bookmarkFolders where restId=:restId")
    fun getFolderAndBookmarksByRestId(restId: Int): FolderWithBookmarks?

    /**
     * Adds a new Bookmark
     * @param bookmark the bookmark object
     * @return the id
     */
    @Insert
    fun insertBookmark(bookmark: Bookmark): Long

    /**
     * Adds a new Folder
     * @param folder the folder object
     * @return the id
     */
    @Insert
    fun insertFolder(folder: Folder): Long

    /**
     * Adds a new Folder and Bookmark
     * @param folderBookmark the folder and bookmark object
     * @return the id
     */
    @Insert
    fun insertBookmarkAndFolder(folderBookmark: FolderBookmark): Long

    /**
     * Updates an existing bookmark
     * @param bookmark the bookmark object
     */
    @Update
    fun updateBookmark(bookmark: Bookmark)

    /**
     * Updates an existing folder
     * @param folder the folder object
     */
    @Update
    fun updateFolder(folder: Folder)

    /**
     * Deletes an existing bookmark
     * @param bookmark the bookmark object
     */
    @Delete
    fun deleteBookmark(bookmark: Bookmark)

    /**
     * Deletes an existing folder
     * @param folder the folder object
     */
    @Delete
    fun deleteFolder(folder: Folder)

    /**
     * Deletes an existing folder and bookmark
     * @param folderBookmark the folder and bookmark object
     */
    @Delete
    fun deleteBookmarkAndFolder(folderBookmark: FolderBookmark)

    /**
     * Deletes an existing folder and all it's bookmarks
     * @param folder the folder object
     */
    @Query("DELETE FROM FolderBookmark WHERE folderId=:folder")
    fun deleteBookmarkAndFolderByFolder(folder: Long)

    /**
     * Deletes an existing bookmark and all it's folders
     * @param bookmark the bookmark object
     */
    @Query("DELETE FROM FolderBookmark WHERE bookmarkId=:bookmark")
    fun deleteBookmarkAndFolderByBookmark(bookmark: Long)
}