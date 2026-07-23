/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.provisioning

import kotlinx.serialization.Serializable

@Serializable
data class UsersResponse(
    val users: Array<String>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as UsersResponse

        if (!users.contentEquals(other.users)) return false

        return true
    }

    override fun hashCode(): Int {
        return users.contentHashCode()
    }
}
