/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.viewer

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.io.File
import androidx.compose.ui.platform.LocalResources

@Composable
fun readRaw(id: Int): String {
    val context = LocalContext.current
    val file = LocalResources.current.openRawResource(id)
    val outputDir = context.cacheDir // context being the Activity pointer
    val outputFile = File.createTempFile("prefix", ".extension", outputDir)
    outputFile.writeBytes(file.readBytes())
    return outputFile.absolutePath
}