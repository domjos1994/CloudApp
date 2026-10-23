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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ShareDialogViewModel @Inject constructor(
    private val dataRepository: DataRepository,
    private val roomRepository: RoomRepository
) : ConnectivityViewModel() {
    val items: StateFlow<List<AutoItem>>
        field = MutableStateFlow(listOf<AutoItem>())

    override fun init() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val autoItems = mutableListOf<AutoItem>()
                autoItems.addAll(dataRepository.getGroups().firstOrNull() ?: listOf())
                autoItems.addAll(dataRepository.getUsers().firstOrNull() ?: listOf())
                autoItems.addAll(roomRepository.rooms.firstOrNull()?.map { room ->
                    AutoItem(
                        room.token,
                        room.displayName ?: "",
                        room.name ?: "",
                        Types.Conversation
                    )
                } ?: listOf())
                items.value = autoItems
            } catch (ex: Exception) {
                super.printException(ex, this)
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