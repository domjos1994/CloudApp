/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.provisioning

import kotlinx.serialization.Serializable

@Serializable
data class ProvisioningOCS<T: Any>(
    val ocs: OCS<T>
)

@Serializable
data class OCS<T: Any>(
    val meta: ProvisioningMeta,
    val data: T? = null
)


@Serializable
data class ProvisioningStringListOCS(
    val ocs: OCS<List<String>>
)

@Serializable
data class ProvisioningGroupsOCS(
    val ocs: OCS<Groups>
)

@Serializable
data class ProvisioningIDOCS(
    val ocs: OCS<ID>
)

@Serializable
data class Groups(val groups: List<String>)

@Serializable
data class ID(val id: String)