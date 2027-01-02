/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.provisioning

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserResponse(
    val id: String = "",
    val enabled: Boolean = false,
    val email: String = "",
    val displayname: String = "",
    val manager: String = "",
    val subadmin: Array<String> = arrayOf(),
    val backend: String = "",
    val lastLogin: Long = 0L,
    val storageLocation: String = "",
    val phone: String = "",
    val address: String = "",
    val website: String = "",
    val twitter: String = "",
    val fediverse: String = "",
    val organisation: String = "",
    val role: String = "",
    val headline: String = "",
    val biography: String = "",
    @SerialName("profile_enabled")
    val profileEnabled: Int = 1,
    val groups: Array<String> = arrayOf(),
    val language: String = "",
    val locale: String = ""
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as UserResponse

        if (enabled != other.enabled) return false
        if (lastLogin != other.lastLogin) return false
        if (profileEnabled != other.profileEnabled) return false
        if (id != other.id) return false
        if (email != other.email) return false
        if (displayname != other.displayname) return false
        if (manager != other.manager) return false
        if (!subadmin.contentEquals(other.subadmin)) return false
        if (backend != other.backend) return false
        if (storageLocation != other.storageLocation) return false
        if (phone != other.phone) return false
        if (address != other.address) return false
        if (website != other.website) return false
        if (twitter != other.twitter) return false
        if (fediverse != other.fediverse) return false
        if (organisation != other.organisation) return false
        if (role != other.role) return false
        if (headline != other.headline) return false
        if (biography != other.biography) return false
        if (!groups.contentEquals(other.groups)) return false
        if (language != other.language) return false
        if (locale != other.locale) return false

        return true
    }

    override fun hashCode(): Int {
        var result = enabled.hashCode()
        result = 31 * result + lastLogin.hashCode()
        result = 31 * result + profileEnabled
        result = 31 * result + id.hashCode()
        result = 31 * result + email.hashCode()
        result = 31 * result + displayname.hashCode()
        result = 31 * result + manager.hashCode()
        result = 31 * result + subadmin.contentHashCode()
        result = 31 * result + backend.hashCode()
        result = 31 * result + storageLocation.hashCode()
        result = 31 * result + phone.hashCode()
        result = 31 * result + address.hashCode()
        result = 31 * result + website.hashCode()
        result = 31 * result + twitter.hashCode()
        result = 31 * result + fediverse.hashCode()
        result = 31 * result + organisation.hashCode()
        result = 31 * result + role.hashCode()
        result = 31 * result + headline.hashCode()
        result = 31 * result + biography.hashCode()
        result = 31 * result + groups.contentHashCode()
        result = 31 * result + language.hashCode()
        result = 31 * result + locale.hashCode()
        return result
    }
}
