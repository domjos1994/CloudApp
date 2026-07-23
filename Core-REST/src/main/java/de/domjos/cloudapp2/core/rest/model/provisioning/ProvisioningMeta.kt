/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.provisioning

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProvisioningMeta(
    val status: String,
    @SerialName("statuscode")
    val statusCode: Int,
    val message: String,
    @SerialName("totalitems")
    val totalItems: String = "",
    @SerialName("itemsperpage")
    val itemsPerPage: String = ""
)
