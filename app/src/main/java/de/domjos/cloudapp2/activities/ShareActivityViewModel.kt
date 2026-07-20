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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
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
    private val _calendars = MutableStateFlow<List<String>>(listOf())
    val calendars: StateFlow<List<String>> get() = _calendars

    // contacts
    private val _contactLists = MutableStateFlow<List<String>>(listOf())
    val contactLists: StateFlow<List<String>> get() = _contactLists

    // files
    private val _dataItems = MutableStateFlow<List<Item>>(listOf())
    val dataItems: StateFlow<List<Item>> get() = _dataItems

    // bookmarks
    private val _folders = MutableStateFlow<List<Folder>>(listOf())
    val folders: StateFlow<List<Folder>> get() = _folders

    // colors from selected account
    private val _colorBackground = MutableStateFlow(Color.Blue)
    private val _colorForeground = MutableStateFlow(Color.White)
    val colorBackground: StateFlow<Color> get() = _colorBackground
    val colorForeground: StateFlow<Color> get() = _colorForeground

    // account-data to switch account
    private val _accounts = MutableStateFlow(listOf<Authentication>())
    val accounts: StateFlow<List<Authentication>> get() = _accounts
    private val _selectedAccount = MutableStateFlow<Authentication?>(null)
    val selectedAccount: StateFlow<Authentication?> get() = _selectedAccount

    override fun init() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val accounts = authenticationRepository.authentications.first()
                val auth = accounts.firstOrNull { it.selected }
                if(auth != null) {
                    _colorForeground.value = Color(auth.colorForeground?.toColorInt() ?: 0)
                    _colorBackground.value = Color(auth.colorBackground?.toColorInt() ?: 0)
                    _accounts.value = accounts
                    if(_selectedAccount.value == null) {
                        _selectedAccount.value = auth
                    }
                }
            } catch (_: Exception) {
                _colorForeground.value = Color.White
                _colorBackground.value = Color.Blue
            }
        }
    }

    fun select(authentication: Authentication?) {
        viewModelScope.launch(Dispatchers.IO) {
            if(authentication != null) {
                dataRepository.changeAccount(authentication)
                calendarRepository.changeAccount(authentication)
                contactRepository.changeAccount(authentication)
                bookmarkRepository.changeAccount(authentication)
            }
            _selectedAccount.value = authentication
            init()
        }
    }

    fun initCalendars() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val calendars = mutableListOf<String>()
                calendarRepository.getGroups().forEach { calendar ->
                    calendars.add(calendar.label)
                }
                _calendars.value = calendars
            } catch (ex: Exception) {
                printException(ex, _calendars)
            }
        }
    }

    fun initContacts() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val contactLists = contactRepository.loadGroups()
                _contactLists.value = contactLists.map { it.label }
            } catch (ex: Exception) {
                printException(ex, _contactLists)
            }
        }
    }

    fun initDataItems() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dataRepository.init(true)
                _dataItems.value = dataRepository.getList(true)
            } catch (ex: Exception) {
                printException(ex, _dataItems)
            }
        }
    }

    fun loadBookmarkFolders(folder: Folder?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _folders.value =
                    bookmarkRepository.getFolders(
                        hasInternet = isConnected(),
                        folderId = folder?.restId ?: -1
                    )
            } catch (ex: Exception) {
                printException(ex, _dataItems)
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
                _dataItems.value = dataRepository.getList(true)
            } catch (ex: Exception) {
                printException(ex, _dataItems)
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