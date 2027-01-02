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
data class OCSOptionResponse(
    var ocs: OptionResponse
)

@Serializable
data class OptionsResponse(
    var meta: Meta? = null,
    var data: OptionsData
)

@Serializable
data class OptionResponse(
    var meta: Meta? = null,
    var data: OptionData
)

@Serializable
data class Option(
    val id: Long,
    val pollId: Long,
    val text: String? = "",
    val timestamp: Long? = 0,
    val duration: Long? = 0,
    val isoTimestamp: String? = "",
    val isoDuration: String? = "",
    val deleted: Int? = 0,
    val order: Int,
    val confirmed: Int? = 0,
    val locked: Boolean? = false,
    val hash: String,
    val isOwner: Boolean = false,
    val votes: VoteStat,
    val owner: Owner? = null,
)

@Serializable
data class OptionsData(val options: Array<Option>) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as OptionsData

        return options.contentEquals(other.options)
    }

    @Generated
    override fun hashCode(): Int {
        return options.contentHashCode()
    }
}

@Serializable
data class OptionData(val option: Option, val repetitions: Array<Option>?, val votes: Array<Vote>?, val options: Array<Option>?) {

    @Generated
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as OptionsData

        return option.equals(other.options)
    }

    @Generated
    override fun hashCode(): Int {
        return option.hashCode()
    }
}

@Serializable
data class InputOption(
    val text: String? = "",
    val timestamp: Long? = 0L,
    val isoDuration: String? = "",
    val duration: Long? = 0L,
    val isoTimestamp: String? = ""
)