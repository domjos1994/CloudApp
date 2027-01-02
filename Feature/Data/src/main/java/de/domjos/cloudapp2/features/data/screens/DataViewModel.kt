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
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream

@HiltViewModel
class DataViewModel @Inject constructor(
    private val dataRepository: DataRepository,
    private val fileSystemRepository: FileSystemRepository,
    private val settings: Settings
) : ConnectivityViewModel() {
    val items: StateFlow<List<Item>>
        field = MutableStateFlow(listOf<Item>())
    val item: StateFlow<Item?>
        field = MutableStateFlow<Item?>(null)
    val path: StateFlow<String>
        field = MutableStateFlow("")

    val loading: StateFlow<Boolean>
        field = MutableStateFlow(false)

    override fun init() {
        reload()
    }

    fun reload(onFinish: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                loading.value = true

                val result = withContext(Dispatchers.IO) {
                    dataRepository.setNull()
                    dataRepository.init(isConnected())

                    val list = dataRepository.getList(isConnected()).map {
                        it.downloaded = !exists(it, true) || size(it) == 0L
                        it
                    }

                    list.toList()
                }

                items.value = result.toList()
                path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
                onFinish()
            }
        }
    }

    fun openTextContent(item: Item, onFinish: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val dir = fileSystemRepository.getAbsolutePath(dataRepository.path.ifEmpty { "/" }.replace(fileSystemRepository.parentPath(), ""), true)
            if(!exists(item) || size(item) == 0L) {
                item.downloaded = true
                dataRepository.openResource(item, dir, true) {
                    onFinish(pathToContent(it))
                }
            } else {
                item.downloaded = false
                onFinish(pathToContent("$dir/${item.name}"))
            }
        }
    }

    private fun pathToContent(path: String): String {
        return try {
            val file = File(path)
            val fis = FileInputStream(file)
            var result = ""
            var current: Char
            while (fis.available() > 0) {
                current = fis.read().toChar()
                result += current.toString()
            }
            fis.close()
            result
        } catch (_: Exception) {""}
    }

    fun saveTextFile(name: String, extension: String, oldFullName: String, content: String, onFinish: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val data = content.encodeToByteArray()
                val stream = ByteArrayInputStream(data)
                dataRepository.createFile("$name.$extension", stream, oldFullName.ifEmpty { null })
                onFinish()
            } catch (ex: Exception) {
                super.printException(ex, name)
            }
        }
    }

    fun saveImageFile(name: String, extension: String, oldFullName: String, content: ByteArray, onFinish: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val stream = ByteArrayInputStream(content)
                dataRepository.createFile("$name.$extension", stream, oldFullName.ifEmpty { null })
                onFinish()
            } catch (ex: Exception) {
                super.printException(ex, name)
            }
        }
    }

    fun exists(item: Item, isLoading: Boolean = false): Boolean {
        return try {
            if(!isLoading) loading.value = true
            fileSystemRepository.exists(item.path.replace(" ", "_"), !item.directory)
        } catch (ex: Exception) {
            printException(ex, this)
            false
        } finally {
            if(!isLoading) loading.value = false
        }
    }

    fun getImage(user: String): Bitmap? {
        return dataRepository.users[user]
    }

    fun openFolder(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                dataRepository.openFolder(path)
                items.value = dataRepository.getList(isConnected())
                this@DataViewModel.path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun openElement(item: Item, onFinish: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                if(item.directory) {
                    this@DataViewModel.item.value = item
                    if(item.name == "..") {
                        dataRepository.back(onFinish =  { onFinish(dataRepository.path) }, isConnected())
                    } else {
                        dataRepository.openFolder(item, isConnected()) { onFinish(dataRepository.path) }
                    }
                    items.value = dataRepository.getList(isConnected())
                    path.value = dataRepository.path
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
                loading.value = false
            }
        }
    }

    fun downloadFiles(items: List<Item>) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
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
                loading.value = false
            }
        }
    }

    fun loadElement(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                fileSystemRepository.openFile(path)
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun copyOrMove(item: Item, copy: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                dataRepository.copyOrMove(item, copy)
                items.value = dataRepository.getList(isConnected())
                path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_cut_error, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun createOrUpdateFolder(item: Item?, name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                dataRepository.createOrUpdateFolder(item, name)
                items.value = dataRepository.getList(isConnected())
                path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_add_error, this)
            } finally {
                loading.value = false
            }
        }
    }


    fun deleteFolder(item: Item) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                dataRepository.delete(item)
                items.value = dataRepository.getList(isConnected())
                path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_delete_error, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun createFile(name: String, stream: InputStream) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                dataRepository.createFile(name, stream)
                items.value = dataRepository.getList(isConnected())
                path.value = dataRepository.path
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_add_error, this)
            } finally {
                loading.value = false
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
                loading.value = true
                dataRepository.insertShare(share).collect { share ->
                    if(share != null) {
                        onFinish(dataRepository.toDavShare(share))
                        if(share.url != "") {
                            printMessage(R.string.data_shared_copied, this@DataViewModel)
                        }
                    }
                    items.value = dataRepository.getList(isConnected())
                    path.value = dataRepository.path
                }
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_add_error, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun setClipBoard(data: String, clp: Clipboard) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                clp.setClipEntry(
                    ClipEntry(
                        ClipData.newPlainText("Copied Text", data)
                    )
                )
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_add_error, this)
            }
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