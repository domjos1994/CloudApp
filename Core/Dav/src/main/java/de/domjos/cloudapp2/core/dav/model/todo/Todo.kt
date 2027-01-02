/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav.model.todo

import de.domjos.cloudapp2.core.dav.model.Alarm
import de.domjos.cloudapp2.core.dav.model.Group
import java.util.Date

data class Todo(
    var uid: String,
    var created: Date?,
    var timestamp: Date?,
    var summary: String,
    var start: Date?,
    var end: Date?,
    var status: String,
    var completed: Int,
    var priority: Int,
    var location: String,
    var url: String,
    var categories: String,
    var path: String,
    var group: Group
) {
    var lastUpdated: Long = -1
    val alarms: MutableList<Alarm> = mutableListOf()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Todo

        if (uid != other.uid) return false
        if (summary != other.summary) return false
        if (created != other.created) return false
        if (location != other.location) return false
        if (categories != other.categories) return false
        if (timestamp != other.timestamp) return false
        if (start != other.start) return false
        if (end != other.end) return false
        if (status != other.status) return false
        if (completed != other.completed) return false
        if (priority != other.priority) return false
        if (url != other.url) return false
        if (path != other.path) return false
        if (group != other.group) return false

        return true
    }

    override fun hashCode(): Int {
        var result = uid.hashCode()
        result = 31 * result + summary.hashCode()
        result = 31 * result + created.hashCode()
        result = 31 * result + location.hashCode()
        result = 31 * result + categories.hashCode()
        result = 31 * result + timestamp.hashCode()
        result = 31 * result + start.hashCode()
        result = 31 * result + end.hashCode()
        result = 31 * result + status.hashCode()
        result = 31 * result + completed.hashCode()
        result = 31 * result + priority.hashCode()
        result = 31 * result + url.hashCode()
        result = 31 * result + path.hashCode()
        result = 31 * result + group.hashCode()
        return result
    }
}