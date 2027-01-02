/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.lists

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.model.provisioning.UserDetails
import de.domjos.cloudapp2.core.data.repository.UserRepository
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.model.CAListItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserListViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ConnectivityViewModel() {
    val canAddUser: StateFlow<Boolean>
        field = MutableStateFlow(false)
    val users: StateFlow<List<CAListItem>>
        field = MutableStateFlow(listOf())

    val details: StateFlow<UserDetails?>
        field = MutableStateFlow(null)

    override fun init() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(super.isConnected()) {
                    details.value = null

                    val normalUser =
                        !(userRepository.isAdmin() ||
                                userRepository.getSubAdminGroups().isNotEmpty())
                    canAddUser.value = !normalUser

                    if(normalUser) {
                        users.value = listOf(
                            CAListItem(
                                id = userRepository.getCurrentUser(),
                                title = userRepository.getCurrentUser(),
                                description = "",
                                icon = Icons.Default.AccountBox
                            )
                        )
                    } else {
                        users.value =
                            userRepository.getUsers()
                                .map { user ->
                                    CAListItem(
                                        id = user,
                                        title = user,
                                        description = "",
                                        icon = Icons.Default.AccountBox
                                    )
                                }
                    }
                }
            } catch (ex: Exception) {
                super.printException(ex, this)
            }
        }
    }

    fun loadDetails(id: String, onFinish: (UserDetails) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                details.value = userRepository.getUser(id)
                if(details.value != null) {
                    onFinish(details.value!!)
                }
            } catch (ex: Exception) {
                super.printException(ex, this)
            }
        }
    }

    fun sendWelcome(details: UserDetails) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                userRepository.sendWelcome(details.id)
                super.printMessage(R.string.administration_send_welcome, details)
            } catch (ex: Exception) {
                super.printException(ex, details)
            }
        }
    }

    fun delete(details: UserDetails) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                userRepository.delete(details)
                init()
            } catch (ex: Exception) {
                super.printException(ex, details)
            }
        }
    }
}