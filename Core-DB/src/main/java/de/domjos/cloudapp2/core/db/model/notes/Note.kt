/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.model.notes

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import de.domjos.cloudapp2.core.db.model.Authentication

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(Authentication::class, parentColumns = arrayOf("id"), childColumns = arrayOf("authId"))
    ]
)
data class Note(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id")
    var id: Long = 0L,
    @ColumnInfo("title")
    var title: String,
    @ColumnInfo("content")
    var content: String,
    @ColumnInfo("category", defaultValue = "")
    var category: String = "",
    @ColumnInfo("favorite", defaultValue = "false")
    var favorite: Boolean = false,
    @ColumnInfo("deleted", defaultValue = "0")
    var deleted: Int = 0,
    @ColumnInfo("lastUpdatedNotePhone", defaultValue = "-1")
    var lastUpdatedNotePhone: Long? = -1,
    @ColumnInfo("lastUpdatedNoteServer", defaultValue = "-1")
    var lastUpdatedNoteServer: Long? = -1,
    @ColumnInfo("noteId", defaultValue = "-1")
    var noteId: Long? = -1,
    @ColumnInfo("authId", defaultValue = "-1", index = true)
    var authId: Long? = -1
)