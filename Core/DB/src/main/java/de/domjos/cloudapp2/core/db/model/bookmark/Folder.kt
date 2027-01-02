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
    tableName = "bookmarkFolders",
    indices = [],
    foreignKeys = [
        ForeignKey(entity = Authentication::class, parentColumns = arrayOf("id"), childColumns = arrayOf("authId"))
    ]
)
data class Folder(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id")
    var id: Long = 0L,
    @ColumnInfo("title")
    var title: String,
    @ColumnInfo("parentFolder", defaultValue = "-1")
    var parentFolderId: Long = -1,
    @ColumnInfo("restId", defaultValue = "0")
    var restId: Int = 0,
    @ColumnInfo("restParentFolder", defaultValue = "-1")
    var restParentFolderId: Int = -1,
    @ColumnInfo("authId", defaultValue = "0", index = true)
    var authId: Long = 0L,
)

data class FolderWithBookmarks(
    @Embedded
    val folder: Folder,
    @Relation(
        parentColumn = "id",
        entityColumn = "folderId",
        entity = FolderBookmark::class,
        projection = ["bookmarkId"]
    )
    val bookmarks: List<Long>
)