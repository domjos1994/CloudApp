/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.dialogs

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.data.repository.DataRepository
import de.domjos.cloudapp2.core.data.repository.RoomRepository
import de.domjos.cloudapp2.core.rest.model.shares.InsertShare
import de.domjos.cloudapp2.core.dav.model.web.Share
import de.domjos.cloudapp2.core.rest.model.shares.Types
import de.domjos.cloudapp2.core.rest.model.shares.UpdateShare
import de.domjos.cloudapp2.core.rest.model.autocomplete.Item as AutoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ShareDialogViewModel @Inject constructor(
    private val dataRepository: DataRepository,
    private val roomRepository: RoomRepository
) : ConnectivityViewModel() {
    private val _items = MutableStateFlow(listOf<AutoItem>())
    val items: StateFlow<List<AutoItem>> get() = _items

    override fun init() {
        viewModelScope.launch(Dispatchers.IO) {
            selectType(Types.User)
        }
    }

    fun selectType(types: Types) {
        viewModelScope.launch(Dispatchers.IO) {
            when(types) {
                Types.Group -> {
                    dataRepository.getGroups().collect { data ->
                        _items.value = data
                    }
                }
                Types.User -> {
                    dataRepository.getUsers().collect { data ->
                        _items.value = data
                    }
                }
                Types.Conversation -> {
                    roomRepository.rooms.collect { rooms ->
                        _items.value = rooms.map { room -> AutoItem(room.token, room.displayName ?: "", room.name ?: "") }
                    }
                }
                else -> {
                    _items.value = listOf()
                }
            }
        }
    }


    fun insertShare(share: InsertShare, onFinish: (Share?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dataRepository.insertShare(share).collect { share ->
                    if(share != null) {
                        onFinish(dataRepository.toDavShare(share))
                        if(share.url != "") {
                            printMessage(R.string.data_shared_copied, this)
                        }
                    }
                }
            } catch (ex: Exception) {
                printException(ex, R.string.data_element_add_error, this)
            }
        }
    }

    fun updateShare(id: Int, share: UpdateShare, onFinish: (Share?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dataRepository.updateShare(id, share).collect { share ->
                    if(share != null) {
                        onFinish(dataRepository.toDavShare(share))
                    }
                }
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun deleteShare(id: Long, onFinish: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dataRepository.deleteShare(id).collect { state ->
                    if(state != "") {
                        printMessage(state, this)
                    }
                    onFinish()
                }
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }
}