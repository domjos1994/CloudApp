/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.model.todo

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import de.domjos.cloudapp2.core.db.R
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.contacts.AddressType.domestic
import de.domjos.cloudapp2.core.db.model.contacts.AddressType.home
import de.domjos.cloudapp2.core.db.model.contacts.AddressType.international
import de.domjos.cloudapp2.core.db.model.contacts.AddressType.parcel
import de.domjos.cloudapp2.core.db.model.contacts.AddressType.postal
import java.util.Date

@Entity(
    tableName = "todoItems",
    indices = [
        Index(value = ["authId", "uid"], unique = true)
    ],
    foreignKeys = [
        ForeignKey(entity = Group::class, parentColumns = arrayOf("id"), childColumns = arrayOf("groupId")),
        ForeignKey(entity = Authentication::class, parentColumns = arrayOf("id"), childColumns = arrayOf("authId"))
    ]
)
data class ToDoItem(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id")
    var id: Long = 0L,
    @ColumnInfo("uid", defaultValue = "")
    var uid: String = "",
    @ColumnInfo("summary", defaultValue = "")
    var summary: String,
    @ColumnInfo("start", defaultValue = "null")
    var start: Date? = null,
    @ColumnInfo("end", defaultValue = "null")
    var end: Date? = null,
    @ColumnInfo("status", defaultValue = "IN-PROCESS")
    var status: Status = Status.IN_PROCESS,
    @ColumnInfo("completed", defaultValue = "0")
    var completed: Int = 0,
    @ColumnInfo("priority", defaultValue = "4")
    var priority: Int = 4,
    @ColumnInfo("location", defaultValue = "")
    var location: String? = "",
    @ColumnInfo("url", defaultValue = "")
    var url: String? = "",
    @ColumnInfo("categories", defaultValue = "")
    var categories: String? = "",
    @ColumnInfo("checked", defaultValue = "false")
    var checked: Boolean = false,
    @ColumnInfo("path", defaultValue = "")
    var path: String? = "",
    @ColumnInfo("deleted", defaultValue = "0")
    var deleted: Int = 0,
    @ColumnInfo("authId", defaultValue = "0", index = true)
    var authId: Long = 0L,
    @ColumnInfo("groupId", defaultValue = "0", index = true)
    var groupId: Long = 0L,
    @ColumnInfo("lastUpdatedEventPhone", defaultValue = "-1")
    var lastUpdatedEventPhone: Long = -1L,
    @ColumnInfo("lastUpdatedEventServer", defaultValue = "-1")
    var lastUpdatedEventServer: Long = -1L,
    @ColumnInfo("lastUpdatedEventApp", defaultValue = "-1")
    var lastUpdatedEventApp: Long = -1L
)

enum class Status {
    TENTATIVE,
    CONFIRMED,
    CANCELLED,
    NEEDS_ACTION,
    COMPLETED,
    IN_PROCESS,
    DRAFT,
    FINAL;

    override fun toString(): String {
        return this.name
    }

    fun getLabel(context: Context): String {
        return context.getString(when (this) {
            TENTATIVE -> R.string.todo_tentative
            CONFIRMED -> R.string.todo_confirmed
            CANCELLED -> R.string.todo_cancelled
            NEEDS_ACTION -> R.string.todo_needs_action
            COMPLETED -> R.string.todo_completed
            IN_PROCESS -> R.string.todo_in_progress
            DRAFT -> R.string.todo_draft
            else -> R.string.todo_final
        })
    }
}

data class ToDoWithGroup(
    @Embedded val toDoItem: ToDoItem,
    @Relation(
        parentColumn = "groupId",
        entityColumn = "id"
    ) val group: Group
)