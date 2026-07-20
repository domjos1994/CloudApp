/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav.model.car

import java.util.Date

data class Person(
    var uid: String = "",
    var prefix: String = "",
    var firstName: String,
    var lastName: String = "",
    var suffix: String = "",
    var additional: String = "",
    var birthDate: Date? = null,
    var photo: ByteArray? = null,
    var path: String? = "",
    var addressBook: String? = ""
) {
    var addresses: MutableList<Address> = mutableListOf()
    var phoneNumbers: MutableList<PhoneNumber> = mutableListOf()
    var emailAddresses: MutableList<EmailAddress> = mutableListOf()
    var categories: MutableList<String> = mutableListOf()
    var organisations: MutableList<String> = mutableListOf()
    var lastUpdated: Long = -1L

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Person

        if (uid != other.uid) return false
        if (prefix != other.prefix) return false
        if (firstName != other.firstName) return false
        if (lastName != other.lastName) return false
        if (suffix != other.suffix) return false
        if (birthDate != other.birthDate) return false
        if (!photo.contentEquals(other.photo)) return false
        if(path != other.path) return false
        if(addressBook != other.addressBook) return false
        if (addresses != other.addresses) return false
        if (phoneNumbers != other.phoneNumbers) return false
        if (emailAddresses != other.emailAddresses) return false
        if (categories != other.categories) return false
        if (organisations != other.organisations) return false

        return true
    }

    override fun hashCode(): Int {
        var result = uid.hashCode()
        result = 31 * result + prefix.hashCode()
        result = 31 * result + firstName.hashCode()
        result = 31 * result + lastName.hashCode()
        result = 31 * result + suffix.hashCode()
        result = 31 * result + (birthDate?.hashCode() ?: 0)
        result = 31 * result + (photo?.contentHashCode() ?: 0)
        result = 31 * result + path.hashCode()
        result = 31 * result + addressBook.hashCode()
        result = 31 * result + addresses.hashCode()
        result = 31 * result + phoneNumbers.hashCode()
        result = 31 * result + emailAddresses.hashCode()
        result = 31 * result + categories.hashCode()
        result = 31 * result + organisations.hashCode()
        return result
    }
}