/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.todo.screens

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.NotificationRepository
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.data.repository.ToDoRepository
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.todo.Status
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class ToDoViewModel @Inject constructor(
    private val toDoRepository: ToDoRepository,
    private val notificationRepository: NotificationRepository
) : LogViewModel() {
    val groups: StateFlow<List<Group>>
        field = MutableStateFlow(listOf<Group>())
    val items: StateFlow<List<ToDoItem>>
        field = MutableStateFlow(listOf<ToDoItem>())
    val group: StateFlow<Group?>
        field = MutableStateFlow<Group?>(null)
    val hasNotificationPermission: StateFlow<Boolean>
        field = MutableStateFlow(false)

    fun loadGroups() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                hasNotificationPermission.value = notificationRepository.hasPerm()
                groups.value = toDoRepository.getGroups()
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun hasNoAuthentications(): Boolean {
        return toDoRepository.getAuthId() == 0L
    }

    fun loadToDos() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getToDos()
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    private fun getToDos() {
        if(group.value == null) {
            items.value = toDoRepository.getToDoItems(group.value?.id ?: 0)
        } else {
            items.value = toDoRepository.getToDoItems(group.value?.id ?: 0)
        }
    }

    fun insertOrUpdateToDo(toDoItem: ToDoItem?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                toDoItem!!.checked = (toDoItem.status== Status.COMPLETED)
                toDoItem.authId = toDoRepository.getAuthId()
                toDoItem.lastUpdatedEventApp = Date().time
                if(toDoItem.id == 0L) {
                    toDoRepository.insertToDoItem(toDoItem)
                } else {
                    toDoRepository.updateToDoItem(toDoItem)
                }
                getToDos()
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun copyToDo(toDoItem: ToDoItem, onResult: (ToDoItem) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            onResult(toDoRepository.copyToDoItem(toDoItem))
        }
    }

    fun deleteToDo(toDoItem: ToDoItem) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                toDoRepository.deleteToDoItem(toDoItem)
                getToDos()
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }
}