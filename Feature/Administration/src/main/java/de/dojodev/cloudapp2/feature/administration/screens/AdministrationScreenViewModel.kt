/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.screens

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.UserRepository
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdministrationScreenViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ConnectivityViewModel() {
    val isAdmin: StateFlow<Boolean>
        field = MutableStateFlow(false)

    override fun init() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(super.isConnected()) {
                    isAdmin.value = userRepository.isAdmin()
                }
            } catch (ex: Exception) {
                super.printException(ex, this)
            }
        }
    }
}