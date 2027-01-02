/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

@file:Suppress("EnumEntryName")

package de.domjos.cloudapp2.core.dav.model.car

data class Address(
    val locality: String,
    val postalCode: String,
    val street: String,
    val region: String = "",
    val country: String = "",
    val extended: String = "",
    val postBox: String = ""
) {
    var addressTypes: MutableList<AddressType> = mutableListOf()
}


enum class AddressType {
    domestic,
    international,
    postal,
    parcel,
    home,
    work
}