/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.dialogs

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.GroupRepository
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GroupDialogViewModel @Inject constructor(
    private val groupRepository: GroupRepository
): ConnectivityViewModel(){


    override fun init() {

    }

    fun insertOrUpdate(name: String, displayName: String, onSuccess: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                groupRepository.insertOrUpdate(name, displayName)
                super.printMessage(R.string.administration_groups_saved, name)
                onSuccess()
            } catch (ex: Exception) {
                super.printException(ex, name)
            }
        }
    }
}