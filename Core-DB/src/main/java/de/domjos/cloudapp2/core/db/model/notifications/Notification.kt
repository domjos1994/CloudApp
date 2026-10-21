/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.model.notifications

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Ignore
import androidx.room.PrimaryKey
import de.domjos.cloudapp2.core.db.model.Authentication

@Entity(
    tableName = "notifications",
    foreignKeys = [
        ForeignKey(Authentication::class, parentColumns = arrayOf("id"), childColumns = arrayOf("authId"))
    ]
)
data class Notification(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id", defaultValue = "0")
    var id: Long,
    @ColumnInfo("notification_id", defaultValue = "0")
    val notificationId: Long,
    @ColumnInfo("app", defaultValue = "")
    val app: String = "",
    @ColumnInfo("user", defaultValue = "")
    val user: String = "",
    @ColumnInfo("datetime", defaultValue = "")
    val datetime: String = "",
    @ColumnInfo("objectType", defaultValue = "")
    val objectType: String = "",
    @ColumnInfo("objectId", defaultValue = "")
    val objectId: String = "",
    @ColumnInfo("subject", defaultValue = "")
    val subject: String = "",
    @ColumnInfo("message", defaultValue = "")
    val message: String = "",
    @ColumnInfo("link", defaultValue = "")
    val link: String = "",
    @ColumnInfo("icon", defaultValue = "")
    val icon: String = "",
    @ColumnInfo("shouldNotify", defaultValue = "false")
    val shouldNotify: Boolean = false,
    @ColumnInfo("authId", index = true)
    val authId: Long,
    @ColumnInfo("activity", defaultValue = "false")
    val isActivity: Boolean = false
) {
    @Ignore
    val actions = mutableListOf<Action>()
}
