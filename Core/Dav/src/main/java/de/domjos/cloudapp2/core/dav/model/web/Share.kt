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
    var path: String,
    var item_type: String,
    var file_target: String,
    var note: String,
    var password: String? = null,
    var expiration: String? = null,
    var url: String = ""
) {

    fun canShare(): Boolean {
        return (this.permissions - 16) >= 0
    }

    fun canDelete(): Boolean {
        return (this.permissions - (if(this.canShare()) 16 else 0) - 8) >= 0
    }

    fun canCreate(): Boolean {
        return (this.permissions - (if(this.canShare()) 16 else 0) - (if(this.canDelete()) 8 else 0) - 4) >= 0
    }

    fun canUpdate(): Boolean {
        return (this.permissions - (if(this.canShare()) 16 else 0) - (if(this.canDelete()) 8 else 0) - (if(this.canCreate()) 4 else 0) - 2) >= 0
    }

    fun canRead(): Boolean {
        return (this.permissions - (if(this.canShare()) 16 else 0) - (if(this.canDelete()) 8 else 0) - (if(this.canCreate()) 4 else 0) - (if(this.canUpdate()) 2 else 0) - 1) >= 0
    }



    override fun toString(): String {
        return file_target
    }
}