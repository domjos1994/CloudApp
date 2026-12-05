/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar.dialogs

import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.features.calendar.model.Recurrence
import de.domjos.cloudapp2.features.calendar.model.RecurrenceType
import kotlinx.serialization.json.Json
import javax.inject.Inject

@HiltViewModel
class RecurrenceDialogViewModel @Inject constructor(): LogViewModel() {
    private val json = Json { ignoreUnknownKeys = true }

    fun getRecurrence(data: String): Recurrence {
        return try {
            if(data.isNotEmpty()) {
                json.decodeFromString<Recurrence>(data)
            } else {
                Recurrence(RecurrenceType.NEVER)
            }
        }  catch (ex: Exception) {
            super.printException(ex, this)
            Recurrence(RecurrenceType.NEVER)
        }
    }

    fun save(recurrence: Recurrence): String {
        return try {
            if(recurrence.type == RecurrenceType.NEVER) {
                ""
            } else {
                var tmp = recurrence
                if(tmp.count == -1) {
                    tmp = tmp.copy(count = null)
                }
                if(tmp.until == 0L) {
                    tmp = tmp.copy(until = null)
                }
                if(tmp.byMonth?.isEmpty() == true) {
                    tmp = tmp.copy(byMonth = null)
                }
                if(tmp.byDay?.isEmpty() == true) {
                    tmp = tmp.copy(byDay = null)
                }
                if(tmp.byMonthDay?.isEmpty() == true) {
                    tmp = tmp.copy(byMonthDay = null)
                }
                if(tmp.bySetPos?.isEmpty() == true) {
                    tmp = tmp.copy(bySetPos = null)
                }

                json.encodeToString(tmp)
            }
        } catch (ex: Exception) {
            super.printException(ex, this)
            ""
        }
    }
}