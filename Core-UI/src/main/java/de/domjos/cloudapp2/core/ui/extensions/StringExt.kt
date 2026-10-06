/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.extensions

import android.graphics.BitmapFactory
import android.util.Patterns
import androidx.compose.foundation.Image
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import java.io.File

@Composable
fun String.ReadFile(colorForeground: Color, description: String, painter: Painter) {
    val file = File(this)
    if (file.exists()) {
        var imgBmp: ImageBitmap? = null
        try {
            val bytes = this.readPath()
            if(bytes != null) {
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                imgBmp = bmp.asImageBitmap()
            }
        } catch (_: Exception) {
            Icon(
                painter = painter,
                contentDescription = description,
                tint = colorForeground
            )
        }
        if (imgBmp != null) {
            Image(
                bitmap = imgBmp,
                contentDescription = description
            )
        }
    } else {
        Icon(
            painter = painter,
            contentDescription = description,
            tint = colorForeground
        )
    }
}

fun String.readPath(): ByteArray? {
    val file = File(this)
    if(file.exists()) {
        val stream = file.inputStream()
        val byteArray = stream.readBytes()
        stream.close()
        return byteArray
    }
    return null
}



fun String?.isValidWebUrl(): Boolean {
    if (this.isNullOrBlank()) return false

    val trimmed = this.trim()

    // 1. Syntaktische Prüfung über Android Patterns
    val matchesPattern = Patterns.WEB_URL.matcher(trimmed).matches()

    // 2. Absichern, dass es wirklich mit http:// oder https:// beginnt
    val hasValidScheme = trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)

    return matchesPattern && hasValidScheme
}