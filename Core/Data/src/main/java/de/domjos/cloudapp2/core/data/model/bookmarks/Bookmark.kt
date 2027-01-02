/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.model.bookmarks

data class Bookmark(
    var id: Long = 0L,
    var title: String = "",
    val url: String,
    val description: String = "",
    val tags: String = "",
    val target: String = "",
    val clickCount: Int = 0,
    val available: Boolean = true,
    val content: String = "",
    var restId: Int = 0
) {
    var parent: Folder? = null
}