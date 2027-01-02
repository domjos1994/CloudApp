/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.model

data class CAListViewConfig(
    val detailsOnClick: Boolean = true,
    val detailsOnLongClick: Boolean = false,
    val defaultActionOnClick: Boolean = false,
    val defaultActionOnLongClick: Boolean = true,
    val customFilter: Boolean = false
)
