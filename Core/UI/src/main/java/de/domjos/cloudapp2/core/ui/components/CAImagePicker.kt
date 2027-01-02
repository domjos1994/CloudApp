/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.extensions.convertImageToByte
import de.domjos.cloudapp2.core.ui.extensions.getFileNameFromUri
import de.domjos.cloudapp2.core.ui.helper.ImageHelper
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun CAImagePicker(
    initial: ByteArray?,
    label: String,
    drawableId: Int,
    colorForeground: Color,
    readonly: Boolean = false,
    onChange: (ByteArray?, String, String) -> Unit) {

    Row {
        Column {
            var img by remember { mutableStateOf(initial) }
            val context = LocalContext.current
            val contract = ActivityResultContracts.GetContent()
            val launcher =
                rememberLauncherForActivityResult(contract) { uri: Uri? ->
                    if(uri != null) {
                        val fileName = context.getFileNameFromUri(uri)
                        val data = context.convertImageToByte(uri)

                        if(fileName != null) {
                            img = data
                            onChange(img, fileName, uri.path ?: "")
                        }
                    } else {
                        onChange(null, "", "")
                    }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    if(img != null) {
                        val data = ImageHelper.convertImageByteArrayToBitmap(img!!)
                        if(data != null) {
                            Image(
                                bitmap = data.asImageBitmap(),
                                contentDescription = label,
                                colorFilter = ColorFilter.tint(colorForeground)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = drawableId),
                                contentDescription = label,
                                colorFilter = ColorFilter.tint(colorForeground)
                            )
                        }
                    } else {
                        Image(
                            painterResource(id = drawableId),
                            contentDescription = label,
                            colorFilter = ColorFilter.tint(colorForeground)
                        )
                    }
                }
            }

            if(!readonly) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        IconButton(onClick = { launcher.launch("image/*") }) {
                            Icon(Icons.Filled.Add, "Gallery", tint = colorForeground)
                        }
                    }
                }
            }
        }
    }
}

@Composable
@Preview
private fun CAImagePickerPreview() {
    CloudAppTheme {
        CAImagePicker(null, "Test", R.drawable.baseline_image_24, Color.White) { _, _, _ -> }
    }
}