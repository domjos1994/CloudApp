/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model

import kotlinx.serialization.Serializable

@Serializable
data class Status(
    val installed: Boolean,
    val maintenance: Boolean,
    val needsDbUpgrade: Boolean,
    val version: String,
    val versionstring: String,
    val edition: String,
    val productname: String,
    val extendedSupport: Boolean? = false
)