/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.custom

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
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
import de.domjos.cloudapp2.core.ui.helper.ImageHelper
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException

@Composable
fun ImagePicker(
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
                        val fileName = getFileNameFromUri(context, uri)
                        val data = convertImageToByte(uri, context)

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
                        val data = ImageHelper.Companion.convertImageByteArrayToBitmap(img!!)
                        if(data != null) {
                            Image(data.asImageBitmap(), contentDescription = label)
                        } else {
                            Image(painterResource(id = drawableId), contentDescription = label)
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

fun getFileNameFromUri(context: Context, uri: Uri): String? {
    var name: String? = null
    val cursor = context.contentResolver.query(uri, null, null, null, null)
    cursor?.use {
        if (it.moveToFirst()) {
            val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1) {
                name = it.getString(nameIndex)
            }
        }
    }
    return name
}

fun convertImageToByte(uri: Uri?, context: Context): ByteArray? {
    var data: ByteArray? = null
    try {
        val cr: ContentResolver = context.contentResolver
        val inputStream = cr.openInputStream(uri!!)
        val bitmap = BitmapFactory.decodeStream(inputStream)
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
        data = outputStream.toByteArray()
    } catch (e: FileNotFoundException) {
        e.printStackTrace()
    }
    return data
}

@Composable
@Preview
fun ImagePickerPreview() {
    CloudAppTheme {
        ImagePicker(null, "Test", R.drawable.baseline_image_24, Color.White) { _, _, _ -> }
    }
}