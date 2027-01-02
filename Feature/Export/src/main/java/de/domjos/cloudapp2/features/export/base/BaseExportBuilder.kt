/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.export.base

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import de.domjos.cloudapp2.core.dav.WebDav
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.core.rest.requests.NoteRequest
import de.domjos.cloudapp2.core.rest.requests.bookmarks.BookmarkRequest
import de.domjos.cloudapp2.core.rest.requests.bookmarks.FolderRequest
import de.domjos.cloudapp2.core.rest.requests.bookmarks.ShareRequest
import de.domjos.cloudapp2.core.rest.requests.chats.AvatarRequest
import de.domjos.cloudapp2.core.rest.requests.chats.ChatRequest
import de.domjos.cloudapp2.core.rest.requests.chats.RoomRequest
import de.domjos.cloudapp2.core.rest.requests.notifications.NotificationRequest
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.features.export.model.SerializedBookmark
import de.domjos.cloudapp2.features.export.model.SerializedBookmarkItems
import de.domjos.cloudapp2.features.export.model.SerializedShare
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.charset.StandardCharsets


abstract class BaseExportBuilder(private val context: Context) : ExportBuilder {
    protected val notifications = context.getString(R.string.notifications)
    protected val data = context.getString(R.string.data)
    protected val notes = context.getString(R.string.notes)
    protected val calendars = context.getString(R.string.calendars)
    protected val contacts = context.getString(R.string.contacts)
    protected val todos = context.getString(R.string.todos)
    protected val chats = context.getString(R.string.chats)
    protected val bookmarks = context.getString(R.string.bookmarks)

    protected var id: Long? = null
    protected var name: String = ""
    protected var overwrite: Boolean = false
    protected var extension: String = ""

    protected lateinit var path: String
    protected lateinit var contactDAO: ContactDAO
    protected lateinit var toDoItemDAO: ToDoItemDAO
    protected lateinit var calendarEventDAO: CalendarEventDAO
    protected lateinit var authenticationDAO: AuthenticationDAO
    private lateinit var bookmarkRequest: BookmarkRequest
    private lateinit var folderRequest: FolderRequest
    private lateinit var shareRequest: ShareRequest
    protected lateinit var noteRequest: NoteRequest
    protected lateinit var notificationRequest: NotificationRequest
    protected lateinit var roomRequest: RoomRequest
    protected lateinit var chatRequest: ChatRequest
    protected lateinit var avatarRequest: AvatarRequest
    protected lateinit var webDav: WebDav
    private var updateLabel: (String) -> Unit = {}

    override fun setOverWrite(overwrite: Boolean) {
        this.overwrite = overwrite
    }

    override fun setUpdateLabel(action: (String) -> Unit) {
        this.updateLabel = action
    }

    protected fun update(label: String) {
        this.updateLabel(label)
    }

    override suspend fun doExport(id: Long?, type: String, open: Boolean, overwrite: Boolean): String {
        this.id = id
        this.overwrite = overwrite

        val path = when(type) {
            this.notifications -> exportNotifications()
            this.data -> exportData()
            this.notes -> exportNotes()
            this.calendars -> exportCalendars()
            this.contacts -> exportContacts()
            this.todos -> exportToDos()
            this.chats -> exportChats()
            this.bookmarks -> exportBookmarks()
            else -> ""
        }

        if(open) {
            val intent = Intent()
            intent.action = Intent.ACTION_VIEW
            val uri = FileProvider.getUriForFile(
                context,
                "de.domjos.cloudapp2.provider",
                File(path)
            )
            val cR = context.contentResolver
            val mime = cR.getType(uri)
            intent.setDataAndType(uri, mime)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            this.context.startActivity(intent)
        }
        return path
    }

    override fun generatePath(name: String, ext: String) {
        this.name = name
        this.extension = ext
        val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        this.path = getPath(downloadDir.path, this.name)
    }

    private fun getPath(base: String, name: String): String {
        val fullPath = "$base/$name.${this.extension}"
        val f = File(fullPath)

        if(this.overwrite) {
            if(f.exists()) {
               f.delete()
            }
            return f.path
        } else {
            return if(f.exists()) {
                this.getPath(base, "_$name")
            } else {
                f.path
            }
        }
    }

    override fun initData(
        contactDAO: ContactDAO,
        calendarEventDAO: CalendarEventDAO,
        toDoItemDAO: ToDoItemDAO,
        authenticationDAO: AuthenticationDAO
    ) {
        this.authenticationDAO = authenticationDAO
        val auth = this.authenticationDAO.getSelectedItem()

        this.contactDAO = contactDAO
        this.calendarEventDAO = calendarEventDAO
        this.toDoItemDAO = toDoItemDAO
        this.noteRequest = NoteRequest(auth)
        this.notificationRequest = NotificationRequest(auth)
        this.roomRequest = RoomRequest(context, auth)
        this.chatRequest = ChatRequest(auth)
        this.avatarRequest = AvatarRequest(context, auth)
        this.webDav = WebDav(auth?.url!!, auth.userName, auth.password)
        this.bookmarkRequest = BookmarkRequest(context, auth)
        this.folderRequest = FolderRequest(context, auth)
        this.shareRequest = ShareRequest(context, auth)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    protected fun writeFile(content: String) {
        val resolver = context.contentResolver
        val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "application/octet-stream"
        val contentValues = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, "${name}.${extension}")
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
        uri?.let { destinationUri ->
            resolver.openOutputStream(destinationUri)?.use { outputStream ->
                val bytes = content.toByteArray(StandardCharsets.UTF_8)
                outputStream.write(bytes)
            }
        }
    }

    protected fun buildBookmarks(): SerializedBookmarkItems {
        var serializedBookmarks: List<SerializedBookmark> = listOf()
        var serializedShares: List<SerializedShare> = listOf()
        runBlocking {
            bookmarkRequest.getBookmarks().collect { bookmarks ->
                serializedBookmarks = bookmarks.map {
                    SerializedBookmark(
                        name = it.title,
                        url = it.url,
                        category = it.tags.joinToString(", "),
                        path = writePath("", if(it.folders.isEmpty()) -1 else it.folders[0])
                    )
                }
            }

            folderRequest.getHierarchy().collect { folders ->
                folders.forEach { folder ->
                    shareRequest.getSharesOfFolder(folder.id).collect { share ->
                        serializedShares = share.map {
                            SerializedShare(
                                name = it.participant,
                                type = if(it.type == 0) "User" else "Group",
                                path = writePath("", folder.id)
                            )
                        }
                    }

                }
            }


        }
        return SerializedBookmarkItems(
            bookmarks = serializedBookmarks.toTypedArray(),
            shares = serializedShares.toTypedArray()
        )
    }


    private fun writePath(old: String, id: Int): String {
        var path = old
        runBlocking {
            if(id == -1) {
                path = "/$old"
            } else {
                folderRequest.getFolder(id).collect { folder ->
                    path = "${folder.title}/$old"
                    path = writePath(path, folder.parentFolder)
                }
            }
        }
        return path
    }

    protected abstract suspend fun exportNotifications(): String
    protected abstract suspend fun exportData(): String
    protected abstract suspend fun exportNotes(): String
    protected abstract suspend fun exportCalendars(): String
    protected abstract suspend fun exportContacts(): String
    protected abstract suspend fun exportToDos(): String
    protected abstract suspend fun exportChats(): String
    protected abstract suspend fun exportBookmarks(): String
}