/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import de.domjos.cloudapp2.core.db.model.Log
import kotlinx.coroutines.flow.Flow

/**
 * DAO to work with logs
 * @property getAll
 * @property getReallyAll
 * @property getItemsByMessageType
 * @property getItemsByItemType
 * @property insertItem
 * @property deleteAll
 * @property deleteItemsByItemType
 * @property delete
 */
@Dao
interface LogDAO {

    /**
     * Get a list of 100 log-items
     * @return Flow with list of log-items
     */
    @Query("SELECT * FROM logItems LIMIT 100")
    fun getAll(): List<Log>

    /**
     * Get a list of log-items
     * @return Flow with list of log-items
     */
    @Query("SELECT * FROM logItems")
    fun getReallyAll(): List<Log>

    /**
     * Get a list of log-items by message-type
     * @param type the message-type
     * @return Flow with list of log-items
     */
    @Query("SELECT * FROM logItems WHERE itemType=:type")
    fun getItemsByItemType(type: String): List<Log>

    /**
     * Get a list of log-items by message-type
     * @param type the message-type
     * @return Flow with list of log-items
     */
    @Query("SELECT * FROM logItems WHERE messageType=:type")
    fun getItemsByMessageType(type: String): List<Log>

    /**
     * Adds a new log-item
     * @param log the log-object
     */
    @Insert
    fun insertItem(log: Log)

    /**
     * Deletes all log-items
     */
    @Query("DELETE FROM logItems")
    fun deleteAll()

    /**
     * Deletes all log-items by message-type
     * @param type the message-type
     */
    @Query("DELETE FROM logItems WHERE itemType=:type")
    fun deleteItemsByItemType(type: String)

    /**
     * Deletes an existing log-item
     * @param log the log-object
     */
    @Delete
    fun delete(log: Log)
}