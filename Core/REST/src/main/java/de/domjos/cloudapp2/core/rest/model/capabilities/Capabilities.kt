/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

@file:Suppress("PropertyName")

package de.domjos.cloudapp2.core.rest.model.capabilities

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import lombok.Generated

@Serializable
data class Data(val version: Version, val capabilities: Capabilities)

@Serializable
data class Capabilities(val notifications: Notifications?, val calendar: Calendar?, val notes: Notes?, val bookmarks: Bookmarks?, val spreed: Spreed?, val theming: Theming)

@Serializable
data class Version(val major: Int, val minor: Int, val micro: Int, val string: String, val edition: String, val extendedSupport: Boolean)

@Serializable
data class Notifications(val `ocs-endpoints`: Array<String>, val push: Array<String>, val `admin-notifications`: Array<String>?) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Notifications

        if (!`ocs-endpoints`.contentEquals(other.`ocs-endpoints`)) return false
        if (!push.contentEquals(other.push)) return false
        if (!`admin-notifications`.contentEquals(other.`admin-notifications`)) return false

        return true
    }

    @Generated
    override fun hashCode(): Int {
        var result = `ocs-endpoints`.contentHashCode()
        result = 31 * result + push.contentHashCode()
        result = 31 * result + `admin-notifications`.contentHashCode()
        return result
    }

}

@Serializable
data class Spreed(val version: String? = null, val features: Array<String>) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Spreed

        return features.contentEquals(other.features)
    }

    @Generated
    override fun hashCode(): Int {
        return features.contentHashCode()
    }
}

@Serializable
data class Notes(val api_version: Array<String>?, val version: String?) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Notes

        if (!api_version.contentEquals(other.api_version)) return false
        if (version != other.version) return false

        return true
    }

    @Generated
    override fun hashCode(): Int {
        var result = api_version?.contentHashCode() ?: 0
        result = 31 * result + version.hashCode()
        return result
    }
}

@Serializable
data class Theming(
    val name: String,
    var url: String,
    val slogan: String,
    val color: String,
    val `color-text`: String,
    val `color-element`: String,
    val `color-element-bright`: String,
    val `color-element-dark`: String,
    val logo: String,
    val background: String
)

@Serializable
data class Calendar(
    val webUi: Boolean? = true
)

@Serializable
data class Bookmarks(
    @SerialName("javascript-bookmarks")
    val javascriptBookmarks: Boolean? = true,
    @SerialName("hash-functions")
    val hashFunctions: Array<String>? = arrayOf()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Bookmarks

        if (javascriptBookmarks != other.javascriptBookmarks) return false
        if (!hashFunctions.contentEquals(other.hashFunctions)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = javascriptBookmarks.hashCode()
        result = 31 * result + (hashFunctions?.contentHashCode() ?: 0)
        return result
    }
}
