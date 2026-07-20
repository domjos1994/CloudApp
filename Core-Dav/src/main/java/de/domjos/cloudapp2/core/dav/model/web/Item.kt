/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav.model.web

import java.util.Date

data class Item(var name: String, var directory: Boolean, val type: String, val path: String) {
    var exists: Boolean = false
    var sharedWithMe: Share? = null
    var sharedFromMe: Share? = null

    var lastModified: Date? = null

    var canRead: Boolean = false
    var canCreate: Boolean = false
    var canUpdate: Boolean = false
    var canMove: Boolean = false
    var canDelete: Boolean = false
    var canShare: Boolean = false

    var size: Long = 0L

    override fun hashCode(): Int {
        return super.hashCode()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Item

        if (directory != other.directory) return false
        if (exists != other.exists) return false
        if (canRead != other.canRead) return false
        if (canCreate != other.canCreate) return false
        if (canUpdate != other.canUpdate) return false
        if (canMove != other.canMove) return false
        if (canDelete != other.canDelete) return false
        if (canShare != other.canShare) return false
        if (size != other.size) return false
        if (name != other.name) return false
        if (type != other.type) return false
        if (path != other.path) return false
        if (sharedWithMe != other.sharedWithMe) return false
        if (sharedFromMe != other.sharedFromMe) return false
        if (lastModified != other.lastModified) return false

        return true
    }
}