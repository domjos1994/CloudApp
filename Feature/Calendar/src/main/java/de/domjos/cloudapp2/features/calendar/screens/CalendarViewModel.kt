package de.domjos.cloudapp2.features.calendar.screens


import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.CalendarRepository
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.data.repository.FileSystemRepository
import de.domjos.cloudapp2.core.data.repository.NotificationRepository
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.ui.extensions.toCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val calendarRepository: CalendarRepository,
    private val fileSystemRepository: FileSystemRepository,
    private val notificationRepository: NotificationRepository
) : LogViewModel() {
    val events: StateFlow<List<CalendarEvent>>
        field = MutableStateFlow(listOf<CalendarEvent>())
    val days: StateFlow<Map<String, Set<Int>>>
        field = MutableStateFlow(mapOf<String, Set<Int>>())
    val groups: StateFlow<List<Group>>
        field = MutableStateFlow(listOf<Group>())
    val groupMap: StateFlow<Map<String, Int>>
        field = MutableStateFlow(mutableMapOf<String, Int>())
    val hasNotificationPermission: StateFlow<Boolean>
        field = MutableStateFlow(false)

    val date: StateFlow<Date>
        field = MutableStateFlow(Date())
    val loading: StateFlow<Boolean>
        field = MutableStateFlow(false)

    private var group: Group? = null
    private var start: Long = 0L
    private var end: Long = 0L

    fun load(group: Group?, startTime: Long, endTime: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                hasNotificationPermission.value = notificationRepository.hasPerm()
                loading.value = true

                this@CalendarViewModel.group = group
                this@CalendarViewModel.start = startTime
                this@CalendarViewModel.end = endTime

                val allEventsInRange = calendarRepository.loadData(0, startTime, endTime)
                val groupsList = calendarRepository.getGroups()

                val newGroupMap = mutableMapOf<String, Int>()
                groupsList.forEach { item ->
                    newGroupMap[item.label] = allEventsInRange.count { it.groupId == item.id }
                }

                groups.value = groupsList
                groupMap.value = newGroupMap
                events.value = calendarRepository.loadData(group?.id?.toInt() ?: 0, startTime, endTime)

                days.value = calendarRepository.countData()

                val moreThanADay = (endTime - startTime) > (1000 * 60 * 60 * 24)
                date.value = if(moreThanADay) Date() else Date(startTime)

            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun load(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true

                this@CalendarViewModel.group = null
                val item = calendarRepository.getEvent(id)

                val start = (item?.from ?: Date()).toCalendar()
                start.set(java.util.Calendar.DAY_OF_MONTH, 0)

                val end = (item?.to ?: Date()).toCalendar()
                end.set(java.util.Calendar.DAY_OF_MONTH, start.getActualMaximum(java.util.Calendar.DAY_OF_MONTH))

                this@CalendarViewModel.start = start.time.time
                this@CalendarViewModel.end = end.time.time

                val allEventsInRange = calendarRepository.loadData(0, start.time.time, end.time.time)
                val groupsList = calendarRepository.getGroups()

                val newGroupMap = mutableMapOf<String, Int>()
                groupsList.forEach { item ->
                    newGroupMap[item.label] = allEventsInRange.count { it.groupId == item.id }
                }

                groups.value = groupsList
                groupMap.value = newGroupMap
                events.value = calendarRepository.loadData(group?.id?.toInt() ?: 0, start.time.time, end.time.time)

                days.value = calendarRepository.countData()

                val moreThanADay = (end.time.time - start.time.time) > (1000 * 60 * 60 * 24)
                date.value = if(moreThanADay) Date() else Date(start.time.time)

            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun insertCalendar(calendarEvent: CalendarEvent, allEventsInCaseOfSeries: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                if(calendarEvent.id != 0L) {
                    calendarRepository.update(calendarEvent, allEventsInCaseOfSeries)
                } else {
                    calendarRepository.insert(calendarEvent)
                }
                load(group, start, end)
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun copyCalendar(calendarEvent: CalendarEvent): CalendarEvent {
        return calendarRepository.copy(calendarEvent)
    }

    fun createAttachment(path: String, data: ByteArray): String {
        fileSystemRepository.create(path, true, data)
        return fileSystemRepository.getAbsolutePath("/$path", true)
    }

    fun deleteCalendar(calendarEvent: CalendarEvent, allEventsInCaseOfSeries: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loading.value = true
                calendarRepository.delete(calendarEvent, allEventsInCaseOfSeries)
                load(group, start, end)
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                loading.value = false
            }
        }
    }

    fun hasAuthentications(): Boolean {
        return calendarRepository.getAuthenticationId() != 0L
    }
}