package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.NoteDAO
import de.domjos.cloudapp2.core.db.model.notes.Note
import java.util.Date
import javax.inject.Inject

interface NoteRepository {
    fun reload(category: String?, favorites: Boolean?): List<Note>
    suspend fun insertNote(note: Note)
    suspend fun updateNote(note: Note)
    fun copyNote(note: Note): Note
    suspend fun deleteNote(note: Note)
    fun hasAuthentications(): Boolean
}

class DefaultNoteRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val noteDAO: NoteDAO,
) : NoteRepository {

    override fun reload(category: String?, favorites: Boolean?): List<Note> {
        val id = authenticationDAO.getSelectedItem()?.id
        if(id != null) {
            if(favorites == true) {
                return noteDAO.getFavorites(id)
            }
            if((category ?: "").isNotEmpty()) {
                return noteDAO.getAllByCategory(id, category ?: "")
            }
            return noteDAO.getAll(id)
        }

        return listOf()
    }

    @Throws(Exception::class)
    override suspend fun insertNote(note: Note) {
        note.authId = authenticationDAO.getSelectedItem()?.id ?: 0L
        note.lastUpdatedNotePhone = Date().time
        noteDAO.insertNote(note)
    }

    @Throws(Exception::class)
    override suspend fun updateNote(note: Note) {
        note.authId = authenticationDAO.getSelectedItem()?.id ?: 0L
        note.lastUpdatedNotePhone = Date().time
        noteDAO.updateNote(note)
    }

    override fun copyNote(note: Note): Note {
        val item = note.copy()
        item.id = 0L
        item.noteId = null
        item.lastUpdatedNotePhone = System.currentTimeMillis()
        item.lastUpdatedNoteServer = -1L
        return item
    }

    @Throws(Exception::class)
    override suspend fun deleteNote(note: Note) {
        noteDAO.deleteNote(note.id)
    }
    override fun hasAuthentications(): Boolean {
        return authenticationDAO.selected()!=0L
    }
}