/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.screens

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.DavGroupRepository
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GroupScreenViewModel @Inject constructor(
    private val davGroupRepository: DavGroupRepository
) : ConnectivityViewModel() {
    val groups: StateFlow<List<Group>>
        field = MutableStateFlow(listOf<Group>())
    val loading: StateFlow<Boolean>
        field = MutableStateFlow(false)
    val error = MutableLiveData<Exception?>(null)

    override fun init() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                error.postValue(null)
                davGroupRepository.init()
                loadGroups()
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            } finally {
                loading.value = false
            }
        }
    }

    fun insertOrUpdateGroup(group: Group) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                error.postValue(null)
                davGroupRepository.insertOrUpdateGroup(group)
                loadGroups()
            } catch (ex: Exception) {
               super.printException(ex, group)
            } finally {
                loading.value = false
            }
        }
    }

    fun deleteGroup(group: Group) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                error.postValue(null)
                davGroupRepository.deleteGroup(group)
                loadGroups()
            } catch (ex: Exception) {
                super.printException(ex, group)
            } finally {
                loading.value = false
            }
        }
    }

    private fun loadGroups() {
        loading.value = true
        groups.value = davGroupRepository.getGroups()
    }
}