/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.lists

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.GroupRepository
import de.domjos.cloudapp2.core.data.repository.UserRepository
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.model.CAListItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GroupListViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val groupRepository: GroupRepository
) : ConnectivityViewModel() {
    val canAddGroup: StateFlow<Boolean>
        field = MutableStateFlow(false)
    val groups: StateFlow<List<CAListItem>>
        field = MutableStateFlow(listOf())
    val members: StateFlow<List<String>>
        field = MutableStateFlow(listOf())
    val subAdmins: StateFlow<List<String>>
        field = MutableStateFlow(listOf())

    override fun init() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(super.isConnected()) {
                    val adminUser = userRepository.isAdmin()
                    canAddGroup.value = adminUser

                    if(adminUser) {
                        groups.value = groupRepository.getGroups()
                            .map {
                                CAListItem(
                                    id = it,
                                    title = it,
                                    description = "",
                                    icon = Icons.Default.AccountCircle
                                )
                            }
                    } else {
                        groups.value = emptyList()
                    }
                }
            } catch (ex: Exception) {
                super.printException(ex, this)
            }
        }
    }

    fun loadDetails(group: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                members.value = groupRepository.getMembers(group)
                subAdmins.value = groupRepository.getMembers(group, true)
            } catch (ex: Exception) {
                super.printException(ex, group)
            }
        }
    }

    fun delete(group: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                groupRepository.delete(group)
                init()
            } catch (ex: Exception) {
                super.printException(ex, group)
            }
        }
    }
}