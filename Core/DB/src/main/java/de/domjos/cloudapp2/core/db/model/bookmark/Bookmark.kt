/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.model.bookmark

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Relation
import de.domjos.cloudapp2.core.db.model.Authentication

@Entity(
    tableName = "bookmarks",
    indices = [],
    foreignKeys = [
        ForeignKey(entity = Authentication::class, parentColumns = arrayOf("id"), childColumns = arrayOf("authId"))
    ]
)
data class Bookmark(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id")
    var id: Long = 0L,
    @ColumnInfo("url")
    var url: String,
    @ColumnInfo("title", defaultValue = "")
    var title: String = "",
    @ColumnInfo("description", defaultValue = "")
    var description: String = "",
    @ColumnInfo("tags", defaultValue = "")
    var tags: String = "",
    @ColumnInfo("target", defaultValue = "")
    var target: String = "",
    @ColumnInfo("clickCount", defaultValue = "0")
    var clickCount: Int = 0,
    @ColumnInfo("available", defaultValue = "true")
    var available: Boolean = true,
    @ColumnInfo("content", defaultValue = "")
    var content: String = "",
    @ColumnInfo("restId", defaultValue = "0")
    var restId: Int = 0,
    @ColumnInfo("authId", defaultValue = "0", index = true)
    var authId: Long = 0L
)

@Entity
data class FolderBookmark(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id")
    var id: Long = 0L,
    val folderId: Long,
    val bookmarkId: Long
)

data class BookmarkWithFolders(
    @Embedded
    val bookmark: Bookmark,
    @Relation(
        parentColumn = "id",
        entityColumn = "bookmarkId",
        entity = FolderBookmark::class,
        projection = ["folderId"]
    )
    val folders: List<Long>
)