/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.bookmark.screens

import android.content.ClipData
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.UriHandler
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.data.model.bookmarks.Bookmark
import de.domjos.cloudapp2.core.data.model.bookmarks.Folder
import de.domjos.cloudapp2.core.data.model.bookmarks.Share
import de.domjos.cloudapp2.core.data.repository.BookmarkRepository
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Stack
import javax.inject.Inject

@HiltViewModel
class BookmarkViewModel @Inject constructor(
    private val bookmarkRepository: BookmarkRepository
) : ConnectivityViewModel() {
    val folders: StateFlow<List<Folder>>
        field = MutableStateFlow(listOf<Folder>())
    val bookmarks: StateFlow<List<Bookmark>>
        field = MutableStateFlow(listOf<Bookmark>())
    val bookmark: StateFlow<Bookmark?>
        field = MutableStateFlow(null)
    val shares: StateFlow<List<Share>>
        field = MutableStateFlow(listOf<Share>())
    val tags: StateFlow<Map<String, Int>>
        field = MutableStateFlow(mutableMapOf<String, Int>())
    val allTags: StateFlow<List<String>>
        field = MutableStateFlow(mutableListOf<String>())
    private var lastFolders: Stack<Folder> = Stack()

    val users: StateFlow<List<String>>
        field = MutableStateFlow(listOf<String>())

    val groups: StateFlow<List<String>>
        field = MutableStateFlow(listOf<String>())

    val loading: StateFlow<Boolean>
        field = MutableStateFlow(false)

    val token: StateFlow<String?>
        field = MutableStateFlow<String?>(null)

    val breadcrumb: StateFlow<String>
        field = MutableStateFlow("/")

    override fun init() {
        getFolders(null)
    }

    fun hasAuths(): Boolean {
        return bookmarkRepository.hasAuths()
    }

    fun click(uriHandler: UriHandler, url: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                uriHandler.openUri(url)
                bookmarkRepository.clickBookmark(url)
                getFolders(if(lastFolders.isEmpty()) null else lastFolders.last())
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }

    fun back(selectFolder: (Folder?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(lastFolders.isNotEmpty()) {
                    lastFolders.pop()
                    if(lastFolders.isEmpty()) {
                        getFolders(null)
                        selectFolder(null)
                    } else {
                        val f = lastFolders.pop()
                        getFolders(f)
                        selectFolder(f)
                    }
                }
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }

    fun isEmpty(): Boolean {
        return lastFolders.isEmpty()
    }

    fun canPasteBookmark(): Boolean {
        return this.bookmarkRepository.canPasteBookmark()
    }

    fun canPasteFolder(): Boolean {
        return this.bookmarkRepository.canPasteFolder()
    }

    fun copyBookmark(bookmark: Bookmark) {
        this.bookmarkRepository.copyBookmark(bookmark)
    }

    fun copyFolder(folder: Folder) {
        this.bookmarkRepository.copyFolder(folder)
    }

    fun pasteBookmark(folder: Folder?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                bookmarkRepository.pasteBookmark(folder?.restId ?: -1, isConnected())
                if(lastFolders.isNotEmpty()) {
                    getFolders(lastFolders.peek())
                } else {
                    getFolders(null)
                }
            } catch (ex: Exception) {
                printException(ex, folder ?: "")
            } finally {
                loading.value = false
            }
        }
    }

    fun pasteFolder(folder: Folder?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                bookmarkRepository.pasteFolder(folder?.restId ?: -1, isConnected())
                if(lastFolders.isNotEmpty()) {
                    getFolders(lastFolders.peek())
                } else {
                    getFolders(null)
                }
            } catch (ex: Exception) {
                printException(ex, folder ?: "")
            } finally {
                loading.value = false
            }
        }
    }

    fun loadBookmarksById(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val folder = bookmarkRepository.getFolderByBookmarkId(id)
                getFolders(folder)
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }

    fun findBookmark(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                bookmark.value = bookmarkRepository.getBookmark(id, isConnected())
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            } finally {
                loading.value = false
            }
        }
    }

    fun loadTags() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                allTags.value = bookmarkRepository.getTags().toSet().toMutableList()
            } catch (_: Exception) {}
        }
    }

    fun getShares(folder: Folder) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                shares.value = bookmarkRepository.getShares(folder.restId, isConnected())
                if(isConnected()) {
                    users.value = bookmarkRepository.getUsers()
                    groups.value = bookmarkRepository.getGroups()
                    getOrCreatePublicToken(folder)
                }
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }

    fun getFolders(folder: Folder? = null, tag: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                token.value = null
                bookmark.value = null

                if(folder != null) {
                    if(!lastFolders.contains(folder)) {
                        lastFolders.push(folder)
                    }
                } else {
                    lastFolders.clear()
                }

                val restId = folder?.restId ?: -1
                val connected = isConnected()

                val foldersDeferred = bookmarkRepository.getFolderContent(restId, connected)
                //val bookmarksDeferred = bookmarkRepository.getBookmarks(restId, connected)

                folders.value = foldersDeferred.children
                bookmarks.value = foldersDeferred.bookmarks

                val mp = mutableMapOf<String, Int>()
                bookmarkRepository.getTags().toSet().forEach { bm ->
                    mp[bm] = 0
                }
                bookmarks.value.forEach { bm ->
                    mp.forEach { entry ->
                        if(bm.tags.contains(entry.key)) {
                            mp[entry.key] = mp[entry.key]!! + 1
                        }
                    }
                }

                if(tag.isNotEmpty()) {
                    bookmarks.value = bookmarks.value.filter { it.tags.contains(tag) }
                }
                tags.value = mp

                val sb = StringBuilder()
                val it = lastFolders.elements()
                while(it.hasMoreElements()) {
                    val elem = it.nextElement()
                    sb.append("/").append(elem.title)
                }
                breadcrumb.value = sb.toString()

            } catch (ex: Exception) {
                printException(ex, folders)
            } finally {
                loading.value = false
            }
        }
    }

    fun insertOrUpdateFolder(folder: Folder) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                folder.parent = if(lastFolders.isEmpty()) null else lastFolders.last()
                bookmarkRepository.insertOrUpdateFolder(folder, isConnected())
                getFolders(if(lastFolders.isEmpty()) null else lastFolders.last())
            } catch (ex: Exception) {
                printException(ex, folder)
            } finally {
                loading.value = false
            }
        }
    }

    fun deleteFolder(folder: Folder) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                folder.parent = if(lastFolders.isEmpty()) null else lastFolders.last()
                bookmarkRepository.deleteFolder(folder, isConnected())
                getFolders(if(lastFolders.isEmpty()) null else lastFolders.last())
            } catch (ex: Exception) {
                printException(ex, folder)
            } finally {
                loading.value = false
            }
        }
    }

    fun insertOrUpdateBookmark(bookmark: Bookmark) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                bookmark.parent = if(lastFolders.isEmpty()) null else lastFolders.last()
                bookmarkRepository.insertOrUpdateBookmark(bookmark, isConnected())
                getFolders(if(lastFolders.isEmpty()) null else lastFolders.last())
            } catch (ex: Exception) {
                printException(ex, bookmark)
            } finally {
                loading.value = false
            }
        }
    }

    fun deleteBookmark(bookmark: Bookmark) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                bookmark.parent = if(lastFolders.isEmpty()) null else lastFolders.last()
                bookmarkRepository.deleteBookmark(bookmark, isConnected())
                getFolders(if(lastFolders.isEmpty()) null else lastFolders.last())
            } catch (ex: Exception) {
                printException(ex, bookmark)
            } finally {
                loading.value = false
            }
        }
    }

    fun insertOrUpdateShare(share: Share, folderId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val conn = isConnected()

                val shares = bookmarkRepository.getShares(folderId, conn)
                val count = shares.count { s -> s.type == share.type && s.shareId == share.shareId && s.canShare == share.canShare && s.canWrite == share.canWrite }
                if(count == 0) {
                    bookmarkRepository.insertOrUpdateShare(share, folderId, conn)

                    getShares(Folder(id = folderId.toLong(), title = "", restId = folderId))
                } else {
                    printMessage(R.string.bookmarks_share_exists, share)
                }
            } catch (ex: Exception) {
                printException(ex, share)
            }
        }
    }

    fun deleteShare(share: Share, folderId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                bookmarkRepository.deleteShare(share, isConnected())
                getShares(Folder(id = folderId.toLong(), title = "", restId = folderId))
            } catch (ex: Exception) {
                printException(ex, share)
            }
        }
    }

    fun getOrCreatePublicToken(folder: Folder, ifNotExistsCreate: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                token.value = bookmarkRepository
                    .getPublicLink(folder, isConnected(), ifNotExistsCreate)
            } catch (ex: Exception) {
                printException(ex, folder)
            }
        }
    }

    fun deletePublicToken(folder: Folder) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                bookmarkRepository
                    .deletePublicLink(folder, isConnected())
                token.value = null
            } catch (ex: Exception) {
                printException(ex, folder)
            }
        }
    }

    fun copyToken(clipboard: Clipboard, context: Context, token: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val clipData = ClipData.newPlainText("link", token)
                val clipEntry = ClipEntry(clipData)
                clipboard.setClipEntry(clipEntry)
                viewModelScope.launch(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.data_shared_copied), Toast.LENGTH_SHORT).show()
                }
            } catch (ex: Exception) {
                printException(ex, token)
            }
        }
    }
}