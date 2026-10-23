/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.dialogs

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.AuthenticationRepository
import de.domjos.cloudapp2.core.data.repository.SearchRepository
import de.domjos.cloudapp2.core.data.repository.SearchableItem
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.reflect.KClass

@HiltViewModel
class SearchDialogViewModel @Inject constructor(
    private val searchRepository: SearchRepository,
    private val authenticationRepository: AuthenticationRepository
) : ConnectivityViewModel() {
    val items: StateFlow<List<SearchableItem>>
        field = MutableStateFlow<List<SearchableItem>>(listOf())
    val loading: StateFlow<Boolean>
        field = MutableStateFlow(false)

    fun search(search: String, showDeleted: Boolean, cls: KClass<*>?) {
        viewModelScope.launch(Dispatchers.IO) {
            loading.value = true

            try {
                val acc = authenticationRepository.getLoggedInUser()
                if(acc == null) {
                    items.value = listOf()
                } else {
                    if(cls != null) {
                        items.value = searchRepository.search(search, super.isConnected(), showDeleted, cls)
                    } else {
                        items.value = listOf()
                    }
                }
            } catch (ex: Exception) {
                super.printException(ex, search)
            } finally {
                loading.value = false
            }
        }
    }

    override fun init() {

    }
}