/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.export.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
data class SerializedDataItems(
    val items: Array<SerializedData>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as SerializedDataItems

        return items.contentEquals(other.items)
    }

    override fun hashCode(): Int {
        return items.contentHashCode()
    }
}

@Serializable
@OptIn(ExperimentalSerializationApi::class)
data class SerializedData(
    val name: String,
    val directory: Boolean,
    val exists: Boolean,
    val type: String,
    val share: Share,
    val path: String
)

@Serializable
@OptIn(ExperimentalSerializationApi::class)
data class Share(
    val shareWithMe: String,
    val shareByMe: String
)