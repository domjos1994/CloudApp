/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector

data class CAActionItem(
    val name: String,
    val icon: ImageVector? = null,
    val painter: Painter? = null,
    val action: (CAListItem) -> Boolean,
    val color: Color = Color.Transparent,
    val default: Boolean = false,
    val visible: (CAListItem) -> Boolean = {true}
) {
    var isBold: Boolean = false
}

