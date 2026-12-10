/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.model.calendar

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Ignore
import androidx.room.PrimaryKey
import androidx.room.Relation
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import java.util.Date

@Entity(
    tableName = "calendarEvents",
    foreignKeys = [
        ForeignKey(entity = Group::class, parentColumns = arrayOf("id"), childColumns = arrayOf("groupId")),
        ForeignKey(entity = Authentication::class, parentColumns = arrayOf("id"), childColumns = arrayOf("authId"))
    ]
)
data class CalendarEvent(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id")
    var id: Long = 0L,
    @ColumnInfo("uid", defaultValue = "")
    var uid: String = "",
    @ColumnInfo("sequence", defaultValue = "0")
    var sequence: Int = 0,
    @ColumnInfo("from")
    var from: Date,
    @ColumnInfo("to")
    var to: Date,
    @ColumnInfo("wholeDay", defaultValue = "false")
    var wholeDay: Boolean = false,
    var title: String,
    @ColumnInfo("location", defaultValue = "")
    var location: String = "",
    @ColumnInfo("description", defaultValue = "")
    var description: String = "",
    @ColumnInfo("confirmation", defaultValue = "")
    var confirmation: String = "",
    @ColumnInfo("categories", defaultValue = "")
    var categories: String = "",
    @ColumnInfo("recurrence", defaultValue = "")
    var recurrence: String = "",
    @ColumnInfo("recurrenceId", defaultValue = "null")
    var recurrenceId: Date? = null,
    @ColumnInfo("exclusions", defaultValue = "")
    var exclusions: String = "",
    @ColumnInfo("attachmentPathServer", defaultValue = "")
    var attachmentPathServer: String? = "",
    @ColumnInfo("attachmentPathLocal", defaultValue = "")
    var attachmentPathLocal: String? = null,
    @ColumnInfo("alarms", defaultValue = "")
    var alarms: String = "",
    @ColumnInfo("path", defaultValue = "")
    var path: String = "",
    @ColumnInfo("deleted", defaultValue = "0")
    var deleted: Int = 0,
    @ColumnInfo("eventId", defaultValue = "")
    var eventId: String = "",
    @ColumnInfo("lastUpdatedEventPhone", defaultValue = "-1")
    var lastUpdatedEventPhone: Long = -1L,
    @ColumnInfo("lastUpdatedEventServer", defaultValue = "-1")
    var lastUpdatedEventServer: Long = -1L,
    @ColumnInfo("lastUpdatedEventApp", defaultValue = "-1")
    var lastUpdatedEventApp: Long? = -1,
    @ColumnInfo("authId", defaultValue = "0", index = true)
    var authId: Long = 0L,
    @ColumnInfo("groupId", defaultValue = "0", index = true)
    var groupId: Long = 0L
) {

    @Ignore
    var data: ByteArray? = null

    override fun toString(): String {
        return title
    }
}

data class CalendarEventWithGroup(
    @Embedded val calendarEvent: CalendarEvent,
    @Relation(
        parentColumn = "groupId",
        entityColumn = "id"
    ) val group: Group
)