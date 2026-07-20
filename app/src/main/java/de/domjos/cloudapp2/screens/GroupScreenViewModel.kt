/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.screens

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.DavGroupRepository
import de.domjos.cloudapp2.core.dav.model.Group
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GroupScreenViewModel @Inject constructor(
    private val davGroupRepository: DavGroupRepository
) : ViewModel() {
    private val _groups = MutableStateFlow(listOf<Group>())
    val groups: StateFlow<List<Group>> get() = _groups
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> get() = _loading
    val error = MutableLiveData<Exception?>(null)

    fun init() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                error.postValue(null)
                davGroupRepository.init()
                loadGroups()
            } catch (ex: Exception) {
                error.postValue(ex)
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
                error.postValue(ex)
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
                error.postValue(ex)
            }
        }
    }

    private fun loadGroups() {
        try {
            _loading.value = true
            _groups.value = davGroupRepository.getGroups()
        } catch (ex: Exception) {
            print(ex)
        } finally {
            _loading.value = false
        }
    }
}