/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.webkit.MimeTypeMap
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import java.io.File
import javax.inject.Inject

interface FileSystemRepository {
    fun parentPath(authentication: Authentication? = null): String
    fun exists(path: String, isFile: Boolean): Boolean
    fun size(path: String, isFile: Boolean): Long
    fun getAbsolutePath(path: String, isFile: Boolean): String
    fun listFiles(path: String): List<String>
    fun create(path: String, file: Boolean = false, data: ByteArray? = null): Boolean
    fun getMimeType(path: String): String
    fun openFile(path: String): Boolean
    fun move(oldPath: String, newPath: String): Boolean
    fun copy(oldPath: String, newPath: String): Boolean
    fun delete(path: String, deleteEmptyFolders: Boolean = false)

    fun deleteAll(authentication: Authentication? = null)
}

class DefaultFileSystemRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val context: Context
) : FileSystemRepository {
    override fun parentPath(authentication: Authentication?): String {
        // get Documents Folder
        val publicDoc = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)

        // get Name of Account as part of Path
        val name = if(authentication == null) {
            if(authenticationDAO.getSelectedItem() != null) {
                "/" + authenticationDAO.getSelectedItem()?.title
            } else {
                ""
            }
        } else {
            "/" + authentication.title
        }

        return "$publicDoc/CloudApp${name}"
    }


    override fun exists(path: String, isFile: Boolean): Boolean {
        val file = File(getAbsolutePath(path, isFile))
        return file.exists()
    }

    override fun size(path: String, isFile: Boolean): Long {
        val file = File(getAbsolutePath(path, isFile))
        return file.length()
    }

    /**
     * Returns the absolute Path
     * of a file.
     * If the path not exists, then create it.
     * @param path the relative or absolute path
     * @return the absolute path
     */
    override fun getAbsolutePath(path: String, isFile: Boolean): String {
        var directory = path.trim().replace(parentPath(), "")

        // add full path
        directory = "${parentPath()}${if(directory.startsWith("/")) directory else "/$directory"}"

        val dir = File(directory)
        return if(isFile && dir.exists()) {
            dir.absolutePath
        } else if(dir.exists()) {
            dir.absolutePath
        } else {
            if(isFile) {
                if(dir.parent == null) {
                    ""
                } else {
                    if(File(dir.parent!!).exists()) {
                        dir.absolutePath
                    } else {
                        val f = File(dir.parent!!)
                        f.mkdirs()
                        dir.absolutePath
                    }
                }
            } else {
                if(dir.mkdirs()) {
                    dir.absolutePath
                } else {
                    ""
                }
            }
        }
    }

    override fun listFiles(path: String): List<String> {
        val absPath = this.getAbsolutePath(path.replace(this.parentPath(), ""), false)

        val folder = File(absPath)
        if(folder.exists()) {
            return folder.listFiles()?.filter { !it.absolutePath.contains("https:") && !it.absolutePath.contains("http:") }?.map { it.absolutePath } ?: listOf()
        }
        return listOf()
    }

    /**
     * Create a new File or create Directory!
     * @param path the path
     * @param file path is a file
     * @param data Data of file
     * @return state
     */
    override fun create(path: String, file: Boolean, data: ByteArray?): Boolean {

        // if path is file
        if(file && data != null) {
            val f = File(path)

            // create absolute path
            val absolute =  if(f.parent != null) {
                this.getAbsolutePath(f.parent!!, true)
            } else {
                this.getAbsolutePath("", true)
            }

            if(absolute.isNotEmpty()) {
                // create file and write to it
                val absFile = File(absolute, f.name)
                if(absFile.exists()) {
                    absFile.writeBytes(data)
                    return true
                } else {
                    if(absFile.createNewFile()) {
                        absFile.writeBytes(data)
                        return true
                    }
                    return false
                }
            } else {
                return false
            }
        } else {

            // create dirs
            return this.getAbsolutePath(path, file).isNotEmpty()
        }
    }

    /**
     * Gets the Mimetype from a file
     * @return The Mimetype
     */
    override fun getMimeType(path: String): String {

        // create a file object
        val file = File(path)

        return if (file.exists() && file.isFile) {

            // create uri and return mimetype
            val fileUri: Uri = Uri.fromFile(file)
            val mimeType = if (ContentResolver.SCHEME_CONTENT == fileUri.scheme) {
                this.context.contentResolver.getType(fileUri)
            } else {
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase())
            }
            mimeType.toString()
        } else {
            ""
        }
    }

    /**
     * Open the File if exists and is a file
     * @return state
     */
    @OptIn(UnstableApi::class)
    override fun openFile(path: String): Boolean {

        if(File(path).exists() && File(path).isFile) {
            // load file-provide
            val providerPath = this.context.applicationContext.packageName + ".provider"
            val f = File(path)
            val uri = FileProvider.getUriForFile(this.context, providerPath, f)

            // create intent and open file
            val intent = Intent(Intent.ACTION_VIEW)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val type: String
            when(f.extension.lowercase()) {
                "pdf" -> type = "application/pdf"
                "txt" -> type = MimeTypes.BASE_TYPE_TEXT
                "csv" -> type = MimeTypes.BASE_TYPE_TEXT
                "rtf" -> type = MimeTypes.BASE_TYPE_TEXT
                "mp3" -> type = MimeTypes.BASE_TYPE_AUDIO
                "wav" -> type = MimeTypes.AUDIO_WAV
                "mp4" -> type = MimeTypes.APPLICATION_MP4
                "avi" -> type = MimeTypes.VIDEO_AVI
                "jpg" -> type = MimeTypes.IMAGE_JPEG
                "jpeg" -> type = MimeTypes.IMAGE_JPEG
                "png" -> type = MimeTypes.IMAGE_PNG
                "BMP" -> type = MimeTypes.IMAGE_BMP
                "gif" -> type = MimeTypes.BASE_TYPE_IMAGE
                else -> type = "*/*"
            }
            intent.setDataAndType(uri, type)
            this.context.startActivity(intent, Bundle())
            return true
        }
        return false
    }

    /**
     * Copy File and delete old File
     * @see copy
     * @see delete
     * @param oldPath Old Path
     * @param newPath New Path
     * @return state
     */
    override fun move(oldPath: String, newPath: String): Boolean {

        // copy a file
        val state = this.copy(oldPath, newPath)

        // copy successfully then delete old file
        if(state) { this.delete(oldPath) }

        return state
    }

    /**
     * File file exists copy the file from on folder to another.
     * Create Folders if they are not existing
     * @param oldPath Old Path
     * @param newPath New Path
     * @return state
     */
    override fun copy(oldPath: String, newPath: String): Boolean {

        // create files
        val oldFile = File(oldPath)
        val newFile = File(newPath)

        // only if old file exists and is file
        if(oldFile.isFile && oldFile.exists()) {

            // generate full new path
            val fullName = if(newFile.isFile) {
                if(newFile.parent != null) {
                    this.getAbsolutePath(newFile.parent!!, false) + "/${newFile.name}"
                } else {
                    return false
                }
            } else {
                this.getAbsolutePath(newFile.path, false) + "/${oldFile.name}"
            }

            // create file
            val fullFile = File(fullName)
            if(!fullFile.exists()) {
                fullFile.createNewFile()
                fullFile.writeBytes(oldFile.readBytes())
                return true
            }
        }
        return false
    }

    /**
     * Delete File or Folder Recursively
     * @param path Path to delete
     * @param deleteEmptyFolders Delete the Folders if they are empty
     */
    override fun delete(path: String, deleteEmptyFolders: Boolean) {
        val file = File(path)

        // delete file
        val dir = if(file.isFile) {
            if(file.exists()) {
                file.delete()
            }
            file.parent
        } else {
            file.absolutePath
        }

        // delete folders recursively
        if(deleteEmptyFolders) {

            // create folder
            deleteEmptyFolder(File(dir))
        }
    }

    private fun deleteEmptyFolder(file: File) {
        if(file.isDirectory) {
            file.listFiles()
                ?.filter { it.isFile }
                ?.forEach { it.delete() }
            file.listFiles()
                ?.filter { it.isDirectory }
                ?.forEach { sub ->
                    deleteEmptyFolder(sub)
                }
            if(file.listFiles() != null) {
                file.deleteRecursively()
            }
        }
    }

    override fun deleteAll(authentication: Authentication?) {
        if(authentication != null) {
            val path = parentPath(authentication)
            this.delete(path, true)
            File(path).delete()
        } else {
            val current = authenticationDAO.getSelectedItem()
            if(current != null) {
                val path = parentPath(current)
                this.delete(path, true)
                File(path).delete()
            } else {
                val path = parentPath()
                this.delete(path, true)
                File(path).delete()
            }
        }
    }
}