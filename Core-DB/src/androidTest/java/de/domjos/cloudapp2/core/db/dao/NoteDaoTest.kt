/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.BaseTest
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.notes.Note
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteDaoTest : BaseTest() {
    private lateinit var noteDAO: NoteDAO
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

        this.noteDAO = super.db.noteDao()
        val authenticationDAO = super.db.authenticationDao()
        auth.id = authenticationDAO.insertAuthentication(auth)
    }

    @After
    override fun after() {
        super.db.authenticationDao().deleteAuthentication(auth.id)
        super.after()
    }

    @Test
    fun testNotes() {
        runBlocking {
            var size = noteDAO.getAll(auth.id).size

            val note = Note(title = "test", content = "#Test", authId = auth.id)
            note.id = noteDAO.insertNote(note)
            assertNotEquals(0, note.id)

            assertNotEquals(size, noteDAO.getAll(auth.id).size)
            size = noteDAO.getAllByCategory(auth.id, "test").size

            note.category = "test"
            noteDAO.updateNote(note)
            assertNotEquals(size, noteDAO.getAllByCategory(auth.id, "test").size)

            size = noteDAO.getFavorites(auth.id).size

            note.favorite = true
            noteDAO.updateNote(note)
            assertNotEquals(size, noteDAO.getFavorites(auth.id).size)

            size = noteDAO.getDeletedNotes(auth.id).size
            noteDAO.deleteNote(note.id)
            assertNotEquals(size, noteDAO.getDeletedNotes(auth.id).size)

            noteDAO.deleteNote(note)
        }
    }
}