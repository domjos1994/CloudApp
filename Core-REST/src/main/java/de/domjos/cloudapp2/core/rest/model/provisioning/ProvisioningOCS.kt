/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.provisioning

import kotlinx.serialization.Serializable

@Serializable
data class ProvisioningOCS<T>(
    val ocs: OCS<T>
)

@Serializable
data class OCS<T>(
    val meta: ProvisioningMeta,
    val data: T
)
