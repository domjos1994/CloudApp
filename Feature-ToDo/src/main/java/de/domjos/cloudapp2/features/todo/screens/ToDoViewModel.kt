/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.todo.screens

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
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
    private val toDoRepository: ToDoRepository
) : LogViewModel() {
    private val _groups = MutableStateFlow(listOf<Group>())
    val groups: StateFlow<List<Group>> get() = _groups
    private val _items = MutableStateFlow(listOf<ToDoItem>())
    val items: StateFlow<List<ToDoItem>> get() = _items
    private val _group = MutableStateFlow<Group?>(null)
    val group: StateFlow<Group?> get() = _group

    fun loadGroups() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _groups.value = toDoRepository.getGroups()
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun hasNoAuthentications(): Boolean {
        return toDoRepository.getAuthId() == 0L
    }

    fun selectGroup(group: Group?) {
        _group.value = group
        loadToDos()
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
        if(_group.value == null) {
            _items.value = toDoRepository.getToDoItems(_group.value?.id ?: 0)
        } else {
            _items.value = toDoRepository.getToDoItems(_group.value?.id ?: 0)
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