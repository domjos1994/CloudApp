/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.autocomplete

import de.domjos.cloudapp2.core.rest.model.ocs.Meta
import de.domjos.cloudapp2.core.rest.requests.AutocompleteRequest
import kotlinx.serialization.Serializable
import lombok.Generated

@Serializable
data class OCS(val meta: Meta, val data: Array<Item>) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as OCS

        if (meta != other.meta) return false
        if (!data.contentEquals(other.data)) return false

        return true
    }

    @Generated
    override fun hashCode(): Int {
        var result = meta.hashCode()
        result = 31 * result + data.contentHashCode()
        return result
    }
}

@Serializable
data class OCSObject(val ocs: OCS)