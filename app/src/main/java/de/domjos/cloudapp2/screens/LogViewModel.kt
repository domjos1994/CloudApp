/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.db.dao.LogDAO
import de.domjos.cloudapp2.core.db.model.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LogViewModel @Inject constructor(
    private val logDAO: LogDAO
) : ViewModel() {
    private val _logs = MutableStateFlow(listOf<Log>())
    val logs: StateFlow<List<Log>> get() = _logs

    fun loadLogs(itemType: String = "", msgType: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            logDAO.getReallyAll()
                .filter { a ->
                    !logDAO.getAll().any { m -> m.id == a.id}
                }.forEach { logDAO.delete(it) }

            if(itemType.isEmpty() && msgType.isEmpty()) {
                _logs.value = logDAO.getAll()
            } else if(itemType.isNotEmpty()) {
                _logs.value = logDAO.getItemsByItemType(itemType)
            } else if(msgType.isNotEmpty()) {
                _logs.value = logDAO.getItemsByMessageType(msgType)
            }
        }
    }

    fun deleteLogs(itemType: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            if(itemType.isEmpty()) {
                logDAO.deleteAll()
                _logs.value = logDAO.getAll()
            } else {
                logDAO.deleteItemsByItemType(itemType)
                _logs.value = logDAO.getItemsByItemType(itemType)
            }
        }
    }
}