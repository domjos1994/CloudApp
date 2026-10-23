/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar.screens

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.CalendarRepository
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class DayScreenViewModel @Inject constructor(
    private val calendarRepository: CalendarRepository
) : LogViewModel() {
    val groupMap: StateFlow<Map<String, MutableList<CalendarEvent>>>
        field = MutableStateFlow(mapOf<String, MutableList<CalendarEvent>>())
    val locationMap: StateFlow<Map<String, MutableList<CalendarEvent>>>
        field = MutableStateFlow(mapOf<String, MutableList<CalendarEvent>>())
    val categoryMap: StateFlow<Map<String, MutableList<CalendarEvent>>>
        field = MutableStateFlow(mapOf<String, MutableList<CalendarEvent>>())

    fun load(dt: Date) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val calendar = Calendar.getInstance()
                calendar.time = dt

                val start = calendar.clone() as Calendar
                start.set(Calendar.HOUR_OF_DAY, 0)
                start.set(Calendar.MINUTE, 0)
                start.set(Calendar.SECOND, 0)

                val end = calendar.clone() as Calendar
                end.set(Calendar.HOUR_OF_DAY, 23)
                end.set(Calendar.MINUTE, 59)
                end.set(Calendar.SECOND, 59)

                val groups = calendarRepository.getGroups()
                val events = mutableListOf<CalendarEvent>()
                groups.forEach { group ->
                    events.addAll(calendarRepository.loadData(group.id.toInt(), start.timeInMillis, end.timeInMillis))
                }

                val categoryMap = mutableMapOf<String, MutableList<CalendarEvent>>()
                val locationMap = mutableMapOf<String, MutableList<CalendarEvent>>()
                val groupMap = mutableMapOf<String, MutableList<CalendarEvent>>()

                events.forEach { event ->

                    // sort by groups
                    val group = groups.find { group -> group.id == event.groupId }
                    if(group != null) {
                        if(groupMap.containsKey(group.label)) {
                            groupMap[group.label]?.add(event)
                        } else {
                            val list = mutableListOf(event)
                            groupMap[group.label] = list
                        }
                    }

                    // sort by locations
                    val location = event.location.trim()
                    if(locationMap.containsKey(location)) {
                        locationMap[location]?.add(event)
                    } else {
                        val list = mutableListOf(event)
                        locationMap[location] = list
                    }

                    // sort by categories
                    val categoryList = if(event.categories.contains(",")) {
                        event.categories.split(",")
                    } else if(event.categories.contains(";")) {
                        event.categories.split(";")
                    } else {
                        listOf(event.categories)
                    }

                    categoryList.forEach { category ->
                        val tCategory = category.trim()

                        if(categoryMap.containsKey(tCategory)) {
                            categoryMap[tCategory]?.add(event)
                        } else {
                            val list = mutableListOf(event)
                            categoryMap[tCategory] = list
                        }
                    }
                }

                this@DayScreenViewModel.groupMap.value = groupMap
                this@DayScreenViewModel.locationMap.value = locationMap
                this@DayScreenViewModel.categoryMap.value = categoryMap
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }
}