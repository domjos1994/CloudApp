/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.polls

import de.domjos.cloudapp2.core.rest.model.ocs.Meta
import kotlinx.serialization.Serializable
import lombok.Generated

@Serializable
data class OCSOptionsResponse(
    var ocs: OptionsResponse
)

@Serializable
data class OptionsResponse(
    var meta: Meta? = null,
    var data: OptionData
)

@Serializable
open class Option {}

@Serializable
class TextOption : Option() {
    var pollOptionText: String = ""
}

@Serializable
class DateOption : Option() {
    var timestamp: Long = 0L
    var duration: Int = 0
}


@Serializable
data class OptionData(val options: Array<Option>) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as OptionData

        if (!options.contentEquals(other.options)) return false

        return true
    }

    @Generated
    override fun hashCode(): Int {
        return options.contentHashCode()
    }
}