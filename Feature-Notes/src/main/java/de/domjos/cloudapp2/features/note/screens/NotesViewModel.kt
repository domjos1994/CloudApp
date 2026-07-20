package de.domjos.cloudapp2.features.note.screens

import android.content.Context
import de.domjos.cloudapp2.core.ui.R
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.data.repository.NoteRepository
import de.domjos.cloudapp2.core.db.model.notes.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val noteRepository: NoteRepository
): LogViewModel() {
    private val _notes = MutableStateFlow(listOf<Note>())
    val notes: StateFlow<List<Note>> get() = _notes
    private val _categories = MutableStateFlow(mapOf<String, Int>())
    val categories: StateFlow<Map<String, Int>> get() = _categories
    private val _category = MutableStateFlow<String?>("")
    val category: StateFlow<String?> get() = _category

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> get() = _loading

    fun save(note: Note, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                if(note.id == 0L) {
                    noteRepository.insertNote(note)
                } else {
                    noteRepository.updateNote(note)
                }
                load(context)
            } catch (ex: Exception) {
                super.printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun reload(category: String?, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                _category.value = category
                load(context)
            } catch (ex: Exception) {
                super.printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun delete(note: Note, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                noteRepository.deleteNote(note)
                load(context)
            } catch (ex: Exception) {
                super.printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    private fun load(context: Context) {
        val notes = noteRepository.reload(null, null)
        val categoryFilter = mutableMapOf<String, Int>()
        notes.forEach { note ->
            val categories = note.category.split(",")
            categories.forEach { c ->
                val tmp = c.trim()
                if(tmp.isNotEmpty()) {
                    if(categoryFilter.containsKey(tmp)) {
                        categoryFilter[tmp] = categoryFilter[tmp]!! + 1
                    } else {
                        categoryFilter[tmp] = 1
                    }
                }
            }
        }
        categoryFilter[context.getString(R.string.notes_favorite)] = notes.count { it.favorite }
        _categories.value = categoryFilter

        if(_category.value != context.getString(R.string.notes_favorite)) {
            _notes.value = notes.filter { it.category.contains(category.value ?: "") }
        } else {
            _notes.value = notes.filter { it.favorite }
        }
    }
}