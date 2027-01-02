/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import de.domjos.cloudapp2.core.db.model.todo.ToDoWithGroup

/**
 * Dao for working with todoitems
 * @property getAll
 * @property getReallyAll
 * @property getAllWitGroup
 * @property getDeleted
 * @property getItemsOfList
 * @property getAllItemsOfList
 * @property insertToDoItem
 * @property updateToDoItem
 * @property deleteToDoItemTemporary
 * @property deleteToDoItem
 * @property deleteAll
 */
@Dao
interface ToDoItemDAO {

    /**
     * Get all todos
     * @param authId id of authentication
     * @return list of todos
     */
    @Query("SELECT * FROM todoItems WHERE authId=:authId AND deleted=0")
    fun getAll(authId: Long): List<ToDoItem>

    /**
     * Get all todos
     * @param authId id of authentication
     * @return list of todos
     */
    @Query("SELECT * FROM todoItems WHERE authId=:authId")
    fun getReallyAll(authId: Long): List<ToDoItem>

    /**
     * Get all todos with Group
     * @param authId id of authentication
     * @return list of todos with Group
     */
    @Query("SELECT * FROM todoItems WHERE authId=:authId AND deleted=0")
    @Transaction
    fun getAllWitGroup(authId: Long): List<ToDoWithGroup>

    /**
     * Get all deleted todos
     * @param authId id of authentication
     * @return list of deleted todos
     */
    @Query("SELECT * FROM todoItems WHERE authId=:authId AND deleted=1")
    fun getDeleted(authId: Long): List<ToDoItem>

    /**
     * Get all todos of a list
     * @param authId id of authentication
     * @param id id of list
     */
    @Query("SELECT * FROM todoItems WHERE authId=:authId and groupId=:id and deleted=0")
    fun getItemsOfList(authId: Long, id: Int): List<ToDoItem>


    /**
     * Get all todos of a list
     * @param authId id of authentication
     * @param id id of list
     */
    @Query("SELECT * FROM todoItems WHERE authId=:authId and groupId=:id")
    fun getAllItemsOfList(authId: Long, id: Int): List<ToDoItem>

    /**
     * Insert a new todos
     * @param toDoItem the todoobject
     * @return the id
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertToDoItem(toDoItem: ToDoItem): Long

    /**
     * Update an existing todos
     * @param toDoItem the todoobject
     */
    @Update
    fun updateToDoItem(toDoItem: ToDoItem)

    /**
     * Delete an existing todos
     * @param id the id
     */
    @Query("UPDATE todoItems SET deleted=1 WHERE id=:id")
    fun deleteToDoItemTemporary(id: Long)

    /**
     * Delete an existing todos
     * @param toDoItem the todoobject
     */
    @Delete
    fun deleteToDoItem(toDoItem: ToDoItem)

    /**
     * Delete all todos
     */
    @Query("DELETE FROM todoItems")
    fun deleteAll()
}
