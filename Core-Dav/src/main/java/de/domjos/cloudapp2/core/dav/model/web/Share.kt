/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav.model.web

@Suppress("PropertyName")
data class Share(
    var id: Long,
    val share_type: Int,
    val share_with: String? = "",
    var uid_owner: String,
    var displayname_owner: String,
    var permissions: Int,
    var can_edit: Boolean,
    var can_delete: Boolean,
    var path: String,
    var item_type: String,
    var file_target: String,
    var note: String,
    var password: String? = null,
    var expiration: String? = null,
    var url: String = ""
) {
    override fun toString(): String {
        return file_target
    }
}