/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey

@Entity(
    tableName = "groups"
)
data class Group(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id")
    var id: Long = 0L,
    @ColumnInfo("name")
    var name: String,
    @ColumnInfo("label", defaultValue = "")
    var label: String = "",
    @ColumnInfo("color", defaultValue = "")
    var color: String = "",
    @ColumnInfo("writeContent", defaultValue = "0")
    var writeContent: Int = 0,
    @ColumnInfo("path", defaultValue = "")
    var path: String = "",
    @ColumnInfo("authId", defaultValue = "-1")
    var authId: Long = -1L,
    @ColumnInfo("type", defaultValue = "")
    var type: String = "",
    @ColumnInfo("deleted", defaultValue = "0")
    var deleted: Int = 0
) {
    @Ignore
    var count: Int = -1
}
