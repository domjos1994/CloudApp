/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.viewer

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.features.data.R
import java.io.File

@Composable
fun ImageViewer(path: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(5.dp),
        horizontalArrangement = Arrangement.Center) {

        var imageValid = true
        val image = File(path)
        if(image.exists()) {
            val bytes = image.readBytes()
            var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if(bitmap != null) {
                bitmap = bitmap.scale(bitmap.width, bitmap.height)
                Image(bitmap.asImageBitmap(), path)
            } else {
                imageValid = false
            }
        } else {
            imageValid = false
        }

        if(!imageValid) {
            Image(
                painterResource(R.drawable.no_image),
                path,
                colorFilter = ColorFilter.tint(color = MaterialTheme.colorScheme.onPrimary)
            )
        }
    }
}

@Preview
@Composable
private fun ImageViewerPreview() {
    CloudAppTheme {
        ImageViewer(readRaw(R.raw.test_jpg))
    }
}

@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun ImageViewerPreviewDark() {
    CloudAppTheme {
        ImageViewer(readRaw(R.raw.test_jpg))
    }
}

@Preview
@Composable
private fun ImageViewerErrorPreview() {
    CloudAppTheme {
        ImageViewer("")
    }
}

@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun ImageViewerErrorPreviewDark() {
    CloudAppTheme {
        ImageViewer("")
    }
}