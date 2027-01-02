/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.extensions

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.toColorInt

fun String.toColor(): Color {
    return try {
        Color(this.toColorInt())
    } catch (_: Exception) { Color.Transparent }
}

fun Color.toColorString(): String {
    return String.format("#%08X", this.toArgb())
}

fun String.isColorValid(): Boolean {
    return this.toColor() != Color.Transparent
}