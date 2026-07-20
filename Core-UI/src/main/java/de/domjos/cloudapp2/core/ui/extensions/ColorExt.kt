/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

@file:Suppress("unused")

package de.domjos.cloudapp2.core.ui.extensions

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.toColorInt

fun fromString(color: String): Color {
    return Color(color.toColorInt())
}

fun Color.toColorString(): String {
    return String.format("#%08X", this.toArgb())
}