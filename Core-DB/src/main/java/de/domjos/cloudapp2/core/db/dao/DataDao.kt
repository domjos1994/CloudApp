/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import de.domjos.cloudapp2.core.db.model.data.Item

/**
 * Dao for working with local data-items
 * @property getFiles
 * @property getFileByPath
 * @property insertFile
 * @property deleteFiles
 */
@Dao
interface DataDao {

    /**
     * Get all files
     * @param authId id of authentication
     * @param parentId id of parent
     * @return list of files
     */
    @Query("SELECT * FROM files WHERE authId=:authId and parentId=:parentId")
    fun getFiles(authId: Long, parentId: Long = -1): List<Item>

    /**
     * Get file by path
     * @param authId id of authentication
     * @param path path of file
     * @return file
     */
    @Query("SELECT * FROM files WHERE authId=:authId and path=:path")
    fun getFileByPath(authId: Long, path: String): Item?

    /**
     * Insert a new File
     * @param item the file-object
     */
    @Insert
    fun insertFile(item: Item)

    /**
     * Delete files
     * @param authId id of authentication
     * @param parentId id of parent
     */
    @Query("DELETE FROM files where authId=:authId and parentId=:parentId")
    fun deleteFiles(authId: Long, parentId: Long = -1)
}