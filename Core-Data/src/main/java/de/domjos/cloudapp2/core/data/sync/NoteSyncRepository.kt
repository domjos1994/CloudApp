/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.sync

import android.util.Log
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.notes.Note as ServerNote
import de.domjos.cloudapp2.core.db.model.notes.Note as DBNote
import de.domjos.cloudapp2.core.data.sync.SyncRepository.SyncState
import de.domjos.cloudapp2.core.data.sync.SyncRepository.SyncItem
import de.domjos.cloudapp2.core.data.sync.SyncRepository.StateSyncItem
import de.domjos.cloudapp2.core.db.dao.NoteDAO
import de.domjos.cloudapp2.core.rest.requests.NoteRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Date
import javax.inject.Inject

class NoteSyncRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val noteDAO: NoteDAO
): SyncRepository {
    private var auth: Authentication? = null
    private val dbNotes: MutableList<DBNote> = mutableListOf()
    private val deletedDBNotes: MutableList<DBNote> = mutableListOf()
    private val serverNotes: MutableList<ServerNote> = mutableListOf()

    private lateinit var noteRequest: NoteRequest

    override fun getId(): Int {
        return 4203
    }

    override fun loadDatabase(
        onStart: () -> Unit,
        onEnd: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        try {
            onStart()

            this.auth = authenticationDAO.getSelectedItem()

            // load data from database
            if(this.auth != null) {
                val id = this.auth?.id ?: 0L

                this.dbNotes.clear()
                this.dbNotes.addAll(this.noteDAO.getAll(id))

                this.deletedDBNotes.clear()
                this.deletedDBNotes.addAll(this.noteDAO.getDeletedNotes(id))
            }

            onEnd()
        } catch (ex: Exception) {
            onError(ex)
        }
    }

    override fun loadServer(
        onStart: () -> Unit,
        onEnd: () -> Unit,
        onUpdate: (Int, Int, String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        try {
            onStart()

            if(this.auth != null) {
                this.noteRequest = NoteRequest(this.auth)

                this.serverNotes.clear()
                runBlocking {
                   serverNotes.addAll(noteRequest.getNotes().first())
                }
            }

            onEnd()
        } catch (ex: Exception) {
            onError(ex)
        }
    }

    override fun sync(
        onStart: () -> Unit,
        onEnd: () -> Unit,
        onState: (SyncState, StateSyncItem, Long) -> Unit,
        onError: (Exception) -> Unit,
        onCancel: () -> Boolean
    ) {
        try {
            onStart()

            if(this.auth == null) {
                onEnd()
                return
            }

            val id = this.auth?.id ?: 0L

            // analyse data
            val items: MutableMap<SyncState, MutableList<SyncItem<DBNote, ServerNote>>> = mutableMapOf()
            this.dbNotes.forEach { dbNote ->
                if(onCancel()) {
                    return@forEach
                }
                val serverNote = this.serverNotes.find { it.id.toLong() == dbNote.noteId }

                if(serverNote==null) {
                    if(dbNote.noteId == null || (dbNote.noteId ?: -1L) == -1L) {
                        this.addOrAppend(items, SyncState.InsertOnServer, SyncItem(dbNote))
                    } else {
                        this.addOrAppend(items, SyncState.DeleteOnPhone, SyncItem(dbNote))
                    }
                } else {
                    val second = (dbNote.lastUpdatedNotePhone ?: -1L) / 1000L
                    if(second > serverNote.modified) {
                        if(!noteRequest.checkNote(serverNote, dbNote)) {
                            this.addOrAppend(items, SyncState.UpdateOnServer, SyncItem(dbNote, serverNote))
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(dbNote, serverNote))
                        }
                    } else if(second < serverNote.modified) {
                        if(!noteRequest.checkNote(serverNote, dbNote)) {
                            this.addOrAppend(items, SyncState.UpdateOnPhone, SyncItem(dbNote, serverNote))
                        } else {
                            this.addOrAppend(items, SyncState.NothingToChange, SyncItem(dbNote, serverNote))
                        }
                    } else {
                        this.addOrAppend(items, SyncState.NothingToChange, SyncItem(dbNote, serverNote))
                    }
                }

            }

            // insert item if not exists
            this.serverNotes.forEach { serverNote ->
                if(onCancel()) {
                    return@forEach
                }
                if(serverNote.id != 0) {
                    val contact = this.dbNotes.find { dbNote -> serverNote.id.toLong() == dbNote.noteId }
                    if(contact == null && this.deletedDBNotes.find { dbNote -> serverNote.id.toLong() == dbNote.noteId }==null) {
                        this.addOrAppend(items, SyncState.InsertOnPhone, SyncItem(server = serverNote))
                    }
                }
            }

            // delete on server
            this.deletedDBNotes.forEach { deletedContact ->
                if(onCancel()) {
                    return@forEach
                }
                this.addOrAppend(items, SyncState.DeleteOnServer, SyncItem(deletedContact))
            }

            var text = ""
            items.forEach { (state, items) ->
                text += "=====\n$state:\n=====\n"
                items.forEach { item ->
                    if(item.server != null) {
                        text += "Server: ${item.server?.id} (${item.server?.title}), "
                    }
                    text += if(item.database != null) {
                        "Database: ${item.database?.id} (${item.database?.title})\n"
                    } else {
                        "\n"
                    }
                }
            }
            printLog(text)

            var max = 0L
            items.forEach { (_, entries) -> max += entries.size}
            items.forEach { (key, entries) ->
                entries.forEach { entry ->
                    try {
                        if(onCancel()) {
                            return@forEach
                        }
                        onState(
                            key,
                            StateSyncItem(
                                if(entry.database != null) entry.database?.title ?: "" else "",
                                if(entry.server != null) entry.server?.title ?: ""  else "",
                            ),
                            max
                        )

                        val dbNote = entry.database
                        val serverNote = entry.server

                        val ts = Date().time
                        val serverItem =
                            ServerNote(
                                id = 0,
                                content = dbNote?.content ?: "",
                                title = dbNote?.title ?: "",
                                category = dbNote?.category ?: "",
                                favorite = dbNote?.favorite ?: false,
                                modified = ts / 1000L
                            )
                        val dbItem =
                            DBNote(
                                id = 0,
                                content = serverNote?.content ?: "",
                                title = serverNote?.title ?: "",
                                category = serverNote?.category ?: "",
                                favorite = serverNote?.favorite ?: false,
                                deleted = 0,
                                lastUpdatedNoteServer = -1,
                                lastUpdatedNotePhone = ts,
                                noteId = serverNote?.id?.toLong() ?: 0,
                                authId = id
                            )

                        when(key) {
                            SyncState.InsertOnServer -> {
                                if(dbNote != null) {
                                    val savedId = this.noteRequest.addNote(serverItem)
                                    dbNote.noteId = savedId.toLong()
                                    dbNote.lastUpdatedNoteServer = ts
                                    this.noteDAO.updateNote(dbNote)
                                }
                            }
                            SyncState.UpdateOnServer -> {
                                if(dbNote != null) {
                                    serverItem.id = dbNote.noteId?.toInt() ?: 0
                                    this.noteRequest.updateNote(serverItem)
                                    dbNote.lastUpdatedNoteServer = ts
                                    this.noteDAO.updateNote(dbNote)
                                }
                            }
                            SyncState.DeleteOnServer -> {
                                if(dbNote != null) {
                                    if(dbNote.noteId != null) {
                                        this.noteRequest.deleteNote(dbNote.noteId!!.toInt())
                                        this.noteDAO.deleteNote(dbNote)
                                    }
                                }
                            }
                            SyncState.InsertOnPhone -> {
                                if(serverNote != null) {
                                    this.noteDAO.insertNote(dbItem)
                                }
                            }
                            SyncState.UpdateOnPhone -> {
                                if(serverNote != null && dbNote != null) {
                                    dbItem.id = dbNote.id
                                    this.noteDAO.updateNote(dbItem)
                                }
                            }
                            SyncState.DeleteOnPhone -> {
                                if(dbNote != null) {
                                    val tmp = dbNotes.find { it.id == dbNote.id }
                                    if(tmp != null) {
                                        this.noteDAO.deleteNote(tmp)
                                    }
                                }
                            }
                            else -> {}
                        }
                    } catch (ex: Exception) {
                        onError(ex)
                    }
                }
            }

            onEnd()
        } catch (ex: Exception) {
            onError(ex)
        }
    }

    private fun addOrAppend(map: MutableMap<SyncState, MutableList<SyncItem<DBNote, ServerNote>>>, syncState: SyncState, syncItem: SyncItem<DBNote, ServerNote>) {
        if(map.containsKey(syncState)) {
            map[syncState]?.add(syncItem)
        } else {
            map[syncState] = mutableListOf(syncItem)
        }
    }

    private fun printLog(text: String) {
        Log.d("de.domjos.cloudapp2.sync.${getId()}", text)
    }
}