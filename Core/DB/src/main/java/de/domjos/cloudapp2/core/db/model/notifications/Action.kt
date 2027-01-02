/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.model.notifications

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "actions",
    foreignKeys = [
        ForeignKey(
            Notification::class,
            parentColumns = arrayOf("id"),
            childColumns = arrayOf("notificationId"),
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ]
)
data class Action(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id", defaultValue = "0")
    var id: Long = 0L,
    @ColumnInfo("label", defaultValue = "")
    val label: String = "",
    @ColumnInfo("link", defaultValue = "")
    val link: String = "",
    @ColumnInfo("type", defaultValue = "")
    val type: String = "",
    @ColumnInfo("primary", defaultValue = "true")
    val primary: Boolean = true,
    @ColumnInfo("notificationId", index = true)
    val notificationId: Long
)