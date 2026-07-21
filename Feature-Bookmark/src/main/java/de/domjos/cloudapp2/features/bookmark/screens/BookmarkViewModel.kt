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
    private val _folders = MutableStateFlow(listOf<Folder>())
    val folders: StateFlow<List<Folder>> get() = _folders
    private val _bookmarks = MutableStateFlow(listOf<Bookmark>())
    val bookmarks: StateFlow<List<Bookmark>> get() = _bookmarks
    private val _shares = MutableStateFlow(listOf<Share>())
    val shares: StateFlow<List<Share>> get() = _shares
    private val _tags = MutableStateFlow(mutableMapOf<String, Int>())
    val tags: StateFlow<Map<String, Int>> get() = _tags
    private val _allTags = MutableStateFlow(mutableListOf<String>())
    val allTags: StateFlow<List<String>> get() = _allTags
    private var lastFolders: Stack<Folder> = Stack()

    private val _users = MutableStateFlow(listOf<String>())
    val users: StateFlow<List<String>> get() = _users

    private val _groups = MutableStateFlow(listOf<String>())
    val groups: StateFlow<List<String>> get() = _groups

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> get() = _loading

    private val _token = MutableStateFlow<String?>(null)
    val token: StateFlow<String?> get() = _token

    private val _breadcrumb = MutableStateFlow("/")
    val breadcrumb: StateFlow<String> get() = _breadcrumb

    override fun init() {
        getFolders(null)
    }

    fun hasAuths(): Boolean {
        return bookmarkRepository.hasAuths()
    }

    fun click(uriHandler: UriHandler, url: String) {
        viewModelScope.launch(Dispatchers.IO) {
            uriHandler.openUri(url)
            bookmarkRepository.clickBookmark(url)
            getFolders(if(lastFolders.isEmpty()) null else lastFolders.last())
        }
    }

    fun back() {
        if(lastFolders.isNotEmpty()) {
            lastFolders.pop()
            if(lastFolders.isEmpty()) {
                getFolders(null)
            } else {
                getFolders(lastFolders.pop())
            }
        }
    }

    fun isEmpty(): Boolean {
        return lastFolders.isEmpty()
    }

    fun loadTags() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _allTags.value = bookmarkRepository.getTags().toSet().toMutableList()
            } catch (_: Exception) {}
        }
    }

    fun getShares(folder: Folder) {
        viewModelScope.launch(Dispatchers.IO) {
            _shares.value = bookmarkRepository.getShares(folder.restId, isConnected())
        }
    }

    fun getFolders(folder: Folder? = null, tag: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                _token.value = null
                if(folder != null) {
                    if(!lastFolders.contains(folder)) {
                        lastFolders.push(folder)
                    }
                } else {
                    lastFolders.clear()
                }
                if(folder == null) {
                    _folders.value = bookmarkRepository.getFolders(-1, isConnected())
                    _bookmarks.value = bookmarkRepository.getBookmarks(-1, isConnected())
                } else {
                    _folders.value = bookmarkRepository.getFolders(folder.restId, isConnected())
                    _bookmarks.value = bookmarkRepository.getBookmarks(folder.restId, isConnected())
                }
                if(isConnected()) {
                    _users.value = bookmarkRepository.getUsers()
                    _groups.value = bookmarkRepository.getGroups()
                    if(folder != null) {
                        getOrCreatePublicToken(folder)
                    }
                }
                val mp = mutableMapOf<String, Int>()
                bookmarkRepository.getTags().toSet().forEach { bm ->
                    mp[bm] = 0
                }
                _bookmarks.value.forEach { bm ->
                    mp.forEach { entry ->
                        if(bm.tags.contains(entry.key)) {
                            mp[entry.key] = mp[entry.key]!! + 1
                        }
                    }
                }
                if(tag.isNotEmpty()) {
                    _bookmarks.value = _bookmarks.value.filter { it.tags.contains(tag) }
                }
                _tags.value = mp

                _breadcrumb.value = ""
                val it = lastFolders.elements()
                while(it.hasMoreElements()) {
                    val elem = it.nextElement()
                    _breadcrumb.value += "/${elem.title}"
                }
                if(_breadcrumb.value.isEmpty()) {
                    _breadcrumb.value = ""
                }
            } catch (ex: Exception) {
                printException(ex, _folders)
            } finally {
                _loading.value = false
            }
        }
    }

    fun insertOrUpdateFolder(folder: Folder) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                folder.parent = if(lastFolders.isEmpty()) null else lastFolders.last()
                bookmarkRepository.insertOrUpdateFolder(folder, isConnected())
                getFolders(if(lastFolders.isEmpty()) null else lastFolders.last())
            } catch (ex: Exception) {
                printException(ex, folder)
            }
        }
    }

    fun deleteFolder(folder: Folder) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                folder.parent = if(lastFolders.isEmpty()) null else lastFolders.last()
                bookmarkRepository.deleteFolder(folder, isConnected())
                getFolders(if(lastFolders.isEmpty()) null else lastFolders.last())
            } catch (ex: Exception) {
                printException(ex, folder)
            }
        }
    }

    fun insertOrUpdateBookmark(bookmark: Bookmark) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                bookmark.parent = if(lastFolders.isEmpty()) null else lastFolders.last()
                bookmarkRepository.insertOrUpdateBookmark(bookmark, isConnected())
                getFolders(if(lastFolders.isEmpty()) null else lastFolders.last())
            } catch (ex: Exception) {
                printException(ex, bookmark)
            }
        }
    }

    fun deleteBookmark(bookmark: Bookmark) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                bookmark.parent = if(lastFolders.isEmpty()) null else lastFolders.last()
                bookmarkRepository.deleteBookmark(bookmark, isConnected())
                getFolders(if(lastFolders.isEmpty()) null else lastFolders.last())
            } catch (ex: Exception) {
                printException(ex, bookmark)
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
                _token.value = bookmarkRepository.getPublicLink(folder, isConnected(), ifNotExistsCreate)
            } catch (ex: Exception) {
                printException(ex, folder)
            }
        }
    }

    fun deletePublicToken(folder: Folder) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                bookmarkRepository.deletePublicLink(folder, isConnected())
                _token.value = null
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