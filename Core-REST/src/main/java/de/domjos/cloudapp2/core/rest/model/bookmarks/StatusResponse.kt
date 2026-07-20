/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.bookmarks

import kotlinx.serialization.Serializable

@Serializable
data class StatusResponse<T>(
    val status: String,
    val data: T
)

@Serializable
data class StatusOptionalResponse<T>(
    val status: String,
    val data: T?
)

@Serializable
data class StatusSingleResponse<T>(
    val status: String,
    val item: T
)

@Serializable
data class StatusOptionalSingleResponse<T>(
    val status: String,
    val item: T?
)
