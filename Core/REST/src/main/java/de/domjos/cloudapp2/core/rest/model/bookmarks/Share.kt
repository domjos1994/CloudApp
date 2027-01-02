/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.bookmarks

import kotlinx.serialization.Serializable

@Serializable
data class Share(
    var participant: String,
    var type: Int,
    var canWrite: Boolean,
    var canShare: Boolean
) {
    var id: Int = 0
    var folderId: Int = 0
}
