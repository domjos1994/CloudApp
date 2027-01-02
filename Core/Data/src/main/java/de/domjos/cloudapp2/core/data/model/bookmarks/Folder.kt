/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.model.bookmarks

data class Folder(
    var id: Long = 0L,
    var title: String,
    var restId: Int = 0
) {
    var parent: Folder? = null
    val children = mutableListOf<Folder>()
    val bookmarks = mutableListOf<Bookmark>()
}
