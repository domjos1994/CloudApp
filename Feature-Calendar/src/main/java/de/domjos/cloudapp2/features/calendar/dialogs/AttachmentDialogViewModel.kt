/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar.dialogs

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.CalendarRepository
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class AttachmentDialogViewModel @Inject constructor(
    private val calendarRepository: CalendarRepository
) : LogViewModel() {


    fun save(path: String, calendarEvent: CalendarEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(File(path).exists()) {
                    calendarEvent.attachmentPathLocal = path
                    calendarRepository.update(calendarEvent, false)
                }
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }
}