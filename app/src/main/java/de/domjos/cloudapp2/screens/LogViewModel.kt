/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.screens

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.db.dao.LogDAO
import de.domjos.cloudapp2.core.db.model.Log
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LogViewModel @Inject constructor(
    private val logDAO: LogDAO
) : ConnectivityViewModel() {
    val logs: StateFlow<List<Log>>
        field = MutableStateFlow(listOf<Log>())

    fun loadLogs(itemType: String = "", msgType: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                logDAO.getReallyAll()
                    .filter { a ->
                        !logDAO.getAll().any { m -> m.id == a.id}
                    }.forEach { logDAO.delete(it) }

                if(itemType.isEmpty() && msgType.isEmpty()) {
                    logs.value = logDAO.getAll()
                } else if(itemType.isNotEmpty()) {
                    logs.value = logDAO.getItemsByItemType(itemType)
                } else if(msgType.isNotEmpty()) {
                    logs.value = logDAO.getItemsByMessageType(msgType)
                }
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }

    fun deleteLogs(itemType: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(itemType.isEmpty()) {
                    logDAO.deleteAll()
                    logs.value = logDAO.getAll()
                } else {
                    logDAO.deleteItemsByItemType(itemType)
                    logs.value = logDAO.getItemsByItemType(itemType)
                }
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }

    override fun init() {
        loadLogs()
    }
}