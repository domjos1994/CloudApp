/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.export.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
data class SerializedContacts(
    val items: Array<SerializedContact>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as SerializedContacts

        return items.contentEquals(other.items)
    }

    override fun hashCode(): Int {
        return items.contentHashCode()
    }
}

@Serializable
@OptIn(ExperimentalSerializationApi::class)
data class SerializedContact(
    val id: Long,
    val prefix: String,
    val suffix: String,
    val givenName: String,
    val familyName: String,
    val organization: String,
    val additional: String,
    val birthDay: String,
    val categories: String,
    val addressBook: String,
    val addresses: List<SerializedAddress>,
    val emailAddresses: List<SerializedEmailAddress>,
    val phoneNumbers: List<SerializedPhoneNumber>
)

@Serializable
@OptIn(ExperimentalSerializationApi::class)
data class SerializedAddress(
    val street: String,
    val postalCode: String,
    val locality: String,
    val country: String,
    val additional: String,
    val types: List<String>
)

@Serializable
@OptIn(ExperimentalSerializationApi::class)
data class SerializedEmailAddress(
    val value: String
)

@Serializable
@OptIn(ExperimentalSerializationApi::class)
data class SerializedPhoneNumber(
    val value: String,
    val types: List<String>
)