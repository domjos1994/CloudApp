/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.provisioning

data class ProvisioningException(val provisioningMeta: ProvisioningMeta) : Exception(provisioningMeta.message)
