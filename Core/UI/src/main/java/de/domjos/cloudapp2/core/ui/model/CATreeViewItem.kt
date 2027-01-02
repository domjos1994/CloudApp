/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.model

data class CATreeViewItem(
    val id: Long,
    val title: String,
    val file: Boolean = false,
    val count: Int = 0
)
