/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.provisioning

import kotlinx.serialization.Serializable

@Serializable
data class PutUser(
    val email: String = "",
    val password: String = "",
    val displayName: String? = null,
    val quota: Int = -1,
    val phone: String = "",
    val address: String = "",
    val website: String = "",
    val twitter: String = "",
    val fediverse: String = "",
    val organisation: String = "",
    val role: String = "",
    val headline: String = "",
    val biography: String = ""
)
