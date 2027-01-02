/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.model

import kotlinx.serialization.Serializable
import kotlin.time.Duration

@Serializable
data class Alarm(
    val type: AlarmType,
    val description: String,
    val timestamp: Long? = 0L,
    val duration: Duration? = null
) {



}
