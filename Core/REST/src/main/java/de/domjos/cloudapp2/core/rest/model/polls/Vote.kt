/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.polls

import kotlinx.serialization.Serializable

@Serializable
data class Vote(
    var optionId: Int,
    var setTo: String
)


@Serializable
data class VoteStat(
    val no: Int? = 0,
    val yes: Int? = 0,
    val maybe: Int? = 0,
    val count: Int? = 0,
    val currentUser: String? = ""
)