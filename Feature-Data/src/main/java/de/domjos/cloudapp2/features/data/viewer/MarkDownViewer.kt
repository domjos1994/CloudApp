/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.viewer

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.features.data.R
import java.io.File
import java.io.FileInputStream

@Composable
fun MarkDownViewer(path: String, colorForeground: Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(5.dp),
        horizontalArrangement = Arrangement.Center) {
        val result = try {
            val file = File(path)
            val fis = FileInputStream(file)
            var result = ""
            var current: Char
            while (fis.available() > 0) {
                current = fis.read().toChar()
                result += current.toString()
            }
            fis.close()
            result
        } catch (_: Exception) {
            stringResource(de.domjos.cloudapp2.core.ui.R.string.data_viewer_not_supported)
        }
        Markdown(result, colors = markdownColor(text = colorForeground))
    }
}

@Preview(showBackground = true)
@Composable
private fun MarkDownViewerPreview() {
    CloudAppTheme {
        MarkDownViewer(readRaw(R.raw.test_md), Color.Blue)
    }
}

@Preview(showBackground = true, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun MarkDownViewerPreviewDark() {
    CloudAppTheme {
        MarkDownViewer(readRaw(R.raw.test_md), Color.Blue)
    }
}