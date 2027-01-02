/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.export.model

import kotlinx.serialization.Serializable

@Serializable
data class SerializedBookmarkItems(
    val bookmarks: Array<SerializedBookmark>,
    val shares: Array<SerializedShare>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as SerializedBookmarkItems

        if (!bookmarks.contentEquals(other.bookmarks)) return false
        if (!shares.contentEquals(other.shares)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = bookmarks.contentHashCode()
        result = 31 * result + shares.contentHashCode()
        return result
    }
}

@Serializable
data class SerializedBookmark(
    val name: String,
    val url: String,
    val category: String,
    val path: String
)

@Serializable
data class SerializedShare(
    val name: String,
    val type: String,
    val path: String
)