/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.holiday

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HolidayLocalizedItem(
    val code: String? = "",
    @SerialName("isoCode")
    val isoCode: String? = "",
    val shortName: String? = "",
    val category: Array<HolidayLocalizedTextItem> = arrayOf(),
    val name: Array<HolidayLocalizedTextItem> = arrayOf(),
    val officialLanguages: Array<String> = arrayOf()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as HolidayLocalizedItem

        if(code != other.code) return false
        if (isoCode != other.isoCode) return false
        if(shortName != other.shortName) return false
        if(!category.contentEquals(other.category)) return false
        if (!name.contentEquals(other.name)) return false
        if (!officialLanguages.contentEquals(other.officialLanguages)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = isoCode.hashCode()
        result = 31 * result + code.hashCode()
        result = 31 * result + shortName.hashCode()
        result = 31 * result + category.contentHashCode()
        result = 31 * result + name.contentHashCode()
        result = 31 * result + officialLanguages.contentHashCode()
        return result
    }

}