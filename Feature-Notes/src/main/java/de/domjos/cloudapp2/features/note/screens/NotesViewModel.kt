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
    val notes: StateFlow<List<Note>>
        field = MutableStateFlow(listOf<Note>())
    val categories: StateFlow<Map<String, Int>>
        field = MutableStateFlow(mapOf<String, Int>())
    val category: StateFlow<String?>
        field = MutableStateFlow<String?>("")

    val loading: StateFlow<Boolean>
        field = MutableStateFlow(false)

    fun save(note: Note, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                if(note.id == 0L) {
                    noteRepository.insertNote(note)
                } else {
                    noteRepository.updateNote(note)
                }
                load(context)
            } catch (ex: Exception) {
                super.printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun reload(category: String?, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                this@NotesViewModel.category.value = category
                load(context)
            } catch (ex: Exception) {
                super.printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun copy(note: Note): Note {
        return noteRepository.copyNote(note)
    }

    fun delete(note: Note, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                noteRepository.deleteNote(note)
                load(context)
            } catch (ex: Exception) {
                super.printException(ex, this)
            } finally {
                loading.value = false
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
        categories.value = categoryFilter

        if(category.value != context.getString(R.string.notes_favorite)) {
            this.notes.value = notes.filter { it.category.contains(category.value ?: "") }
        } else {
            this.notes.value = notes.filter { it.favorite }
        }
    }
}