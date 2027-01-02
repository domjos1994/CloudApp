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
import androidx.room.Update
import de.domjos.cloudapp2.core.db.model.Group

/**
 * Dao for working with dav-groups
 * @property getGroups
 * @property insert
 * @property update
 * @property delete
 * @property deleteAll
 */
@Dao
interface GroupDAO {

    /**
     * Get all groups
     * @param authId the authentication-id
     * @param type the type
     * @return list of groups
     */
    @Query("SELECT * FROM `groups` WHERE authId=:authId AND type=:type AND deleted=0 GROUP BY `groups`.id, `groups`.name, `groups`.label, `groups`.color, `groups`.writeContent")
    fun getGroups(authId: Long, type: String): List<Group>

    @Query("SELECT * FROM `groups` WHERE authId=:authId AND type=:type AND deleted=1 GROUP BY `groups`.id, `groups`.name, `groups`.label, `groups`.color, `groups`.writeContent")
    fun getDeletedGroups(authId: Long, type: String): List<Group>

    /**
     * Insert a new group
     * @param group the group-object
     * @return the id
     */
    @Insert
    fun insert(group: Group): Long

    /**
     * Update an existing group
     * @param group the group-object
     */
    @Update
    fun update(group: Group)

    /**
     * Delete an existing group
     * @param group the group-object
     */
    @Delete
    fun delete(group: Group)

    /**
     * Delete all groups
     */
    @Query("DELETE FROM `groups`")
    fun deleteAll()
}