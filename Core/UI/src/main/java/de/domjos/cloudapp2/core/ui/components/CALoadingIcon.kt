/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import de.domjos.cloudapp2.core.ui.effects.caTurnAround

@Composable
fun CALoadingIcon(
    color: Color
) {
    Icon(
        imageVector = Icons.Default.Refresh,
        contentDescription = "Reload",
        modifier = Modifier.caTurnAround(),
        tint = color
    )
}