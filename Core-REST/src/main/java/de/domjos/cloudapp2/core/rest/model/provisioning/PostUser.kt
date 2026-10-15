/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.provisioning

import kotlinx.serialization.Serializable

@Serializable
data class PostUser(
    val userid: String,
    val password: String = "",
    val displayName: String? = null,
    val email: String = "",
    val groups: Array<String> = arrayOf(),
    val subadmin: Array<String> = arrayOf(),
    val quota: String = "",
    val language: String = ""
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as PostUser

        if (userid != other.userid) return false
        if (password != other.password) return false
        if (displayName != other.displayName) return false
        if (email != other.email) return false
        if (!groups.contentEquals(other.groups)) return false
        if (!subadmin.contentEquals(other.subadmin)) return false
        if (quota != other.quota) return false
        if (language != other.language) return false

        return true
    }

    override fun hashCode(): Int {
        var result = userid.hashCode()
        result = 31 * result + password.hashCode()
        result = 31 * result + displayName.hashCode()
        result = 31 * result + email.hashCode()
        result = 31 * result + groups.contentHashCode()
        result = 31 * result + subadmin.contentHashCode()
        result = 31 * result + quota.hashCode()
        result = 31 * result + language.hashCode()
        return result
    }
}
