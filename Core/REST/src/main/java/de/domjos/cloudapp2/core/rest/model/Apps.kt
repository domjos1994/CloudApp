/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model

import de.domjos.cloudapp2.core.rest.model.ocs.Meta
import kotlinx.serialization.Serializable

@Serializable
data class Apps(val ocs: OCS)

@Serializable
data class OCS(val meta: Meta, val data: Data)

@Serializable
data class Data(val apps: Array<String>) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Data

        return apps.contentEquals(other.apps)
    }

    override fun hashCode(): Int {
        return apps.contentHashCode()
    }
}