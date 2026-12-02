package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.extensions.isWholeDay
import de.domjos.cloudapp2.core.ui.extensions.readPath
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.LinkedList
import java.util.Locale
import javax.inject.Inject

interface CalendarRepository {
    suspend fun changeAccount(authentication: Authentication)
    fun loadData(calendar: Int, startTime: Long, endTime:Long): List<CalendarEvent>
    fun getEvent(id: Long): CalendarEvent?
    fun getGroups(): List<Group>
    fun countData(): LinkedList<Int>
    fun insert(calendarEvent: CalendarEvent): Long
    fun update(calendarEvent: CalendarEvent, allEventsInCaseOfSeries: Boolean)
    fun copy(calendarEvent: CalendarEvent): CalendarEvent
    fun delete(calendarEvent: CalendarEvent, allEventsInCaseOfSeries: Boolean)
    fun getAuthenticationId(): Long
}

class DefaultCalendarRepository @Inject constructor(
    authenticationDAO: AuthenticationDAO,
    private val groupDAO: GroupDAO,
    private val calendarEventDAO: CalendarEventDAO
) : CalendarRepository {
    private val days = LinkedList<Int>()
    private var authentication: Authentication? = authenticationDAO.getSelectedItem()

    override suspend fun changeAccount(authentication: Authentication) {
        this.authentication = authentication
        groups = null
    }

    companion object {
        private var groups: List<Group>? = null

        fun getGroups(authentication: Authentication?, groupDAO: GroupDAO): List<Group> {
            if(authentication != null) {
                groups = DefaultDavGroupRepository.syncGroupsByDav(authentication, groupDAO, Type.Calendar)
                return groups!!
            }
            return listOf()
        }
    }



    override fun loadData(calendar: Int, startTime: Long, endTime: Long): List<CalendarEvent> {
        return if(this.authentication!=null) {
            getCountData(calendar, startTime, endTime)
            getRepeatedItems(calendar, startTime, endTime)
        } else {
            listOf()
        }
    }

    override fun getEvent(id: Long): CalendarEvent? {
        return this.calendarEventDAO.getAll(this.authentication?.id ?: -1L)
            .find { it.id == id }
    }

    override fun getGroups(): List<Group> {
        return getGroups(this.authentication, groupDAO)
    }

    override fun countData(): LinkedList<Int> {
        return days
    }

    override fun insert(calendarEvent: CalendarEvent): Long {
        calendarEvent.authId = this.authentication?.id!!
        val item = getGroups(this.authentication, groupDAO).find { it.id == calendarEvent.groupId }

        if(item != null) {
            calendarEvent.authId = this.authentication!!.id
            calendarEvent.lastUpdatedEventApp = Date().time
            calendarEvent.id = this.calendarEventDAO.insertCalendarEvent(calendarEvent)
        }
        return calendarEvent.id
    }

    override fun update(calendarEvent: CalendarEvent, allEventsInCaseOfSeries: Boolean) {
        calendarEvent.authId = this.authentication?.id!!
        val item = getGroups(this.authentication, groupDAO).find { it.id == calendarEvent.groupId }

        if(item != null) {
            if(calendarEvent.recurrence.isBlank() && calendarEvent.recurrenceId == null) {
                calendarEvent.lastUpdatedEventApp = Date().time
                this.insertOrUpdate(calendarEvent)
            } else {
                val items = this.calendarEventDAO.getAll(authentication?.id ?: 0L)
                val pItem = items.find { item -> item.groupId == calendarEvent.groupId && item.uid == calendarEvent.uid && item.recurrence.isNotBlank() }

                if(pItem != null) {
                    if(allEventsInCaseOfSeries) {
                        val event = calendarEvent.copy(
                            id = pItem.id,
                            groupId = pItem.groupId,
                            recurrenceId = pItem.recurrenceId,
                            recurrence = pItem.recurrence,
                            sequence = pItem.sequence,
                            lastUpdatedEventApp = Date().time
                        )
                        this.insertOrUpdate(event)
                    } else {
                        val item = items.find { item ->
                            item.groupId == calendarEvent.groupId &&
                            item.uid == calendarEvent.uid &&
                            item.recurrenceId == calendarEvent.recurrenceId &&
                            item.sequence == calendarEvent.sequence + 1
                        }
                        if(item == null) {
                            val event = calendarEvent.copy(
                                sequence = calendarEvent.sequence + 1,
                                recurrence = "",
                                lastUpdatedEventApp = Date().time,
                            )
                            this.insertOrUpdate(event)
                        } else {
                            val event = item.copy(
                                sequence = item.sequence + 1,
                                recurrence = "",
                                lastUpdatedEventApp = Date().time,
                            )
                            this.insertOrUpdate(event)
                        }
                    }
                }
            }
        }
    }

    private fun insertOrUpdate(event: CalendarEvent): Long {
        if(event.id > 0L) {
            val group = groups?.find { it.id == event.groupId }
            if(group != null) {
                if(!event.path.startsWith(group.path)) {
                    val calendarEvent = event.copy(
                        id = 0L,
                        uid = "",
                        path = "",
                        eventId = "",
                        lastUpdatedEventServer = -1L
                    )
                    this.calendarEventDAO.deleteCalendarEvent(event.id)
                    return this.calendarEventDAO.insertCalendarEvent(calendarEvent)
                }
            }
            this.calendarEventDAO.updateCalendarEvent(event)
            return event.id
        } else {
            return this.calendarEventDAO.insertCalendarEvent(event)
        }
    }

    override fun copy(calendarEvent: CalendarEvent): CalendarEvent {
        val copy = calendarEvent.copy()
        copy.id = 0L
        copy.uid = ""
        copy.eventId = ""
        copy.path = ""
        copy.lastUpdatedEventServer = -1L
        copy.lastUpdatedEventApp = System.currentTimeMillis()
        copy.lastUpdatedEventPhone = -1L
        return copy
    }

    override fun delete(calendarEvent: CalendarEvent, allEventsInCaseOfSeries: Boolean) {
        if(calendarEvent.recurrence.isBlank() && calendarEvent.recurrenceId == null) {
            this.calendarEventDAO.deleteCalendarEvent(calendarEvent.id)
        } else {
            val sdf = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.getDefault())
            val from = sdf.format(calendarEvent.from)
            val items = this.calendarEventDAO.getAll(authentication?.id ?: 0L)


            val rootItems = items.find { item ->
                item.groupId == calendarEvent.groupId &&
                item.uid == calendarEvent.uid &&
                item.recurrenceId == null &&
                item.recurrence.isNotBlank()
            }
            val revisionItems = items.filter { item ->
                item.groupId == calendarEvent.groupId &&
                item.uid == calendarEvent.uid &&
                item.recurrence.isBlank()
            }
            if(rootItems != null) {

                if(allEventsInCaseOfSeries) {
                    this.calendarEventDAO.deleteCalendarEvent(rootItems.id)
                    revisionItems.forEach { i -> this.calendarEventDAO.deleteCalendarEvent(i.id) }
                } else {
                    val subItems = revisionItems.filter { it.recurrenceId == calendarEvent.recurrenceId }
                    subItems.forEach { i -> this.calendarEventDAO.deleteCalendarEvent(i.id) }


                    val list = if(rootItems.exclusions.isNotBlank()) {
                        rootItems.exclusions.split(",").toMutableList()
                    } else {
                        mutableListOf()
                    }
                    if(!list.contains(from)) {
                        list.add(from)
                    }
                    rootItems.exclusions = list.joinToString(",")
                    rootItems.lastUpdatedEventApp = Date().time
                    this.calendarEventDAO.updateCalendarEvent(rootItems)
                }
            }
        }
    }

    override fun getAuthenticationId(): Long {
        return if(this.authentication != null) {
            this.authentication?.id ?: 0L
        } else {
            0L
        }
    }

    private fun getRepeatedItems(calendar: Int, startTime: Long, endTime: Long): List<CalendarEvent> {
        val allEvents = this.getAllData(calendar, startTime, endTime)
        val fStart = Date(this.replaceMillis(startTime))
        val fEnd = Date(this.replaceMillis(endTime + 1000) - 1)

        val tmp =  allEvents.filter {
            val start = it.from
            val end = if(start.isWholeDay(it.to)) Date(it.to.time - 1) else it.to

            !(start.before(fStart) && end.before(fStart)) && !(start.after(fEnd) && end.after(fEnd))
        }.sortedBy { it.from }
        return tmp
    }



    fun getAllData(calendar: Long): List<CalendarEvent> {
        val groups = groupDAO.getGroups(this.authentication?.id!!, Type.Calendar.toString())
        var events = calendarEventDAO.getAll(this.authentication?.id!!)
            .filter { i -> groups.map { it.id }.contains(i.groupId) }
            .filter { i -> i.groupId == calendar }
        events = events.map {
            try {
                if(it.attachmentPathLocal?.isNotEmpty() == true) {
                    it.data = it.attachmentPathLocal?.readPath()
                }
            } catch (_: Exception) {}
            it
        }
        val filteredEvents = mutableListOf<CalendarEvent>()
        filteredEvents.addAll(events)
        val allEvents = mutableListOf<CalendarEvent>()
        filteredEvents.forEach { event ->
            allEvents.addAll(addRecurrences(event))
        }

        val sequencedFiltered = mutableListOf<CalendarEvent>()
        val uids = allEvents.map { it.uid }.toSet()
        uids.forEach { uid ->
            val events = allEvents.filter { it.uid == uid }
            val root = filteredEvents.find { it.recurrence.isNotBlank() && it.uid == uid }
            if(root != null) {
                if(events.size > 1) {
                    val map = mutableMapOf<Long, MutableList<CalendarEvent>>()
                    events.sortedBy { it.recurrenceId?.time ?: it.from.time }.forEach { ev ->
                        if(map.contains(ev.recurrenceId?.time ?: ev.from.time)) {
                            map[ev.recurrenceId?.time ?: ev.from.time]!!.add(ev)
                        } else {
                            map[ev.recurrenceId?.time ?: ev.from.time] = mutableListOf(ev)
                        }
                    }


                    map.forEach { (_, events) ->
                        if(events.size == 1) {
                            val event = events.firstOrNull()
                            if(event != null) {
                                if(!this.isExcludedEvent(root, event)) {
                                    sequencedFiltered.add(event)
                                }
                            }
                        } else {
                            val item = events
                                .filter { it.recurrence.isEmpty() }.maxByOrNull { it.sequence }
                            if(item != null) {
                                if(!this.isExcludedEvent(root, item)) {
                                    sequencedFiltered.add(item)
                                }
                            }
                        }
                    }
                } else {
                    val event = events.firstOrNull()
                    if(event != null) {
                        if(!this.isExcludedEvent(root, event)) {
                            sequencedFiltered.add(event)
                        }
                    }
                }
            } else {
                sequencedFiltered.addAll(events.filter { it.recurrenceId == null })
            }
        }
        return sequencedFiltered
    }

    private fun getAllData(calendar: Int, startTime: Long, endTime: Long): List<CalendarEvent> {
        val startCal = this.start(startTime)
        val endCal = this.end(endTime)

        val groups = groupDAO.getGroups(this.authentication?.id!!, Type.Calendar.toString())
        var events = calendarEventDAO.getAll(this.authentication?.id!!).filter { i -> groups.map { it.id }.contains(i.groupId) }
        events = events.map {
            try {
                if(it.attachmentPathLocal?.isNotEmpty() == true) {
                    it.data = it.attachmentPathLocal?.readPath()
                }
            } catch (_: Exception) {}
            it
        }
        val filteredEvents = mutableListOf<CalendarEvent>()
        if(calendar == 0) {
            filteredEvents.addAll(events)
        } else {
            filteredEvents.addAll(events.filter { it.groupId == calendar.toLong() })
        }
        val allEvents = mutableListOf<CalendarEvent>()
        filteredEvents.forEach { event ->
            allEvents.addAll(addRecurrences(event, startCal.time.time, endCal.time.time))
        }

        val sequencedFiltered = mutableListOf<CalendarEvent>()
        val uids = allEvents.map { it.uid }.toSet()
        uids.forEach { uid ->
            val events = allEvents.filter { it.uid == uid }
            val root = filteredEvents.find { it.recurrence.isNotBlank() && it.uid == uid }
            if(root != null) {
                if(events.size > 1) {
                    val map = mutableMapOf<Long, MutableList<CalendarEvent>>()
                    events.sortedBy { it.recurrenceId?.time ?: it.from.time }.forEach { ev ->
                        if(map.contains(ev.recurrenceId?.time ?: ev.from.time)) {
                            map[ev.recurrenceId?.time ?: ev.from.time]!!.add(ev)
                        } else {
                            map[ev.recurrenceId?.time ?: ev.from.time] = mutableListOf(ev)
                        }
                    }


                    map.forEach { (_, events) ->
                        if(events.size == 1) {
                            val event = events.firstOrNull()
                            if(event != null) {
                                if(!this.isExcludedEvent(root, event)) {
                                    sequencedFiltered.add(event)
                                }
                            }
                        } else {
                            val item = events
                                .filter { it.recurrence.isEmpty() }.maxByOrNull { it.sequence }
                            if(item != null) {
                                if(!this.isExcludedEvent(root, item)) {
                                    sequencedFiltered.add(item)
                                }
                            }
                        }
                    }
                } else {
                    val event = events.firstOrNull()
                    if(event != null) {
                        if(!this.isExcludedEvent(root, event)) {
                            sequencedFiltered.add(event)
                        }
                    }
                }
            } else {
                sequencedFiltered.addAll(events.filter { it.recurrenceId == null })
            }
        }
        return sequencedFiltered
    }

    private fun start(time: Long): Calendar {
        val cal = Calendar.getInstance()
        cal.time = Date(time)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal
    }

    private fun end(time: Long): Calendar {
        val cal = Calendar.getInstance()
        cal.time = Date(time)
        val m = cal.get(Calendar.MONTH)
        if(m == 12) {
            cal.set(Calendar.MONTH, 1)
        } else {
            cal.set(Calendar.MONTH, m + 1)
        }
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 1)
        return cal
    }

    private fun replaceMillis(time: Long): Long {
        val cal = Calendar.getInstance()
        cal.time = Date(time)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.time.time
    }

    private fun getCountData(calendar: Int, startTime: Long, endTime: Long) {
        val allEvents = this.getAllData(calendar, startTime, endTime)

        val tmp =  allEvents.filter {
            val start = it.from
            val end = it.to
            val fStart = Date(this.start(startTime).time.time)
            val fEnd = Date(this.end(endTime).time.time)

            start.after(fStart) && end.before(fEnd)
        }
        days.clear()
        tmp.forEach { event ->
            val start = event.from
            val end = event.to
            val cStart = Calendar.getInstance()
            cStart.time = start
            val cEnd = Calendar.getInstance()
            cEnd.time = end

            val endDay =
                if(cEnd.get(Calendar.HOUR) == 0 && cEnd.get(Calendar.MINUTE) == 0 && cEnd.get(Calendar.DAY_OF_MONTH) != cStart.get(Calendar.DAY_OF_MONTH)) {
                    val item = cEnd.get(Calendar.DAY_OF_MONTH) - 1
                    if(item != 0) {
                        item
                    } else {
                        cEnd.getActualMaximum(Calendar.DAY_OF_MONTH)
                    }
                } else {
                    cEnd.get(Calendar.DAY_OF_MONTH)
                }

            for(day in cStart.get(Calendar.DAY_OF_MONTH)..endDay) {
                if(!days.contains(day)) {
                    days.add(day)
                }
            }
        }
    }

    private fun isExcludedEvent(event: CalendarEvent, other: CalendarEvent): Boolean {
        val sdf = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.getDefault())

        var isExcluded = false
        event.exclusions.split(",").forEach { item ->
            if(item.isNotBlank()) {
                if(item == sdf.format(other.recurrenceId ?: other.to) || item == sdf.format(other.recurrenceId ?: other.from)) {
                    isExcluded = true
                    return@forEach
                }
            }
        }
        return isExcluded
    }

    private fun addRecurrences(event: CalendarEvent): List<CalendarEvent> {
        val recurrences = mutableListOf<CalendarEvent>()
        if(event.recurrence.isEmpty()) {
            recurrences.add(event)
        } else {
            try {
                val req = event.recurrence
                val type = req.split("(")[0].lowercase()
                val items = req.split("),")[1]
                val index = req.indexOf("(") + 1
                val length = req.indexOf(")")
                val recurItems = req.substring(index, length)

                var interval = items.split(",")[0].trim().toInt()
                val repeats = items.split(",")[1].trim().toInt()
                var until = items.split(",")[2].trim().toLong()
                val lst = try {
                    recurItems.split(",").toList().map { it.trim().toInt() }
                } catch (_: Exception) {
                    listOf()
                }



                val last = Calendar.getInstance()
                last.set(Calendar.YEAR, last.get(Calendar.YEAR) + 10)

                interval = if(interval == -1) 1 else interval
                until = if(until == 0L) last.timeInMillis else until
                val calStart = Calendar.getInstance()

                val calFrom = Calendar.getInstance()
                calFrom.time = event.from
                val calTo = Calendar.getInstance()
                calTo.time = event.to
                var currentFrom: Calendar = calFrom.clone() as Calendar

                var count = 0
                when(type) {
                    "yearly" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.YEAR, interval * count)
                            currentFrom.add(Calendar.YEAR, interval * count)

                            if(!currentFrom.time.before(Date(until))) {
                                break
                            }

                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                    !this.isExcludedEvent(event, tmpEvent)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { month ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.MONTH, month)
                                    tmpFrom.set(Calendar.MONTH, month)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                        !this.isExcludedEvent(event, tmpEvent)) {
                                        recurrences.add(tmpEvent)
                                    }

                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                    "monthly" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.MONTH, interval * count)
                            currentFrom.add(Calendar.MONTH, interval * count)

                            if(!currentFrom.time.before(Date(until))) {
                                break
                            }

                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                    !this.isExcludedEvent(event, tmpEvent)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { day ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.DAY_OF_MONTH, day)
                                    tmpFrom.set(Calendar.DAY_OF_MONTH, day)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                        !this.isExcludedEvent(event, tmpEvent)) {
                                        recurrences.add(tmpEvent)
                                    }
                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                    "weekly" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.DAY_OF_MONTH, interval * count * 7)
                            currentFrom.add(Calendar.DAY_OF_MONTH, interval * count * 7)

                            if(!currentFrom.time.before(Date(until))) {
                                break
                            }

                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                    !this.isExcludedEvent(event, tmpEvent)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { day ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.DAY_OF_WEEK, day)
                                    tmpFrom.set(Calendar.DAY_OF_WEEK, day)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                        !this.isExcludedEvent(event, tmpEvent)) {
                                        recurrences.add(tmpEvent)
                                    }
                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                    "daily" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.DAY_OF_MONTH, interval * count)
                            currentFrom.add(Calendar.DAY_OF_MONTH, interval * count)

                            if(!currentFrom.time.before(Date(until))) {
                                break
                            }

                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                    !this.isExcludedEvent(event, tmpEvent)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { day ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.DAY_OF_WEEK, day)
                                    tmpFrom.set(Calendar.DAY_OF_WEEK, day)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                        !this.isExcludedEvent(event, tmpEvent)) {
                                        recurrences.add(tmpEvent)
                                    }
                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                recurrences.add(event)
            }
        }
        return recurrences
    }

    private fun addRecurrences(event: CalendarEvent, startTime: Long, endTime: Long): List<CalendarEvent> {
        val recurrences = mutableListOf<CalendarEvent>()
        if(event.recurrence.isEmpty()) {
            recurrences.add(event)
        } else {
            try {
                val req = event.recurrence
                val type = req.split("(")[0].lowercase()
                val items = req.split("),")[1]
                val index = req.indexOf("(") + 1
                val length = req.indexOf(")")
                val recurItems = req.substring(index, length)

                var interval = items.split(",")[0].trim().toInt()
                val repeats = items.split(",")[1].trim().toInt()
                var until = items.split(",")[2].trim().toLong()
                val lst = try {
                    recurItems.split(",").toList().map { it.trim().toInt() }
                } catch (_: Exception) {
                    listOf()
                }



                interval = if(interval == -1) 1 else interval
                until = if(until == 0L) endTime else until
                val calStart = Calendar.getInstance()
                calStart.timeInMillis = startTime

                val calFrom = Calendar.getInstance()
                calFrom.time = event.from
                val calTo = Calendar.getInstance()
                calTo.time = event.to
                var currentFrom: Calendar = calFrom.clone() as Calendar

                var count = 0
                when(type) {
                    "yearly" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.YEAR, interval * count)
                            currentFrom.add(Calendar.YEAR, interval * count)

                            if(!currentFrom.time.before(Date(until))) {
                                break
                            }

                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                    !this.isExcludedEvent(event, tmpEvent)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { month ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.MONTH, month)
                                    tmpFrom.set(Calendar.MONTH, month)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                        !this.isExcludedEvent(event, tmpEvent)) {
                                        recurrences.add(tmpEvent)
                                    }

                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                    "monthly" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.MONTH, interval * count)
                            currentFrom.add(Calendar.MONTH, interval * count)

                            if(!currentFrom.time.before(Date(until))) {
                                break
                            }

                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                    !this.isExcludedEvent(event, tmpEvent)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { day ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.DAY_OF_MONTH, day)
                                    tmpFrom.set(Calendar.DAY_OF_MONTH, day)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                        !this.isExcludedEvent(event, tmpEvent)) {
                                        recurrences.add(tmpEvent)
                                    }
                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                    "weekly" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.DAY_OF_MONTH, interval * count * 7)
                            currentFrom.add(Calendar.DAY_OF_MONTH, interval * count * 7)

                            if(!currentFrom.time.before(Date(until))) {
                                break
                            }

                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                    !this.isExcludedEvent(event, tmpEvent)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { day ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.DAY_OF_WEEK, day)
                                    tmpFrom.set(Calendar.DAY_OF_WEEK, day)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                        !this.isExcludedEvent(event, tmpEvent)) {
                                        recurrences.add(tmpEvent)
                                    }
                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                    "daily" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.DAY_OF_MONTH, interval * count)
                            currentFrom.add(Calendar.DAY_OF_MONTH, interval * count)

                            if(!currentFrom.time.before(Date(until))) {
                                break
                            }

                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                    !this.isExcludedEvent(event, tmpEvent)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { day ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.DAY_OF_WEEK, day)
                                    tmpFrom.set(Calendar.DAY_OF_WEEK, day)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR) &&
                                        !this.isExcludedEvent(event, tmpEvent)) {
                                        recurrences.add(tmpEvent)
                                    }
                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                recurrences.add(event)
            }
        }
        return recurrences
    }
}

fun stringToTimeSpan(start: Date, end: Date): String {
    try {
        val format = if(Locale.getDefault() == Locale.GERMANY) {
            "dd.MM.yyyy"
        } else {
            "yyyy-MM-dd"
        }
        val time = " HH:mm:ss"

        val calStart = Calendar.getInstance()
        calStart.time = start
        val calEnd = Calendar.getInstance()
        calEnd.time = end
        val tsWholeDay = 24L * 60L * 60L * 1000L
        val isWholeDay = (calStart.time.time == calEnd.time.time) || (calEnd.time.time - calStart.time.time == tsWholeDay)

        val startFormat = if(
            calStart.get(Calendar.HOUR_OF_DAY) == 0 &&
            calStart.get(Calendar.MINUTE) == 0 &&
            calStart.get(Calendar.SECOND) == 0) {
            val sdf = SimpleDateFormat(format, Locale.getDefault())
            sdf.format(calStart.time)
        } else {
            val sdf = SimpleDateFormat(format + time, Locale.getDefault())
            sdf.format(calStart.time)
        }
        val endFormat = if(
            calEnd.get(Calendar.HOUR_OF_DAY) == 0 &&
            calEnd.get(Calendar.MINUTE) == 0 &&
            calEnd.get(Calendar.SECOND) == 0) {
            val sdf = SimpleDateFormat(format, Locale.getDefault())
            sdf.format(calEnd.time)
        } else {
            val sdf = SimpleDateFormat(format + time, Locale.getDefault())
            sdf.format(calEnd.time)
        }

        return if(isWholeDay) {
            startFormat
        } else {
            "$startFormat - $endFormat"
        }
    } catch (_: Exception) {return ""}
}