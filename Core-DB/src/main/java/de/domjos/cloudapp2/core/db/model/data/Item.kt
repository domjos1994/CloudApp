/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.model.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import de.domjos.cloudapp2.core.db.model.Authentication
import java.util.Date

@Entity(
    tableName = "files",
    foreignKeys = [
        ForeignKey(Authentication::class, parentColumns = arrayOf("id"), childColumns = arrayOf("authId"))
    ]
)
data class Item(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id", defaultValue = "0")
    var id: Long = 0L,
    var name: String,
    var directory: Boolean,
    val type: String,
    val path: String,
    var exists: Boolean = false,
    var lastModified: Date? = null,
    var canRead: Boolean = false,
    var canCreate: Boolean = false,
    var canUpdate: Boolean = false,
    var canMove: Boolean = false,
    var canDelete: Boolean = false,
    var canShare: Boolean = false,
    var size: Long = 0L,
    @ColumnInfo("parentId", defaultValue = "-1")
    var parentId: Long = -1L,
    @ColumnInfo("authId", index = true)
    var authId: Long
)
