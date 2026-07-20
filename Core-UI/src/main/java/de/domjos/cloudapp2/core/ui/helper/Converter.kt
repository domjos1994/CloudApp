/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

@file:Suppress("unused")

package de.domjos.cloudapp2.core.ui.helper

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color as Color
import androidx.core.graphics.toColorInt

fun stringToColor(color: String): Color {
    return Color(color.toColorInt())
}

fun colorToString(color: Color): String {
    return String.format("#%08X", color.toArgb())
}