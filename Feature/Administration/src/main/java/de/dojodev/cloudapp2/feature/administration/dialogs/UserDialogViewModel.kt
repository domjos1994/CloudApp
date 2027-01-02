/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.dialogs

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.model.provisioning.UserDetails
import de.domjos.cloudapp2.core.data.repository.GroupRepository
import de.domjos.cloudapp2.core.data.repository.UserRepository
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserDialogViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val groupRepository: GroupRepository
) : ConnectivityViewModel() {
    val groups: StateFlow<List<String>>
        field = MutableStateFlow(listOf())
    val subadmins: StateFlow<List<String>>
        field = MutableStateFlow(listOf())
    val fields: StateFlow<List<String>>
        field = MutableStateFlow(listOf())

    override fun init() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(userRepository.isAdmin()) {
                    groups.value = groupRepository.getGroups()
                    subadmins.value = groupRepository.getGroups()
                        .filter { it != "admin" }
                } else {
                    val details = userRepository.getUser(userRepository.getCurrentUser())
                    groups.value = details?.subadmin?.toList() ?: listOf()
                    subadmins.value = listOf()
                }
                fields.value = userRepository.getFields()
            } catch (ex: Exception) {
                super.printException(ex, this)
            }
        }
    }

    fun insertOrUpdate(details: UserDetails, onSuccess: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(userRepository.insertOrUpdateUser(details)) {
                    super.printMessage(R.string.administration_saved_user, details)
                    onSuccess()
                }
            } catch (ex: Exception) {
                super.printException(ex, details)
            }
        }
    }
}