/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.bookmarks

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import lombok.Generated

@Suppress("unused")
@Serializable
data class Bookmark(
    var url: String,
    var title: String,
    var description: String = "",
    var tags: Array<String> = arrayOf(),
    var folders: Array<Int> = arrayOf()
) {
    var id: Int = 0
    val target: String = ""
    val added: Int = 0
    val userId: String = ""

    @SerialName("clickcount")
    var clickCount: Int = 0
    val available: Boolean = false
    val htmlContent: String = ""
    val textContent: String = ""
    val archivedFile: Int = -1

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Bookmark

        if (url != other.url) return false
        if (title != other.title) return false
        if (description != other.description) return false
        if (!tags.contentEquals(other.tags)) return false
        if (!folders.contentEquals(other.folders)) return false

        return true
    }

    @Generated
    override fun hashCode(): Int {
        var result = url.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + description.hashCode()
        result = 31 * result + tags.contentHashCode()
        result = 31 * result + folders.contentHashCode()
        return result
    }
}
