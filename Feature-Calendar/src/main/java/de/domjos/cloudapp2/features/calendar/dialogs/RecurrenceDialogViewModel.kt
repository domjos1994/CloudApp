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
import java.util.Calendar
import java.util.Locale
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

    fun getDayList(): List<String> {
        return listOf("MO", "TU", "WE", "TH", "FR", "SA", "SU")
    }

    fun getMonthNames(): List<String> {
        val names = mutableListOf<String>()
        for(index in 0..11) {
            names.add(getMonthName(index))
        }

        return names.filter { it.isNotBlank() }
    }

    fun getMonthName(index: Int): String {
        val locale = Locale.getDefault()
        val style = Calendar.SHORT
        val cal = Calendar.getInstance(locale).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.MONTH, index)
        }
        return cal.getDisplayName(Calendar.MONTH, style, locale).orEmpty()
    }

    fun monthNameToCalendarMonth(monthName: String): Int? {
        val locale = Locale.getDefault()
        val style = Calendar.SHORT
        val normalized = monthName.trim().lowercase(locale)
        if (normalized.isEmpty()) return null

        val cal = Calendar.getInstance(locale)

        val displayNames = cal.getDisplayNames(Calendar.MONTH, style, locale) ?: return null
        for ((name, monthIndex) in displayNames) {
            if (name.trim().lowercase(locale) == normalized) {
                return monthIndex // 0..11 (Calendar.JANUARY..Calendar.DECEMBER)
            }
        }
        return null
    }
}