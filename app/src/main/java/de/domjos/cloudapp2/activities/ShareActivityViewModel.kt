/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.activities

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.data.model.bookmarks.Bookmark
import de.domjos.cloudapp2.core.data.model.bookmarks.Folder
import de.domjos.cloudapp2.core.data.repository.AuthenticationRepository
import de.domjos.cloudapp2.core.data.repository.BookmarkRepository
import de.domjos.cloudapp2.core.data.repository.CalendarRepository
import de.domjos.cloudapp2.core.data.sync.CalendarSyncRepository
import de.domjos.cloudapp2.core.data.repository.ContactRepository
import de.domjos.cloudapp2.core.data.repository.DataRepository
import de.domjos.cloudapp2.core.data.sync.ContactSyncRepository
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.dav.model.web.Item
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
import java.util.Stack
import javax.inject.Inject

@HiltViewModel
class ShareActivityViewModel @Inject constructor(
    private val authenticationRepository: AuthenticationRepository,
    private val contactRepository: ContactRepository,
    private val calendarRepository: CalendarRepository,
    private val dataRepository: DataRepository,
    private val bookmarkRepository: BookmarkRepository
) : ConnectivityViewModel() {

    // calendars
    val calendars: StateFlow<List<String>>
        field = MutableStateFlow<List<String>>(listOf())

    // contacts
    val contactLists: StateFlow<List<String>>
        field = MutableStateFlow<List<String>>(listOf())

    // files
    val dataItems: StateFlow<List<Item>>
        field = MutableStateFlow<List<Item>>(listOf())

    // bookmarks
    val folders: StateFlow<List<Folder>>
        field = MutableStateFlow<List<Folder>>(listOf())
    val historyBookmarks: StateFlow<Stack<Folder>>
        field = MutableStateFlow<Stack<Folder>>(Stack())

    // colors from selected account
    val colorBackground: StateFlow<Color>
        field = MutableStateFlow(Color.Blue)
    val colorForeground: StateFlow<Color>
        field = MutableStateFlow(Color.White)

    // account-data to switch account
    val accounts: StateFlow<List<Authentication>>
        field = MutableStateFlow(listOf<Authentication>())
    val selectedAccount: StateFlow<Authentication?>
        field = MutableStateFlow<Authentication?>(null)

    override fun init() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val accounts = authenticationRepository.authentications.firstOrNull()
                val auth = accounts?.firstOrNull { it.selected }
                if(auth != null) {
                    colorForeground.value = Color(auth.colorForeground?.toColorInt() ?: 0)
                    colorBackground.value = Color(auth.colorBackground?.toColorInt() ?: 0)
                    this@ShareActivityViewModel.accounts.value = accounts
                    if(selectedAccount.value == null) {
                        selectedAccount.value = auth
                    }
                }
            } catch (_: Exception) {
                colorForeground.value = Color.White
                colorBackground.value = Color.Blue
            }
        }
    }

    fun select(authentication: Authentication?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(authentication != null) {
                    dataRepository.changeAccount(authentication)
                    calendarRepository.changeAccount(authentication)
                    contactRepository.changeAccount(authentication)
                    bookmarkRepository.changeAccount(authentication)
                }
                selectedAccount.value = authentication
                init()
            } catch (ex: Exception) {
                printException(ex, authentication!!)
            }
        }
    }

    fun initCalendars() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val calendars = mutableListOf<String>()
                calendarRepository.getGroups().forEach { calendar ->
                    calendars.add(calendar.label)
                }
                this@ShareActivityViewModel.calendars.value = calendars
            } catch (ex: Exception) {
                printException(ex, calendars)
            }
        }
    }

    fun initContacts() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val contactLists = contactRepository.loadGroups()
                this@ShareActivityViewModel.contactLists.value = contactLists.map { it.label }
            } catch (ex: Exception) {
                printException(ex, contactLists)
            }
        }
    }

    fun initDataItems() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dataRepository.init(true)
                dataItems.value = dataRepository.getList(true)
            } catch (ex: Exception) {
                printException(ex, dataItems)
            }
        }
    }

    fun loadBookmarkFolders(folder: Folder?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(folder?.title == "..") {
                    historyBookmarks.value.pop()

                    if(historyBookmarks.value.empty()) {
                        folder.restId = -1
                    } else {
                        folder.restId = historyBookmarks.value.peek().restId
                    }
                } else {
                    if (folder != null) {
                        historyBookmarks.value.add(folder)
                    }
                }

                val items = bookmarkRepository.getFolderContent(
                    hasInternet = isConnected(),
                    folderId = folder?.restId ?: -1
                ).children.toMutableList()
                if(!historyBookmarks.value.empty()) {
                    items.add(0, Folder(-1L, "..", 0))
                }

                folders.value = items

            } catch (ex: Exception) {
                printException(ex, dataItems)
            }
        }
    }

    fun loadData(item: Item) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(item.name == "..") {
                    dataRepository.back()
                } else {
                    dataRepository.openFolder(item, isConnected())
                }
                dataItems.value = dataRepository.getList(true)
            } catch (ex: Exception) {
                printException(ex, dataItems)
            }
        }
    }

    fun saveContact(contactList: String, files: List<FileObject>, success: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val auth = authenticationRepository.getLoggedInUser()

                files.forEach { file ->
                    if(auth != null) {
                        val groups = contactRepository.loadGroups()
                        ContactSyncRepository.uploadContactByFile(file.data ?: ByteArray(0), contactList, auth, groups).forEach { contact ->
                            contactRepository.insertOrUpdateContact(contact)
                        }
                    }
                }
                printMessage(success, files)
            } catch (ex: Exception) {
                printException(ex, files)
            }
        }
    }

    fun saveCalendar(calendar: String, files: List<FileObject>, success: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val item = calendarRepository.getGroups().find { it.label == calendar }
                if(item != null) {
                    val auth = authenticationRepository.getLoggedInUser()!!
                    val events = mutableListOf<CalendarEvent>()
                    val groups = calendarRepository.getGroups()
                    files.forEach { file ->
                        events.addAll(CalendarSyncRepository.uploadCalendarByFile(file.data ?: ByteArray(0), calendar, auth, groups))
                    }
                    events.forEach { event -> calendarRepository.insert(event) }
                    printMessage(success, files)
                }
            } catch (ex: Exception) {
                printException(ex, files)
            }
        }
    }

    fun saveData(data: Item, files: List<FileObject>, success: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                files.forEach { file ->
                    dataRepository.openFolder(data, isConnected())
                    val baStream = ByteArrayInputStream(file.data)
                    baStream.use { stream ->
                        dataRepository.createFile(file.name, stream)
                    }
                }
                printMessage(success, files)
            } catch (ex: Exception) {
                printException(ex, files)
            }
        }
    }


    fun saveBookmark(folder: Folder?, files: List<FileObject>, success: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                files.forEach { file ->
                    val bookmark = Bookmark(
                        id = 0L,
                        title = file.name,
                        url = file.path,
                        description = file.description ?: ""
                    )
                    bookmark.parent = folder
                    bookmarkRepository.insertOrUpdateBookmark(bookmark, isConnected())
                }
                printMessage(success, files)
            } catch (ex: Exception) {
                printException(ex, files)
            }
        }
    }
}