/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav.model.cal

import de.domjos.cloudapp2.core.dav.model.Alarm
import java.util.Date

data class CalendarEventModel(
    var uid: String,
    var sequence: Int,
    var name: String,
    var description: String,
    var location: String,
    var categories: String,
    var confirmation: String,
    var color: String,
    var from: Date,
    var to: Date,
    var recurrence: String,
    var recurrenceId: Date?,
    var lastUpdated: Long,
    var path: String,
    var calendar: String
) {
    var attachmentPath: String? = null
    var attachmentPathLocal: String? = null
    var attachmentData: ByteArray? = null
    var exclusions: List<Date> = listOf()
    var wholeDay: Boolean = false
    val alarms: MutableList<Alarm> = mutableListOf()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as CalendarEventModel

        if (uid != other.uid) return false
        if (name != other.name) return false
        if (description != other.description) return false
        if (location != other.location) return false
        if (categories != other.categories) return false
        if (confirmation != other.confirmation) return false
        if (color != other.color) return false
        if (from != other.from) return false
        if (to != other.to) return false
        if (recurrence != other.recurrence) return false
        if (path != other.path) return false
        if (calendar != other.calendar) return false
        if (attachmentPath != other.attachmentPath) return false
        if (!attachmentData.contentEquals(other.attachmentData)) return false
        if(exclusions != other.exclusions) return false
        if(sequence != other.sequence) return false
        if(recurrenceId != other.recurrenceId) return false
        if(alarms != other.alarms) return false

        return true
    }

    override fun hashCode(): Int {
        var result = uid.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + description.hashCode()
        result = 31 * result + location.hashCode()
        result = 31 * result + categories.hashCode()
        result = 31 * result + attachmentData.contentHashCode()
        result = 31 * result + attachmentPath.hashCode()
        result = 31 * result + confirmation.hashCode()
        result = 31 * result + color.hashCode()
        result = 31 * result + from.hashCode()
        result = 31 * result + to.hashCode()
        result = 31 * result + recurrence.hashCode()
        result = 31 * result + path.hashCode()
        result = 31 * result + calendar.hashCode()
        result = 31 * result + exclusions.hashCode()
        result = 31 * result + sequence.hashCode()
        result = 31 * result + recurrenceId.hashCode()
        result = 31 * result + alarms.hashCode()
        return result
    }
}