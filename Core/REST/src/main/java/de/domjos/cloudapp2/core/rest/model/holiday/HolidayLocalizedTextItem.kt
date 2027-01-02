/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.holiday

import kotlinx.serialization.Serializable

@Serializable
data class HolidayLocalizedTextItem(
    val language: String? = "",
    val text: String? = ""
)