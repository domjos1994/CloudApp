/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar.model

import kotlinx.serialization.Serializable

@Serializable
data class Recurrence(
    val type: RecurrenceType,
    val interval: Int? = null,
    val count: Int? = null,
    val until: Long? = null,
    val byMonth: List<Int>? = null,
    val byDay: List<String>? = null,
    val bySetPos: List<Int>? = null,
    val byMonthDay: List<Int>? = null
)
