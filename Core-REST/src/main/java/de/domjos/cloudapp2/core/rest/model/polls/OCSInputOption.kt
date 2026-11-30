/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.polls

import kotlinx.serialization.Serializable

@Serializable
data class InputOption(
    val text: String,
    val timestamp: Long? = 0L,
    val isoDuration: String? = "",
    val duration: Long? = 0L,
    val isoTimestamp: String? = ""
)
