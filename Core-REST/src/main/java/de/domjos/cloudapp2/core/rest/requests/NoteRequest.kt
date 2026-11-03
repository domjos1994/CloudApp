/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests

import android.util.Log
import de.domjos.cloudapp2.core.rest.model.notes.Note
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import de.domjos.cloudapp2.core.db.model.notes.Note as DBNote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.jvm.Throws

/**
 * Getting, Creating, Updating and Deleting Notes
 * @see Note
 * @author Dominic Joas
 * @param authentication The authentication object
 */
class NoteRequest(authentication: Authentication?) : BasicRequest(authentication, "/index.php/apps/notes/api/v1/")  {

    /**
     * Get a list of notes
     * @return flow with a list of notes or empty list
     */
    @Throws(Exception::class)
    fun getNotes(): Flow<List<Note>> {

        // build request
        val request = buildRequest("notes", "GET", null)

        return flow {
            // call
            client.newCall(request!!).execute().use { response ->

                // string to object
                val content = response.body.string()
                val notes =  super.json.decodeFromString<List<Note>>(content)
                emit(notes)
            }
        }
    }

    fun checkNote(note: Note, dbNote: DBNote): Boolean {
        if(note.title != dbNote.title) return false
        if(note.content != dbNote.content) return false
        if(note.category != dbNote.category) return false
        if(note.favorite != dbNote.favorite) return false
        return true
    }

    /**
     * Add a new Note
     * @param note the new Note
     */
    @Throws(Exception::class)
    fun addNote(note: Note): Int {

        // object to string
        val content = super.json.encodeToString(note)

        // send request
        val request = buildRequest("notes", "POST", content)
        val response = this.client.newCall(request!!).execute()

        var id = -1
        if(response.isSuccessful) {
            // string to object
            val resp = response.body.string()
            id =  super.json.decodeFromString<Note>(resp).id
        }
        return id
    }

    /**
     * Update an available Note
     * @param note the available note
     */
    @Throws(Exception::class)
    fun updateNote(note: Note) {

        // object to string
        val content = super.json.encodeToString(note)

        // send request
        val request = buildRequest("notes/${note.id}", "PUT", content)
        this.client.newCall(request!!).execute().use { response ->
            if(!response.isSuccessful) {
                Log.d("Response", response.body.string())
            }
        }
    }

    /**
     * Delete an available Note
     * @param id id of the available note
     */
    @Throws(Exception::class)
    fun deleteNote(id: Int) {

        // send request
        val request = buildRequest("notes/${id}", "DELETE", null)
        this.client.newCall(request!!).execute()
    }
}