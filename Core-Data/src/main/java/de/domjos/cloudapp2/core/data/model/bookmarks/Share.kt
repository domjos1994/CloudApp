/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.model.bookmarks

data class Share(
    var id: Int,
    val type: Int,
    val shareId: String,
    val canWrite: Boolean,
    var canShare: Boolean
)
