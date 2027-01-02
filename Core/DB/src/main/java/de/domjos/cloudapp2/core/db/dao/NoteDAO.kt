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
import de.domjos.cloudapp2.core.db.model.notes.Note

/**
 * Dao for working with notes
 * @property getAll
 * @property getAllByCategory
 * @property getFavorites
 * @property getDeletedNotes
 * @property insertNote
 * @property updateNote
 * @property deleteNote
 */
@Dao
interface NoteDAO {

    /**
     * Get all notes
     * @param authId id of authentication
     * @return list of notes
     */
    @Query("SELECT * FROM notes WHERE authId=:authId and deleted=0 ORDER BY favorite")
    fun getAll(authId: Long): List<Note>

    /**
     * Get all notes by category
     * @param authId id of authentication
     * @param category category of notes
     */
    @Query("SELECT * FROM notes where authId=:authId and category=:category and deleted=0 ORDER BY favorite")
    fun getAllByCategory(authId: Long, category: String): List<Note>

    /**
     * Get all favorite notes
     * @param authId id of authentication
     * @return list of favorite notes
     */
    @Query("SELECT * FROM notes where authId=:authId AND favorite=1 and deleted=0")
    fun getFavorites(authId: Long): List<Note>

    /**
     * Get all deleted notes
     * @param authId id of authentication
     * @return list of deleted notes
     */
    @Query("SELECT * FROM notes where authId=:authId and deleted=1")
    fun getDeletedNotes(authId: Long): List<Note>

    /**
     * Insert a new note
     * @param note the note-object
     * @return the id
     */
    @Insert
    fun insertNote(note: Note): Long

    /**
     * Update an existing note
     * @param note the note-object
     */
    @Update
    fun updateNote(note: Note)

    /**
     * Delete an existing note
     * @param id the id
     */
    @Query("UPDATE notes SET deleted=1 WHERE id=:id")
    fun deleteNote(id: Long)

    /**
     * Delete an existing note
     * @param note the note-object
     */
    @Delete
    fun deleteNote(note: Note)
}