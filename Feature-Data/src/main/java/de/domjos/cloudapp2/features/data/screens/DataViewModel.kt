/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.screens

import android.content.ClipData
import android.graphics.Bitmap
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.DataRepository
import de.domjos.cloudapp2.core.dav.model.web.Item
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.InputStream
import javax.inject.Inject
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.core.data.repository.FileSystemRepository
import de.domjos.cloudapp2.core.rest.model.shares.InsertShare
import de.domjos.cloudapp2.core.dav.model.web.Share
import de.schnettler.datastore.manager.DataStoreManager
import de.schnettler.datastore.manager.PreferenceRequest
import kotlinx.coroutines.withContext

@HiltViewModel
class DataViewModel @Inject constructor(
    private val dataRepository: DataRepository,
    private val fileSystemRepository: FileSystemRepository,
    private val settings: Settings
) : ConnectivityViewModel() {
    private val _path = MutableStateFlow("")
    private val _items = MutableStateFlow(listOf<Item>())
    val items: StateFlow<List<Item>> get() = _items
    private val _item = MutableStateFlow<Item?>(null)
    val item: StateFlow<Item?> get() = _item
    val path: StateFlow<String> get() = _path

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> get() = _loading

    override fun init() {
        reload()
    }

    fun reload(onFinish: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                _loading.value = true

                val result = withContext(Dispatchers.IO) {
                    dataRepository.setNull()
                    dataRepository.init(isConnected())

                    val list = dataRepository.getList(isConnected()).map {
                        it.downloaded = !exists(it, true) || size(it) == 0L
                        it
                    }

                    list.toList()
                }

                _items.value = result.toList()
                _path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
                onFinish()
            }
        }
    }

    fun exists(item: Item, isLoading: Boolean = false): Boolean {
        return try {
            if(!isLoading) _loading.value = true
            fileSystemRepository.exists(item.path.replace(" ", "_"), !item.directory)
        } catch (ex: Exception) {
            printException(ex, this)
            false
        } finally {
            if(!isLoading) _loading.value = false
        }
    }

    fun getImage(user: String): Bitmap? {
        return dataRepository.users[user]
    }

    fun openFolder(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                dataRepository.openFolder(path)
                _items.value = dataRepository.getList(isConnected())
                _path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun openElement(item: Item, onFinish: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                _item.value = item
                if(item.directory) {
                    if(item.name == "..") {
                        dataRepository.back(onFinish =  { onFinish(dataRepository.path) }, isConnected())
                    } else {
                        dataRepository.openFolder(item, isConnected()) { onFinish(dataRepository.path) }
                    }
                    _items.value = dataRepository.getList(isConnected())
                    _path.value = dataRepository.path
                } else {
                    val dir = fileSystemRepository.getAbsolutePath(dataRepository.path.ifEmpty { "/" }.replace(fileSystemRepository.parentPath(), ""), true)
                    if(!exists(item, true) || size(item) == 0L) {
                        item.downloaded = true
                        dataRepository.openResource(item, dir, isConnected(), onFinish)
                    } else {
                        item.downloaded = false
                        onFinish("$dir/${item.name}")
                    }
                }
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun downloadFiles(items: List<Item>) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                items.forEach { item ->
                    if(!item.directory) {
                        val dir = fileSystemRepository.getAbsolutePath(dataRepository.path, true)
                        if(!exists(item, true) || size(item) == 0L) {
                            item.downloaded = true
                            dataRepository.openResource(item, dir, isConnected()) {}
                        } else {
                            item.downloaded = false
                        }
                    }
                }
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun loadElement(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                fileSystemRepository.openFile(path)
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun copyOrMove(item: Item, copy: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                dataRepository.copyOrMove(item, copy)
                _items.value = dataRepository.getList(isConnected())
                _path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_cut_error, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun createOrUpdateFolder(item: Item?, name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                dataRepository.createOrUpdateFolder(item, name)
                _items.value = dataRepository.getList(isConnected())
                _path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_add_error, this)
            } finally {
                _loading.value = false
            }
        }
    }


    fun deleteFolder(item: Item) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                dataRepository.delete(item)
                _items.value = dataRepository.getList(isConnected())
                _path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_delete_error, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun createFile(name: String, stream: InputStream) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                dataRepository.createFile(name, stream)
                _items.value = dataRepository.getList(isConnected())
                _path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_add_error, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun hasAuthentications(): Boolean {
        return dataRepository.hasAuthentications()
    }

    suspend fun <T> getSetting(key: Preferences.Key<T>, default: T): T {
        val manager = DataStoreManager(settings.getStore())
        return manager.getPreference(PreferenceRequest(key, default))
    }

    fun insertShare(share: InsertShare, onFinish: (Share?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                dataRepository.insertShare(share).collect { share ->
                    if(share != null) {
                        onFinish(dataRepository.toDavShare(share))
                        if(share.url != "") {
                            printMessage(R.string.data_shared_copied, this@DataViewModel)
                        }
                    }
                    _items.value = dataRepository.getList(isConnected())
                    _path.value = dataRepository.path
                }
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_add_error, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun setClipBoard(data: String, clp: Clipboard) {
        viewModelScope.launch(Dispatchers.IO) {
            clp.setClipEntry(
                ClipEntry(
                    ClipData.newPlainText("Copied Text", data)
                )
            )
        }
    }

    private fun size(item: Item): Long {
        return try {
            fileSystemRepository.size(item.path.replace(" ", "_"), !item.directory)
        } catch (ex: Exception) {
            printException(ex, this)
            0L
        }
    }
}