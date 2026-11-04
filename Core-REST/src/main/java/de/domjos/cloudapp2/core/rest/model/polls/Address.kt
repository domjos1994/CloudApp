/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.polls

import de.domjos.cloudapp2.core.rest.model.ocs.Meta
import kotlinx.serialization.Serializable
import lombok.Generated

@Generated
@Serializable
data class OCSAddressesResponse(
    var ocs: AddressesResponse
)

@Generated
@Serializable
data class AddressesResponse(
    var meta: Meta? = null,
    var data: AddressesData
)

@Generated
@Serializable
data class AddressesData(val data: Addresses)

@Generated
@Serializable
data class Addresses(val addresses: Array<Address>) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Addresses

        return addresses.contentEquals(other.addresses)
    }

    override fun hashCode(): Int {
        return addresses.contentHashCode()
    }
}

@Generated
@Serializable
data class Address(val displayName: String, val emailAddress: String, val combined: String)