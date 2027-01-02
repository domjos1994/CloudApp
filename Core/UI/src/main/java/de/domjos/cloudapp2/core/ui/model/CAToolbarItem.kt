/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.model

import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector

data class CAToolbarItem(
    val name: String,
    val icon: ImageVector? = null,
    val painter: Painter? = null,
    val action: (CAListItem?) -> Boolean,
    var trailing: Boolean = true,
    val default: Boolean = false,
    val enabled: Boolean = true
)
