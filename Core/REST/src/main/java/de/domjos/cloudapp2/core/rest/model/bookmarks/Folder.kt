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
data class Folder(
    var title: String,
    @SerialName("parent_folder")
    var parentFolder: Int = -1
) {
    var id: Int = 0
    val userId: String = ""
    val userDisplayName: String = ""
    var children: Array<Folder> = arrayOf()
}


@Serializable
data class Order(var type: String, var id: Int) {
    //var children: Array<Order> = arrayOf()
}

@Serializable
data class Orders(val data: Array<Order>) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Orders

        return data.contentEquals(other.data)
    }

    @Generated
    override fun hashCode(): Int {
        return data.contentHashCode()
    }
}

@Serializable
data class Content(var type: String, var id: Int, var title: String, var userId: String, var url: String? = null) {
    //var children: Array<Content> = arrayOf()
}