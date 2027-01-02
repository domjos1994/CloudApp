/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

@file:Suppress("unused")

package de.domjos.cloudapp2.core.ui.extensions

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.CalendarContract.Events
import android.provider.ContactsContract
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException


fun Context.openFileSafely(filePath: String, authority: String) {
    val file = File(filePath)

    if (!file.exists()) {
        println("Error: File not found at path: $filePath")
        return
    }

    try {
        // 1. Get the content URI using the specified authority
        val uri: Uri = FileProvider.getUriForFile(this, authority, file)

        // 2. Determine the MIME type
        // Try getting the MIME type from the ContentResolver first
        var mimeType = contentResolver.getType(uri)

        // If contentResolver returns null, try to infer it from the file extension
        if (mimeType == null) {
            val extension = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
            mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
        }

        // Fallback to a generic type if still null
        if (mimeType == null) {
            mimeType = "*/*"
        }

        // 3. Create the Intent
        val intent = Intent(Intent.ACTION_VIEW)
        intent.setDataAndType(uri, mimeType)

        // Grant read permission to the receiving application
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        // Add FLAG_ACTIVITY_NEW_TASK if the context is not an Activity (e.g., Application context)
        if (this !is android.app.Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        // 4. Check if an app exists to handle the intent and start it
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            // Handle the case where no app can handle this file type
            println("Error: No application found to open file of type: $mimeType")
        }

    } catch (e: IllegalArgumentException) {
        // Catches errors related to missing or incorrect FileProvider configuration
        println("FileProvider Error: Check if the authority '$authority' matches your manifest and file_paths.xml configuration.")
        e.printStackTrace()
    } catch (e: ActivityNotFoundException) {
        // Catches cases where the user device is missing an activity to resolve the Intent
        println("Error: No suitable app found to open the file.")
        e.printStackTrace()
    } catch (e: Exception) {
        println("An unexpected error occurred while opening the file: ${e.message}")
        e.printStackTrace()
    }
}

@Composable
fun Context.selectFile(onSelect: (String) -> Unit): ManagedActivityResultLauncher<Array<String>, Uri?> {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if(uri != null) {
            val uriString = uri.toString()
            onSelect(copyContentUriToFile(uriString)?.absolutePath ?: "")

            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: Exception) {}

        } else {
            onSelect("")
        }
    }
    return launcher
}

fun Context.copyContentUriToFile(contentUriString: String): File? {
    val uri = contentUriString.toUri()

    var originalFileName: String? = null

    contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val displayNameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (displayNameIndex != -1) {
                originalFileName = cursor.getString(displayNameIndex)
            }
        }
    }

    val safeFileName = originalFileName?.replace(Regex("[/\\\\]"), "_")
    val tempFileName = safeFileName ?: "temp_copy_${System.currentTimeMillis()}.dat"
    val cacheFile = File(this.cacheDir, tempFileName)

    return try {
        contentResolver.openInputStream(uri)?.use { inputStream ->
            cacheFile.outputStream().use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            cacheFile
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}


fun Context.openUrl(url: String) {
    val callIntent = Intent(Intent.ACTION_VIEW)
    callIntent.data = url.toUri()
    callIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    this.startActivity(callIntent)
}

fun Context.openPhone(phone: String) {
    val intent = createPhoneIntent(phone)
    this.startActivity(intent)
}

@Suppress("unused")
fun Context.openEmail(email: String) {
    val intent = createMailIntent(email)
    this.startActivity(intent)
}

fun Context.hasEmail(email: String): Boolean {
    val intent = createMailIntent(email)
    return hasIntent(intent, this)
}

fun Context.hasPhone(phone: String): Boolean {
    val permission = ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
    if(permission == PackageManager.PERMISSION_GRANTED) {
        val intent = createPhoneIntent(phone)
        return hasIntent(intent, this)
    }
    return false
}

fun Context.openEvent(uid: String) {
    val intent = Intent(Intent.ACTION_VIEW)
    val uri = Events.CONTENT_URI.buildUpon()
    uri.appendPath(uid)
    intent.data = uri.build()
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    this.startActivity(intent)
}

fun Context.openContact(uid: String) {
    val intent = Intent(Intent.ACTION_VIEW)
    val uri = ContactsContract.Contacts.CONTENT_URI.buildUpon()
    uri.appendPath(uid)
    intent.data = uri.build()
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    this.startActivity(intent)
}

fun Context.openNavigation(address: String) {
    this.startActivity(createNavigationIntent(address))
}

fun Context.hasNavigation(address: String): Boolean {
    val intent = createNavigationIntent(address)
    return hasIntent(intent, this)
}

fun Context.getFileNameFromUri(uri: Uri): String? {
    var name: String? = null
    val cursor = this.contentResolver.query(uri, null, null, null, null)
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

fun Context.convertImageToByte(uri: Uri?): ByteArray? {
    var data: ByteArray? = null
    try {
        val cr: ContentResolver = this.contentResolver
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

private fun createNavigationIntent(address: String): Intent {
    val encodedAddress = Uri.encode(address)
    val gmmIntentUri = "geo:0,0?q=$encodedAddress".toUri()

    val intent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return intent
}

private fun createPhoneIntent(phone: String): Intent {
    val intent = Intent(Intent.ACTION_CALL)
    intent.data = "tel:$phone".toUri()
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return intent
}

private fun createMailIntent(email: String): Intent {
    val intent = Intent(Intent.ACTION_SENDTO)
    intent.data = "mailto:$email".toUri()
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return intent
}

private fun hasIntent(intent: Intent, context: Context): Boolean {
    return intent.resolveActivity(context.packageManager) != null
}