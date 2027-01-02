/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.holiday

data class PublicHolidayItem(
    val id: String,
    val startDate: String,
    val endDate: String,
    val type: String,
    val name: Array<HolidayLocalizedTextItem>,
    val regionalScope: String,
    val temporalScope: String,
    val nationWide: Boolean,
    val subDivision: Array<HolidayLocalizedItem>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as PublicHolidayItem

        if (nationWide != other.nationWide) return false
        if (id != other.id) return false
        if (startDate != other.startDate) return false
        if (endDate != other.endDate) return false
        if (type != other.type) return false
        if (!name.contentEquals(other.name)) return false
        if (regionalScope != other.regionalScope) return false
        if (temporalScope != other.temporalScope) return false
        if (!subDivision.contentEquals(other.subDivision)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = nationWide.hashCode()
        result = 31 * result + id.hashCode()
        result = 31 * result + startDate.hashCode()
        result = 31 * result + endDate.hashCode()
        result = 31 * result + type.hashCode()
        result = 31 * result + name.contentHashCode()
        result = 31 * result + regionalScope.hashCode()
        result = 31 * result + temporalScope.hashCode()
        result = 31 * result + subDivision.contentHashCode()
        return result
    }
}
