package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.dav.model.cal.Recurrence
import de.domjos.cloudapp2.core.dav.model.cal.RecurrenceType
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.extensions.isWholeDay
import de.domjos.cloudapp2.core.ui.extensions.readPath
import de.domjos.cloudapp2.core.ui.extensions.toCalendar
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

interface CalendarRepository {
    suspend fun changeAccount(authentication: Authentication)
    fun loadData(calendar: Int, startTime: Long, endTime:Long): List<CalendarEvent>
    fun getRepeatedItems(calendar: Int, startTime: Long, endTime:Long): List<CalendarEvent>
    fun getEvent(id: Long): CalendarEvent?
    fun getGroups(): List<Group>
    fun countData(): Map<String, Set<Int>>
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
    private val days = LinkedHashMap<String, MutableSet<Int>>()
    private var authentication: Authentication? = authenticationDAO.getSelectedItem()
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun changeAccount(authentication: Authentication) {
        this.authentication = authentication
        groups = null
    }

    companion object {
        private var groups: List<Group>? = null

        fun getGroups(authentication: Authentication?, groupDAO: GroupDAO): List<Group> {
            if (authentication != null) {
                groups = DefaultDavGroupRepository.syncGroupsByDav(
                    authentication,
                    groupDAO,
                    Type.Calendar
                )
                return groups!!
            }
            return listOf()
        }
    }


    override fun loadData(calendar: Int, startTime: Long, endTime: Long): List<CalendarEvent> {
        return if (this.authentication != null) {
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

    override fun countData(): Map<String, Set<Int>> {
        return days
    }

    override fun insert(calendarEvent: CalendarEvent): Long {
        calendarEvent.authId = this.authentication?.id!!
        val item = getGroups(this.authentication, groupDAO).find { it.id == calendarEvent.groupId }

        if (item != null) {
            calendarEvent.authId = this.authentication!!.id
            calendarEvent.lastUpdatedEventApp = Date().time
            calendarEvent.id = this.calendarEventDAO.insertCalendarEvent(calendarEvent)
        }
        return calendarEvent.id
    }

    override fun update(calendarEvent: CalendarEvent, allEventsInCaseOfSeries: Boolean) {
        calendarEvent.authId = this.authentication?.id!!
        val item = getGroups(this.authentication, groupDAO).find { it.id == calendarEvent.groupId }

        if (item != null) {
            if (calendarEvent.recurrence.isBlank() && calendarEvent.recurrenceId == null) {
                calendarEvent.lastUpdatedEventApp = Date().time
                this.insertOrUpdate(calendarEvent)
            } else {
                calendarEvent.lastUpdatedEventApp = Date().time
                val items = this.calendarEventDAO.getAll(authentication?.id ?: 0L)
                val pItems =
                    items.filter { item -> item.groupId == calendarEvent.groupId && item.uid == calendarEvent.uid }
                val pItem = if(pItems.count() == 1) {
                    pItems.first()
                } else {
                    pItems.find { item ->  item.recurrence.isNotBlank() }
                }

                if (pItem != null) {
                    if (allEventsInCaseOfSeries) {
                        val recurrence = calendarEvent.recurrence.ifEmpty { pItem.recurrence }
                        val event = calendarEvent.copy(
                            id = pItem.id,
                            groupId = pItem.groupId,
                            recurrenceId = pItem.recurrenceId,
                            recurrence = recurrence,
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
                        if (item == null) {
                            var recurrence = ""
                            if(pItem.recurrence.isBlank() && calendarEvent.recurrence.isNotBlank()) {
                                recurrence = calendarEvent.recurrence
                            }
                            val event = calendarEvent.copy(
                                sequence = calendarEvent.sequence + 1,
                                recurrence = recurrence,
                                lastUpdatedEventApp = Date().time,
                            )
                            if(pItem.recurrence.isNotBlank()) {
                                event.id = 0L
                            }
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
        if (event.id > 0L) {
            val group = groups?.find { it.id == event.groupId }
            if (group != null) {
                if (!event.path.startsWith(group.path) && event.path.isNotEmpty()) {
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
        if (calendarEvent.recurrence.isBlank() && calendarEvent.recurrenceId == null) {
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
            if (rootItems != null) {

                if (allEventsInCaseOfSeries) {
                    this.calendarEventDAO.deleteCalendarEvent(rootItems.id)
                    revisionItems.forEach { i -> this.calendarEventDAO.deleteCalendarEvent(i.id) }
                } else {
                    val subItems =
                        revisionItems.filter { it.recurrenceId == calendarEvent.recurrenceId }
                    subItems.forEach { i -> this.calendarEventDAO.deleteCalendarEvent(i.id) }


                    val list = if (rootItems.exclusions.isNotBlank()) {
                        rootItems.exclusions.split(",").toMutableList()
                    } else {
                        mutableListOf()
                    }
                    if (!list.contains(from)) {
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
        return if (this.authentication != null) {
            this.authentication?.id ?: 0L
        } else {
            0L
        }
    }

    override fun getRepeatedItems(
        calendar: Int,
        startTime: Long,
        endTime: Long
    ): List<CalendarEvent> {
        val allEvents = this.getAllData(calendar, startTime, endTime)
        val fStart = Date(this.replaceMillis(startTime))
        val fEnd = Date(this.replaceMillis(endTime + 1000) - 1)

        val tmp = allEvents.filter {
            val start = it.from
            val end = if (start.isWholeDay(it.to)) Date(it.to.time - 1) else it.to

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
                if (it.attachmentPathLocal?.isNotEmpty() == true) {
                    it.data = it.attachmentPathLocal?.readPath()
                }
            } catch (_: Exception) {
            }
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
            if (root != null) {
                if (events.size > 1) {
                    val map = mutableMapOf<Long, MutableList<CalendarEvent>>()
                    events.sortedBy { it.recurrenceId?.time ?: it.from.time }.forEach { ev ->
                        if (map.contains(ev.recurrenceId?.time ?: ev.from.time)) {
                            map[ev.recurrenceId?.time ?: ev.from.time]!!.add(ev)
                        } else {
                            map[ev.recurrenceId?.time ?: ev.from.time] = mutableListOf(ev)
                        }
                    }


                    map.forEach { (_, events) ->
                        if (events.size == 1) {
                            val event = events.firstOrNull()
                            if (event != null) {
                                if (!this.isExcludedEvent(root, event)) {
                                    sequencedFiltered.add(event)
                                }
                            }
                        } else {
                            val item = events
                                .filter { it.recurrence.isEmpty() }.maxByOrNull { it.sequence }
                            if (item != null) {
                                if (!this.isExcludedEvent(root, item)) {
                                    sequencedFiltered.add(item)
                                }
                            }
                        }
                    }
                } else {
                    val event = events.firstOrNull()
                    if (event != null) {
                        if (!this.isExcludedEvent(root, event)) {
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
        var events = calendarEventDAO.getAll(this.authentication?.id!!)
            .filter { i -> groups.map { it.id }.contains(i.groupId) }
        events = events.map {
            try {
                if (it.attachmentPathLocal?.isNotEmpty() == true) {
                    it.data = it.attachmentPathLocal?.readPath()
                }
                if (it.wholeDay) {
                    it.from = it.from.toCalendar().time
                    it.to = it.to.toCalendar().time
                }
            } catch (_: Exception) {
            }
            it
        }
        val filteredEvents = mutableListOf<CalendarEvent>()
        if (calendar == 0) {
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
            if (root != null) {
                if (events.size > 1) {
                    val map = mutableMapOf<Long, MutableList<CalendarEvent>>()
                    events.sortedBy { it.recurrenceId?.time ?: it.from.time }.forEach { ev ->
                        if (map.contains(ev.recurrenceId?.time ?: ev.from.time)) {
                            map[ev.recurrenceId?.time ?: ev.from.time]!!.add(ev)
                        } else {
                            map[ev.recurrenceId?.time ?: ev.from.time] = mutableListOf(ev)
                        }
                    }


                    map.forEach { (_, events) ->
                        if (events.size == 1) {
                            val event = events.firstOrNull()
                            if (event != null) {
                                if (!this.isExcludedEvent(root, event)) {
                                    sequencedFiltered.add(event)
                                }
                            }
                        } else {
                            val item = events
                                .filter { it.recurrence.isEmpty() }.maxByOrNull { it.sequence }
                            if (item != null) {
                                if (!this.isExcludedEvent(root, item)) {
                                    sequencedFiltered.add(item)
                                }
                            }
                        }
                    }
                } else {
                    val event = events.firstOrNull()
                    if (event != null) {
                        if (!this.isExcludedEvent(root, event)) {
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
        val cal = time.toCalendar()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal
    }

    private fun end(time: Long): Calendar {
        val cal = time.toCalendar()
        val m = cal.get(Calendar.MONTH)
        if (m == 12) {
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
        val cal = time.toCalendar()
        cal.set(Calendar.MILLISECOND, 0)
        return cal.time.time
    }

    private fun getCountData(calendar: Int, startTime: Long, endTime: Long) {
        val allEvents = this.getAllData(calendar, startTime, endTime)

        val tmp = allEvents.filter {
            val start = it.from.toCalendar()
            val end = it.to.toCalendar()
            val fStart = this.start(startTime)
            val fEnd = this.end(endTime)

            start.after(fStart) && end.before(fEnd)
        }
        days.clear()
        tmp.forEach { event ->
            val start = event.from
            val end = event.to
            val cStart = start.toCalendar()
            val cEnd = end.toCalendar()

            val endDay =
                if (cEnd.get(Calendar.HOUR) == 0 && cEnd.get(Calendar.MINUTE) == 0 && cEnd.get(
                        Calendar.DAY_OF_MONTH
                    ) != cStart.get(Calendar.DAY_OF_MONTH)
                ) {
                    val item = cEnd.get(Calendar.DAY_OF_MONTH) - 1
                    if (item != 0) {
                        item
                    } else {
                        cEnd.getActualMaximum(Calendar.DAY_OF_MONTH)
                    }
                } else {
                    cEnd.get(Calendar.DAY_OF_MONTH)
                }

            val color = getGroups().find { it.id == event.groupId }?.color ?: ""
            for (day in cStart.get(Calendar.DAY_OF_MONTH)..endDay) {
                if (!days.contains(color)) {
                    days[color] = mutableSetOf(day)
                } else {
                    days[color]?.add(day)
                }
            }
        }
    }

    private fun isExcludedEvent(event: CalendarEvent, other: CalendarEvent): Boolean {
        val sdf = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.getDefault())

        var isExcluded = false
        event.exclusions.split(",").forEach { item ->
            if (item.isNotBlank()) {
                if (item == sdf.format(
                        other.recurrenceId ?: other.to
                    ) || item == sdf.format(other.recurrenceId ?: other.from)
                ) {
                    isExcluded = true
                    return@forEach
                }
            }
        }
        return isExcluded
    }

    private fun addRecurrences(
        event: CalendarEvent,
        startTime: Long = -1L,
        endTime: Long = -1L
    ): List<CalendarEvent> {
        if (event.recurrence.isEmpty()) {
            return listOf(event)
        }

        val recurrences = mutableListOf<CalendarEvent>()

        try {
            val recurrence = json.decodeFromString<Recurrence>(event.recurrence)

            val interval = (recurrence.interval ?: 1).coerceAtLeast(1)
            val maxRepeats = recurrence.count?.takeIf { it > 0 } ?: -1
            val rawUntil = recurrence.until ?: 0L
            val hasUntil = rawUntil > 0L

            val fallbackEnd = Calendar.getInstance(TimeZone.getDefault(), Locale.getDefault()).apply {
                add(Calendar.YEAR, 10)
            }.timeInMillis

            val limitMillis = when {
                hasUntil && endTime > 0L -> minOf(rawUntil, endTime)
                hasUntil -> rawUntil
                endTime > 0L -> endTime
                else -> fallbackEnd
            }

            val byMonth = recurrence.byMonth.orEmpty()
            val byMonthDay = recurrence.byMonthDay.orEmpty()
            val byDay = recurrence.byDay.orEmpty()
            val bySetPos = recurrence.bySetPos.orEmpty()

            val calFrom = event.from.toCalendar()
            val calTo = event.to.toCalendar()
            val durationMillis = (calTo.timeInMillis - calFrom.timeInMillis).coerceAtLeast(0L)

            var producedCount = 0
            var step = 0
            val maxSteps = 5_000

            while (step < maxSteps) {
                val candidates = mutableListOf<Pair<Calendar, Calendar>>()

                when (recurrence.type) {
                    RecurrenceType.YEARLY -> {
                        val yearBase = (calFrom.clone() as Calendar).apply {
                            add(Calendar.YEAR, interval * step)
                        }

                        val months = if (byMonth.isNotEmpty()) {
                            byMonth.map { m -> (m - 1).coerceIn(Calendar.JANUARY, Calendar.DECEMBER) }
                        } else {
                            listOf(yearBase.get(Calendar.MONTH))
                        }

                        // Frühester Kandidat dieses Jahres (erster Monat, 1. Tag) für den Limit-Check
                        val earliestInYear = (yearBase.clone() as Calendar).apply {
                            set(Calendar.DAY_OF_MONTH, 1)
                            set(Calendar.MONTH, months.minOrNull() ?: Calendar.JANUARY)
                            copyTimeOfDay(from = calFrom)
                        }
                        if (earliestInYear.timeInMillis > limitMillis) break

                        for (month in months) {
                            val monthCal = (yearBase.clone() as Calendar).apply {
                                set(Calendar.DAY_OF_MONTH, 1)
                                set(Calendar.MONTH, month)
                            }

                            when {
                                byMonthDay.isNotEmpty() -> {
                                    for (day in byMonthDay) {
                                        val c = buildMonthDayCalendar(monthCal, day, calFrom)
                                        candidates.add(c to makeEndCalendar(c, durationMillis))
                                    }
                                }

                                byDay.isNotEmpty() && bySetPos.isNotEmpty() -> {
                                    val dayConst = rruleDayToCalendarDay(byDay.first())
                                    if (dayConst != null) {
                                        val c = buildNthWeekdayOfMonth(monthCal, dayConst, bySetPos.first(), calFrom)
                                        if (c != null) {
                                            candidates.add(c to makeEndCalendar(c, durationMillis))
                                        }
                                    }
                                }

                                byDay.isNotEmpty() -> {
                                    // Alle passenden Wochentage im Zielmonat sammeln
                                    for (dayCode in byDay) {
                                        val dayConst = rruleDayToCalendarDay(dayCode) ?: continue
                                        val daysInMonth = collectWeekdaysInMonth(monthCal, dayConst, calFrom)
                                        for (c in daysInMonth) {
                                            candidates.add(c to makeEndCalendar(c, durationMillis))
                                        }
                                    }
                                }

                                else -> {
                                    val c = buildMonthDayCalendar(monthCal, calFrom.get(Calendar.DAY_OF_MONTH), calFrom)
                                    candidates.add(c to makeEndCalendar(c, durationMillis))
                                }
                            }
                        }
                    }

                    RecurrenceType.MONTHLY -> {
                        val monthBase = (calFrom.clone() as Calendar).apply {
                            set(Calendar.DAY_OF_MONTH, 1)
                            add(Calendar.MONTH, interval * step)
                        }
                        if (monthBase.timeInMillis > limitMillis) break

                        if (byMonthDay.isNotEmpty()) {
                            for (day in byMonthDay) {
                                val c = buildMonthDayCalendar(monthBase, day, calFrom)
                                candidates.add(c to makeEndCalendar(c, calTo, durationMillis))
                            }
                        } else if (byDay.isNotEmpty() && bySetPos.isNotEmpty()) {
                            val dayConst = rruleDayToCalendarDay(byDay.first())
                            if (dayConst != null) {
                                val c = buildNthWeekdayOfMonth(monthBase, dayConst, bySetPos.first(), calFrom)
                                if (c != null) candidates.add(c to makeEndCalendar(c, calTo, durationMillis))
                            }
                        } else {
                            val c = buildMonthDayCalendar(monthBase, calFrom.get(Calendar.DAY_OF_MONTH), calFrom)
                            candidates.add(c to makeEndCalendar(c, calTo, durationMillis))
                        }
                    }

                    RecurrenceType.WEEKLY -> {
                        val weekStart = (calFrom.clone() as Calendar).apply {
                            add(Calendar.WEEK_OF_YEAR, interval * step)
                            firstDayOfWeek = Calendar.MONDAY
                            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                        }
                        if (weekStart.timeInMillis > limitMillis) break

                        val days = if (byDay.isNotEmpty()) {
                            byDay.mapNotNull { rruleDayToCalendarDay(it) }
                        } else {
                            listOf(calFrom.get(Calendar.DAY_OF_WEEK))
                        }

                        for (dayConst in days) {
                            val offsetFromMonday = ((dayConst - Calendar.MONDAY) + 7) % 7
                            val c = (weekStart.clone() as Calendar).apply {
                                add(Calendar.DAY_OF_MONTH, offsetFromMonday)
                                copyTimeOfDay(from = calFrom)
                            }
                            candidates.add(c to makeEndCalendar(c, calTo, durationMillis))
                        }
                    }

                    RecurrenceType.DAILY -> {
                        val c = (calFrom.clone() as Calendar).apply {
                            add(Calendar.DAY_OF_MONTH, interval * step)
                        }
                        if (c.timeInMillis > limitMillis) break
                        candidates.add(c to makeEndCalendar(c, calTo, durationMillis))
                    }
                }

                candidates.sortBy { it.first.timeInMillis }

                var stopAll = false
                for ((candStart, candEnd) in candidates) {
                    if (candStart.time.before(event.from)) continue
                    if (hasUntil && candStart.timeInMillis > rawUntil) {
                        stopAll = true
                        break
                    }
                    if (endTime > 0L && candStart.timeInMillis > endTime) {
                        stopAll = true
                        break
                    }

                    producedCount++
                    if (maxRepeats != -1 && producedCount > maxRepeats) {
                        stopAll = true
                        break
                    }

                    copyEvent(
                        event = event,
                        start = candStart,
                        end = candEnd,
                        recurrences = recurrences,
                        startTime = startTime,
                        endTime = endTime
                    )
                }

                if (stopAll) break
                step++
            }
        } catch (_: Exception) {
            recurrences.add(event)
        }

        return recurrences.ifEmpty { listOf(event) }
    }

    private fun collectWeekdaysInMonth(
        monthRef: Calendar,
        dayOfWeek: Int,
        timeSource: Calendar
    ): List<Calendar> {
        val result = mutableListOf<Calendar>()
        val cal = (monthRef.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            copyTimeOfDay(from = timeSource)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstOffset = ((dayOfWeek - cal.get(Calendar.DAY_OF_WEEK)) + 7) % 7
        var day = 1 + firstOffset
        while (day <= maxDay) {
            val match = (cal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, day)
            }
            result.add(match)
            day += 7
        }
        return result
    }

    private fun makeEndCalendar(
        startCal: Calendar,
        durationMillis: Long
    ): Calendar {
        return (startCal.clone() as Calendar).apply {
            timeInMillis = startCal.timeInMillis + durationMillis
        }
    }

    private fun buildMonthDayCalendar(
        monthRef: Calendar,
        dayOfMonth: Int,
        timeSource: Calendar
    ): Calendar {
        return (monthRef.clone() as Calendar).apply {
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            val clampedDay = if (dayOfMonth < 0) {
                (maxDay + 1 + dayOfMonth).coerceIn(1, maxDay)
            } else {
                dayOfMonth.coerceIn(1, maxDay)
            }
            set(Calendar.DAY_OF_MONTH, clampedDay)
            copyTimeOfDay(from = timeSource)
        }
    }

    private fun buildNthWeekdayOfMonth(
        monthRef: Calendar,
        dayOfWeek: Int,
        nth: Int,
        timeSource: Calendar
    ): Calendar? {
        if (nth == 0) return null
        val cal = monthRef.clone() as Calendar
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        if (nth > 0) {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            val diff = ((dayOfWeek - cal.get(Calendar.DAY_OF_WEEK)) + 7) % 7
            val targetDay = 1 + diff + (nth - 1) * 7
            if (targetDay > maxDay) return null
            cal.set(Calendar.DAY_OF_MONTH, targetDay)
        } else {
            cal.set(Calendar.DAY_OF_MONTH, maxDay)
            val diff = ((cal.get(Calendar.DAY_OF_WEEK) - dayOfWeek) + 7) % 7
            val targetDay = maxDay - diff + (nth + 1) * 7
            if (targetDay < 1) return null
            cal.set(Calendar.DAY_OF_MONTH, targetDay)
        }

        cal.copyTimeOfDay(from = timeSource)
        return cal
    }

    private fun makeEndCalendar(
        startCal: Calendar,
        originalTo: Calendar,
        durationMillis: Long
    ): Calendar {
        return (startCal.clone() as Calendar).apply {
            timeInMillis = startCal.timeInMillis + durationMillis
            // Falls nötig, Uhrzeit/Millisekunden exakt aus originalTo übernehmen
            set(Calendar.MILLISECOND, originalTo.get(Calendar.MILLISECOND))
        }
    }

    private fun Calendar.copyTimeOfDay(from: Calendar) {
        set(Calendar.HOUR_OF_DAY, from.get(Calendar.HOUR_OF_DAY))
        set(Calendar.MINUTE, from.get(Calendar.MINUTE))
        set(Calendar.SECOND, from.get(Calendar.SECOND))
        set(Calendar.MILLISECOND, from.get(Calendar.MILLISECOND))
    }

    fun copyEvent(
        event: CalendarEvent,
        start: Calendar,
        end: Calendar,
        recurrences: MutableList<CalendarEvent>,
        startTime: Long,
        endTime: Long
    ) {
        val tmpEvent = event.copy().apply {
            from = start.time
            to = end.time
        }

        if (this.isExcludedEvent(event, tmpEvent)) return

        val hasWindow = startTime != -1L && endTime != -1L
        val overlapsWindow = !hasWindow ||
                (tmpEvent.from.time <= endTime && tmpEvent.to.time >= startTime)

        if (overlapsWindow) {
            recurrences.add(tmpEvent)
        }
    }

    fun rruleDayToCalendarDay(dayCode: String): Int? {
        val cleaned = dayCode.trim().uppercase().takeLast(2)
        return when (cleaned) {
            "SU" -> Calendar.SUNDAY
            "MO" -> Calendar.MONDAY
            "TU" -> Calendar.TUESDAY
            "WE" -> Calendar.WEDNESDAY
            "TH" -> Calendar.THURSDAY
            "FR" -> Calendar.FRIDAY
            "SA" -> Calendar.SATURDAY
            else -> null
        }
    }
}