/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav.model.car

data class PhoneNumber(val number: String) {
    var phoneNumberTypes: MutableList<PhoneNumberType> = mutableListOf()
}


enum class PhoneNumberType {
    PREF,
    WORK,
    HOME,
    VOICE,
    FAX,
    MSG,
    CELL
}